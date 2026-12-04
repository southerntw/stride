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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.southerntw.stride.ui.theme.StrideColors

enum class Glyph { Minus, Plus, Pause, Play, Check }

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
    }
  }
}

/** The 44dp rounded -/+ button. */
@Composable
fun StepButton(glyph: Glyph, description: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  Box(
    modifier
      .size(44.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(if (pressed) StrideColors.StepPressed else StrideColors.StepFill)
      .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
      .semantics { contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    GlyphIcon(glyph, StrideColors.Ink, 18.dp)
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
