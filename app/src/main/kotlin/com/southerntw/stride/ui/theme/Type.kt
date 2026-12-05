package com.southerntw.stride.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.southerntw.stride.R

val GeistMono =
  FontFamily(
    Font(R.font.geist_mono_regular, FontWeight.Normal),
    Font(R.font.geist_mono_medium, FontWeight.Medium),
  )

/** Text styles used by the Stride screens, taken from the design. */
object StrideType {
  /** The big countdown on the timer screen. */
  val Hero = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 104.sp, lineHeight = 112.sp, letterSpacing = (-3).sp)

  /** Total time on the setup screen. */
  val Total = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 72.sp, lineHeight = 80.sp, letterSpacing = (-2).sp)

  /** Total time in the block editor. */
  val EditorTotal = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 56.sp, lineHeight = 64.sp, letterSpacing = (-1.5).sp)

  val Value = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 26.sp)
  val Body = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp)
  val Caption = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
  val Phase = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
  /** Body weight medium, e.g. a group's loop count or a plan line. */
  val BodyStrong = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp)
  /** A disclosure row's title and the selected option of a segmented control. */
  val Label = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp)
  /** A group's loop count on setup, e.g. "3×". */
  val GroupLoops = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 22.sp)
  /** Minute marks under a strip. */
  val Tick = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 18.sp)
  /** Loop counts under the timer's group brackets. */
  val Bracket = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp)
  val Button = TextStyle(fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 20.sp)
}

private val base = Typography()

/** Material typography with Geist Mono everywhere, for any stock components. */
val Typography =
  Typography(
    displayLarge = base.displayLarge.copy(fontFamily = GeistMono),
    displayMedium = base.displayMedium.copy(fontFamily = GeistMono),
    displaySmall = base.displaySmall.copy(fontFamily = GeistMono),
    headlineLarge = base.headlineLarge.copy(fontFamily = GeistMono),
    headlineMedium = base.headlineMedium.copy(fontFamily = GeistMono),
    headlineSmall = base.headlineSmall.copy(fontFamily = GeistMono),
    titleLarge = base.titleLarge.copy(fontFamily = GeistMono),
    titleMedium = base.titleMedium.copy(fontFamily = GeistMono),
    titleSmall = base.titleSmall.copy(fontFamily = GeistMono),
    bodyLarge = base.bodyLarge.copy(fontFamily = GeistMono),
    bodyMedium = base.bodyMedium.copy(fontFamily = GeistMono),
    bodySmall = base.bodySmall.copy(fontFamily = GeistMono),
    labelLarge = base.labelLarge.copy(fontFamily = GeistMono),
    labelMedium = base.labelMedium.copy(fontFamily = GeistMono),
    labelSmall = base.labelSmall.copy(fontFamily = GeistMono),
  )
