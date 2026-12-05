package com.southerntw.stride.data

import com.southerntw.stride.workout.BlockGroup
import com.southerntw.stride.workout.PlanMode
import com.southerntw.stride.workout.isSimple
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * The plan fields of a setup saved before simple and custom became separate modes, when there was
 * one `groups` list: a run-then-walk group counts as simple, anything else as custom.
 */
internal fun planFromLegacyGroups(groups: List<BlockGroup>): Map<String, JsonElement> =
  if (groups.isSimple()) {
    mapOf("mode" to StoredJson.encodeToJsonElement(PlanMode.Simple), "simplePlan" to StoredJson.encodeToJsonElement(groups.single()))
  } else {
    mapOf("mode" to StoredJson.encodeToJsonElement(PlanMode.Custom), "customPlan" to StoredJson.encodeToJsonElement(groups))
  }

/** A stored [com.southerntw.stride.workout.WorkoutConfig] brought up to date; current ones pass through. */
internal fun migrateConfig(config: JsonObject): JsonObject {
  val legacy = config["groups"] ?: return config
  if ("mode" in config) return config
  val groups = StoredJson.decodeFromJsonElement<List<BlockGroup>>(legacy)
  return JsonObject(config - "groups" + planFromLegacyGroups(groups))
}

/** Stored history with each record's setup brought up to date. */
internal fun migrateHistory(history: JsonElement): JsonElement =
  JsonArray(
    history.jsonArray.map { element ->
      val record = element.jsonObject
      val config = record["config"]?.jsonObject ?: return@map record
      JsonObject(record + ("config" to migrateConfig(config)))
    }
  )
