package com.southerntw.stride.data

import android.content.Context
import androidx.core.content.edit
import com.southerntw.stride.workout.BlockGroup
import com.southerntw.stride.workout.PlanMode
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.isSimple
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
    val plan = loadPlan(d)
    return WorkoutConfig(
      mode = plan.mode,
      simplePlan = plan.simplePlan,
      customPlan = plan.customPlan,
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

  /**
   * The stored mode and plans. Older setups kept one `groups` list, and before that one run, one
   * walk and a loop count; both are read as a simple or custom plan.
   */
  private fun loadPlan(d: WorkoutConfig): WorkoutConfig {
    prefs.getString("mode", null)?.let { mode ->
      return d.copy(
        mode = PlanMode.entries.firstOrNull { it.name == mode } ?: d.mode,
        simplePlan = decode<BlockGroup>("simple")?.takeIf { listOf(it).isSimple() } ?: d.simplePlan,
        customPlan = decode<List<BlockGroup>>("custom")?.takeIf { it.isNotEmpty() },
      )
    }
    decode<List<BlockGroup>>("groups")?.takeIf { it.isNotEmpty() }?.let { groups ->
      return if (groups.isSimple()) d.copy(simplePlan = groups.single())
      else d.copy(mode = PlanMode.Custom, customPlan = groups)
    }
    if (prefs.contains("run")) {
      return d.copy(simplePlan = simpleGroups(prefs.getInt("run", 60), prefs.getInt("walk", 60), prefs.getInt("loops", 8)).single())
    }
    return d
  }

  private inline fun <reified T> decode(key: String): T? {
    val json = prefs.getString(key, null) ?: return null
    // SerializationException is an IllegalArgumentException.
    return try {
      StoredJson.decodeFromString<T>(json)
    } catch (_: IllegalArgumentException) {
      null
    }
  }

  override fun save(config: WorkoutConfig) {
    prefs.edit {
      putString("mode", config.mode.name)
      putString("simple", StoredJson.encodeToString(config.simplePlan))
      config.customPlan?.let { putString("custom", StoredJson.encodeToString(it)) } ?: remove("custom")
      remove("groups")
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
