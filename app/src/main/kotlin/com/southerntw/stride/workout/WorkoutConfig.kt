package com.southerntw.stride.workout

/** Everything the user sets on the setup screen. Durations for run/walk are seconds; warm-up/cool-down are minutes. */
data class WorkoutConfig(
  val runSeconds: Int = 60,
  val walkSeconds: Int = 60,
  val loops: Int = 8,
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
        loops * (runSeconds + walkSeconds)
}

/** A numeric setting adjusted with the -/+ steppers, with its step size and bounds. */
enum class StepField(val step: Int, val min: Int, val max: Int) {
  RunSeconds(step = 15, min = 15, max = 3600),
  WalkSeconds(step = 15, min = 15, max = 3600),
  Loops(step = 1, min = 1, max = 99),
  WarmUpMinutes(step = 1, min = 1, max = 30),
  CoolDownMinutes(step = 1, min = 1, max = 30),
  RunSpm(step = 5, min = 60, max = 220),
  WalkSpm(step = 5, min = 60, max = 220),
}

enum class ToggleField { WarmUp, CoolDown, RunMetronome, WalkMetronome }

fun WorkoutConfig.valueOf(field: StepField): Int =
  when (field) {
    StepField.RunSeconds -> runSeconds
    StepField.WalkSeconds -> walkSeconds
    StepField.Loops -> loops
    StepField.WarmUpMinutes -> warmUpMinutes
    StepField.CoolDownMinutes -> coolDownMinutes
    StepField.RunSpm -> runSpm
    StepField.WalkSpm -> walkSpm
  }

/** Moves [field] one step in [direction] (+1 or -1), clamped to the field's bounds. */
fun WorkoutConfig.stepped(field: StepField, direction: Int): WorkoutConfig {
  val v = (valueOf(field) + direction * field.step).coerceIn(field.min, field.max)
  return when (field) {
    StepField.RunSeconds -> copy(runSeconds = v)
    StepField.WalkSeconds -> copy(walkSeconds = v)
    StepField.Loops -> copy(loops = v)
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

/** m:ss, minutes not wrapped into hours (e.g. 130:00), matching the design. */
fun formatClock(totalSeconds: Long): String {
  val s = totalSeconds.coerceAtLeast(0)
  return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

fun ceilSeconds(ms: Long): Long = (ms.coerceAtLeast(0) + 999) / 1000
