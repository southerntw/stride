package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WorkoutConfigTest {
  @Test
  fun stepsByFieldIncrement() {
    val c = WorkoutConfig()
    assertEquals(75, c.stepped(StepField.RunSeconds, +1).runSeconds)
    assertEquals(165, c.stepped(StepField.RunSpm, -1).runSpm)
    assertEquals(9, c.stepped(StepField.Loops, +1).loops)
  }

  @Test
  fun stepsAreClampedToBounds() {
    assertEquals(15, WorkoutConfig(walkSeconds = 15).stepped(StepField.WalkSeconds, -1).walkSeconds)
    assertEquals(99, WorkoutConfig(loops = 99).stepped(StepField.Loops, +1).loops)
    assertEquals(220, WorkoutConfig(walkSpm = 220).stepped(StepField.WalkSpm, +1).walkSpm)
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
