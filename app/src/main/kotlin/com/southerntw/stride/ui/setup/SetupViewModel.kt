package com.southerntw.stride.ui.setup

import androidx.lifecycle.ViewModel
import com.southerntw.stride.data.SettingsStore
import com.southerntw.stride.workout.BlockEdit
import com.southerntw.stride.workout.BlockEditor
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

  fun editBlocks(edit: BlockEdit) {
    var selection: Selection? = null
    update { config ->
      val edited = BlockEditor(config.groups, _selection.value).edit(edit)
      selection = edited.selection
      config.copy(groups = edited.groups)
    }
    _selection.value = selection
  }

  /** Starts a visit to the block editor with nothing selected. */
  fun clearSelection() {
    _selection.value = null
  }

  /** Replaces the setup, e.g. with a past workout's to run it again. */
  fun load(next: WorkoutConfig) = update { next }

  private fun update(transform: (WorkoutConfig) -> WorkoutConfig) {
    store.save(_config.updateAndGet(transform))
  }
}
