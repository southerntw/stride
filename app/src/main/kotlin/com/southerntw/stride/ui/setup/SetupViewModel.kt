package com.southerntw.stride.ui.setup

import androidx.lifecycle.ViewModel
import com.southerntw.stride.data.SettingsStore
import com.southerntw.stride.workout.BlockEdit
import com.southerntw.stride.workout.BlockEditor
import com.southerntw.stride.workout.PlanMode
import com.southerntw.stride.workout.runningAgain
import com.southerntw.stride.workout.withCustomGroups
import com.southerntw.stride.workout.Selection
import com.southerntw.stride.workout.StepField
import com.southerntw.stride.workout.ToggleField
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.stepped
import com.southerntw.stride.workout.toggled
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** The setup being prepared, shared by the setup screen and the block editor. */
class SetupViewModel(private val store: SettingsStore) : ViewModel() {
  private val _config = MutableStateFlow(store.load())
  val config: StateFlow<WorkoutConfig> = _config.asStateFlow()

  private val _selection = MutableStateFlow<Selection?>(null)
  /** What the block editor has selected. */
  val selection: StateFlow<Selection?> = _selection.asStateFlow()

  fun step(field: StepField, direction: Int) = update { it.stepped(field, direction) }

  fun toggle(field: ToggleField) = update { it.toggled(field) }

  fun selectMode(mode: PlanMode) = update { it.copy(mode = mode) }

  /** Edits the custom plan; any change to it also makes custom the selected mode. */
  fun editBlocks(edit: BlockEdit) {
    var selection: Selection? = null
    update { config ->
      val edited = BlockEditor(config.customGroups, _selection.value).edit(edit)
      selection = edited.selection
      if (edited.groups == config.customGroups) config else config.withCustomGroups(edited.groups)
    }
    _selection.value = selection
  }

  /** Starts a visit to the block editor with nothing selected. */
  fun clearSelection() {
    _selection.value = null
  }

  /** Loads a past workout's setup to run it again, into the slot of its mode. */
  fun runAgain(past: WorkoutConfig) = update { it.runningAgain(past) }

  private fun update(transform: (WorkoutConfig) -> WorkoutConfig) {
    store.save(_config.updateAndGet(transform))
  }
}
