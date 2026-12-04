package com.southerntw.stride.workout

enum class LoopMark { Done, Current, Ahead }

/** Display-ready text for the timer screen and the notification. */
data class WorkoutDisplay(
  /** Null once the workout is finished. */
  val phase: SegmentType?,
  val phaseLabel: String,
  val time: String,
  val next: String,
  val elapsed: String,
  val remaining: String,
  val spm: String,
  val loopMarks: List<LoopMark>,
  val loopText: String,
  val isPaused: Boolean,
  val isFinished: Boolean,
)

fun ActiveWorkout.display(): WorkoutDisplay {
  val loops = plan.loops
  val position = if (isFinished) null else plan.locate(positionMs)
  if (position == null) {
    return WorkoutDisplay(
      phase = null,
      phaseLabel = "done",
      time = "0:00",
      next = "workout complete",
      elapsed = formatClock(plan.totalMs / 1000),
      remaining = "0:00",
      spm = "off",
      loopMarks = List(loops) { LoopMark.Done },
      loopText = loopsDone(loops),
      isPaused = false,
      isFinished = true,
    )
  }

  val segment = plan.segments[position.index]
  val (done, current) =
    when (segment.type) {
      SegmentType.WarmUp -> 0 to -1
      SegmentType.Run, SegmentType.Walk -> segment.loopIndex to segment.loopIndex
      SegmentType.CoolDown -> loops to -1
    }
  val loopText =
    when (segment.type) {
      SegmentType.WarmUp -> "$loops ${if (loops == 1) "loop" else "loops"} ahead"
      SegmentType.Run, SegmentType.Walk -> "loop ${segment.loopIndex + 1} of $loops"
      SegmentType.CoolDown -> loopsDone(loops)
    }
  val next =
    plan.segments.getOrNull(position.index + 1)?.let { "${it.type.label} ${formatClock(it.durationMs / 1000)}" }
      ?: "finish"

  return WorkoutDisplay(
    phase = segment.type,
    phaseLabel = segment.type.label,
    time = formatClock(ceilSeconds(position.segmentRemainingMs)),
    next = next,
    elapsed = formatClock(positionMs.coerceAtLeast(0) / 1000),
    remaining = formatClock(ceilSeconds(plan.totalMs - positionMs)),
    spm = segment.spm?.toString() ?: "off",
    loopMarks =
      List(loops) { i ->
        when {
          i < done -> LoopMark.Done
          i == current -> LoopMark.Current
          else -> LoopMark.Ahead
        }
      },
    loopText = loopText,
    isPaused = isPaused,
    isFinished = false,
  )
}

private fun loopsDone(loops: Int) = "$loops ${if (loops == 1) "loop" else "loops"} done"
