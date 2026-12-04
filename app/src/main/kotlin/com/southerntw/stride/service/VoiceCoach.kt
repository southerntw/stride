package com.southerntw.stride.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.southerntw.stride.workout.CueSettings
import com.southerntw.stride.workout.VoiceMenu

/**
 * Speaks countdowns and segment announcements with the system text-to-speech engine, in the voice
 * and at the speed chosen in [settings]. Music from other apps is ducked while it talks. All public
 * methods must be called on the main thread.
 */
class VoiceCoach(
  context: Context,
  private val settings: CueSettings,
  private val onSpeakingChanged: (Boolean) -> Unit,
) {
  private val mainHandler = Handler(Looper.getMainLooper())
  private val audioManager = context.getSystemService(AudioManager::class.java)
  private val attributes =
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
      .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
      .build()
  private val focusRequest: AudioFocusRequest? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributes).build()
    } else {
      null
    }

  private var ready = false
  private var failed = false
  private val pending = ArrayDeque<String>()
  private var outstanding = 0
  private var generation = 0
  private var nextId = 0
  private val idleCallbacks = mutableListOf<() -> Unit>()

  private val tts: TextToSpeech =
    TextToSpeech(context.applicationContext) { status -> mainHandler.post { onInit(status) } }

  private fun onInit(status: Int) {
    if (status != TextToSpeech.SUCCESS) {
      failed = true
      pending.clear()
      runIdleCallbacks()
      return
    }
    tts.setAudioAttributes(attributes)
    val language = tts.useNarratorLanguage()
    tts.useVoice(VoiceMenu.from(language.voices, settings).chosen, language)
    tts.setSpeechRate(settings.speechRate / 100f)
    tts.setOnUtteranceProgressListener(
      object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) = Unit

        override fun onDone(utteranceId: String) = post(utteranceId)

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String) = post(utteranceId)

        override fun onError(utteranceId: String, errorCode: Int) = post(utteranceId)

        override fun onStop(utteranceId: String, interrupted: Boolean) = post(utteranceId)

        private fun post(id: String) {
          mainHandler.post { finished(id) }
        }
      }
    )
    ready = true
    while (pending.isNotEmpty()) speakNow(pending.removeFirst())
  }

  fun say(text: String) {
    when {
      failed -> Unit
      !ready -> pending.addLast(text)
      else -> speakNow(text)
    }
  }

  /** Drops anything queued or being spoken. */
  fun interrupt() {
    pending.clear()
    generation++
    if (ready) tts.stop()
    if (outstanding > 0) {
      outstanding = 0
      end()
    }
  }

  /** Runs [block] once nothing is queued or being spoken. */
  fun whenIdle(block: () -> Unit) {
    if (failed || (outstanding == 0 && pending.isEmpty())) block() else idleCallbacks += block
  }

  fun release() {
    idleCallbacks.clear()
    interrupt()
    tts.shutdown()
  }

  private fun speakNow(text: String) {
    val id = "$generation:${nextId++}"
    if (outstanding++ == 0) begin()
    if (tts.speak(text, TextToSpeech.QUEUE_ADD, null, id) == TextToSpeech.ERROR) finished(id)
  }

  private fun finished(id: String) {
    if (id.substringBefore(':').toIntOrNull() != generation) return
    outstanding = (outstanding - 1).coerceAtLeast(0)
    if (outstanding == 0) end()
  }

  private fun begin() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      audioManager.requestAudioFocus(focusRequest!!)
    } else {
      @Suppress("DEPRECATION")
      audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
    }
    onSpeakingChanged(true)
  }

  private fun end() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      audioManager.abandonAudioFocusRequest(focusRequest!!)
    } else {
      @Suppress("DEPRECATION") audioManager.abandonAudioFocus(null)
    }
    onSpeakingChanged(false)
    runIdleCallbacks()
  }

  private fun runIdleCallbacks() {
    val callbacks = idleCallbacks.toList()
    idleCallbacks.clear()
    callbacks.forEach { it() }
  }
}
