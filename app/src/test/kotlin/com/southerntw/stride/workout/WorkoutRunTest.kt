package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutRunTest {
  private var now = 1_000L

  /** Default config: 5:00 warm-up, 8 x (1:00 run @170 + 1:00 walk @120), 5:00 cool-down. */
  private fun run(config: WorkoutConfig = WorkoutConfig()) = WorkoutRun(config) { now }

  private fun WorkoutRun.tickAt(positionMs: Long): RunUpdate? {
    now = 1_000L + positionMs
    return tick()
  }

  @Test
  fun firstTickAnnouncesTheFirstSegment() {
    val update = run().tick()!!
    assertEquals(listOf(Cue.Say("Warm up for 5 minutes")), update.cues)
    assertEquals(0L, update.workout.positionMs)
  }

  @Test
  fun enteringASegmentSetsCadenceThenAnnounces() {
    val r = run()
    r.tick()
    val update = r.tickAt(300_000)!!
    assertEquals(listOf(Cue.Cadence(170), Cue.Say("Run for 1 minute")), update.cues)
  }

  @Test
  fun keepingTheSameCadenceEmitsNoCadenceCue() {
    val r = run(WorkoutConfig(warmUpEnabled = false, runSpm = 150, walkSpm = 150))
    r.tick()
    assertEquals(listOf(Cue.Say("Walk for 1 minute")), r.tickAt(60_000)!!.cues)
  }

  @Test
  fun countsDownTheLastThreeSecondsOnceEach() {
    val r = run()
    r.tick()
    assertEquals(listOf(Cue.Say("3")), r.tickAt(297_000)!!.cues)
    assertEquals(emptyList<Cue>(), r.tickAt(297_500)!!.cues)
    assertEquals(listOf(Cue.Say("2")), r.tickAt(298_000)!!.cues)
    assertEquals(listOf(Cue.Say("1")), r.tickAt(299_000)!!.cues)
  }

  @Test
  fun pauseInterruptsSilencesAndFreezesTime() {
    val r = run()
    r.tick()
    r.tickAt(300_000)
    val paused = r.tickAt(310_000).let { r.pause()!! }
    assertEquals(listOf(Cue.Interrupt, Cue.Cadence(0)), paused.cues)
    assertTrue(paused.workout.isPaused)

    val later = r.tickAt(400_000)!!
    assertEquals(310_000L, later.workout.positionMs)
    assertEquals(emptyList<Cue>(), later.cues)
  }

  @Test
  fun noCountdownWhilePausedAndItResumesWithTheCadence() {
    val r = run()
    r.tick()
    r.tickAt(300_000)
    r.tickAt(356_500) // 3.5 s left: nothing said yet
    now = 1_000L + 357_100 // 2.9 s left when paused
    assertEquals(listOf(Cue.Interrupt, Cue.Cadence(0)), r.pause()!!.cues)

    now += 30_000
    val resumed = r.resume()!!
    assertEquals(listOf(Cue.Cadence(170), Cue.Say("3")), resumed.cues)
    assertEquals(357_100L, resumed.workout.positionMs)

    now += 400
    assertEquals(357_500L, r.tick()!!.workout.positionMs)
  }

  @Test
  fun skipJumpsToTheNextSegment() {
    val r = run()
    r.tick()
    r.tickAt(300_000)
    r.tickAt(310_000)
    val update = r.skip()!!
    assertEquals(listOf(Cue.Interrupt, Cue.Cadence(120), Cue.Say("Walk for 1 minute")), update.cues)
    assertEquals(360_000L, update.workout.positionMs)
  }

  @Test
  fun skipWhilePausedAnnouncesButStaysSilent() {
    val r = run()
    r.tick()
    r.tickAt(300_000)
    r.pause()
    val update = r.skip()!!
    assertEquals(listOf(Cue.Interrupt, Cue.Say("Walk for 1 minute")), update.cues)
    assertTrue(update.workout.isPaused)

    assertEquals(listOf(Cue.Cadence(120)), r.resume()!!.cues)
  }

  @Test
  fun announcementsReadDurationsNaturally() {
    val r =
      run(
        WorkoutConfig(
          warmUpEnabled = false,
          runSeconds = 121,
          walkSeconds = 45,
          loops = 1,
          coolDownMinutes = 3,
          runMetronome = false,
          walkMetronome = false,
        )
      )
    assertEquals(listOf(Cue.Say("Run for 2 minutes 1 second")), r.tick()!!.cues)
    assertEquals(listOf(Cue.Interrupt, Cue.Say("Walk for 45 seconds")), r.skip()!!.cues)
    assertEquals(listOf(Cue.Interrupt, Cue.Say("Cool down for 3 minutes")), r.skip()!!.cues)
  }

  @Test
  fun finishingSaysTheFinishPhraseThenFinishes() {
    val r = run(WorkoutConfig(warmUpEnabled = false, coolDownEnabled = false, loops = 1, runSeconds = 15, walkSeconds = 15))
    r.tick()
    val update = r.tickAt(30_000)!!
    assertEquals(listOf(Cue.Say("Workout complete, great job."), Cue.Finished), update.cues)
    assertTrue(update.workout.isFinished)
    assertEquals(30_000L, update.workout.positionMs)
  }

  @Test
  fun aFinishedRunIgnoresEverything() {
    val r = run(WorkoutConfig(warmUpEnabled = false, coolDownEnabled = false, loops = 1, runSeconds = 15, walkSeconds = 15))
    r.tick()
    r.tickAt(30_000)
    assertNull(r.tick())
    assertNull(r.pause())
    assertNull(r.resume())
    assertNull(r.skip())
  }

  @Test
  fun skippingTheLastSegmentFinishes() {
    val r = run(WorkoutConfig(warmUpEnabled = false, coolDownEnabled = false, loops = 1, runSeconds = 15, walkSeconds = 15))
    r.tick()
    r.skip()
    val update = r.skip()!!
    assertEquals(listOf(Cue.Interrupt, Cue.Say("Workout complete, great job."), Cue.Finished), update.cues)
  }
}
