package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutPlanTest {
  private val config = WorkoutConfig(simplePlan = simpleGroups(60, 90, loops = 2).single(), warmUpMinutes = 5, coolDownMinutes = 3)

  /** 3 x (run 1:30, walk 1:30), then 2 x (run 3:00, walk 3:00), no warm-up or cool-down. */
  private val twoGroups =
    WorkoutConfig(
      mode = PlanMode.Custom,
      customPlan =
        listOf(
          BlockGroup(1, 3, listOf(Block(2, BlockType.Run, 90), Block(3, BlockType.Walk, 90))),
          BlockGroup(4, 2, listOf(Block(5, BlockType.Run, 180), Block(6, BlockType.Walk, 180))),
        ),
      warmUpEnabled = false,
      coolDownEnabled = false,
    )

  @Test
  fun buildsWarmUpLoopsAndCoolDownInOrder() {
    val plan = WorkoutPlan.from(config)
    assertEquals(
      listOf(SegmentType.WarmUp, SegmentType.Run, SegmentType.Walk, SegmentType.Run, SegmentType.Walk, SegmentType.CoolDown),
      plan.segments.map { it.type },
    )
    assertEquals(config.totalSeconds * 1000L, plan.totalMs)
  }

  @Test
  fun metronomeOnlyOnEnabledRunAndWalkSegments() {
    val plan = WorkoutPlan.from(config.copy(walkMetronome = false))
    assertEquals(listOf(null, 170, null, 170, null, null), plan.segments.map { it.spm })
  }

  @Test
  fun disabledWarmUpAndCoolDownAreLeftOut() {
    val plan = WorkoutPlan.from(config.copy(warmUpEnabled = false, coolDownEnabled = false))
    assertEquals(4, plan.segments.size)
    assertEquals(2 * 150_000L, plan.totalMs)
  }

  @Test
  fun locateFindsSegmentAndRemainingTime() {
    val plan = WorkoutPlan.from(config)
    assertEquals(PlanPosition(0, 300_000), plan.locate(0))
    assertEquals(PlanPosition(1, 60_000), plan.locate(300_000))
    assertEquals(PlanPosition(2, 1), plan.locate(300_000 + 60_000 + 89_999))
    assertNull(plan.locate(plan.totalMs))
  }

  @Test
  fun playsEachGroupItsLoopsTimesInOrder() {
    val plan = WorkoutPlan.from(twoGroups)
    assertEquals(listOf(90, 90, 90, 90, 90, 90, 180, 180, 180, 180), plan.segments.map { (it.durationMs / 1000).toInt() })
    assertEquals(listOf(0, 0, 0, 0, 0, 0, 1, 1, 1, 1), plan.segments.map { it.group })
    assertEquals(listOf(0, 0, 1, 1, 2, 2, 0, 0, 1, 1), plan.segments.map { it.loopIndex })
    assertEquals(5, plan.loops)
  }

  @Test
  fun groupSpansCoverEachGroupsLoops() {
    val plan = WorkoutPlan.from(twoGroups.copy(warmUpEnabled = true))
    assertEquals(
      listOf(GroupSpan(300_000, 840_000, 3), GroupSpan(840_000, 1_560_000, 2)),
      plan.groups,
    )
  }

  @Test
  fun loopsAreDoneOnceTheirLastBlockEnds() {
    val plan = WorkoutPlan.from(twoGroups)
    assertEquals(0, plan.loopsDoneAt(179_999))
    assertEquals(1, plan.loopsDoneAt(180_000))
    assertEquals(3, plan.loopsDoneAt(899_999))
    assertEquals(4, plan.loopsDoneAt(900_000))
    assertEquals(5, plan.loopsDoneAt(plan.totalMs))
  }

  @Test
  fun totalSecondsMatchesDesignDefaults() {
    // 8 x (1:00 + 1:00) + 5 + 5 minutes = 26:00, as on the setup mock.
    assertEquals("26:00", formatClock(WorkoutConfig().totalSeconds.toLong()))
  }
}
