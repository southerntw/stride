package com.southerntw.stride.workout

/** Something the adapter running the workout should do: speak, change the metronome, and so on. */
sealed interface Cue {
  /** Speak [text] after anything already queued. */
  data class Say(val text: String) : Cue

  /** Set the metronome to [spm] steps per minute; 0 = silent. */
  data class Cadence(val spm: Int) : Cue

  /** Vibrate [pulses] short pulses, so the runner can feel what started without hearing it. */
  data class Buzz(val pulses: Int) : Cue

  /** Drop anything queued or being spoken. */
  data object Interrupt : Cue

  /** The workout is over: stop the metronome and end once the voice is idle. */
  data object Finished : Cue
}

/** The workout as it stands after a call, plus the [cues] to carry out, in order. */
data class RunUpdate(val workout: ActiveWorkout, val cues: List<Cue>)

/**
 * One workout being carried out, from start to finish: keeps time, tracks the current segment,
 * and decides what to say and what cadence to play. Pure: an adapter carries out the cues.
 *
 * The run starts when constructed. Every call returns null once the finish has been reported.
 */
class WorkoutRun(config: WorkoutConfig, now: () -> Long) {
  private val plan = WorkoutPlan.from(config)
  private val clock = Clock(now)
  private var currentIndex = -1
  private var lastCountdown = -1
  private var cadence = 0
  private var finished = false

  /** Advances to the current time. Call it often: countdowns are spoken from here. */
  fun tick(): RunUpdate? = act { }

  fun pause(): RunUpdate? = act {
    clock.pause()
    add(Cue.Interrupt)
  }

  fun resume(): RunUpdate? = act { clock.resume() }

  /** Jumps to the start of the next segment, or to the finish from the last one. */
  fun skip(): RunUpdate? {
    if (finished) return null
    val located = plan.locate(clock.positionMs()) ?: return null
    return act {
      add(Cue.Interrupt)
      clock.skipBy(located.segmentRemainingMs)
    }
  }

  private inline fun act(command: MutableList<Cue>.() -> Unit): RunUpdate? {
    if (finished) return null
    val cues = mutableListOf<Cue>()
    cues.command()
    return advance(cues)
  }

  private fun advance(cues: MutableList<Cue>): RunUpdate {
    val position = clock.positionMs()
    val located = plan.locate(position)
    if (located == null) {
      finished = true
      cues += Cue.Buzz(FINISH_PULSES)
      cues += Cue.Say(FINISH_PHRASE)
      cues += Cue.Finished
      return RunUpdate(ActiveWorkout(plan, plan.totalMs, isPaused = false, isFinished = true), cues)
    }

    val segment = plan.segments[located.index]
    val entering = located.index != currentIndex
    if (entering) {
      currentIndex = located.index
      lastCountdown = -1
    }
    val target = if (clock.isPaused) 0 else segment.spm ?: 0
    if (target != cadence) {
      cadence = target
      cues += Cue.Cadence(target)
    }
    if (entering) {
      cues += Cue.Buzz(pulses(segment.type))
      cues += Cue.Say(announcement(segment))
    }

    if (!clock.isPaused) {
      val secondsLeft = ceilSeconds(located.segmentRemainingMs).toInt()
      if (secondsLeft in 1..COUNTDOWN_FROM && secondsLeft != lastCountdown) {
        lastCountdown = secondsLeft
        cues += Cue.Say(secondsLeft.toString())
      }
    }
    return RunUpdate(ActiveWorkout(plan, position, clock.isPaused, isFinished = false), cues)
  }

  /**
   * Workout position from a monotonic clock, so the timer never drifts no matter how often it is
   * polled. Pauses are excluded; skips jump the position forward.
   */
  private class Clock(private val now: () -> Long) {
    private val startedAt = now()
    private var pausedAt: Long? = null
    private var pausedTotal = 0L
    private var skipped = 0L

    val isPaused: Boolean
      get() = pausedAt != null

    fun positionMs(): Long = (pausedAt ?: now()) - startedAt - pausedTotal + skipped

    fun pause() {
      if (pausedAt == null) pausedAt = now()
    }

    fun resume() {
      pausedAt?.let { pausedTotal += now() - it }
      pausedAt = null
    }

    fun skipBy(ms: Long) {
      skipped += ms
    }
  }

  private companion object {
    /** Seconds counted down out loud before each segment ends. */
    const val COUNTDOWN_FROM = 3

    const val FINISH_PHRASE = "Workout complete, great job."

    const val FINISH_PULSES = 3

    /** Run segments buzz twice so they can be told apart from everything else by feel. */
    fun pulses(type: SegmentType): Int = if (type == SegmentType.Run) 2 else 1

    /** What the coach says when a segment starts, e.g. "Run for 1 minute". */
    fun announcement(segment: Segment): String {
      val verb =
        when (segment.type) {
          SegmentType.WarmUp -> "Warm up"
          SegmentType.Run -> "Run"
          SegmentType.Walk -> "Walk"
          SegmentType.CoolDown -> "Cool down"
        }
      return "$verb for ${spokenDuration((segment.durationMs / 1000).toInt())}"
    }

    /** "1 minute 30 seconds", "45 seconds", "5 minutes". */
    fun spokenDuration(seconds: Int): String {
      val m = seconds / 60
      val s = seconds % 60
      val parts = buildList {
        if (m > 0) add("$m ${if (m == 1) "minute" else "minutes"}")
        if (s > 0 || m == 0) add("$s ${if (s == 1) "second" else "seconds"}")
      }
      return parts.joinToString(" ")
    }
  }
}
