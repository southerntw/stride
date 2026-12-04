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

/**
 * Process-wide holder for the current workout. The service writes it; the UI reads it. Null means
 * no workout, so the setup screen is shown.
 */
object WorkoutSession {
  private val _state = MutableStateFlow<ActiveWorkout?>(null)
  val state: StateFlow<ActiveWorkout?> = _state.asStateFlow()

  fun update(workout: ActiveWorkout) {
    _state.value = workout
  }

  fun clear() {
    _state.value = null
  }
}
