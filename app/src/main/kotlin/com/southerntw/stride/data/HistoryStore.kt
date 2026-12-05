package com.southerntw.stride.data

import android.content.Context
import android.util.AtomicFile
import com.southerntw.stride.workout.WorkoutRecord
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.serialization.json.decodeFromJsonElement

/** The workout records the runner has kept. */
interface HistoryStore {
  val records: StateFlow<List<WorkoutRecord>>

  /** Adds [record], or replaces the one with the same id. */
  fun put(record: WorkoutRecord)

  fun delete(id: Long)
}

/**
 * History in a JSON file. One instance per process, so the service's writes show up on screen at
 * once; the file is written off the main thread.
 */
class FileHistoryStore private constructor(file: File) : HistoryStore {
  private val file = AtomicFile(file)
  private val writer = Executors.newSingleThreadExecutor()
  private val _records = MutableStateFlow(read())
  override val records: StateFlow<List<WorkoutRecord>> = _records.asStateFlow()

  override fun put(record: WorkoutRecord) =
    update { list -> if (list.any { it.id == record.id }) list.map { if (it.id == record.id) record else it } else list + record }

  override fun delete(id: Long) = update { list -> list.filterNot { it.id == id } }

  private fun update(transform: (List<WorkoutRecord>) -> List<WorkoutRecord>) {
    val next = _records.updateAndGet(transform)
    writer.execute { write(next) }
  }

  private fun read(): List<WorkoutRecord> =
    try {
      val stored = StoredJson.parseToJsonElement(file.readFully().decodeToString())
      StoredJson.decodeFromJsonElement<List<WorkoutRecord>>(migrateHistory(stored))
    } catch (_: FileNotFoundException) {
      emptyList()
    } catch (_: IllegalArgumentException) {
      // Unreadable history is dropped rather than crashing every launch.
      emptyList()
    }

  private fun write(records: List<WorkoutRecord>) {
    val out = file.startWrite()
    try {
      out.write(StoredJson.encodeToString(records).encodeToByteArray())
      file.finishWrite(out)
    } catch (_: IOException) {
      file.failWrite(out)
    }
  }

  companion object {
    @Volatile private var instance: FileHistoryStore? = null

    fun get(context: Context): FileHistoryStore =
      instance
        ?: synchronized(this) {
          instance ?: FileHistoryStore(File(context.applicationContext.filesDir, "history.json")).also { instance = it }
        }
  }
}
