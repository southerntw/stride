package com.southerntw.stride.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideType
import com.southerntw.stride.workout.SegmentType
import com.southerntw.stride.workout.WorkoutPlan

/** One segment of the strip; its width is proportional to [seconds]. */
data class StripSegment(val seconds: Double, val color: Color, val alpha: Float = 1f)

fun segmentColor(type: SegmentType): Color =
  when (type) {
    SegmentType.Run -> StrideColors.Run
    SegmentType.Walk -> StrideColors.Walk
    SegmentType.WarmUp, SegmentType.CoolDown -> StrideColors.Rest
  }

/** Every segment of the plan, every loop laid out. */
fun WorkoutPlan.stripSegments(): List<StripSegment> =
  segments.map { StripSegment(it.durationMs / 1000.0, segmentColor(it.type)) }

/**
 * The whole workout as one bar. Segments are separated by a 2dp gap, dropping to 1dp and then none
 * as the shortest segment gets narrow. Past [cutAtSeconds], segments are drawn at [aheadAlpha].
 * Size it with [modifier]; it draws nothing for semantics, so give the caller's node a description.
 */
@Composable
fun SessionStrip(
  segments: List<StripSegment>,
  corner: Dp,
  modifier: Modifier = Modifier,
  cutAtSeconds: Double? = null,
  aheadAlpha: Float = 1f,
) {
  Canvas(modifier.clip(RoundedCornerShape(corner))) {
    val total = segments.sumOf { it.seconds }
    if (total <= 0) return@Canvas
    val perSecond = size.width / total
    val shortest = (segments.minOf { it.seconds } * perSecond).toFloat()
    val gap =
      when {
        shortest >= 7.dp.toPx() -> 2.dp.toPx()
        shortest >= 4.dp.toPx() -> 1.dp.toPx()
        else -> 0f
      }
    var start = 0.0
    segments.forEachIndexed { i, seg ->
      val x = (start * perSecond).toFloat()
      val w = (seg.seconds * perSecond).toFloat() - if (i == segments.lastIndex) 0f else gap
      val into = cutAtSeconds?.let { ((it - start) * perSecond).toFloat().coerceIn(0f, w) } ?: w
      if (into > 0f) drawRect(seg.color, Offset(x, 0f), Size(into, size.height), alpha = seg.alpha)
      if (into < w) drawRect(seg.color, Offset(x + into, 0f), Size(w - into, size.height), alpha = seg.alpha * aheadAlpha)
      start += seg.seconds
    }
  }
}

/** Minute marks under a strip of [totalSeconds]: about six of them, at a round step. */
@Composable
fun StripTicks(totalSeconds: Double, modifier: Modifier = Modifier) {
  if (totalSeconds <= 0) return
  val step = listOf(60, 120, 300, 600, 900, 1800, 3600, 7200).firstOrNull { totalSeconds / it <= 6 } ?: 14400
  BoxWithConstraints(modifier.fillMaxWidth().height(18.dp).clearAndSetSemantics {}) {
    var at = 0
    while (at < totalSeconds * 0.93) {
      val label = if (at == 0) "0" else "${at / 60}m"
      Box(
        Modifier.offset(x = maxWidth * (at / totalSeconds).toFloat()).drawBehind {
          drawLine(StrideColors.TickLine, Offset(0.5f, 0f), Offset(0.5f, size.height), 1.dp.toPx())
        }
      ) {
        Text(label, style = StrideType.Tick, color = StrideColors.Muted, modifier = Modifier.padding(start = 4.dp))
      }
      at += step
    }
  }
}
