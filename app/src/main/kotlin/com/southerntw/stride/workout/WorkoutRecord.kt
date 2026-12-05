package com.southerntw.stride.workout

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlinx.serialization.Serializable

/**
 * What history keeps of one workout run. It holds its own copy of the setup as it was run, since
 * the current setup gets edited.
 *
 * @param stoppedAtSeconds workout position where the runner stopped, or null if it ran to the end.
 * @param markedComplete the runner counts a stopped run as complete. Changes only the status, never
 *   the recorded time or the strip.
 */
@Serializable
data class WorkoutRecord(
  val id: Long,
  val startedAt: Long,
  val config: WorkoutConfig,
  val stoppedAtSeconds: Int? = null,
  val markedComplete: Boolean = false,
) {
  val stoppedEarly: Boolean
    get() = stoppedAtSeconds != null

  companion object {
    /** The record of a run that started at [startedAt] (epoch ms) and ended at [workout]. */
    fun of(config: WorkoutConfig, startedAt: Long, workout: ActiveWorkout): WorkoutRecord {
      val stopped = (workout.positionMs.coerceAtLeast(0) / 1000).toInt().takeUnless { workout.isFinished }
      return WorkoutRecord(id = startedAt, startedAt = startedAt, config = config, stoppedAtSeconds = stopped)
    }
  }
}

/** Which workout runs history keeps. Completed runs are always kept. */
data class HistorySettings(
  val keepStopped: Boolean = true,
  /** Stopped runs shorter than this are dropped. */
  val shortestStoppedMinutes: Int = 1,
) {
  fun keeps(record: WorkoutRecord): Boolean {
    val stopped = record.stoppedAtSeconds ?: return true
    return keepStopped && stopped >= shortestStoppedMinutes * 60
  }

  fun steppedShortest(direction: Int): HistorySettings =
    copy(shortestStoppedMinutes = (shortestStoppedMinutes + direction).coerceIn(MIN_MINUTES, MAX_MINUTES))

  companion object {
    const val MIN_MINUTES = 1
    const val MAX_MINUTES = 30
  }
}

/** One line of a record's plan, e.g. "3 × 3:00" / "run 1:30, walk 1:30". */
data class PlanLine(val big: String, val label: String)

/** A workout record as the session screen shows it. */
class RecordSummary(val record: WorkoutRecord) {
  val plan: WorkoutPlan = WorkoutPlan.from(record.config)

  /** How far into the plan the runner got, in seconds. */
  val doneSeconds: Long = record.stoppedAtSeconds?.toLong() ?: (plan.totalMs / 1000)

  val time: String = formatClock(doneSeconds)

  val status: String =
    when {
      !record.stoppedEarly -> "completed"
      record.markedComplete -> "marked complete, planned ${formatClock(plan.totalMs / 1000)}"
      else -> "stopped early, planned ${formatClock(plan.totalMs / 1000)}"
    }

  val runSeconds: Long = doneOf(SegmentType.Run)
  val walkSeconds: Long = doneOf(SegmentType.Walk)

  val loopsDone: Int = plan.loopsDoneAt(doneSeconds * 1000)

  val loopsText: String = "$loopsDone of ${plan.loops}"

  val planLines: List<PlanLine> = buildList {
    val c = record.config
    if (c.warmUpEnabled) add(PlanLine(formatClock(c.warmUpMinutes * 60L), "warm-up"))
    for (g in c.groups) {
      add(
        PlanLine(
          "${g.loops} × ${formatClock(g.loopSeconds.toLong())}",
          g.blocks.joinToString(", ") { "${it.type.label} ${formatClock(it.seconds.toLong())}" },
        )
      )
    }
    if (c.coolDownEnabled) add(PlanLine(formatClock(c.coolDownMinutes * 60L), "cool-down"))
  }

  /** The line under the time in history. */
  val description: String =
    when {
      record.markedComplete && record.stoppedEarly -> "marked complete, planned ${formatClock(plan.totalMs / 1000)}"
      record.stoppedEarly -> "stopped in ${stoppedIn()}"
      record.config.mode == PlanMode.Simple -> {
        val g = record.config.simplePlan
        "${g.loops} × run ${formatClock(g.blocks[0].seconds.toLong())}, walk ${formatClock(g.blocks[1].seconds.toLong())}"
      }
      else -> {
        val groups = record.config.groups.size
        "custom, $groups ${if (groups == 1) "group" else "groups"}"
      }
    }

  private fun stoppedIn(): String {
    val segment = plan.locate(doneSeconds * 1000)?.let { plan.segments[it.index] } ?: return "the last second"
    return when (segment.type) {
      SegmentType.WarmUp, SegmentType.CoolDown -> segment.type.label
      else -> "loop ${loopsDone + 1} of ${plan.loops}"
    }
  }

  private fun doneOf(type: SegmentType): Long {
    val doneMs = doneSeconds * 1000
    return plan.segments.indices
      .filter { plan.segments[it].type == type }
      .sumOf { i -> (doneMs - plan.startsMs[i]).coerceIn(0, plan.segments[i].durationMs) } / 1000
  }
}

/** A row of history: the record, its summary and when it was. */
data class HistoryItem(val summary: RecordSummary, val day: String)

/** A week of history, newest first, e.g. "this week" / "3 sessions, 1:12:00". */
data class HistoryWeek(val title: String, val meta: String, val items: List<HistoryItem>)

object History {
  /** Groups [records] by week (Monday first), newest first. */
  fun weeks(records: List<WorkoutRecord>, now: Instant, zone: ZoneId): List<HistoryWeek> {
    val today = now.atZone(zone).toLocalDate()
    val thisWeek = today.weekStart()
    return records
      .sortedByDescending { it.startedAt }
      .groupBy { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate().weekStart() }
      .map { (week, inWeek) ->
        val items = inWeek.map { HistoryItem(RecordSummary(it), dayLabel(it.startedAt, now, zone, withTime = false)) }
        val seconds = items.sumOf { it.summary.doneSeconds }
        val title =
          when (ChronoUnit.WEEKS.between(week, thisWeek)) {
            0L -> "this week"
            1L -> "last week"
            else -> "week of ${week.lowercased(if (week.year == today.year) DAY_MONTH else DAY_MONTH_YEAR)}"
          }
        HistoryWeek(title, "${items.size} ${if (items.size == 1) "session" else "sessions"}, ${formatLongClock(seconds)}", items)
      }
  }

  /**
   * "today, 6:42" for today; otherwise "thu 3 dec", or "tue 1 dec, 18:05" [withTime]. Older years
   * add the year.
   */
  fun dayLabel(epochMs: Long, now: Instant, zone: ZoneId, withTime: Boolean): String {
    val at = Instant.ofEpochMilli(epochMs).atZone(zone)
    val today = now.atZone(zone).toLocalDate()
    val time = at.format(TIME)
    if (at.toLocalDate() == today) return "today, $time"
    val day = at.format(if (at.year == today.year) WEEKDAY_DAY_MONTH else WEEKDAY_DAY_MONTH_YEAR).lowercase(Locale.ENGLISH)
    return if (withTime) "$day, $time" else day
  }

  private fun LocalDate.weekStart(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

  private fun LocalDate.lowercased(f: DateTimeFormatter) = f.format(this).lowercase(Locale.ENGLISH)

  private val TIME = DateTimeFormatter.ofPattern("H:mm", Locale.ENGLISH)
  private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
  private val DAY_MONTH_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
  private val WEEKDAY_DAY_MONTH = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
  private val WEEKDAY_DAY_MONTH_YEAR = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)
}
