package com.southerntw.stride.workout

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutRecordTest {
  /** Default: 5:00 warm-up, 8 x (1:00 run + 1:00 walk), 5:00 cool-down = 26:00. */
  private val config = WorkoutConfig()
  private val plan = WorkoutPlan.from(config)

  @Test
  fun aFinishedRunIsRecordedAsComplete() {
    val r = WorkoutRecord.of(config, 42, ActiveWorkout(plan, plan.totalMs, isPaused = false, isFinished = true))
    assertNull(r.stoppedAtSeconds)
    assertEquals(42L, r.startedAt)
  }

  @Test
  fun aStoppedRunRecordsWhereItStopped() {
    val r = WorkoutRecord.of(config, 42, ActiveWorkout(plan, 850_400, isPaused = false, isFinished = false))
    assertEquals(850, r.stoppedAtSeconds)
  }

  @Test
  fun summaryOfAStoppedRunMatchesTheDesign() {
    val s = RecordSummary(WorkoutRecord(1, 1, config, stoppedAtSeconds = 850))
    assertEquals("14:10", s.time)
    assertEquals("stopped early, planned 26:00", s.status)
    // 4 loops, then the 5th run and 10 s of the 5th walk.
    assertEquals("5:00", formatClock(s.runSeconds))
    assertEquals("4:10", formatClock(s.walkSeconds))
    assertEquals("4 of 8", s.loopsText)
    assertEquals("stopped in loop 5 of 8", s.description)
  }

  @Test
  fun markingCompleteChangesOnlyTheStatus() {
    val s = RecordSummary(WorkoutRecord(1, 1, config, stoppedAtSeconds = 850, markedComplete = true))
    assertEquals("14:10", s.time)
    assertEquals("marked complete, planned 26:00", s.status)
    assertEquals("marked complete, planned 26:00", s.description)
  }

  @Test
  fun summaryOfACompletedRun() {
    val s = RecordSummary(WorkoutRecord(1, 1, config))
    assertEquals("26:00", s.time)
    assertEquals("completed", s.status)
    assertEquals("8 of 8", s.loopsText)
    assertEquals("8 × run 1:00, walk 1:00", s.description)
    assertEquals(
      listOf(PlanLine("5:00", "warm-up"), PlanLine("8 × 2:00", "run 1:00, walk 1:00"), PlanLine("5:00", "cool-down")),
      s.planLines,
    )
  }

  @Test
  fun customPlansAreDescribedByTheirGroups() {
    val custom = config.withCustomGroups(simpleGroups(90, 90, 3) + simpleGroups(180, 180, 2))
    assertEquals("custom, 2 groups", RecordSummary(WorkoutRecord(1, 1, custom)).description)
    // A custom plan of one run then walk is still custom.
    assertEquals("custom, 1 group", RecordSummary(WorkoutRecord(1, 1, config.withCustomGroups(simpleGroups()))).description)
  }

  @Test
  fun stoppingInTheWarmUpSaysSo() {
    assertEquals("stopped in warm-up", RecordSummary(WorkoutRecord(1, 1, config, stoppedAtSeconds = 100)).description)
  }

  @Test
  fun historyKeepsCompletedRunsAndLongEnoughStoppedOnes() {
    val settings = HistorySettings(keepStopped = true, shortestStoppedMinutes = 2)
    assertTrue(settings.keeps(WorkoutRecord(1, 1, config)))
    assertTrue(settings.keeps(WorkoutRecord(1, 1, config, stoppedAtSeconds = 120)))
    assertFalse(settings.keeps(WorkoutRecord(1, 1, config, stoppedAtSeconds = 119)))
    assertFalse(settings.copy(keepStopped = false).keeps(WorkoutRecord(1, 1, config, stoppedAtSeconds = 900)))
    assertTrue(settings.copy(keepStopped = false).keeps(WorkoutRecord(1, 1, config)))
  }

  @Test
  fun shortestStoppedStaysWithinBounds() {
    assertEquals(1, HistorySettings(shortestStoppedMinutes = 1).steppedShortest(-1).shortestStoppedMinutes)
    assertEquals(30, HistorySettings(shortestStoppedMinutes = 30).steppedShortest(+1).shortestStoppedMinutes)
  }

  private val utc = ZoneId.of("UTC")

  /** Sat 5 Dec 2026, 12:00 UTC. */
  private val now = Instant.parse("2026-12-05T12:00:00Z")

  private fun at(iso: String) = Instant.parse(iso).toEpochMilli()

  @Test
  fun historyGroupsByWeekNewestFirst() {
    val records =
      listOf(
        WorkoutRecord(1, at("2026-11-24T07:00:00Z"), config),
        WorkoutRecord(2, at("2026-12-05T06:42:00Z"), config),
        WorkoutRecord(3, at("2026-12-01T18:05:00Z"), config, stoppedAtSeconds = 850),
        WorkoutRecord(4, at("2026-11-12T07:00:00Z"), config),
      )
    val weeks = History.weeks(records, now, utc)
    assertEquals(listOf("this week", "last week", "week of 9 nov"), weeks.map { it.title })
    assertEquals(listOf(2L, 3L), weeks[0].items.map { it.summary.record.id })
    assertEquals("2 sessions, 40:10", weeks[0].meta)
    assertEquals("1 session, 26:00", weeks[1].meta)
    assertEquals(listOf("today, 6:42", "tue 1 dec"), weeks[0].items.map { it.day })
  }

  @Test
  fun weekTotalsPastAnHourShowHours() {
    val records = List(3) { WorkoutRecord(it.toLong(), at("2026-12-0${it + 1}T07:00:00Z"), config) }
    assertEquals("3 sessions, 1:18:00", History.weeks(records, now, utc).single().meta)
  }

  @Test
  fun dayLabelsAddTheTimeOnRequestAndTheYearWhenOld() {
    assertEquals("tue 1 dec, 18:05", History.dayLabel(at("2026-12-01T18:05:00Z"), now, utc, withTime = true))
    assertEquals("mon 1 dec 2025", History.dayLabel(at("2025-12-01T18:05:00Z"), now, utc, withTime = false))
  }
}
