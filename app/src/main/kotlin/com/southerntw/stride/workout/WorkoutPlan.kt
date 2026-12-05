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
 * @param group zero-based group for run/walk segments, -1 for warm-up/cool-down.
 * @param loopIndex zero-based loop within its group, -1 for warm-up/cool-down.
 * @param spm metronome cadence, or null when the metronome is off for this segment.
 */
data class Segment(
  val type: SegmentType,
  val durationMs: Long,
  val group: Int,
  val loopIndex: Int,
  val spm: Int?,
  /** True for the last block of a loop: once it ends, the loop is done. */
  val endsLoop: Boolean = false,
)

/** Where a workout position falls: the segment index and how much of that segment is left. */
data class PlanPosition(val index: Int, val segmentRemainingMs: Long)

/** Where one group's loops sit in the workout. */
data class GroupSpan(val startMs: Long, val endMs: Long, val loops: Int)

/** The ordered list of segments for a workout, built from a [WorkoutConfig]. */
class WorkoutPlan(val segments: List<Segment>) {
  val totalMs: Long = segments.sumOf { it.durationMs }

  /** Start of each segment, in the same order. */
  val startsMs: List<Long> = segments.runningFold(0L) { at, s -> at + s.durationMs }.dropLast(1)

  /** Loops across all groups. */
  val loops: Int = segments.count { it.endsLoop }

  val groups: List<GroupSpan> =
    segments.indices
      .filter { segments[it].group >= 0 }
      .groupBy { segments[it].group }
      .toSortedMap()
      .values
      .map { idx ->
        GroupSpan(
          startsMs[idx.first()],
          startsMs[idx.last()] + segments[idx.last()].durationMs,
          idx.count { segments[it].endsLoop },
        )
      }

  /** Returns the segment at [positionMs], or null once the workout is over. */
  fun locate(positionMs: Long): PlanPosition? {
    if (positionMs < 0) return segments.firstOrNull()?.let { PlanPosition(0, it.durationMs) }
    segments.forEachIndexed { i, seg ->
      val end = startsMs[i] + seg.durationMs
      if (positionMs < end) return PlanPosition(i, end - positionMs)
    }
    return null
  }

  /** Loops whose last block had ended by [positionMs]. */
  fun loopsDoneAt(positionMs: Long): Int =
    segments.indices.count { segments[it].endsLoop && startsMs[it] + segments[it].durationMs <= positionMs }

  companion object {
    fun from(config: WorkoutConfig): WorkoutPlan {
      fun spm(type: BlockType) =
        when (type) {
          BlockType.Run -> config.runSpm.takeIf { config.runMetronome }
          BlockType.Walk -> config.walkSpm.takeIf { config.walkMetronome }
        }
      val segments = buildList {
        if (config.warmUpEnabled) {
          add(Segment(SegmentType.WarmUp, config.warmUpMinutes * 60_000L, -1, -1, null))
        }
        config.groups.forEachIndexed { gi, group ->
          repeat(group.loops) { li ->
            group.blocks.forEachIndexed { bi, block ->
              val type = if (block.type == BlockType.Run) SegmentType.Run else SegmentType.Walk
              add(Segment(type, block.seconds * 1000L, gi, li, spm(block.type), endsLoop = bi == group.blocks.lastIndex))
            }
          }
        }
        if (config.coolDownEnabled) {
          add(Segment(SegmentType.CoolDown, config.coolDownMinutes * 60_000L, -1, -1, null))
        }
      }
      return WorkoutPlan(segments)
    }
  }
}
