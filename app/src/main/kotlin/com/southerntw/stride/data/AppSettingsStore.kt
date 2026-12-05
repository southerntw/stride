package com.southerntw.stride.data

import android.content.Context
import androidx.core.content.edit
import com.southerntw.stride.workout.HistorySettings

/** Settings outside the cues: the timer's moving figure and what history keeps. */
data class AppSettings(val movingFigure: Boolean = true, val history: HistorySettings = HistorySettings())

interface AppSettingsStore {
  fun load(): AppSettings

  fun save(settings: AppSettings)
}

class SharedPrefsAppSettingsStore(context: Context) : AppSettingsStore {
  private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

  override fun load(): AppSettings {
    val d = AppSettings()
    return AppSettings(
      movingFigure = prefs.getBoolean("figure", d.movingFigure),
      history =
        HistorySettings(
          keepStopped = prefs.getBoolean("keepStopped", d.history.keepStopped),
          shortestStoppedMinutes = prefs.getInt("shortestStopped", d.history.shortestStoppedMinutes),
        ),
    )
  }

  override fun save(settings: AppSettings) {
    prefs.edit {
      putBoolean("figure", settings.movingFigure)
      putBoolean("keepStopped", settings.history.keepStopped)
      putInt("shortestStopped", settings.history.shortestStoppedMinutes)
    }
  }
}
