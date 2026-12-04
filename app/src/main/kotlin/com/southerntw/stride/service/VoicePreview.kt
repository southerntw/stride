package com.southerntw.stride.service

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

/**
 * The narrator as the settings screen sees it: which voices are on offer, and a sample line spoken
 * in any of them. Call [release] when done.
 */
class VoicePreview(context: Context) {
  /** Which voice is being previewed right now; `voice` null is the phone's default. */
  data class Playing(val voice: String?, internal val id: String)

  private val _language = MutableStateFlow<NarratorLanguage?>(null)

  /** Null until the engine is ready. Lists no voices if the engine failed. */
  val language: StateFlow<NarratorLanguage?> = _language.asStateFlow()

  private val _playing = MutableStateFlow<Playing?>(null)
  val playing: StateFlow<Playing?> = _playing.asStateFlow()

  private var ready = false
  private var nextId = 0

  private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status -> onInit(status) }

  private fun onInit(status: Int) {
    if (status != TextToSpeech.SUCCESS) {
      _language.value = NarratorLanguage(Locale.getDefault(), emptyList())
      return
    }
    tts.setAudioAttributes(
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    )
    tts.setOnUtteranceProgressListener(
      object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) = Unit

        override fun onDone(utteranceId: String) = done(utteranceId)

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String) = done(utteranceId)

        override fun onError(utteranceId: String, errorCode: Int) = done(utteranceId)

        override fun onStop(utteranceId: String, interrupted: Boolean) = done(utteranceId)
      }
    )
    _language.value = tts.useNarratorLanguage()
    ready = true
  }

  /** Says [SAMPLE] in [voice] (null = default) at [speechRate] percent, cutting off any preview. */
  fun play(voice: String?, speechRate: Int) {
    val language = _language.value
    if (!ready || language == null) return
    tts.stop()
    tts.useVoice(voice, language)
    tts.setSpeechRate(speechRate / 100f)
    val id = "preview:${nextId++}"
    _playing.value = Playing(voice, id)
    if (tts.speak(SAMPLE, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.ERROR) done(id)
  }

  fun stop() {
    if (ready) tts.stop()
    _playing.value = null
  }

  fun release() {
    stop()
    tts.shutdown()
  }

  private fun done(id: String) {
    _playing.update { if (it?.id == id) null else it }
  }

  companion object {
    /** What a segment announcement sounds like. */
    const val SAMPLE = "Run for 1 minute"
  }
}
