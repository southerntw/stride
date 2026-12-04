package com.southerntw.stride.data

import android.content.Context
import androidx.core.content.edit
import com.southerntw.stride.workout.CueSettings

/** Remembers the settings screen's choices between launches. */
interface CueSettingsStore {
  fun load(): CueSettings

  fun save(settings: CueSettings)
}

class SharedPrefsCueSettingsStore(context: Context) : CueSettingsStore {
  private val prefs = context.getSharedPreferences("cue_settings", Context.MODE_PRIVATE)

  override fun load(): CueSettings {
    val d = CueSettings()
    return CueSettings(
      metronomeVolume = prefs.getInt("metVolume", d.metronomeVolume),
      narratorEnabled = prefs.getBoolean("narrator", d.narratorEnabled),
      voice = prefs.getString("voice", d.voice),
      offlineVoicesOnly = prefs.getBoolean("offlineOnly", d.offlineVoicesOnly),
      speechRate = prefs.getInt("speechRate", d.speechRate),
      vibrate = prefs.getBoolean("vibrate", d.vibrate),
    )
  }

  override fun save(settings: CueSettings) {
    prefs.edit {
      putInt("metVolume", settings.metronomeVolume)
      putBoolean("narrator", settings.narratorEnabled)
      if (settings.voice == null) remove("voice") else putString("voice", settings.voice)
      putBoolean("offlineOnly", settings.offlineVoicesOnly)
      putInt("speechRate", settings.speechRate)
      putBoolean("vibrate", settings.vibrate)
    }
  }
}
