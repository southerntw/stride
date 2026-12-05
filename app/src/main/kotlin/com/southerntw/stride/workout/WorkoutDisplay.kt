package com.southerntw.stride.workout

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
  /** E.g. "group 1 of 2, loop 2 of 3", "loop 3 of 8", "8 loops ahead". */
  val loopText: String,
  /** The group being played, or -1 outside the groups. */
  val group: Int,
  /** Steps per minute the runner is moving at, for the timer's figure; null outside a segment. */
  val cadence: Int?,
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
      loopText = "finished",
      group = -1,
      cadence = null,
      isPaused = false,
      isFinished = true,
    )
  }

  val segment = plan.segments[position.index]
  val loopText =
    when (segment.type) {
      SegmentType.WarmUp -> "${loopCount(loops)} ahead"
      SegmentType.CoolDown -> "${loopCount(loops)} done"
      SegmentType.Run, SegmentType.Walk -> {
        val groups = plan.groups.size
        val inGroup = "loop ${segment.loopIndex + 1} of ${plan.groups[segment.group].loops}"
        if (groups > 1) "group ${segment.group + 1} of $groups, $inGroup" else inGroup
      }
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
    loopText = loopText,
    group = segment.group,
    cadence =
      segment.spm
        ?: when (segment.type) {
          SegmentType.Run -> 170
          SegmentType.Walk -> 120
          else -> 105
        },
    isPaused = isPaused,
    isFinished = false,
  )
}

internal fun loopCount(loops: Int) = "$loops ${if (loops == 1) "loop" else "loops"}"
