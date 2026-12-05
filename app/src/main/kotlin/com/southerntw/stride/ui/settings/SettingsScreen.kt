package com.southerntw.stride.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.southerntw.stride.data.SharedPrefsAppSettingsStore
import com.southerntw.stride.data.SharedPrefsCueSettingsStore
import com.southerntw.stride.service.VoicePreview
import com.southerntw.stride.ui.components.Glyph
import com.southerntw.stride.ui.components.HeaderButton
import com.southerntw.stride.ui.components.StepButton
import com.southerntw.stride.ui.components.StrideSwitch
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.theme.StrideType
import com.southerntw.stride.workout.CueSettings
import com.southerntw.stride.workout.HistorySettings
import com.southerntw.stride.workout.NarratorVoice
import com.southerntw.stride.workout.VoiceMenu
import com.southerntw.stride.workout.VoiceOption
import com.southerntw.stride.workout.formatSpeechRate
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
  val appContext = LocalContext.current.applicationContext
  val viewModel: SettingsViewModel = viewModel {
    SettingsViewModel(SharedPrefsCueSettingsStore(appContext), SharedPrefsAppSettingsStore(appContext), VoicePreview(appContext))
  }
  val state by viewModel.state.collectAsStateWithLifecycle()
  SettingsContent(
    state = state,
    actions =
      SettingsActions(
        onBack = onBack,
        onVolume = viewModel::setMetronomeVolume,
        onNarrator = viewModel::toggleNarrator,
        onPickVoice = viewModel::pickVoice,
        onPreview = viewModel::preview,
        onOfflineOnly = viewModel::toggleOfflineOnly,
        onSpeechRate = viewModel::stepSpeechRate,
        onVibrate = viewModel::toggleVibrate,
        onMovingFigure = viewModel::toggleMovingFigure,
        onKeepStopped = viewModel::toggleKeepStopped,
        onShortestStopped = viewModel::stepShortestStopped,
      ),
    modifier = modifier,
  )
}

internal class SettingsActions(
  val onBack: () -> Unit = {},
  val onVolume: (Int) -> Unit = {},
  val onNarrator: () -> Unit = {},
  val onPickVoice: (String?) -> Unit = {},
  val onPreview: (String?) -> Unit = {},
  val onOfflineOnly: () -> Unit = {},
  val onSpeechRate: (Int) -> Unit = {},
  val onVibrate: () -> Unit = {},
  val onMovingFigure: () -> Unit = {},
  val onKeepStopped: () -> Unit = {},
  val onShortestStopped: (Int) -> Unit = {},
)

@Composable
internal fun SettingsContent(state: SettingsUiState, actions: SettingsActions, modifier: Modifier = Modifier) {
  val s = state.settings
  Column(modifier.fillMaxSize().background(StrideColors.Background).safeDrawingPadding()) {
    Header(onBack = actions.onBack)

    Column(
      Modifier.weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp)
    ) {
      VolumeSection(s.metronomeVolume, actions.onVolume)

      Divider(top = 10.dp, bottom = 10.dp)

      SwitchRow(
        title = "narrator",
        caption = "speaks run, walk and loop changes",
        checked = s.narratorEnabled,
        description = "Narrator",
        onToggle = actions.onNarrator,
      )

      if (!s.narratorEnabled) {
        Text(
          "turn on the narrator to choose a voice",
          style = StrideType.Caption,
          color = StrideColors.Muted,
          modifier = Modifier.padding(vertical = 8.dp),
        )
      } else {
        VoiceSection(state, actions)
      }

      Divider(top = 14.dp, bottom = 6.dp)

      SwitchRow(
        title = "vibrate on changes",
        caption = "twice for run, once for walk, three times at the end",
        checked = s.vibrate,
        description = "Vibrate on changes",
        onToggle = actions.onVibrate,
      )

      Divider(top = 6.dp, bottom = 6.dp)

      SectionLabel("timer")
      SwitchRow(
        title = "moving figure",
        caption = "runs and walks along with you",
        checked = state.app.movingFigure,
        description = "Moving figure",
        onToggle = actions.onMovingFigure,
      )

      Divider(top = 6.dp, bottom = 6.dp)

      HistorySection(state.app.history, actions)
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text,
    style = StrideType.Caption,
    color = StrideColors.Muted,
    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
  )
}

@Composable
private fun HistorySection(history: HistorySettings, actions: SettingsActions) {
  SectionLabel("history")
  SwitchRow(
    title = "keep stopped sessions",
    caption = "saves runs you end early",
    checked = history.keepStopped,
    description = "Keep stopped sessions",
    onToggle = actions.onKeepStopped,
  )
  if (history.keepStopped) {
    Row(
      Modifier.fillMaxWidth().heightIn(min = 60.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(Modifier.weight(1f)) {
        Text("${history.shortestStoppedMinutes} min", style = StrideType.Value, color = StrideColors.Ink)
        Text("shortest stopped session to keep", style = StrideType.Caption, color = StrideColors.Muted)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StepButton(
          Glyph.Minus,
          "Shorter",
          enabled = history.shortestStoppedMinutes > HistorySettings.MIN_MINUTES,
          onClick = { actions.onShortestStopped(-1) },
        )
        StepButton(
          Glyph.Plus,
          "Longer",
          enabled = history.shortestStoppedMinutes < HistorySettings.MAX_MINUTES,
          onClick = { actions.onShortestStopped(+1) },
        )
      }
    }
  }
}

@Composable
private fun Header(onBack: () -> Unit) {
  Row(
    Modifier.fillMaxWidth().height(56.dp).padding(start = 14.dp, end = 14.dp, top = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    HeaderButton(Glyph.Back, "Back to setup", onClick = onBack)
    Text("settings", style = StrideType.Phase, color = StrideColors.Muted, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.width(44.dp))
  }
}

@Composable
private fun VolumeSection(volume: Int, onVolume: (Int) -> Unit) {
  Text("$volume%", style = StrideType.Value, color = StrideColors.Ink)
  Text("metronome volume", style = StrideType.Caption, color = StrideColors.Muted)
  Slider(
    value = volume.toFloat(),
    onValueChange = { onVolume(it.roundToInt()) },
    valueRange = 0f..100f,
    steps = 100 / CueSettings.VOLUME_STEP - 1,
    colors =
      SliderDefaults.colors(
        thumbColor = StrideColors.Ink,
        activeTrackColor = StrideColors.Ink,
        inactiveTrackColor = StrideColors.Divider,
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
      ),
    modifier =
      Modifier.fillMaxWidth().height(44.dp).semantics {
        contentDescription = "Metronome volume"
        stateDescription = "$volume percent"
      },
  )
}

@Composable
private fun VoiceSection(state: SettingsUiState, actions: SettingsActions) {
  val s = state.settings
  Row(
    Modifier.fillMaxWidth().padding(top = 12.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text("voice", style = StrideType.Caption, color = StrideColors.Muted)
    Text(state.languageName ?: "loading voices…", style = StrideType.Caption, color = StrideColors.Muted)
  }

  Column(Modifier.padding(top = 4.dp).selectableGroup()) {
    for (option in state.voices.options) {
      VoiceRow(
        option = option,
        previewing = state.previewing != null && state.previewing.voice == option.voice,
        onPick = { actions.onPickVoice(option.voice) },
        onPreview = { actions.onPreview(option.voice) },
      )
    }
  }

  Text(
    "preview says \"run for one minute\"",
    style = StrideType.Caption,
    color = StrideColors.Muted,
    modifier = Modifier.padding(top = 4.dp),
  )

  Divider(top = 14.dp, bottom = 6.dp)

  SwitchRow(
    title = "offline voices only",
    caption = "hides voices that need a connection",
    checked = s.offlineVoicesOnly,
    description = "Offline voices only",
    onToggle = actions.onOfflineOnly,
  )

  Row(
    Modifier.fillMaxWidth().heightIn(min = 64.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Column(Modifier.weight(1f)) {
      Text(formatSpeechRate(s.speechRate), style = StrideType.Value, color = StrideColors.Ink)
      Text("speech rate", style = StrideType.Caption, color = StrideColors.Muted)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      StepButton(
        Glyph.Minus,
        "Slower speech",
        enabled = s.speechRate > CueSettings.SPEECH_RATE_MIN,
        onClick = { actions.onSpeechRate(-1) },
      )
      StepButton(
        Glyph.Plus,
        "Faster speech",
        enabled = s.speechRate < CueSettings.SPEECH_RATE_MAX,
        onClick = { actions.onSpeechRate(+1) },
      )
    }
  }
}

@Composable
private fun VoiceRow(option: VoiceOption, previewing: Boolean, onPick: () -> Unit, onPreview: () -> Unit) {
  Row(
    Modifier.fillMaxWidth().heightIn(min = 56.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      Modifier.weight(1f)
        .heightIn(min = 56.dp)
        .selectable(selected = option.selected, role = Role.RadioButton, onClick = onPick),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      RadioButton(
        selected = option.selected,
        onClick = null,
        colors = RadioButtonDefaults.colors(selectedColor = StrideColors.Ink, unselectedColor = StrideColors.Off),
      )
      Column {
        Text(option.label, style = StrideType.Body, color = StrideColors.Ink)
        Text(option.detail, style = StrideType.Caption, color = StrideColors.Muted)
      }
    }
    StepButton(
      Glyph.Play,
      "Preview ${option.label}",
      enabled = true,
      onClick = onPreview,
      highlighted = previewing,
    )
  }
}

@Composable
private fun SwitchRow(title: String, caption: String, checked: Boolean, description: String, onToggle: () -> Unit) {
  Row(
    Modifier.fillMaxWidth().heightIn(min = 64.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Column(Modifier.weight(1f)) {
      Text(title, style = StrideType.Body, color = StrideColors.Ink)
      Text(caption, style = StrideType.Caption, color = StrideColors.Muted)
    }
    StrideSwitch(checked = checked, description = description, onCheckedChange = { onToggle() })
  }
}

@Composable
private fun Divider(top: Dp, bottom: Dp) {
  Box(Modifier.padding(top = top, bottom = bottom).fillMaxWidth().height(1.dp).background(StrideColors.Divider))
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun SettingsPreview() {
  val settings = CueSettings(metronomeVolume = 70)
  val voices =
    listOf(
      NarratorVoice("a-local", false),
      NarratorVoice("b-local", false),
      NarratorVoice("c-local", false),
      NarratorVoice("d-network", true),
    )
  StrideTheme {
    SettingsContent(
      SettingsUiState(settings, "english (united states)", VoiceMenu.from(voices, settings), PreviewKey("b-local")),
      SettingsActions(),
    )
  }
}
