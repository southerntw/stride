package com.southerntw.stride.ui.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.southerntw.stride.R
import com.southerntw.stride.ui.components.Dot
import com.southerntw.stride.ui.components.Glyph
import com.southerntw.stride.ui.components.GlyphIcon
import com.southerntw.stride.ui.components.HeaderButton
import com.southerntw.stride.ui.components.PrimaryButton
import com.southerntw.stride.ui.components.SessionStrip
import com.southerntw.stride.ui.components.SoftButton
import com.southerntw.stride.ui.components.StepButton
import com.southerntw.stride.ui.components.StrideSwitch
import com.southerntw.stride.ui.components.StripTicks
import com.southerntw.stride.ui.components.stripSegments
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.theme.StrideType
import com.southerntw.stride.workout.Block
import com.southerntw.stride.workout.BlockGroup
import com.southerntw.stride.workout.BlockType
import com.southerntw.stride.workout.StepField
import com.southerntw.stride.workout.ToggleField
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutPlan
import com.southerntw.stride.workout.blockSeconds
import com.southerntw.stride.workout.formatClock
import com.southerntw.stride.workout.simple

/** Callbacks from the setup screen to the rest of the app. */
class SetupNavigation(
  val onStart: (WorkoutConfig) -> Unit = {},
  val onSettings: () -> Unit = {},
  val onHistory: () -> Unit = {},
  val onEditBlocks: () -> Unit = {},
)

@Composable
fun SetupScreen(viewModel: SetupViewModel, navigation: SetupNavigation, modifier: Modifier = Modifier) {
  val config by viewModel.config.collectAsStateWithLifecycle()
  SetupContent(
    config = config,
    onStep = viewModel::step,
    onToggle = viewModel::toggle,
    navigation = navigation,
    modifier = modifier,
  )
}

@Composable
internal fun SetupContent(
  config: WorkoutConfig,
  onStep: (StepField, Int) -> Unit,
  onToggle: (ToggleField) -> Unit,
  navigation: SetupNavigation,
  modifier: Modifier = Modifier,
) {
  val plan = remember(config) { WorkoutPlan.from(config) }
  val total = formatClock(config.totalSeconds.toLong())
  Column(modifier.fillMaxSize().background(StrideColors.Background).safeDrawingPadding()) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
      Box(Modifier.fillMaxWidth()) {
        Column(
          Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Image(
            painter = painterResource(R.drawable.stride_wordmark),
            contentDescription = "Stride",
            modifier = Modifier.height(10.dp).aspectRatio(1428f / 249f),
          )
          Spacer(Modifier.height(16.dp))
          Text(total, style = StrideType.Total, color = StrideColors.Ink)
          Text("total time", style = StrideType.Caption, color = StrideColors.Muted)
          SessionStrip(
            plan.stripSegments(),
            corner = 4.dp,
            modifier =
              Modifier.padding(top = 18.dp).fillMaxWidth().height(12.dp).semantics {
                contentDescription = "Plan, $total in total"
              },
          )
          StripTicks(plan.totalMs / 1000.0, Modifier.padding(top = 4.dp))
        }
        // Centred on the wordmark's line, like the back button on the other headers.
        HeaderButton(
          Glyph.History,
          "History",
          onClick = navigation.onHistory,
          modifier = Modifier.align(Alignment.TopStart).padding(top = 6.dp, start = 14.dp),
          tint = StrideColors.Muted,
        )
        HeaderButton(
          Glyph.Settings,
          "Settings",
          onClick = navigation.onSettings,
          modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 14.dp),
          tint = StrideColors.Muted,
        )
      }

      Column(Modifier.padding(horizontal = 24.dp)) {
        val simple = config.simple
        if (simple != null) {
          StepRow(
            value = formatClock(simple.blocks[0].seconds.toLong()),
            label = "run",
            dot = StrideColors.Run,
            field = StepField.RunSeconds,
            name = "run time",
            onStep = onStep,
          )
          StepRow(
            value = formatClock(simple.blocks[1].seconds.toLong()),
            label = "walk",
            dot = StrideColors.Walk,
            field = StepField.WalkSeconds,
            name = "walk time",
            onStep = onStep,
          )
          StepRow(value = "${simple.loops}", label = "loops", field = StepField.Loops, name = "loops", onStep = onStep)
          CustomizeLink(navigation.onEditBlocks)
        } else {
          CustomBlocksRow(config, navigation.onEditBlocks)
        }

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

    PrimaryButton(
      "start",
      onClick = { navigation.onStart(config) },
      modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 28.dp),
    )
  }
}

@Composable
private fun CustomizeLink(onClick: () -> Unit) {
  Row(
    Modifier.height(44.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text("customize blocks", style = StrideType.Caption, color = StrideColors.Muted)
    GlyphIcon(Glyph.Forward, StrideColors.Muted, 14.dp)
  }
}

@Composable
private fun CustomBlocksRow(config: WorkoutConfig, onEdit: () -> Unit) {
  val groups = config.groups.size
  Row(
    Modifier.fillMaxWidth().height(60.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Column(Modifier.weight(1f)) {
      Text(formatClock(config.groups.blockSeconds().toLong()), style = StrideType.Value, color = StrideColors.Ink)
      Text(
        "custom blocks, $groups ${if (groups == 1) "group" else "groups"}",
        style = StrideType.Caption,
        color = StrideColors.Muted,
      )
    }
    SoftButton(onClick = onEdit, modifier = Modifier.width(96.dp).semantics { contentDescription = "Edit blocks" }) {
      Text("edit", style = StrideType.Phase, color = StrideColors.Ink)
    }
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

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun SetupPreview() {
  StrideTheme { SetupContent(WorkoutConfig(), onStep = { _, _ -> }, onToggle = {}, navigation = SetupNavigation()) }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun SetupCustomPreview() {
  val groups =
    listOf(
      BlockGroup(1, 3, listOf(Block(2, BlockType.Run, 90), Block(3, BlockType.Walk, 90))),
      BlockGroup(4, 2, listOf(Block(5, BlockType.Run, 180), Block(6, BlockType.Walk, 180))),
    )
  StrideTheme {
    SetupContent(WorkoutConfig(groups = groups), onStep = { _, _ -> }, onToggle = {}, navigation = SetupNavigation())
  }
}
