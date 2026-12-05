package com.southerntw.stride.data

import android.content.Context
import androidx.core.content.edit
import com.southerntw.stride.workout.BlockGroup
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.simpleGroups
import kotlinx.serialization.json.Json

/** Remembers the last workout setup between launches. */
interface SettingsStore {
  fun load(): WorkoutConfig

  fun save(config: WorkoutConfig)
}

/** JSON as stored on the device. Defaults are written out so a stored record never changes meaning. */
internal val StoredJson = Json {
  ignoreUnknownKeys = true
  encodeDefaults = true
}

class SharedPrefsSettingsStore(context: Context) : SettingsStore {
  private val prefs = context.getSharedPreferences("workout_config", Context.MODE_PRIVATE)

  override fun load(): WorkoutConfig {
    val d = WorkoutConfig()
    return WorkoutConfig(
      groups = loadGroups() ?: d.groups,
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

  /** Stored groups; setups saved before groups existed had one run, one walk and a loop count. */
  private fun loadGroups(): List<BlockGroup>? {
    prefs.getString("groups", null)?.let { json ->
      // SerializationException is an IllegalArgumentException.
      return try {
        StoredJson.decodeFromString<List<BlockGroup>>(json).takeIf { it.isNotEmpty() }
      } catch (_: IllegalArgumentException) {
        null
      }
    }
    if (!prefs.contains("run")) return null
    return simpleGroups(prefs.getInt("run", 60), prefs.getInt("walk", 60), prefs.getInt("loops", 8))
  }

  override fun save(config: WorkoutConfig) {
    prefs.edit {
      putString("groups", StoredJson.encodeToString(config.groups))
      remove("run")
      remove("walk")
      remove("loops")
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
