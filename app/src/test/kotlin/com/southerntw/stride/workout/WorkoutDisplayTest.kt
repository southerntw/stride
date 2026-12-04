package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutDisplayTest {
  private val plan = WorkoutPlan.from(WorkoutConfig()) // 5:00 warm-up, 8 x (1:00 run + 1:00 walk), 5:00 cool-down

  private fun at(ms: Long) = ActiveWorkout(plan, ms, isPaused = false, isFinished = false).display()

  @Test
  fun warmUpShowsLoopsAhead() {
    val d = at(96_000) // 1:36 in
    assertEquals("warm-up", d.phaseLabel)
    assertEquals("3:24", d.time)
    assertEquals("run 1:00", d.next)
    assertEquals("off", d.spm)
    assertEquals("8 loops ahead", d.loopText)
    assertEquals("1:36", d.elapsed)
    assertEquals("24:24", d.remaining)
    assertTrue(d.loopMarks.all { it == LoopMark.Ahead })
  }

  @Test
  fun runInThirdLoopMatchesDesignMock() {
    val d = at(9 * 60_000L + 18_000) // 9:18 in
    assertEquals(SegmentType.Run, d.phase)
    assertEquals("0:42", d.time)
    assertEquals("walk 1:00", d.next)
    assertEquals("170", d.spm)
    assertEquals("loop 3 of 8", d.loopText)
    assertEquals("16:42", d.remaining)
    assertEquals(listOf(LoopMark.Done, LoopMark.Done, LoopMark.Current), d.loopMarks.take(3))
    assertEquals(LoopMark.Ahead, d.loopMarks[3])
  }

  @Test
  fun coolDownCountsAllLoopsDoneAndNextIsFinish() {
    val d = at(plan.totalMs - 250_000)
    assertEquals("cool-down", d.phaseLabel)
    assertEquals("4:10", d.time)
    assertEquals("finish", d.next)
    assertEquals("8 loops done", d.loopText)
    assertTrue(d.loopMarks.all { it == LoopMark.Done })
  }

  @Test
  fun finishedWorkout() {
    val d = ActiveWorkout(plan, plan.totalMs, isPaused = false, isFinished = true).display()
    assertTrue(d.isFinished)
    assertEquals("done", d.phaseLabel)
    assertEquals("26:00", d.elapsed)
  }
}
