package com.southerntw.stride.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.southerntw.stride.data.AppSettings
import com.southerntw.stride.data.AppSettingsStore
import com.southerntw.stride.data.CueSettingsStore
import com.southerntw.stride.service.VoicePreview
import com.southerntw.stride.workout.CueSettings
import com.southerntw.stride.workout.VoiceMenu
import com.southerntw.stride.workout.steppedSpeechRate
import com.southerntw.stride.workout.withMetronomeVolume
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.updateAndGet

/** What the settings screen shows. [voices] is empty until the narrator engine is ready. */
data class SettingsUiState(
  val settings: CueSettings,
  /** E.g. "english (united states)"; null until the engine is ready. */
  val languageName: String?,
  val voices: VoiceMenu,
  /** The voice being previewed, if any: [PreviewKey] of its option. */
  val previewing: PreviewKey?,
  val app: AppSettings = AppSettings(),
)

/** Identifies a voice option for the preview highlight; `voice` null is the phone's default. */
data class PreviewKey(val voice: String?)

class SettingsViewModel(
  private val store: CueSettingsStore,
  private val appStore: AppSettingsStore,
  private val preview: VoicePreview,
) : ViewModel() {
  private val settings = MutableStateFlow(store.load())
  private val app = MutableStateFlow(appStore.load())

  val state: StateFlow<SettingsUiState> =
    combine(settings, app, preview.language, preview.playing) { s, a, language, playing ->
        SettingsUiState(
          settings = s,
          languageName = language?.locale?.let { it.getDisplayName(it).lowercase(it) },
          voices = VoiceMenu.from(language?.voices.orEmpty(), s),
          previewing = playing?.let { PreviewKey(it.voice) },
          app = a,
        )
      }
      .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SettingsUiState(settings.value, null, VoiceMenu.from(emptyList(), settings.value), null, app.value),
      )

  fun toggleMovingFigure() = updateApp { it.copy(movingFigure = !it.movingFigure) }

  fun toggleKeepStopped() = updateApp { it.copy(history = it.history.copy(keepStopped = !it.history.keepStopped)) }

  fun stepShortestStopped(direction: Int) = updateApp { it.copy(history = it.history.steppedShortest(direction)) }

  private fun updateApp(transform: (AppSettings) -> AppSettings) {
    appStore.save(app.updateAndGet(transform))
  }

  fun setMetronomeVolume(percent: Int) {
    update { it.withMetronomeVolume(percent) }
  }

  fun toggleNarrator() {
    val on = update { it.copy(narratorEnabled = !it.narratorEnabled) }.narratorEnabled
    if (!on) preview.stop()
  }

  fun pickVoice(voice: String?) {
    update { it.copy(voice = voice) }
  }

  fun toggleOfflineOnly() {
    update { it.copy(offlineVoicesOnly = !it.offlineVoicesOnly) }
  }

  fun stepSpeechRate(direction: Int) {
    update { it.steppedSpeechRate(direction) }
  }

  fun toggleVibrate() {
    update { it.copy(vibrate = !it.vibrate) }
  }

  /** Speaks the sample line in [voice] at the chosen speech rate; tapping again replays it. */
  fun preview(voice: String?) = preview.play(voice, settings.value.speechRate)

  private fun update(transform: (CueSettings) -> CueSettings): CueSettings {
    val next = settings.updateAndGet(transform)
    store.save(next)
    return next
  }

  override fun onCleared() {
    preview.release()
  }
}
