package com.southerntw.stride.ui.timer

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.workout.SegmentType

/** How far each limb swings, in degrees (bob in viewBox units). */
private data class Gait(val swing: Float, val knee: Float, val arm: Float, val elbow: Float, val bob: Float, val lean: Float)

private val RunGait = Gait(swing = 40f, knee = 85f, arm = 38f, elbow = 85f, bob = 3f, lean = 9f)
private val WalkGait = Gait(swing = 24f, knee = 32f, arm = 20f, elbow = 15f, bob = 1.2f, lean = 2f)
private val StillGait = Gait(swing = 0f, knee = 0f, arm = 0f, elbow = 8f, bob = 0f, lean = 0f)

/**
 * A stick figure that runs in run segments and walks otherwise. One stride (two steps) lasts
 * 120 / [cadence] seconds. It stands still when [moving] is false, when the workout is over
 * ([type] null), and when the system's animations are turned off.
 */
@Composable
fun RunnerFigure(type: SegmentType?, cadence: Int?, moving: Boolean, description: String, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val animationsOff = remember {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
  }
  val gait =
    when (type) {
      null -> StillGait
      SegmentType.Run -> RunGait
      else -> WalkGait
    }
  val strideSeconds = 120f / (cadence ?: 105).coerceAtLeast(1)
  var phase by remember { mutableFloatStateOf(0f) }
  val animating = moving && type != null && !animationsOff
  LaunchedEffect(animating, strideSeconds) {
    if (!animating) return@LaunchedEffect
    var last = -1L
    while (true) {
      withFrameNanos { now ->
        if (last >= 0) phase = (phase + (now - last) / 1e9f / strideSeconds) % 1f
        last = now
      }
    }
  }

  Canvas(modifier.semantics { contentDescription = description }) {
    scale(size.width / 120f, size.height / 112f, pivot = Offset.Zero) { drawFigure(gait, if (type == null) 0f else phase) }
  }
}

private fun DrawScope.drawFigure(g: Gait, t: Float) {
  val far = (t + 0.5f) % 1f
  fun line(color: Color, x1: Float, y1: Float, x2: Float, y2: Float, width: Float = 5f) =
    drawLine(color, Offset(x1, y1), Offset(x2, y2), width, StrokeCap.Round)

  fun leg(color: Color, at: Float) =
    rotate(thighAngle(g, at), Offset(60f, 62f)) {
      line(color, 60f, 62f, 60f, 84f)
      rotate(shinAngle(g, at), Offset(60f, 84f)) { line(color, 60f, 84f, 60f, 106f) }
    }

  fun arm(color: Color, at: Float) =
    rotate(armAngle(g, at), Offset(60f, 35f)) {
      line(color, 60f, 35f, 60f, 51f)
      rotate(-g.elbow, Offset(60f, 51f)) { line(color, 60f, 51f, 60f, 65f) }
    }

  line(StrideColors.Divider, 28f, 110f, 92f, 110f, width = 3f)
  translate(top = bobOffset(g, t)) {
    rotate(g.lean, Offset(60f, 62f)) {
      arm(StrideColors.FigureFar, far)
      leg(StrideColors.FigureFar, far)
      line(StrideColors.Ink, 60f, 62f, 60f, 32f)
      drawCircle(StrideColors.Ink, 9.5f, Offset(60f, 17f))
      leg(StrideColors.Ink, t)
      arm(StrideColors.Ink, t)
    }
  }
}

private fun thighAngle(g: Gait, t: Float) = keyframes(t, 0f to -g.swing, 0.5f to g.swing, 1f to -g.swing)

private fun shinAngle(g: Gait, t: Float) =
  keyframes(t, 0f to g.knee * 0.15f, 0.25f to g.knee * 0.05f, 0.5f to g.knee * 0.4f, 0.72f to g.knee, 1f to g.knee * 0.15f)

private fun armAngle(g: Gait, t: Float) = keyframes(t, 0f to g.arm, 0.5f to -g.arm, 1f to g.arm)

private fun bobOffset(g: Gait, t: Float) = keyframes(t, 0f to 0f, 0.25f to -g.bob, 0.5f to 0f, 0.75f to -g.bob, 1f to 0f)

/** CSS's ease-in-out, applied between each pair of keyframes as a CSS animation does. */
private val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

private fun keyframes(t: Float, vararg stops: Pair<Float, Float>): Float {
  for (i in 0 until stops.size - 1) {
    val (t0, v0) = stops[i]
    val (t1, v1) = stops[i + 1]
    if (t <= t1) return v0 + (v1 - v0) * EaseInOut.transform(((t - t0) / (t1 - t0)).coerceIn(0f, 1f))
  }
  return stops.last().second
}
