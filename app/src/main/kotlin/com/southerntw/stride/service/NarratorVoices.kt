package com.southerntw.stride.service

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.southerntw.stride.workout.NarratorVoice
import java.util.Locale

/** The language the narrator speaks and the installed voices for it. */
data class NarratorLanguage(val locale: Locale, val voices: List<NarratorVoice>)

/**
 * Sets the engine to the phone's language, or US English when that isn't available, and returns
 * the voices installed for it. Call once the engine has initialised.
 */
internal fun TextToSpeech.useNarratorLanguage(): NarratorLanguage {
  var locale = Locale.getDefault()
  val result = setLanguage(locale)
  if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
    locale = Locale.US
    setLanguage(locale)
  }
  val inUse = runCatching { voice?.locale }.getOrNull() ?: locale
  val voices =
    runCatching { voices }.getOrNull().orEmpty()
      .filter { it.locale.sameLanguageAs(inUse) && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
      .map { NarratorVoice(it.name, it.isNetworkConnectionRequired) }
  return NarratorLanguage(inUse, voices)
}

/** Switches to the voice called [name], or back to the language's default voice when null or gone. */
internal fun TextToSpeech.useVoice(name: String?, language: NarratorLanguage) {
  val voice: Voice? = name?.let { n -> runCatching { voices }.getOrNull()?.firstOrNull { it.name == n } }
  if (voice == null || setVoice(voice) != TextToSpeech.SUCCESS) setLanguage(language.locale)
}

private fun Locale.sameLanguageAs(other: Locale): Boolean =
  runCatching { isO3Language == other.isO3Language && isO3Country == other.isO3Country }
    .getOrDefault(language == other.language && country == other.country)
