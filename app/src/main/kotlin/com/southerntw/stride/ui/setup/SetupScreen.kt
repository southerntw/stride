package com.southerntw.stride.ui.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.southerntw.stride.R
import com.southerntw.stride.data.SharedPrefsSettingsStore
import com.southerntw.stride.ui.components.Dot
import com.southerntw.stride.ui.components.Glyph
import com.southerntw.stride.ui.components.HeaderButton
import com.southerntw.stride.ui.components.StepButton
import com.southerntw.stride.ui.components.StrideSwitch
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.theme.StrideType
import com.southerntw.stride.workout.StepField
import com.southerntw.stride.workout.ToggleField
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.formatClock

@Composable
fun SetupScreen(onStart: (WorkoutConfig) -> Unit, onSettings: () -> Unit, modifier: Modifier = Modifier) {
  val appContext = LocalContext.current.applicationContext
  val viewModel: SetupViewModel = viewModel { SetupViewModel(SharedPrefsSettingsStore(appContext)) }
  val config by viewModel.config.collectAsStateWithLifecycle()
  SetupContent(
    config = config,
    onStep = viewModel::step,
    onToggle = viewModel::toggle,
    onStart = { onStart(config) },
    onSettings = onSettings,
    modifier = modifier,
  )
}

@Composable
internal fun SetupContent(
  config: WorkoutConfig,
  onStep: (StepField, Int) -> Unit,
  onToggle: (ToggleField) -> Unit,
  onStart: () -> Unit,
  onSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier.fillMaxSize().background(StrideColors.Background).safeDrawingPadding()) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
      Box(Modifier.fillMaxWidth()) {
        Column(
          Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Image(
            painter = painterResource(R.drawable.stride_wordmark),
            contentDescription = "Stride",
            modifier = Modifier.height(10.dp).aspectRatio(1428f / 249f),
          )
          Spacer(Modifier.height(16.dp))
          Text(formatClock(config.totalSeconds.toLong()), style = StrideType.Total, color = StrideColors.Ink)
          Text("total time", style = StrideType.Caption, color = StrideColors.Muted)
        }
        // Centred on the wordmark's line, like the back button on the settings header.
        HeaderButton(
          Glyph.Settings,
          "Settings",
          onClick = onSettings,
          modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 14.dp),
        )
      }

      Column(Modifier.padding(horizontal = 24.dp)) {
        StepRow(
          value = formatClock(config.runSeconds.toLong()),
          label = "run",
          dot = StrideColors.Run,
          field = StepField.RunSeconds,
          name = "run time",
          onStep = onStep,
        )
        StepRow(
          value = formatClock(config.walkSeconds.toLong()),
          label = "walk",
          dot = StrideColors.Walk,
          field = StepField.WalkSeconds,
          name = "walk time",
          onStep = onStep,
        )
        StepRow(value = "${config.loops}", label = "loops", field = StepField.Loops, name = "loops", onStep = onStep)

        RowDivider()

        StepRow(
          value = "${config.warmUpMinutes} min",
          label = "warm-up",
          field = StepField.WarmUpMinutes,
          name = "warm-up",
          onStep = onStep,
          toggle = ToggleState(config.warmUpEnabled, ToggleField.WarmUp, "Warm-up"),
          onToggle = onToggle,
        )
        StepRow(
          value = "${config.coolDownMinutes} min",
          label = "cool-down",
          field = StepField.CoolDownMinutes,
          name = "cool-down",
          onStep = onStep,
          toggle = ToggleState(config.coolDownEnabled, ToggleField.CoolDown, "Cool-down"),
          onToggle = onToggle,
        )

        RowDivider()

        StepRow(
          value = "${config.runSpm}",
          label = "run metronome, spm",
          field = StepField.RunSpm,
          name = "run cadence",
          onStep = onStep,
          toggle = ToggleState(config.runMetronome, ToggleField.RunMetronome, "Metronome while running"),
          onToggle = onToggle,
        )
        StepRow(
          value = "${config.walkSpm}",
          label = "walk metronome, spm",
          field = StepField.WalkSpm,
          name = "walk cadence",
          onStep = onStep,
          toggle = ToggleState(config.walkMetronome, ToggleField.WalkMetronome, "Metronome while walking"),
          onToggle = onToggle,
        )
      }
    }

    StartButton(onStart, Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 28.dp))
  }
}

private data class ToggleState(val on: Boolean, val field: ToggleField, val description: String)

@Composable
private fun StepRow(
  value: String,
  label: String,
  field: StepField,
  name: String,
  onStep: (StepField, Int) -> Unit,
  dot: Color? = null,
  toggle: ToggleState? = null,
  onToggle: (ToggleField) -> Unit = {},
) {
  val enabled = toggle?.on ?: true
  val dim = if (enabled) 1f else 0.38f
  Row(
    Modifier.fillMaxWidth().height(60.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Column(Modifier.weight(1f)) {
      Text(value, style = StrideType.Value, color = StrideColors.Ink, modifier = Modifier.alpha(dim))
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (dot != null) Dot(dot)
        Text(label, style = StrideType.Caption, color = StrideColors.Muted)
      }
    }
    if (toggle != null) {
      StrideSwitch(checked = toggle.on, description = toggle.description, onCheckedChange = { onToggle(toggle.field) })
    }
    Row(Modifier.alpha(dim), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      StepButton(Glyph.Minus, "Decrease $name", enabled, onClick = { onStep(field, -1) })
      StepButton(Glyph.Plus, "Increase $name", enabled, onClick = { onStep(field, +1) })
    }
  }
}

@Composable
private fun RowDivider() {
  Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(1.dp).background(StrideColors.Divider))
}

@Composable
private fun StartButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  Box(
    modifier
      .fillMaxWidth()
      .height(56.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(if (pressed) StrideColors.InkHover else StrideColors.Ink)
      .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text("start", style = StrideType.Button, color = StrideColors.OnInk, textAlign = TextAlign.Center)
  }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun SetupPreview() {
  StrideTheme { SetupContent(WorkoutConfig(), onStep = { _, _ -> }, onToggle = {}, onStart = {}, onSettings = {}) }
}
