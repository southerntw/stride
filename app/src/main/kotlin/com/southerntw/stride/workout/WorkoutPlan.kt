package com.southerntw.stride.workout

enum class SegmentType(val label: String) {
  WarmUp("warm-up"),
  Run("run"),
  Walk("walk"),
  CoolDown("cool-down"),
}

/**
 * One timed block of the workout.
 *
 * @param loopIndex zero-based loop for run/walk segments, -1 for warm-up/cool-down.
 * @param spm metronome cadence, or null when the metronome is off for this segment.
 */
data class Segment(val type: SegmentType, val durationMs: Long, val loopIndex: Int, val spm: Int?)

/** Where a workout position falls: the segment index and how much of that segment is left. */
data class PlanPosition(val index: Int, val segmentRemainingMs: Long)

/** The ordered list of segments for a workout, built from a [WorkoutConfig]. */
class WorkoutPlan(val segments: List<Segment>, val loops: Int) {
  val totalMs: Long = segments.sumOf { it.durationMs }

  /** Returns the segment at [positionMs], or null once the workout is over. */
  fun locate(positionMs: Long): PlanPosition? {
    if (positionMs < 0) return segments.firstOrNull()?.let { PlanPosition(0, it.durationMs) }
    var start = 0L
    segments.forEachIndexed { i, seg ->
      val end = start + seg.durationMs
      if (positionMs < end) return PlanPosition(i, end - positionMs)
      start = end
    }
    return null
  }

  companion object {
    fun from(config: WorkoutConfig): WorkoutPlan {
      val segments = buildList {
        if (config.warmUpEnabled) {
          add(Segment(SegmentType.WarmUp, config.warmUpMinutes * 60_000L, -1, null))
        }
        repeat(config.loops) { i ->
          add(Segment(SegmentType.Run, config.runSeconds * 1000L, i, config.runSpm.takeIf { config.runMetronome }))
          add(Segment(SegmentType.Walk, config.walkSeconds * 1000L, i, config.walkSpm.takeIf { config.walkMetronome }))
        }
        if (config.coolDownEnabled) {
          add(Segment(SegmentType.CoolDown, config.coolDownMinutes * 60_000L, -1, null))
        }
      }
      return WorkoutPlan(segments, config.loops)
    }
  }
}
