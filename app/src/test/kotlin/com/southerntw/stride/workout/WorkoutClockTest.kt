package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutClockTest {
  private var now = 1_000L
  private val clock = WorkoutClock { now }

  @Test
  fun advancesWithTime() {
    clock.start()
    now += 2_500
    assertEquals(2_500, clock.positionMs())
  }

  @Test
  fun pauseFreezesAndResumeExcludesPausedTime() {
    clock.start()
    now += 1_000
    clock.pause()
    now += 10_000
    assertEquals(1_000, clock.positionMs())
    clock.resume()
    now += 500
    assertEquals(1_500, clock.positionMs())
  }

  @Test
  fun skipJumpsForward() {
    clock.start()
    now += 1_000
    clock.skipBy(59_000)
    assertEquals(60_000, clock.positionMs())
  }
}
