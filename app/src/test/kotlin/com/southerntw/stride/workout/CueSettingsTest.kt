package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CueSettingsTest {
  private val local = NarratorVoice("en-us-x-b-local", needsNetwork = false)
  private val localA = NarratorVoice("en-us-x-a-local", needsNetwork = false)
  private val network = NarratorVoice("en-us-x-a-network", needsNetwork = true)

  @Test
  fun volumeSnapsToStepsAndStaysInRange() {
    val s = CueSettings()
    assertEquals(70, s.withMetronomeVolume(72).metronomeVolume)
    assertEquals(75, s.withMetronomeVolume(73).metronomeVolume)
    assertEquals(0, s.withMetronomeVolume(-10).metronomeVolume)
    assertEquals(100, s.withMetronomeVolume(140).metronomeVolume)
  }

  @Test
  fun speechRateStepsWithinBounds() {
    assertEquals(125, CueSettings().steppedSpeechRate(+1).speechRate)
    assertEquals(50, CueSettings(speechRate = 50).steppedSpeechRate(-1).speechRate)
    assertEquals(200, CueSettings(speechRate = 200).steppedSpeechRate(+1).speechRate)
  }

  @Test
  fun speechRateReadsAsAMultiplier() {
    assertEquals("1×", formatSpeechRate(100))
    assertEquals("1.25×", formatSpeechRate(125))
    assertEquals("0.5×", formatSpeechRate(50))
    assertEquals("2×", formatSpeechRate(200))
  }

  @Test
  fun defaultComesFirstAndVoicesAreNumberedOfflineFirst() {
    val menu = VoiceMenu.from(listOf(network, local, localA), CueSettings(offlineVoicesOnly = false))
    assertEquals(
      listOf(
        VoiceOption(null, "system default", "follows your phone language", selected = true),
        VoiceOption(localA.name, "voice 1", "offline", selected = false),
        VoiceOption(local.name, "voice 2", "offline", selected = false),
        VoiceOption(network.name, "voice 3", "needs internet", selected = false),
      ),
      menu.options,
    )
    assertNull(menu.chosen)
  }

  @Test
  fun offlineOnlyHidesNetworkVoicesButKeepsNumbers() {
    val menu = VoiceMenu.from(listOf(network, local, localA), CueSettings(offlineVoicesOnly = true))
    assertEquals(listOf("system default", "voice 1", "voice 2"), menu.options.map { it.label })
  }

  @Test
  fun aChosenVoiceIsSelectedAndUsed() {
    val menu = VoiceMenu.from(listOf(local, localA), CueSettings(voice = local.name))
    assertEquals(local.name, menu.chosen)
    assertEquals(listOf(local.name), menu.options.filter { it.selected }.map { it.voice })
  }

  @Test
  fun aHiddenOrMissingVoiceFallsBackToTheDefault() {
    val hidden = VoiceMenu.from(listOf(local, network), CueSettings(voice = network.name, offlineVoicesOnly = true))
    assertNull(hidden.chosen)
    assertEquals(listOf<String?>(null), hidden.options.filter { it.selected }.map { it.voice })

    val uninstalled = VoiceMenu.from(listOf(local), CueSettings(voice = "gone"))
    assertNull(uninstalled.chosen)
  }

  @Test
  fun withNoVoicesOnlyTheDefaultIsOffered() {
    val menu = VoiceMenu.from(emptyList(), CueSettings())
    assertEquals(listOf("system default"), menu.options.map { it.label })
  }
}
