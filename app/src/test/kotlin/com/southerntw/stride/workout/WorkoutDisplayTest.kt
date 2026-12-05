package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutDisplayTest {
  private val plan = WorkoutPlan.from(WorkoutConfig()) // 5:00 warm-up, 8 x (1:00 run + 1:00 walk), 5:00 cool-down

  private fun at(ms: Long, p: WorkoutPlan = plan) = ActiveWorkout(p, ms, isPaused = false, isFinished = false).display()

  /** 5:00 warm-up, 3 x (run 1:30, walk 1:30), 2 x (run 3:00, walk 3:00), 5:00 cool-down. */
  private val twoGroups =
    WorkoutPlan.from(
      WorkoutConfig(
        mode = PlanMode.Custom,
        customPlan =
          listOf(
            BlockGroup(1, 3, listOf(Block(2, BlockType.Run, 90), Block(3, BlockType.Walk, 90))),
            BlockGroup(4, 2, listOf(Block(5, BlockType.Run, 180), Block(6, BlockType.Walk, 180))),
          )
      )
    )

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
    assertEquals(-1, d.group)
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
    assertEquals(170, d.cadence)
  }

  @Test
  fun withSeveralGroupsTheCaptionNamesTheGroup() {
    assertEquals("group 1 of 2, loop 2 of 3", at(5 * 60_000L + 200_000, twoGroups).loopText)
    val second = at(5 * 60_000L + 540_000 + 400_000, twoGroups)
    assertEquals("group 2 of 2, loop 2 of 2", second.loopText)
    assertEquals(1, second.group)
    assertEquals("5 loops ahead", at(0, twoGroups).loopText)
  }

  @Test
  fun coolDownCountsAllLoopsDoneAndNextIsFinish() {
    val d = at(plan.totalMs - 250_000)
    assertEquals("cool-down", d.phaseLabel)
    assertEquals("4:10", d.time)
    assertEquals("finish", d.next)
    assertEquals("8 loops done", d.loopText)
  }

  @Test
  fun theFigureKeepsAPaceWithTheMetronomeOff() {
    val quiet = WorkoutPlan.from(WorkoutConfig(runMetronome = false, walkMetronome = false))
    assertEquals(105, at(0, quiet).cadence)
    assertEquals(170, at(300_000, quiet).cadence)
    assertEquals(120, at(360_000, quiet).cadence)
  }

  @Test
  fun finishedWorkout() {
    val d = ActiveWorkout(plan, plan.totalMs, isPaused = false, isFinished = true).display()
    assertTrue(d.isFinished)
    assertEquals("done", d.phaseLabel)
    assertEquals("26:00", d.elapsed)
  }
}
