package com.southerntw.stride.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Sample-accurate metronome. A background thread streams PCM to an [AudioTrack] and places each
 * click by sample count, so the beat stays steady even with the screen off.
 */
class Metronome {
  /** Steps per minute; 0 = silent. */
  @Volatile var spm: Int = 0

  @Volatile var paused: Boolean = false

  /** 0..1: the runner's chosen level, lowered further while the voice coach is speaking. */
  @Volatile var volume: Float = 1f

  @Volatile private var running = false
  private var thread: Thread? = null

  fun start() {
    if (running) return
    running = true
    thread = Thread(::loop, "stride-metronome").apply {
      priority = Thread.MAX_PRIORITY
      start()
    }
  }

  fun stop() {
    running = false
    thread?.join(500)
    thread = null
  }

  private fun loop() {
    val click = buildClick()
    val minBuffer =
      AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
    val track =
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .build()
        )
        .setBufferSizeInBytes(maxOf(minBuffer, SAMPLE_RATE / 10 * 2))
        .setTransferMode(AudioTrack.MODE_STREAM)
        .build()

    val chunk = ShortArray(SAMPLE_RATE / 50) // 20 ms
    var currentSpm = 0
    var sinceBeat = 0L
    try {
      track.play()
      while (running) {
        val target = if (paused) 0 else spm
        if (target != currentSpm) {
          currentSpm = target
          sinceBeat = Long.MAX_VALUE / 2 // fire a beat right away on the new tempo
        }
        val interval = if (currentSpm > 0) SAMPLE_RATE * 60L / currentSpm else 0L
        val gain = volume
        for (i in chunk.indices) {
          if (interval > 0 && sinceBeat >= interval) sinceBeat = 0
          chunk[i] =
            if (interval > 0 && sinceBeat < click.size) (click[sinceBeat.toInt()] * gain).toInt().toShort() else 0
          sinceBeat++
        }
        track.write(chunk, 0, chunk.size) // blocks, which paces the loop
      }
    } finally {
      runCatching { track.stop() }
      track.release()
    }
  }

  private fun buildClick(): ShortArray {
    val length = SAMPLE_RATE * 30 / 1000
    return ShortArray(length) { i ->
      val t = i.toDouble() / SAMPLE_RATE
      val envelope = exp(-t * 140)
      (sin(2 * PI * 1600 * t) * envelope * 0.8 * Short.MAX_VALUE).toInt().toShort()
    }
  }

  private companion object {
    const val SAMPLE_RATE = 44_100
  }
}
