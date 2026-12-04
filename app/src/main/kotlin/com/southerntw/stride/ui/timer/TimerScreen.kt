package com.southerntw.stride.ui.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.southerntw.stride.ui.components.Dot
import com.southerntw.stride.ui.components.Glyph
import com.southerntw.stride.ui.components.GlyphIcon
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.theme.StrideType
import com.southerntw.stride.workout.ActiveWorkout
import com.southerntw.stride.workout.LoopMark
import com.southerntw.stride.workout.SegmentType
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutDisplay
import com.southerntw.stride.workout.WorkoutPlan
import com.southerntw.stride.workout.display

@Composable
fun TimerScreen(
  workout: ActiveWorkout,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onSkip: () -> Unit,
  onStop: () -> Unit,
  modifier: Modifier = Modifier,
) {
  TimerContent(workout.display(), onPause, onResume, onSkip, onStop, modifier)
}

@Composable
internal fun TimerContent(
  d: WorkoutDisplay,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onSkip: () -> Unit,
  onStop: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier
      .fillMaxSize()
      .background(StrideColors.Background)
      .safeDrawingPadding()
      .padding(start = 40.dp, end = 40.dp, top = 56.dp, bottom = 36.dp)
  ) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Dot(phaseColor(d.phase))
        Text(if (d.isPaused) "${d.phaseLabel} · paused" else d.phaseLabel, style = StrideType.Phase, color = StrideColors.Muted)
      }
      BasicText(
        text = d.time,
        style = StrideType.Hero.copy(color = StrideColors.Ink, textAlign = TextAlign.Center),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = StrideType.Hero.fontSize),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
      )
      Text("next: ${d.next}", style = StrideType.Caption, color = StrideColors.Muted)
    }

    Column(Modifier.padding(top = 48.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
      Stat(d.elapsed, "elapsed")
      Stat(d.remaining, "remaining")
      Stat(d.spm, "metronome, spm")
    }

    Spacer(Modifier.weight(1f))

    Column(verticalArrangement = Arrangement.spacedBy(40.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LoopMarks(d.loopMarks)
        Text(
          d.loopText,
          style = StrideType.Caption,
          color = StrideColors.Muted,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        if (d.isFinished) {
          Spacer(Modifier.width(72.dp))
          RoundButton(Glyph.Check, "Done", onStop)
          Spacer(Modifier.width(72.dp))
        } else {
          TextAction("stop", onStop)
          if (d.isPaused) RoundButton(Glyph.Play, "Resume", onResume) else RoundButton(Glyph.Pause, "Pause", onPause)
          TextAction("skip", onSkip)
        }
      }
    }
  }
}

private fun phaseColor(phase: SegmentType?): Color =
  when (phase) {
    SegmentType.Run -> StrideColors.Run
    SegmentType.Walk -> StrideColors.Walk
    else -> StrideColors.Off
  }

@Composable
private fun Stat(value: String, label: String) {
  Column {
    Text(value, style = StrideType.Value, color = StrideColors.Ink)
    Text(label, style = StrideType.Caption, color = StrideColors.Muted)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoopMarks(marks: List<LoopMark>) {
  if (marks.size <= 10) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      marks.forEach { LoopBox(it, 24.dp) }
    }
  } else {
    val size = if (marks.size <= 30) 16.dp else 10.dp
    FlowRow(
      Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      marks.forEach { LoopBox(it, size) }
    }
  }
}

@Composable
private fun LoopBox(mark: LoopMark, size: Dp) {
  val (fill, edge) =
    when (mark) {
      LoopMark.Done -> StrideColors.Ink to StrideColors.Ink
      LoopMark.Current -> StrideColors.Background to StrideColors.Ink
      LoopMark.Ahead -> StrideColors.Divider to StrideColors.Divider
    }
  val shape = RoundedCornerShape(size / 4)
  Box(Modifier.size(size).clip(shape).background(fill).border(2.dp, edge, shape))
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
  val plan = WorkoutPlan.from(WorkoutConfig())
  StrideTheme {
    TimerContent(
      ActiveWorkout(plan, positionMs = 9 * 60_000L + 18_000L, isPaused = false, isFinished = false).display(),
      onPause = {},
      onResume = {},
      onSkip = {},
      onStop = {},
    )
  }
}
