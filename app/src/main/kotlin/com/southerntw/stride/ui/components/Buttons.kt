package com.southerntw.stride.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideType

/** The full-width ink button at the foot of a screen: start, done, run this again. */
@Composable
fun PrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
    Text(label, style = StrideType.Button, color = StrideColors.OnInk, textAlign = TextAlign.Center)
  }
}

/** A filled grey button, as the step buttons but with a label. */
@Composable
fun SoftButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  height: Dp = 44.dp,
  corner: Dp = 12.dp,
  role: Role = Role.Button,
  content: @Composable RowScope.() -> Unit,
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  Row(
    modifier
      .height(height)
      .clip(RoundedCornerShape(corner))
      .background(if (pressed) StrideColors.StepPressed else StrideColors.StepFill)
      .clickable(interactionSource = interaction, indication = null, role = role, onClick = onClick),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    content = content,
  )
}

/** A bare 44dp-tall text or icon button, as in the block editor's toolbars. */
@Composable
fun ToolButton(onClick: () -> Unit, label: String? = null, glyph: Glyph? = null, description: String? = null) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  Box(
    Modifier
      .height(44.dp)
      .then(if (label == null) Modifier.width(44.dp) else Modifier)
      .clip(RoundedCornerShape(10.dp))
      .background(if (pressed) StrideColors.StepFill else StrideColors.Background.copy(alpha = 0f))
      .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
      .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
      .padding(horizontal = if (label != null) 10.dp else 0.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (label != null) Text(label, style = StrideType.Caption, color = StrideColors.Ink)
    if (glyph != null) GlyphIcon(glyph, StrideColors.Ink, 18.dp)
  }
}

/** A screen title between a back button (if any) and an empty slot of the same width. */
@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)?, backDescription: String = "Back to setup") {
  Row(
    Modifier.fillMaxWidth().height(56.dp).padding(start = 14.dp, end = 14.dp, top = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    if (onBack != null) HeaderButton(Glyph.Back, backDescription, onClick = onBack) else Spacer(Modifier.width(44.dp))
    Text(title, style = StrideType.Phase, color = StrideColors.Muted, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.width(44.dp))
  }
}
