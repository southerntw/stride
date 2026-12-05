package com.southerntw.stride.workout

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A snapshot of the running (or just finished) workout. */
data class ActiveWorkout(
  val plan: WorkoutPlan,
  val positionMs: Long,
  val isPaused: Boolean,
  val isFinished: Boolean,
)

/** Where the app is with a workout: none, one running, or one just ended and shown as a summary. */
sealed interface WorkoutState {
  data object Idle : WorkoutState

  data class Running(val workout: ActiveWorkout) : WorkoutState

  /** @param kept whether history kept [record]; if not, there is nothing to discard or mark. */
  data class Ended(val record: WorkoutRecord, val kept: Boolean) : WorkoutState
}

/** Process-wide holder for the current workout. The service writes it; the UI reads it. */
object WorkoutSession {
  private val _state = MutableStateFlow<WorkoutState>(WorkoutState.Idle)
  val state: StateFlow<WorkoutState> = _state.asStateFlow()

  fun update(workout: ActiveWorkout) {
    _state.value = WorkoutState.Running(workout)
  }

  /** The workout ended (finished or stopped): show its summary until [clear]. */
  fun end(record: WorkoutRecord, kept: Boolean) {
    _state.value = WorkoutState.Ended(record, kept)
  }

  fun clear() {
    _state.value = WorkoutState.Idle
  }
}
