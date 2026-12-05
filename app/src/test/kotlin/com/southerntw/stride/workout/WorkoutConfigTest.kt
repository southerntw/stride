package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutConfigTest {
  @Test
  fun stepsByFieldIncrement() {
    val c = WorkoutConfig()
    assertEquals(75, c.stepped(StepField.RunSeconds, +1).valueOf(StepField.RunSeconds))
    assertEquals(165, c.stepped(StepField.RunSpm, -1).runSpm)
    assertEquals(9, c.stepped(StepField.Loops, +1).loops)
  }

  @Test
  fun stepsAreClampedToBounds() {
    val shortWalk = WorkoutConfig(simplePlan = simpleGroups(walkSeconds = 15).single())
    assertEquals(15, shortWalk.stepped(StepField.WalkSeconds, -1).valueOf(StepField.WalkSeconds))
    assertEquals(99, WorkoutConfig(simplePlan = simpleGroups(loops = 99).single()).stepped(StepField.Loops, +1).loops)
    assertEquals(220, WorkoutConfig(walkSpm = 220).stepped(StepField.WalkSpm, +1).walkSpm)
  }

  private val twoGroups = simpleGroups(90, 90, 3) + simpleGroups(180, 180, 2)

  @Test
  fun theSelectedModesPlanIsTheOneThatRuns() {
    val c = WorkoutConfig(customPlan = twoGroups)
    assertEquals(listOf(c.simplePlan), c.groups)
    assertEquals(twoGroups, c.copy(mode = PlanMode.Custom).groups)
  }

  @Test
  fun customStartsAsACopyOfSimple() {
    val c = WorkoutConfig(simplePlan = simpleGroups(90, 30, 4).single())
    assertNull(c.customPlan)
    assertEquals(listOf(c.simplePlan), c.copy(mode = PlanMode.Custom).groups)
  }

  @Test
  fun simpleStepsLeaveTheCustomPlanAlone() {
    val c = WorkoutConfig(mode = PlanMode.Custom, customPlan = twoGroups).stepped(StepField.RunSeconds, +1)
    assertEquals(twoGroups, c.groups)
    assertEquals(75, c.simplePlan.blocks[0].seconds)
  }

  @Test
  fun savingCustomBlocksSelectsCustom() {
    val c = WorkoutConfig().withCustomGroups(twoGroups)
    assertEquals(PlanMode.Custom, c.mode)
    assertEquals(twoGroups, c.groups)
  }

  @Test
  fun runningAgainFillsOnlyThePastWorkoutsSlot() {
    val mine = WorkoutConfig(simplePlan = simpleGroups(30, 30, 2).single(), customPlan = twoGroups)
    val pastSimple = WorkoutConfig(simplePlan = simpleGroups(90, 60, 6).single(), warmUpMinutes = 10)
    val again = mine.runningAgain(pastSimple)
    assertEquals(PlanMode.Simple, again.mode)
    assertEquals(pastSimple.simplePlan, again.simplePlan)
    assertEquals(twoGroups, again.customPlan)
    assertEquals(10, again.warmUpMinutes)

    val pastCustom = WorkoutConfig().withCustomGroups(simpleGroups(60, 60, 1))
    val again2 = mine.runningAgain(pastCustom)
    assertEquals(PlanMode.Custom, again2.mode)
    assertEquals(pastCustom.customPlan, again2.customPlan)
    assertEquals(mine.simplePlan, again2.simplePlan)
  }

  @Test
  fun collapsedRowsSummariseTheirValues() {
    val c = WorkoutConfig()
    assertEquals("5 + 5 min", c.warmUpSummary())
    assertEquals("cool-down 5 min", c.copy(warmUpEnabled = false).warmUpSummary())
    assertEquals("off", c.copy(warmUpEnabled = false, coolDownEnabled = false).warmUpSummary())
    assertEquals("170 / 120 spm", c.metronomeSummary())
    assertEquals("run 170 spm", c.copy(walkMetronome = false).metronomeSummary())
    assertEquals("off", c.copy(runMetronome = false, walkMetronome = false).metronomeSummary())
  }

  @Test
  fun simpleIsOneGroupOfARunThenAWalk() {
    assertTrue(simpleGroups().isSimple())
    assertFalse(listOf(BlockGroup(1, 2, listOf(Block(2, BlockType.Walk, 60), Block(3, BlockType.Run, 60)))).isSimple())
    assertFalse(listOf(BlockGroup(1, 2, listOf(Block(2, BlockType.Run, 60)))).isSimple())
  }

  @Test
  fun formatsLongClockWithHours() {
    assertEquals("59:59", formatLongClock(3599))
    assertEquals("1:12:00", formatLongClock(4320))
  }

  @Test
  fun toggleFlipsOnlyThatSetting() {
    val c = WorkoutConfig().toggled(ToggleField.CoolDown)
    assertFalse(c.coolDownEnabled)
    assertEquals(WorkoutConfig().copy(coolDownEnabled = false), c)
  }

  @Test
  fun formatsClock() {
    assertEquals("0:05", formatClock(5))
    assertEquals("1:00", formatClock(60))
    assertEquals("130:00", formatClock(7800))
  }

  @Test
  fun ceilSecondsRoundsUp() {
    assertEquals(1L, ceilSeconds(1))
    assertEquals(1L, ceilSeconds(1000))
    assertEquals(2L, ceilSeconds(1001))
    assertEquals(0L, ceilSeconds(0))
  }
}
