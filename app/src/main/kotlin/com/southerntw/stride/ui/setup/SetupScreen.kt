package com.southerntw.stride.ui.setup

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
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
import com.southerntw.stride.workout.PlanMode
import com.southerntw.stride.workout.StepField
import com.southerntw.stride.workout.ToggleField
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutPlan
import com.southerntw.stride.workout.blockSeconds
import com.southerntw.stride.workout.formatClock
import com.southerntw.stride.workout.metronomeSummary
import com.southerntw.stride.workout.warmUpSummary

/** Callbacks from the setup screen to the rest of the app. */
class SetupNavigation(
  val onStart: (WorkoutConfig) -> Unit = {},
  val onSettings: () -> Unit = {},
  val onHistory: () -> Unit = {},
  val onEditBlocks: () -> Unit = {},
)

/** Changes made on the setup screen itself. */
class SetupActions(
  val onMode: (PlanMode) -> Unit = {},
  val onStep: (StepField, Int) -> Unit = { _, _ -> },
  val onToggle: (ToggleField) -> Unit = {},
)

@Composable
fun SetupScreen(viewModel: SetupViewModel, navigation: SetupNavigation, modifier: Modifier = Modifier) {
  val config by viewModel.config.collectAsStateWithLifecycle()
  SetupContent(
    config = config,
    actions = SetupActions(onMode = viewModel::selectMode, onStep = viewModel::step, onToggle = viewModel::toggle),
    navigation = navigation,
    modifier = modifier,
  )
}

@Composable
internal fun SetupContent(
  config: WorkoutConfig,
  actions: SetupActions,
  navigation: SetupNavigation,
  modifier: Modifier = Modifier,
  warmUpOpenAtFirst: Boolean = false,
) {
  val plan = remember(config) { WorkoutPlan.from(config) }
  val total = formatClock(config.totalSeconds.toLong())
  var warmUpOpen by rememberSaveable { mutableStateOf(warmUpOpenAtFirst) }
  var metronomeOpen by rememberSaveable { mutableStateOf(false) }

  Column(modifier.fillMaxSize().background(StrideColors.Background).safeDrawingPadding()) {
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

    // Everything between the strip and "start" scrolls once both sections are open.
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 4.dp)) {
      ModeSwitch(config.mode, actions.onMode, Modifier.padding(bottom = 8.dp))

      Column(Modifier.heightIn(min = 180.dp)) {
        when (config.mode) {
          PlanMode.Simple -> SimplePlan(config.simplePlan, actions.onStep)
          PlanMode.Custom -> CustomPlan(config.customGroups, navigation.onEditBlocks)
        }
      }

      RowDivider()

      Disclosure("warm-up & cool-down", config.warmUpSummary(), warmUpOpen) { warmUpOpen = !warmUpOpen }
      if (warmUpOpen) {
        StepRow(
          value = "${config.warmUpMinutes} min",
          label = "warm-up",
          field = StepField.WarmUpMinutes,
          names = "Shorter warm-up" to "Longer warm-up",
          onStep = actions.onStep,
          toggle = ToggleState(config.warmUpEnabled, ToggleField.WarmUp, "Warm-up"),
          onToggle = actions.onToggle,
        )
        StepRow(
          value = "${config.coolDownMinutes} min",
          label = "cool-down",
          field = StepField.CoolDownMinutes,
          names = "Shorter cool-down" to "Longer cool-down",
          onStep = actions.onStep,
          toggle = ToggleState(config.coolDownEnabled, ToggleField.CoolDown, "Cool-down"),
          onToggle = actions.onToggle,
        )
      }

      RowDivider()

      Disclosure("metronome", config.metronomeSummary(), metronomeOpen) { metronomeOpen = !metronomeOpen }
      if (metronomeOpen) {
        StepRow(
          value = "${config.runSpm}",
          label = "run metronome, spm",
          field = StepField.RunSpm,
          names = "Lower run cadence" to "Raise run cadence",
          onStep = actions.onStep,
          toggle = ToggleState(config.runMetronome, ToggleField.RunMetronome, "Metronome while running"),
          onToggle = actions.onToggle,
        )
        StepRow(
          value = "${config.walkSpm}",
          label = "walk metronome, spm",
          field = StepField.WalkSpm,
          names = "Lower walk cadence" to "Raise walk cadence",
          onStep = actions.onStep,
          toggle = ToggleState(config.walkMetronome, ToggleField.WalkMetronome, "Metronome while walking"),
          onToggle = actions.onToggle,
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

/** simple | custom: a radio group, since both show the same screen with different plan controls. */
@Composable
private fun ModeSwitch(mode: PlanMode, onMode: (PlanMode) -> Unit, modifier: Modifier = Modifier) {
  Row(
    modifier
      .fillMaxWidth()
      .height(44.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(StrideColors.StepFill)
      .padding(3.dp)
      .selectableGroup()
      .semantics { contentDescription = "Plan type" },
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    for (option in PlanMode.entries) {
      val selected = option == mode
      val shape = RoundedCornerShape(9.dp)
      Box(
        Modifier.weight(1f)
          .fillMaxHeight()
          .then(if (selected) Modifier.shadow(1.dp, shape) else Modifier)
          .clip(shape)
          .background(if (selected) StrideColors.Surface else Color.Transparent)
          .selectable(selected = selected, role = Role.RadioButton, onClick = { onMode(option) }),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          option.name.lowercase(),
          style = if (selected) StrideType.Label else StrideType.Phase,
          color = if (selected) StrideColors.Ink else StrideColors.Muted,
        )
      }
    }
  }
}

@Composable
private fun SimplePlan(group: BlockGroup, onStep: (StepField, Int) -> Unit) {
  StepRow(
    value = formatClock(group.blocks[0].seconds.toLong()),
    label = "run",
    dot = StrideColors.Run,
    field = StepField.RunSeconds,
    names = "Decrease run time" to "Increase run time",
    onStep = onStep,
  )
  StepRow(
    value = formatClock(group.blocks[1].seconds.toLong()),
    label = "walk",
    dot = StrideColors.Walk,
    field = StepField.WalkSeconds,
    names = "Decrease walk time" to "Increase walk time",
    onStep = onStep,
  )
  StepRow(value = "${group.loops}", label = "loops", field = StepField.Loops, names = "Fewer loops" to "More loops", onStep = onStep)
}

private const val MAX_GROUP_LINES = 3
private const val MAX_BLOCKS_PER_LINE = 4

/** One line per group (up to three), then the blocks' total and the way into the editor. */
@Composable
private fun CustomPlan(groups: List<BlockGroup>, onEdit: () -> Unit) {
  Column(Modifier.padding(top = 4.dp)) {
    for (g in groups.take(MAX_GROUP_LINES)) GroupLine(g)
    val hidden = groups.size - MAX_GROUP_LINES
    if (hidden > 0) {
      Text(
        "+ $hidden more ${if (hidden == 1) "group" else "groups"}",
        style = StrideType.Caption,
        color = StrideColors.Muted,
        modifier = Modifier.height(28.dp).padding(start = 52.dp),
      )
    }
  }
  Row(
    Modifier.fillMaxWidth().height(60.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      "${formatClock(groups.blockSeconds().toLong())} of blocks, ${groups.size} ${if (groups.size == 1) "group" else "groups"}",
      style = StrideType.Caption,
      color = StrideColors.Muted,
      modifier = Modifier.weight(1f),
    )
    SoftButton(onClick = onEdit, modifier = Modifier.width(128.dp)) {
      Text("edit blocks", style = StrideType.Phase, color = StrideColors.Ink)
    }
  }
}

@Composable
private fun GroupLine(group: BlockGroup) {
  val total = formatClock(group.loops.toLong() * group.loopSeconds)
  val spoken =
    "${group.loops} ${if (group.loops == 1) "loop" else "loops"} of " +
      group.blocks.joinToString(", ") { "${it.type.label} ${formatClock(it.seconds.toLong())}" } +
      ", $total"
  Row(
    Modifier.fillMaxWidth().height(40.dp).clearAndSetSemantics { contentDescription = spoken },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text("${group.loops}×", style = StrideType.GroupLoops, color = StrideColors.Ink, modifier = Modifier.width(40.dp))
    Row(
      Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      for (b in group.blocks.take(MAX_BLOCKS_PER_LINE)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          Dot(if (b.type == BlockType.Run) StrideColors.Run else StrideColors.Walk)
          Text(formatClock(b.seconds.toLong()), style = StrideType.Caption, color = StrideColors.Ink, maxLines = 1)
        }
      }
      val more = group.blocks.size - MAX_BLOCKS_PER_LINE
      if (more > 0) Text("+$more", style = StrideType.Caption, color = StrideColors.Muted, maxLines = 1, overflow = TextOverflow.Clip)
    }
    Text(total, style = StrideType.Caption, color = StrideColors.Muted)
  }
}

/** A collapsed section: its title, a summary of its values, and a caret that turns when open. */
@Composable
private fun Disclosure(title: String, summary: String, open: Boolean, onToggle: () -> Unit) {
  val turn by animateFloatAsState(if (open) 180f else 0f, label = "caret")
  Row(
    Modifier.fillMaxWidth()
      .height(56.dp)
      .clickable(role = Role.Button, onClick = onToggle)
      .semantics { stateDescription = if (open) "expanded" else "collapsed" },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(title, style = StrideType.Label, color = StrideColors.Ink, modifier = Modifier.weight(1f))
    Text(summary, style = StrideType.Caption, color = StrideColors.Muted)
    GlyphIcon(Glyph.Chevron, StrideColors.Muted, 18.dp, Modifier.rotate(turn))
  }
}

private data class ToggleState(val on: Boolean, val field: ToggleField, val description: String)

@Composable
private fun StepRow(
  value: String,
  label: String,
  field: StepField,
  /** Descriptions of the - and + buttons. */
  names: Pair<String, String>,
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
      StepButton(Glyph.Minus, names.first, enabled, onClick = { onStep(field, -1) })
      StepButton(Glyph.Plus, names.second, enabled, onClick = { onStep(field, +1) })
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
  StrideTheme { SetupContent(WorkoutConfig(), SetupActions(), SetupNavigation(), warmUpOpenAtFirst = true) }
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
    SetupContent(WorkoutConfig(mode = PlanMode.Custom, customPlan = groups), SetupActions(), SetupNavigation())
  }
}
