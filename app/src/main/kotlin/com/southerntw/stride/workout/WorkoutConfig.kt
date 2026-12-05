package com.southerntw.stride.workout

import kotlinx.serialization.Serializable

/** Which of setup's two plans "start" runs. */
enum class PlanMode { Simple, Custom }

/**
 * Everything the user sets on the setup screen and in the block editor. Simple and custom each keep
 * their own plan; switching [mode] never converts or loses either. Warm-up and cool-down are
 * minutes and sit outside the groups.
 */
@Serializable
data class WorkoutConfig(
  val mode: PlanMode = PlanMode.Simple,
  /** The simple plan: always one group of a run block then a walk block. */
  val simplePlan: BlockGroup = simpleGroups().single(),
  /** The custom plan, or null until first edited: then it is a copy of the simple plan. */
  val customPlan: List<BlockGroup>? = null,
  val warmUpMinutes: Int = 5,
  val warmUpEnabled: Boolean = true,
  val coolDownMinutes: Int = 5,
  val coolDownEnabled: Boolean = true,
  val runSpm: Int = 170,
  val runMetronome: Boolean = true,
  val walkSpm: Int = 120,
  val walkMetronome: Boolean = true,
) {
  /** The custom plan as the block editor shows it. */
  val customGroups: List<BlockGroup>
    get() = customPlan ?: listOf(simplePlan)

  /** The plan "start" runs: the selected mode's. */
  val groups: List<BlockGroup>
    get() = if (mode == PlanMode.Simple) listOf(simplePlan) else customGroups

  val totalSeconds: Int
    get() =
      (if (warmUpEnabled) warmUpMinutes * 60 else 0) +
        (if (coolDownEnabled) coolDownMinutes * 60 else 0) +
        groups.blockSeconds()

  /** Loops across all groups. */
  val loops: Int
    get() = groups.sumOf { it.loops }
}

/** Saves an edited custom plan, which also makes custom the selected mode. */
fun WorkoutConfig.withCustomGroups(groups: List<BlockGroup>): WorkoutConfig =
  copy(mode = PlanMode.Custom, customPlan = groups)

/**
 * This setup with a past workout's loaded to run again: its plan goes into the slot of its mode,
 * and its warm-up, cool-down and metronome replace these. The other mode's plan is kept.
 */
fun WorkoutConfig.runningAgain(past: WorkoutConfig): WorkoutConfig =
  past.copy(
    simplePlan = if (past.mode == PlanMode.Simple) past.simplePlan else simplePlan,
    customPlan = if (past.mode == PlanMode.Custom) past.customGroups else customPlan,
  )

/** Setup's collapsed warm-up & cool-down row: "5 + 5 min", "warm-up 5 min", "off". */
fun WorkoutConfig.warmUpSummary(): String =
  when {
    warmUpEnabled && coolDownEnabled -> "$warmUpMinutes + $coolDownMinutes min"
    warmUpEnabled -> "warm-up $warmUpMinutes min"
    coolDownEnabled -> "cool-down $coolDownMinutes min"
    else -> "off"
  }

/** Setup's collapsed metronome row: "170 / 120 spm", "run 170 spm", "off". */
fun WorkoutConfig.metronomeSummary(): String =
  when {
    runMetronome && walkMetronome -> "$runSpm / $walkSpm spm"
    runMetronome -> "run $runSpm spm"
    walkMetronome -> "walk $walkSpm spm"
    else -> "off"
  }

/**
 * A numeric setting adjusted with the -/+ steppers on setup, with its step size and bounds.
 * [RunSeconds], [WalkSeconds] and [Loops] edit the simple plan.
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

fun WorkoutConfig.valueOf(field: StepField): Int =
  when (field) {
    StepField.RunSeconds -> simplePlan.blocks[0].seconds
    StepField.WalkSeconds -> simplePlan.blocks[1].seconds
    StepField.Loops -> simplePlan.loops
    StepField.WarmUpMinutes -> warmUpMinutes
    StepField.CoolDownMinutes -> coolDownMinutes
    StepField.RunSpm -> runSpm
    StepField.WalkSpm -> walkSpm
  }

/** Moves [field] one step in [direction] (+1 or -1), clamped to the field's bounds. */
fun WorkoutConfig.stepped(field: StepField, direction: Int): WorkoutConfig {
  val v = (valueOf(field) + direction * field.step).coerceIn(field.min, field.max)
  fun simpleBlock(i: Int) =
    copy(simplePlan = simplePlan.copy(blocks = simplePlan.blocks.mapIndexed { bi, b -> if (bi == i) b.copy(seconds = v) else b }))
  return when (field) {
    StepField.RunSeconds -> simpleBlock(0)
    StepField.WalkSeconds -> simpleBlock(1)
    StepField.Loops -> copy(simplePlan = simplePlan.copy(loops = v))
    StepField.WarmUpMinutes -> copy(warmUpMinutes = v)
    StepField.CoolDownMinutes -> copy(coolDownMinutes = v)
    StepField.RunSpm -> copy(runSpm = v)
    StepField.WalkSpm -> copy(walkSpm = v)
  }
}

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
