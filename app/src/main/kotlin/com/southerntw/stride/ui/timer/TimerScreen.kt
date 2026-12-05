package com.southerntw.stride.ui.timer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.southerntw.stride.ui.components.Dot
import com.southerntw.stride.ui.components.Glyph
import com.southerntw.stride.ui.components.GlyphIcon
import com.southerntw.stride.ui.components.SessionStrip
import com.southerntw.stride.ui.components.segmentColor
import com.southerntw.stride.ui.components.stripSegments
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.theme.StrideType
import com.southerntw.stride.workout.ActiveWorkout
import com.southerntw.stride.workout.Block
import com.southerntw.stride.workout.BlockGroup
import com.southerntw.stride.workout.BlockType
import com.southerntw.stride.workout.PlanMode
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutDisplay
import com.southerntw.stride.workout.WorkoutPlan
import com.southerntw.stride.workout.display
import com.southerntw.stride.workout.formatClock

/** Callbacks from the timer to the workout service. */
class TimerActions(
  val onPause: () -> Unit = {},
  val onResume: () -> Unit = {},
  val onSkip: () -> Unit = {},
  val onStop: () -> Unit = {},
)

@Composable
fun TimerScreen(workout: ActiveWorkout, movingFigure: Boolean, actions: TimerActions, modifier: Modifier = Modifier) {
  TimerContent(workout, workout.display(), movingFigure, actions, modifier)
}

@Composable
internal fun TimerContent(
  workout: ActiveWorkout,
  d: WorkoutDisplay,
  movingFigure: Boolean,
  actions: TimerActions,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier
      .fillMaxSize()
      .background(StrideColors.Background)
      .safeDrawingPadding()
      .padding(horizontal = 24.dp, vertical = 36.dp)
  ) {
    Spacer(Modifier.weight(1f))

    Row(
      Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
      Dot(d.phase?.let(::segmentColor) ?: StrideColors.Off)
      Text(if (d.isPaused) "${d.phaseLabel} · paused" else d.phaseLabel, style = StrideType.Phase, color = StrideColors.Muted)
    }
    if (movingFigure) {
      RunnerFigure(
        type = d.phase,
        cadence = d.cadence,
        moving = !d.isPaused,
        description = if (d.isPaused) "Paused, ${d.phaseLabel}" else d.phaseLabel,
        modifier = Modifier.padding(top = 14.dp).size(120.dp, 112.dp).align(Alignment.CenterHorizontally),
      )
    }

    BasicText(
      text = d.time,
      style = StrideType.Hero.copy(color = StrideColors.Ink, textAlign = TextAlign.Center),
      maxLines = 1,
      autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = StrideType.Hero.fontSize),
      modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
    Text(
      "next: ${d.next}",
      style = StrideType.Caption,
      color = StrideColors.Muted,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth(),
    )

    Row(Modifier.padding(top = 36.dp).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Stat(d.elapsed, "elapsed", Modifier.weight(1f))
      Stat(d.remaining, "remaining", Modifier.weight(1f))
      Stat(d.spm, "metronome", Modifier.weight(1f))
    }

    Spacer(Modifier.weight(1f))

    Column(verticalArrangement = Arrangement.spacedBy(36.dp)) {
      Column {
        ProgressStrip(workout, d)
        Text(
          d.loopText,
          style = StrideType.Caption,
          color = StrideColors.Muted,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
      }

      Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextAction("stop", actions.onStop)
        if (d.isPaused) RoundButton(Glyph.Play, "Resume", actions.onResume) else RoundButton(Glyph.Pause, "Pause", actions.onPause)
        TextAction("skip", actions.onSkip)
      }
    }
  }
}

/** The whole workout with a marker at now, and a bracket under each group with its loop count. */
@Composable
private fun ProgressStrip(workout: ActiveWorkout, d: WorkoutDisplay) {
  val plan = workout.plan
  val total = plan.totalMs.toFloat().coerceAtLeast(1f)
  val now = workout.positionMs.coerceIn(0, plan.totalMs)
  Box(
    Modifier.fillMaxWidth().height(40.dp).semantics {
      contentDescription = "Session progress, ${d.elapsed} of ${formatClock(plan.totalMs / 1000)}"
    }
  ) {
    SessionStrip(
      plan.stripSegments(),
      corner = 6.dp,
      modifier = Modifier.matchParentSize(),
      cutAtSeconds = now / 1000.0,
      aheadAlpha = 0.3f,
    )
    Canvas(Modifier.matchParentSize()) {
      val x = size.width * now / total
      val ring = 2.dp.toPx()
      val w = 3.dp.toPx()
      val over = 7.dp.toPx()
      drawRoundRect(
        StrideColors.Background,
        Offset(x - w / 2 - ring, -over - ring),
        Size(w + 2 * ring, size.height + 2 * (over + ring)),
        CornerRadius(2.dp.toPx() + ring),
      )
      drawRoundRect(StrideColors.Ink, Offset(x - w / 2, -over), Size(w, size.height + 2 * over), CornerRadius(2.dp.toPx()))
    }
  }

  BoxWithConstraints(Modifier.padding(top = 10.dp).fillMaxWidth().height(30.dp).clearAndSetSemantics {}) {
    val width = maxWidth
    plan.groups.forEachIndexed { gi, span ->
      val color = if (d.group == gi) StrideColors.Ink else StrideColors.BracketIdle
      val share = (span.endMs - span.startMs) / total
      val left = width * (span.startMs / total)
      val w = (width * share - 2.dp).coerceAtLeast(0.dp)
      Canvas(Modifier.offset(x = left).size(w, 7.dp)) {
        val stroke = 2.dp.toPx()
        val r = 5.dp.toPx()
        val half = stroke / 2
        val path = Path().apply {
          moveTo(half, 0f)
          lineTo(half, size.height - r)
          quadraticTo(half, size.height - half, r, size.height - half)
          lineTo(size.width - r, size.height - half)
          quadraticTo(size.width - half, size.height - half, size.width - half, size.height - r)
          lineTo(size.width - half, 0f)
        }
        drawPath(path, color, style = Stroke(stroke))
      }
      if (share >= 0.08f) {
        Text(
          "${span.loops}×",
          style = StrideType.Bracket,
          color = color,
          textAlign = TextAlign.Center,
          maxLines = 1,
          modifier = Modifier.offset(x = left, y = 11.dp).width(w),
        )
      }
    }
  }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
  Column(modifier) {
    Text(value, style = StrideType.Value, color = StrideColors.Ink, maxLines = 1)
    Text(label, style = StrideType.Caption, color = StrideColors.Muted)
  }
}

@Composable
private fun RoundButton(glyph: Glyph, description: String, onClick: () -> Unit) {
  Box(
    Modifier
      .size(72.dp)
      .clip(CircleShape)
      .background(StrideColors.Ink)
      .clickable(role = Role.Button, onClick = onClick)
      .semantics { contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    GlyphIcon(glyph, StrideColors.OnInk, 28.dp)
  }
}

@Composable
private fun TextAction(label: String, onClick: () -> Unit) {
  Box(
    Modifier.size(72.dp, 44.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(label, style = StrideType.Phase, color = StrideColors.Ink)
  }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun TimerPreview() {
  val groups =
    listOf(
      BlockGroup(1, 3, listOf(Block(2, BlockType.Run, 90), Block(3, BlockType.Walk, 90))),
      BlockGroup(4, 2, listOf(Block(5, BlockType.Run, 180), Block(6, BlockType.Walk, 180))),
    )
  val plan = WorkoutPlan.from(WorkoutConfig(mode = PlanMode.Custom, customPlan = groups))
  val workout = ActiveWorkout(plan, positionMs = 525_000L, isPaused = false, isFinished = false)
  StrideTheme { TimerContent(workout, workout.display(), movingFigure = true, actions = TimerActions()) }
}
