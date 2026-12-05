package com.southerntw.stride.workout

import kotlinx.serialization.Serializable

/**
 * Everything the user sets on the setup screen and in the block editor. Warm-up and cool-down are
 * minutes and sit outside the groups.
 */
@Serializable
data class WorkoutConfig(
  val groups: List<BlockGroup> = simpleGroups(),
  val warmUpMinutes: Int = 5,
  val warmUpEnabled: Boolean = true,
  val coolDownMinutes: Int = 5,
  val coolDownEnabled: Boolean = true,
  val runSpm: Int = 170,
  val runMetronome: Boolean = true,
  val walkSpm: Int = 120,
  val walkMetronome: Boolean = true,
) {
  val totalSeconds: Int
    get() =
      (if (warmUpEnabled) warmUpMinutes * 60 else 0) +
        (if (coolDownEnabled) coolDownMinutes * 60 else 0) +
        groups.blockSeconds()

  /** Loops across all groups. */
  val loops: Int
    get() = groups.sumOf { it.loops }
}

/**
 * A numeric setting adjusted with the -/+ steppers on setup, with its step size and bounds.
 * [RunSeconds], [WalkSeconds] and [Loops] edit the simple shape and do nothing otherwise.
 */
enum class StepField(val step: Int, val min: Int, val max: Int) {
  RunSeconds(BlockLimits.SECONDS_STEP, BlockLimits.SECONDS_MIN, BlockLimits.SECONDS_MAX),
  WalkSeconds(BlockLimits.SECONDS_STEP, BlockLimits.SECONDS_MIN, BlockLimits.SECONDS_MAX),
  Loops(step = 1, BlockLimits.LOOPS_MIN, BlockLimits.LOOPS_MAX),
  WarmUpMinutes(step = 1, min = 1, max = 30),
  CoolDownMinutes(step = 1, min = 1, max = 30),
  RunSpm(step = 5, min = 60, max = 220),
  WalkSpm(step = 5, min = 60, max = 220),
}

enum class ToggleField { WarmUp, CoolDown, RunMetronome, WalkMetronome }

/** Setup's value for [field]; for the run/walk/loops fields, the simple shape's (0 otherwise). */
fun WorkoutConfig.valueOf(field: StepField): Int =
  when (field) {
    StepField.RunSeconds -> simple?.blocks?.get(0)?.seconds ?: 0
    StepField.WalkSeconds -> simple?.blocks?.get(1)?.seconds ?: 0
    StepField.Loops -> simple?.loops ?: 0
    StepField.WarmUpMinutes -> warmUpMinutes
    StepField.CoolDownMinutes -> coolDownMinutes
    StepField.RunSpm -> runSpm
    StepField.WalkSpm -> walkSpm
  }

/** Moves [field] one step in [direction] (+1 or -1), clamped to the field's bounds. */
fun WorkoutConfig.stepped(field: StepField, direction: Int): WorkoutConfig {
  val v = (valueOf(field) + direction * field.step).coerceIn(field.min, field.max)
  fun simpleBlock(i: Int) =
    simple?.let { g -> copy(groups = listOf(g.copy(blocks = g.blocks.mapIndexed { bi, b -> if (bi == i) b.copy(seconds = v) else b }))) }
      ?: this
  return when (field) {
    StepField.RunSeconds -> simpleBlock(0)
    StepField.WalkSeconds -> simpleBlock(1)
    StepField.Loops -> simple?.let { copy(groups = listOf(it.copy(loops = v))) } ?: this
    StepField.WarmUpMinutes -> copy(warmUpMinutes = v)
    StepField.CoolDownMinutes -> copy(coolDownMinutes = v)
    StepField.RunSpm -> copy(runSpm = v)
    StepField.WalkSpm -> copy(walkSpm = v)
  }
}

/** The one group, when the plan has the simple shape. */
val WorkoutConfig.simple: BlockGroup?
  get() = groups.takeIf { it.isSimple() }?.single()

fun WorkoutConfig.isOn(field: ToggleField): Boolean =
  when (field) {
    ToggleField.WarmUp -> warmUpEnabled
    ToggleField.CoolDown -> coolDownEnabled
    ToggleField.RunMetronome -> runMetronome
    ToggleField.WalkMetronome -> walkMetronome
  }

fun WorkoutConfig.toggled(field: ToggleField): WorkoutConfig =
  when (field) {
    ToggleField.WarmUp -> copy(warmUpEnabled = !warmUpEnabled)
    ToggleField.CoolDown -> copy(coolDownEnabled = !coolDownEnabled)
    ToggleField.RunMetronome -> copy(runMetronome = !runMetronome)
    ToggleField.WalkMetronome -> copy(walkMetronome = !walkMetronome)
  }

/** h:mm:ss from an hour up, else m:ss, as in history's totals. */
fun formatLongClock(totalSeconds: Long): String {
  val s = totalSeconds.coerceAtLeast(0)
  if (s < 3600) return formatClock(s)
  return "${s / 3600}:${(s % 3600 / 60).toString().padStart(2, '0')}:${(s % 60).toString().padStart(2, '0')}"
}

/** m:ss, minutes not wrapped into hours (e.g. 130:00), matching the design. */
fun formatClock(totalSeconds: Long): String {
  val s = totalSeconds.coerceAtLeast(0)
  return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

fun ceilSeconds(ms: Long): Long = (ms.coerceAtLeast(0) + 999) / 1000
