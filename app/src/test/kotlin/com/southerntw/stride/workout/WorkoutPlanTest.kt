package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutPlanTest {
  private val config = WorkoutConfig(runSeconds = 60, walkSeconds = 90, loops = 2, warmUpMinutes = 5, coolDownMinutes = 3)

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
  fun totalSecondsMatchesDesignDefaults() {
    // 8 x (1:00 + 1:00) + 5 + 5 minutes = 26:00, as on the setup mock.
    assertEquals("26:00", formatClock(WorkoutConfig().totalSeconds.toLong()))
  }
}
