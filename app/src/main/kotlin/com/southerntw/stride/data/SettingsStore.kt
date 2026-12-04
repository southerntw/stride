package com.southerntw.stride.data

import android.content.Context
import androidx.core.content.edit
import com.southerntw.stride.workout.WorkoutConfig

/** Remembers the last workout setup between launches. */
interface SettingsStore {
  fun load(): WorkoutConfig

  fun save(config: WorkoutConfig)
}

class SharedPrefsSettingsStore(context: Context) : SettingsStore {
  private val prefs = context.getSharedPreferences("workout_config", Context.MODE_PRIVATE)

  override fun load(): WorkoutConfig {
    val d = WorkoutConfig()
    return WorkoutConfig(
      runSeconds = prefs.getInt("run", d.runSeconds),
      walkSeconds = prefs.getInt("walk", d.walkSeconds),
      loops = prefs.getInt("loops", d.loops),
      warmUpMinutes = prefs.getInt("warm", d.warmUpMinutes),
      warmUpEnabled = prefs.getBoolean("warmOn", d.warmUpEnabled),
      coolDownMinutes = prefs.getInt("cool", d.coolDownMinutes),
      coolDownEnabled = prefs.getBoolean("coolOn", d.coolDownEnabled),
      runSpm = prefs.getInt("runSpm", d.runSpm),
      runMetronome = prefs.getBoolean("runMet", d.runMetronome),
      walkSpm = prefs.getInt("walkSpm", d.walkSpm),
      walkMetronome = prefs.getBoolean("walkMet", d.walkMetronome),
    )
  }

  override fun save(config: WorkoutConfig) {
    prefs.edit {
      putInt("run", config.runSeconds)
      putInt("walk", config.walkSeconds)
      putInt("loops", config.loops)
      putInt("warm", config.warmUpMinutes)
      putBoolean("warmOn", config.warmUpEnabled)
      putInt("cool", config.coolDownMinutes)
      putBoolean("coolOn", config.coolDownEnabled)
      putInt("runSpm", config.runSpm)
      putBoolean("runMet", config.runMetronome)
      putInt("walkSpm", config.walkSpm)
      putBoolean("walkMet", config.walkMetronome)
    }
  }
}
