package com.southerntw.stride.ui.setup

import androidx.lifecycle.ViewModel
import com.southerntw.stride.data.SettingsStore
import com.southerntw.stride.workout.StepField
import com.southerntw.stride.workout.ToggleField
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.stepped
import com.southerntw.stride.workout.toggled
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

class SetupViewModel(private val store: SettingsStore) : ViewModel() {
  private val _config = MutableStateFlow(store.load())
  val config: StateFlow<WorkoutConfig> = _config.asStateFlow()

  fun step(field: StepField, direction: Int) = update { it.stepped(field, direction) }

  fun toggle(field: ToggleField) = update { it.toggled(field) }

  private fun update(transform: (WorkoutConfig) -> WorkoutConfig) {
    store.save(_config.updateAndGet(transform))
  }
}
