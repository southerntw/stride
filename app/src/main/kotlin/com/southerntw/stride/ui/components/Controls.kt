package com.southerntw.stride.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.southerntw.stride.ui.theme.StrideColors

enum class Glyph { Minus, Plus, Pause, Play, Check, Back, Settings }

/** Line/fill icons drawn to match the design's 24-unit SVGs. */
@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp, modifier: Modifier = Modifier) {
  Canvas(modifier.size(size)) {
    val u = this.size.width / 24f
    val stroke = Stroke(width = 2 * u, cap = StrokeCap.Round)
    when (glyph) {
      Glyph.Minus -> drawLine(color, Offset(5 * u, 12 * u), Offset(19 * u, 12 * u), stroke.width, StrokeCap.Round)
      Glyph.Plus -> {
        drawLine(color, Offset(5 * u, 12 * u), Offset(19 * u, 12 * u), stroke.width, StrokeCap.Round)
        drawLine(color, Offset(12 * u, 5 * u), Offset(12 * u, 19 * u), stroke.width, StrokeCap.Round)
      }
      Glyph.Pause -> {
        drawRect(color, Offset(7 * u, 5 * u), Size(4 * u, 14 * u))
        drawRect(color, Offset(13 * u, 5 * u), Size(4 * u, 14 * u))
      }
      Glyph.Play -> {
        val path = Path().apply {
          moveTo(8 * u, 5 * u)
          lineTo(19 * u, 12 * u)
          lineTo(8 * u, 19 * u)
          close()
        }
        drawPath(path, color)
      }
      Glyph.Check -> {
        val path = Path().apply {
          moveTo(5 * u, 12.5f * u)
          lineTo(10 * u, 17.5f * u)
          lineTo(19 * u, 7 * u)
        }
        drawPath(path, color, style = stroke)
      }
      Glyph.Back -> {
        val path = Path().apply {
          moveTo(19 * u, 12 * u)
          lineTo(5 * u, 12 * u)
          moveTo(11 * u, 6 * u)
          lineTo(5 * u, 12 * u)
          lineTo(11 * u, 18 * u)
        }
        drawPath(path, color, style = Stroke(width = 2 * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
      }
      // Three sliders: a stroke per track segment, a short crossbar per knob.
      Glyph.Settings -> {
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
          drawLine(color, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), stroke.width, StrokeCap.Round)
        line(4f, 21f, 4f, 14f)
        line(4f, 10f, 4f, 3f)
        line(12f, 21f, 12f, 12f)
        line(12f, 8f, 12f, 3f)
        line(20f, 21f, 20f, 16f)
        line(20f, 12f, 20f, 3f)
        line(1f, 14f, 7f, 14f)
        line(9f, 8f, 15f, 8f)
        line(17f, 16f, 23f, 16f)
      }
    }
  }
}

/** The 44dp rounded -/+ button. [highlighted] fills it with ink, e.g. while a preview plays. */
@Composable
fun StepButton(
  glyph: Glyph,
  description: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val fill =
    when {
      highlighted -> StrideColors.Ink
      pressed -> StrideColors.StepPressed
      else -> StrideColors.StepFill
    }
  Box(
    modifier
      .size(44.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(fill)
      .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
      .semantics { contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    GlyphIcon(glyph, if (highlighted) StrideColors.OnInk else StrideColors.Ink, 18.dp)
  }
}

/** A bare 44dp icon button, as in the screen headers. */
@Composable
fun HeaderButton(glyph: Glyph, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
  Box(
    modifier
      .size(44.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(role = Role.Button, onClick = onClick)
      .semantics { contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    GlyphIcon(glyph, StrideColors.Ink, 22.dp)
  }
}

/** The design's outlined switch: 44x26 track, 16dp knob. */
@Composable
fun StrideSwitch(checked: Boolean, description: String, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
  // Knob sits 5dp from the outer edge (2dp border + 3dp gap), as in the CSS.
  val knobOffset by animateDpAsState(if (checked) 23.dp else 5.dp, label = "knobOffset")
  val track by animateColorAsState(if (checked) StrideColors.Ink else StrideColors.Background, label = "track")
  val border by animateColorAsState(if (checked) StrideColors.Ink else StrideColors.Off, label = "border")
  val knob by animateColorAsState(if (checked) StrideColors.OnInk else StrideColors.Off, label = "knobColor")
  Box(
    modifier
      .size(44.dp, 26.dp)
      .clip(RoundedCornerShape(13.dp))
      .background(track)
      .border(2.dp, border, RoundedCornerShape(13.dp))
      .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
      .semantics { contentDescription = description },
    contentAlignment = Alignment.CenterStart,
  ) {
    Box(Modifier.offset(x = knobOffset).size(16.dp).clip(CircleShape).background(knob))
  }
}

@Composable
fun Dot(color: Color, modifier: Modifier = Modifier) {
  Box(modifier.size(8.dp).clip(CircleShape).background(color))
}
