package com.southerntw.stride.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.southerntw.stride.ui.components.ScreenHeader
import com.southerntw.stride.ui.components.SessionStrip
import com.southerntw.stride.ui.components.stripSegments
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.theme.StrideType
import com.southerntw.stride.workout.History
import com.southerntw.stride.workout.HistoryItem
import com.southerntw.stride.workout.HistoryWeek
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutRecord
import com.southerntw.stride.workout.simpleGroups
import java.time.Instant
import java.time.ZoneId

@Composable
fun HistoryScreen(records: List<WorkoutRecord>, onBack: () -> Unit, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
  val weeks = remember(records) { History.weeks(records, Instant.now(), ZoneId.systemDefault()) }
  HistoryContent(weeks, onBack, onOpen, modifier)
}

@Composable
internal fun HistoryContent(weeks: List<HistoryWeek>, onBack: () -> Unit, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
  Column(modifier.fillMaxSize().background(StrideColors.Background).safeDrawingPadding()) {
    ScreenHeader("history", onBack = onBack)
    if (weeks.isEmpty()) {
      Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text("no sessions yet", style = StrideType.Caption, color = StrideColors.Muted)
      }
      return@Column
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)) {
      for (week in weeks) {
        item(key = "w${week.title}") { WeekHeader(week) }
        items(week.items, key = { it.summary.record.id }) { item -> SessionRow(item, onOpen) }
      }
    }
  }
}

@Composable
private fun WeekHeader(week: HistoryWeek) {
  Row(
    Modifier.fillMaxWidth()
      .height(36.dp)
      .drawBehind { drawLine(StrideColors.Divider, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
      .padding(bottom = 4.dp)
      .semantics(mergeDescendants = true) { heading() },
    verticalAlignment = Alignment.Bottom,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(week.title, style = StrideType.Caption, color = StrideColors.Muted)
    Text(week.meta, style = StrideType.Caption, color = StrideColors.Muted)
  }
  Box(Modifier.height(6.dp))
}

@Composable
private fun SessionRow(item: HistoryItem, onOpen: (Long) -> Unit) {
  val s = item.summary
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  Column(
    Modifier
      // Overhangs the list by 12dp a side so the pressed background has room.
      .layout { measurable, constraints ->
        val extra = 24.dp.roundToPx()
        val p = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + extra, maxWidth = constraints.maxWidth + extra))
        layout(constraints.maxWidth, p.height) { p.place(-extra / 2, 0) }
      }
      .clip(RoundedCornerShape(14.dp))
      .background(if (pressed) StrideColors.RowPressed else StrideColors.Background)
      .clickable(interactionSource = interaction, indication = null, role = Role.Button) { onOpen(s.record.id) }
      .clearAndSetSemantics { contentDescription = "${item.day}, ${s.time}, ${s.description}" }
      .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 14.dp)
  ) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
      Text(s.time, style = StrideType.Value, color = StrideColors.Ink)
      Text(item.day, style = StrideType.Caption, color = StrideColors.Muted)
    }
    Text(s.description, style = StrideType.Caption, color = StrideColors.Muted)
    SessionStrip(
      s.plan.stripSegments(),
      corner = 3.dp,
      cutAtSeconds = s.doneSeconds.toDouble(),
      aheadAlpha = 0.22f,
      modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(10.dp),
    )
  }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun HistoryPreview() {
  val day = 86_400_000L
  val now = 1_764_900_000_000L // fri 5 dec 2025
  val records =
    listOf(
      WorkoutRecord(1, now - 3_600_000, WorkoutConfig()),
      WorkoutRecord(2, now - 2 * day, WorkoutConfig(simplePlan = simpleGroups(90, 90, 3).single())),
      WorkoutRecord(3, now - 4 * day, WorkoutConfig(), stoppedAtSeconds = 850),
      WorkoutRecord(4, now - 7 * day, WorkoutConfig()),
      WorkoutRecord(5, now - 9 * day, WorkoutConfig(simplePlan = simpleGroups(60, 90, 8).single(), coolDownEnabled = false)),
    )
  StrideTheme { HistoryContent(History.weeks(records, Instant.ofEpochMilli(now), ZoneId.of("UTC")), onBack = {}, onOpen = {}) }
}
