package com.southerntw.stride.service

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Carries out buzz cues as short vibration pulses. Does nothing on phones without a vibrator. */
class Haptics(context: Context) {
  private val vibrator: Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
      context.getSystemService(Vibrator::class.java)
    }

  fun buzz(pulses: Int) {
    val v = vibrator?.takeIf { it.hasVibrator() } ?: return
    if (pulses <= 0) return
    // Off, on, off, on...: starts right away.
    val timings = LongArray(pulses * 2) { i -> if (i == 0) 0 else if (i % 2 == 1) PULSE_MS else GAP_MS }
    // Alarm usage, like a kitchen timer: the phone is usually on silent in a pocket while running.
    when {
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
        v.vibrate(
          VibrationEffect.createWaveform(timings, -1),
          VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
        )
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
        @Suppress("DEPRECATION")
        v.vibrate(
          VibrationEffect.createWaveform(timings, -1),
          AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
        )
      else -> @Suppress("DEPRECATION") v.vibrate(timings, -1)
    }
  }

  private companion object {
    const val PULSE_MS = 220L
    const val GAP_MS = 160L
  }
}
