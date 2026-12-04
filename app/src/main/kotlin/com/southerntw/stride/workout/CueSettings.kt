package com.southerntw.stride.workout

/**
 * How cues reach the runner: how loud the metronome is, whether and how the narrator speaks, and
 * whether segment changes buzz. Set on the settings screen; applies from the next workout run.
 */
data class CueSettings(
  /** Metronome loudness in percent, 0..100, in steps of [VOLUME_STEP]. */
  val metronomeVolume: Int = 100,
  val narratorEnabled: Boolean = true,
  /** Name of the chosen narrator voice; null follows the phone's default voice. */
  val voice: String? = null,
  /** Hides voices that need a connection; a chosen one then falls back to the default. */
  val offlineVoicesOnly: Boolean = true,
  /** Narrator speed in percent of normal, [SPEECH_RATE_MIN]..[SPEECH_RATE_MAX]. */
  val speechRate: Int = 100,
  /** Carry out [Cue.Buzz] cues as vibration. */
  val vibrate: Boolean = false,
) {
  companion object {
    const val VOLUME_STEP = 5
    const val SPEECH_RATE_STEP = 25
    const val SPEECH_RATE_MIN = 50
    const val SPEECH_RATE_MAX = 200
  }
}

/** Sets the metronome volume, snapped to the nearest step and clamped to 0..100. */
fun CueSettings.withMetronomeVolume(percent: Int): CueSettings {
  val step = CueSettings.VOLUME_STEP
  val snapped = (percent.coerceIn(0, 100) + step / 2) / step * step
  return copy(metronomeVolume = snapped)
}

/** Moves the speech rate one step in [direction] (+1 or -1), clamped to its bounds. */
fun CueSettings.steppedSpeechRate(direction: Int): CueSettings =
  copy(
    speechRate =
      (speechRate + direction * CueSettings.SPEECH_RATE_STEP).coerceIn(
        CueSettings.SPEECH_RATE_MIN,
        CueSettings.SPEECH_RATE_MAX,
      )
  )

/** "1×", "1.25×", "0.5×". */
fun formatSpeechRate(percent: Int): String {
  val whole = percent / 100
  val fraction = (percent % 100).toString().padStart(2, '0').trimEnd('0')
  return if (fraction.isEmpty()) "$whole×" else "$whole.$fraction×"
}

/** A narrator voice the phone offers in the narrator's language. */
data class NarratorVoice(val name: String, val needsNetwork: Boolean)

/** One row of the voice picker. A null [voice] is the phone's default voice. */
data class VoiceOption(val voice: String?, val label: String, val detail: String, val selected: Boolean)

/**
 * The voices to offer the runner and the one the narrator should use.
 *
 * Voices are numbered once over everything available (offline ones first), so a voice keeps its
 * number when the offline filter hides others. The phone's default is always offered first.
 */
data class VoiceMenu(val options: List<VoiceOption>, val chosen: String?) {
  companion object {
    fun from(available: List<NarratorVoice>, settings: CueSettings): VoiceMenu {
      val numbered =
        available
          .distinctBy { it.name }
          .sortedWith(compareBy<NarratorVoice> { it.needsNetwork }.thenBy { it.name })
          .mapIndexed { i, v -> i + 1 to v }
          .filter { (_, v) -> !settings.offlineVoicesOnly || !v.needsNetwork }
      val chosen = settings.voice?.takeIf { name -> numbered.any { (_, v) -> v.name == name } }
      val options =
        listOf(VoiceOption(null, "system default", "follows your phone language", chosen == null)) +
          numbered.map { (n, v) ->
            VoiceOption(v.name, "voice $n", if (v.needsNetwork) "needs internet" else "offline", v.name == chosen)
          }
      return VoiceMenu(options, chosen)
    }
  }
}
