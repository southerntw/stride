package com.southerntw.stride.data

import com.southerntw.stride.workout.PlanMode
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.WorkoutRecord
import com.southerntw.stride.workout.simpleGroups
import kotlinx.serialization.json.decodeFromJsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConfigMigrationTest {
  private fun legacyRecord(groupsJson: String) =
    """[{"id":1,"startedAt":1,"config":{"groups":$groupsJson,"warmUpMinutes":7},"stoppedAtSeconds":null}]"""

  private fun read(json: String): WorkoutRecord =
    StoredJson.decodeFromJsonElement<List<WorkoutRecord>>(migrateHistory(StoredJson.parseToJsonElement(json))).single()

  @Test
  fun aLegacyRunThenWalkGroupBecomesTheSimplePlan() {
    val groups = StoredJson.encodeToString(simpleGroups(90, 60, 6))
    val config = read(legacyRecord(groups)).config
    assertEquals(PlanMode.Simple, config.mode)
    assertEquals(simpleGroups(90, 60, 6).single(), config.simplePlan)
    assertNull(config.customPlan)
    assertEquals(7, config.warmUpMinutes)
  }

  @Test
  fun anyOtherLegacyPlanBecomesTheCustomPlan() {
    val two = simpleGroups(90, 90, 3) + simpleGroups(180, 180, 2)
    val config = read(legacyRecord(StoredJson.encodeToString(two))).config
    assertEquals(PlanMode.Custom, config.mode)
    assertEquals(two, config.customPlan)
  }

  @Test
  fun currentRecordsPassThrough() {
    val record = WorkoutRecord(1, 1, WorkoutConfig().withCustomGroupsForTest())
    assertEquals(record, read(StoredJson.encodeToString(listOf(record))))
  }

  private fun WorkoutConfig.withCustomGroupsForTest() = copy(mode = PlanMode.Custom, customPlan = simpleGroups(30, 30, 2))
}
