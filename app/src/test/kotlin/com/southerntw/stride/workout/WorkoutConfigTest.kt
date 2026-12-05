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
    val shortWalk = WorkoutConfig(groups = simpleGroups(walkSeconds = 15))
    assertEquals(15, shortWalk.stepped(StepField.WalkSeconds, -1).valueOf(StepField.WalkSeconds))
    assertEquals(99, WorkoutConfig(groups = simpleGroups(loops = 99)).stepped(StepField.Loops, +1).loops)
    assertEquals(220, WorkoutConfig(walkSpm = 220).stepped(StepField.WalkSpm, +1).walkSpm)
  }

  @Test
  fun setupStepsLeaveCustomBlocksAlone() {
    val custom = WorkoutConfig(groups = simpleGroups() + simpleGroups())
    assertNull(custom.simple)
    assertEquals(custom, custom.stepped(StepField.RunSeconds, +1))
    assertEquals(custom, custom.stepped(StepField.Loops, +1))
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
