package com.southerntw.stride.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.southerntw.stride.ui.components.Dot
import com.southerntw.stride.ui.components.Glyph
import com.southerntw.stride.ui.components.GlyphIcon
import com.southerntw.stride.ui.components.PrimaryButton
import com.southerntw.stride.ui.components.ScreenHeader
import com.southerntw.stride.ui.components.SessionStrip
import com.southerntw.stride.ui.components.SoftButton
import com.southerntw.stride.ui.components.StripTicks
import com.southerntw.stride.ui.components.stripSegments
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.theme.StrideType
import com.southerntw.stride.workout.RecordSummary
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutRecord
import com.southerntw.stride.workout.formatClock

/** Callbacks from the session screen. */
class SessionActions(
  val onBack: () -> Unit = {},
  /** "done" after a run, "run this again" from history. */
  val onPrimary: () -> Unit = {},
  /** Discards or deletes the record. */
  val onRemove: () -> Unit = {},
  val onToggleMark: () -> Unit = {},
)

/**
 * A past workout opened from history, or the summary right after one ([justFinished]): then there
 * is no back arrow, the main button is "done" and the record can be discarded.
 */
@Composable
fun SessionScreen(
  record: WorkoutRecord,
  title: String,
  justFinished: Boolean,
  /** Whether history keeps the record; if not, it can't be marked or discarded. */
  kept: Boolean,
  actions: SessionActions,
  modifier: Modifier = Modifier,
) {
  val s = remember(record) { RecordSummary(record) }
  val total = s.plan.totalMs / 1000.0
  Column(modifier.fillMaxSize().background(StrideColors.Background).safeDrawingPadding()) {
    ScreenHeader(title, onBack = if (justFinished) null else actions.onBack, backDescription = "Back to history")

    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 8.dp)) {
      Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(s.time, style = StrideType.Total, color = StrideColors.Ink)
        Text(s.status, style = StrideType.Caption, color = StrideColors.Muted, textAlign = TextAlign.Center)
      }

      SessionStrip(
        s.plan.stripSegments(),
        corner = 6.dp,
        cutAtSeconds = s.doneSeconds.toDouble(),
        aheadAlpha = 0.22f,
        modifier =
          Modifier.padding(top = 28.dp).fillMaxWidth().height(40.dp).semantics {
            contentDescription = "Workout, ${s.time} of ${formatClock(total.toLong())} done"
          },
      )
      StripTicks(total, Modifier.padding(top = 4.dp))
      Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Legend(StrideColors.Run, "run")
        Legend(StrideColors.Walk, "walk")
        Legend(StrideColors.Rest, "warm-up, cool-down")
      }

      Row(Modifier.padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Stat(formatClock(s.runSeconds), "run", Modifier.weight(1f))
        Stat(formatClock(s.walkSeconds), "walk", Modifier.weight(1f))
        Stat(s.loopsText, "loops", Modifier.weight(1f))
      }

      Box(Modifier.padding(top = 20.dp, bottom = 8.dp).fillMaxWidth().height(1.dp).background(StrideColors.Divider))
      Text("plan", style = StrideType.Caption, color = StrideColors.Muted)
      for (line in s.planLines) {
        Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          Text(line.big, style = StrideType.BodyStrong, color = StrideColors.Ink, modifier = Modifier.width(96.dp))
          Text(line.label, style = StrideType.Caption, color = StrideColors.Muted)
        }
      }
    }

    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (record.stoppedEarly && kept) {
        val marked = record.markedComplete
        SoftButton(
          onClick = actions.onToggleMark,
          height = 48.dp,
          corner = 14.dp,
          modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (marked) "on" else "off" },
        ) {
          GlyphIcon(Glyph.Check, StrideColors.Ink, 18.dp, Modifier.alpha(if (marked) 1f else 0.35f))
          Text(if (marked) "marked complete, undo" else "mark as complete", style = StrideType.Phase, color = StrideColors.Ink)
        }
      }
      PrimaryButton(if (justFinished) "done" else "run this again", onClick = actions.onPrimary)
      Box(
        Modifier.fillMaxWidth()
          .height(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .then(if (kept) Modifier.clickable(role = Role.Button, onClick = actions.onRemove) else Modifier),
        contentAlignment = Alignment.Center,
      ) {
        val label =
          when {
            !kept -> "not kept in history"
            justFinished -> "discard session"
            else -> "delete session"
          }
        Text(label, style = StrideType.Caption, color = StrideColors.Muted)
      }
    }
  }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Dot(color)
    Text(label, style = StrideType.Caption, color = StrideColors.Muted)
  }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
  Column(modifier) {
    Text(value, style = StrideType.Value, color = StrideColors.Ink, maxLines = 1)
    Text(label, style = StrideType.Caption, color = StrideColors.Muted)
  }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun SessionStoppedPreview() {
  StrideTheme {
    SessionScreen(
      WorkoutRecord(1, 1, WorkoutConfig(), stoppedAtSeconds = 850),
      title = "tue 1 dec, 18:05",
      justFinished = false,
      kept = true,
      actions = SessionActions(),
    )
  }
}
