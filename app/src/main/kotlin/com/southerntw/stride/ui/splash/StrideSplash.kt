package com.southerntw.stride.ui.splash

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.southerntw.stride.R
import com.southerntw.stride.ui.theme.StrideColors
import kotlinx.coroutines.delay

/** Width and height of the logo, in dp; the wordmark image and the pills share its 1428 x 249 grid. */
private const val LOGO_WIDTH = 220f
private const val LOGO_HEIGHT = 38f
private const val GRID_WIDTH = 1428f

/** The wordmark is the part of the logo image right of the mark. */
private const val WORD_START = 0.29f

/** Offset that centres the mark (x 6..339 of the grid) on screen before it slides left. */
private const val MARK_CENTRING = 83f

private const val TOTAL_MS = 1100
private const val HOLD_MS = 150L

private val MarkColor = Color(0xFF1E1D21)
private val Ease = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f)

/**
 * The opening animation: the mark's two pills step in at the centre, one after the other, then
 * the mark slides left as the wordmark unrolls from behind it. About 1.1 s, then [onFinished].
 * With the system's animations off it shows the finished logo and moves on.
 */
@Composable
fun StrideSplash(onFinished: () -> Unit, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val animationsOff = remember {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
  }
  val clock = remember { Animatable(if (animationsOff) TOTAL_MS.toFloat() else 0f) }
  val finished by rememberUpdatedState(onFinished)
  LaunchedEffect(Unit) {
    clock.animateTo(TOTAL_MS.toFloat(), tween(TOTAL_MS, easing = LinearEasing))
    delay(if (animationsOff) 400L else HOLD_MS)
    finished()
  }

  Box(modifier.fillMaxSize().background(StrideColors.Background), contentAlignment = Alignment.Center) {
    SplashLogo(timeMs = clock.value)
  }
}

/** The logo as it stands [timeMs] into the animation. */
@Composable
internal fun SplashLogo(timeMs: Float, modifier: Modifier = Modifier) {
  // 0..1 progress of a step that starts at [start] ms and lasts [length] ms, eased.
  fun step(start: Float, length: Float) = Ease.transform(((timeMs - start) / length).coerceIn(0f, 1f))
  val slide = step(620f, 480f)

  Box(
    modifier
      .size(LOGO_WIDTH.dp, LOGO_HEIGHT.dp)
      .graphicsLayer { translationX = (1 - slide) * MARK_CENTRING.dp.toPx() }
      .semantics { contentDescription = "Stride" }
  ) {
    // The wordmark unrolls from behind the mark: its right edge sweeps from the mark to the end.
    Image(
      painter = painterResource(R.drawable.stride_wordmark),
      contentDescription = null,
      modifier =
        Modifier.matchParentSize().drawWithContent {
          val left = size.width * WORD_START
          val right = left + (size.width - left) * slide
          clipRect(left = left, right = right) { this@drawWithContent.drawContent() }
        },
    )
    Canvas(Modifier.matchParentSize()) {
      val unit = size.width / GRID_WIDTH
      fun pill(x: Float, y: Float, w: Float, h: Float, progress: Float) {
        if (progress <= 0f) return
        val shift = (1 - progress) * -160f
        drawRoundRect(
          MarkColor,
          topLeft = Offset((x + shift) * unit, y * unit),
          size = Size(w * unit, h * unit),
          cornerRadius = CornerRadius(h / 2 * unit),
          alpha = progress,
        )
      }
      pill(6f, 152f, 189f, 88f, step(0f, 360f))
      pill(150f, 58f, 189f, 87f, step(200f, 360f))
    }
  }
}

@Preview(widthDp = 412, heightDp = 300)
@Composable
private fun SplashMidwayPreview() {
  Box(Modifier.fillMaxSize().background(StrideColors.Background), contentAlignment = Alignment.Center) {
    SplashLogo(timeMs = 800f)
  }
}

@Preview(widthDp = 412, heightDp = 300)
@Composable
private fun SplashEndPreview() {
  Box(Modifier.fillMaxSize().background(StrideColors.Background), contentAlignment = Alignment.Center) {
    SplashLogo(timeMs = TOTAL_MS.toFloat())
  }
}
