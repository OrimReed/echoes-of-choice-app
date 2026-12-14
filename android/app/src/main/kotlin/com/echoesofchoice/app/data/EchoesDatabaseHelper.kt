package com.echoesofchoice.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.TurnRecord
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Parameterized SQLite database storing active/finished story snapshots and full Act turn archives.
 * Additive migrations only so player saves are never wiped.
 */
class EchoesDatabaseHelper(context: Context) :
  SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE IF NOT EXISTS story_runs (
        id TEXT PRIMARY KEY,
        title TEXT NOT NULL,
        lifecycle_state TEXT NOT NULL,
        snapshot_json TEXT NOT NULL,
        updated_at_ms INTEGER NOT NULL
      )
      """.trimIndent(),
    )
    db.execSQL(
      """
      CREATE TABLE IF NOT EXISTS turn_archives (
        id TEXT PRIMARY KEY,
        run_id TEXT NOT NULL,
        act_number INTEGER NOT NULL,
        scene_number INTEGER NOT NULL,
        turn_json TEXT NOT NULL,
        created_at_ms INTEGER NOT NULL
      )
      """.trimIndent(),
    )
    db.execSQL(
      "CREATE INDEX IF NOT EXISTS idx_turns_run_act ON turn_archives(run_id, act_number, created_at_ms)",
    )
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    // Additive ALTER TABLE migrations only when schema version increases.
  }

  fun saveSnapshot(snapshot: FullSaveSnapshot) {
    val db = writableDatabase
    val values = ContentValues().apply {
      put("id", snapshot.run.id)
      put("title", snapshot.run.title)
      put("lifecycle_state", snapshot.run.lifecycleState.name)
      put("snapshot_json", json.encodeToString(snapshot))
      put("updated_at_ms", snapshot.run.lastUpdatedAtMs)
    }
    db.insertWithOnConflict("story_runs", null, values, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun loadSnapshot(runId: String): FullSaveSnapshot? {
    val db = readableDatabase
    db.rawQuery(
      "SELECT snapshot_json FROM story_runs WHERE id = ? LIMIT 1",
      arrayOf(runId),
    ).use { cursor ->
      if (!cursor.moveToFirst()) return null
      return runCatching { json.decodeFromString<FullSaveSnapshot>(cursor.getString(0)) }.getOrNull()
    }
  }

  fun listRuns(stateFilter: RunLifecycleState? = null): List<FullSaveSnapshot> {
    val db = readableDatabase
    val sql = if (stateFilter == null) {
      "SELECT snapshot_json FROM story_runs ORDER BY updated_at_ms DESC"
    } else {
      "SELECT snapshot_json FROM story_runs WHERE lifecycle_state = ? ORDER BY updated_at_ms DESC"
    }
    val args = if (stateFilter == null) emptyArray() else arrayOf(stateFilter.name)
    val results = mutableListOf<FullSaveSnapshot>()
    db.rawQuery(sql, args).use { cursor ->
      while (cursor.moveToNext()) {
        runCatching { json.decodeFromString<FullSaveSnapshot>(cursor.getString(0)) }
          .getOrNull()
          ?.let(results::add)
      }
    }
    return results
  }

  fun appendTurn(runId: String, turn: TurnRecord) {
    val db = writableDatabase
    val values = ContentValues().apply {
      put("id", turn.id)
      put("run_id", runId)
      put("act_number", turn.actNumber)
      put("scene_number", turn.sceneNumber)
      put("turn_json", json.encodeToString(turn))
      put("created_at_ms", turn.createdAtMs)
    }
    db.insertWithOnConflict("turn_archives", null, values, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun getTurnsForAct(runId: String, actNumber: Int): List<TurnRecord> {
    val db = readableDatabase
    val results = mutableListOf<TurnRecord>()
    db.rawQuery(
      "SELECT turn_json FROM turn_archives WHERE run_id = ? AND act_number = ? ORDER BY created_at_ms ASC",
      arrayOf(runId, actNumber.toString()),
    ).use { cursor ->
      while (cursor.moveToNext()) {
        runCatching { json.decodeFromString<TurnRecord>(cursor.getString(0)) }
          .getOrNull()
          ?.let(results::add)
      }
    }
    return results
  }

  fun getAllTurnsForRun(runId: String): List<TurnRecord> {
    val db = readableDatabase
    val results = mutableListOf<TurnRecord>()
    db.rawQuery(
      "SELECT turn_json FROM turn_archives WHERE run_id = ? ORDER BY act_number ASC, created_at_ms ASC",
      arrayOf(runId),
    ).use { cursor ->
      while (cursor.moveToNext()) {
        runCatching { json.decodeFromString<TurnRecord>(cursor.getString(0)) }
          .getOrNull()
          ?.let(results::add)
      }
    }
    return results
  }

  fun searchArchive(runId: String, keyword: String, limit: Int = 5): List<TurnRecord> {
    val db = readableDatabase
    val escaped = keyword.replace("%", "").replace("_", "").trim()
    if (escaped.isEmpty()) return emptyList()
    val results = mutableListOf<TurnRecord>()
    db.rawQuery(
      "SELECT turn_json FROM turn_archives WHERE run_id = ? AND turn_json LIKE ? ORDER BY created_at_ms DESC LIMIT ?",
      arrayOf(runId, "%$escaped%", limit.toString()),
    ).use { cursor ->
      while (cursor.moveToNext()) {
        runCatching { json.decodeFromString<TurnRecord>(cursor.getString(0)) }
          .getOrNull()
          ?.let(results::add)
      }
    }
    return results
  }

  fun deleteRun(runId: String) {
    val db = writableDatabase
    db.beginTransaction()
    try {
      db.delete("turn_archives", "run_id = ?", arrayOf(runId))
      db.delete("story_runs", "id = ?", arrayOf(runId))
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  fun clearAllUserData() {
    val db = writableDatabase
    db.beginTransaction()
    try {
      db.delete("turn_archives", null, null)
      db.delete("story_runs", null, null)
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  companion object {
    private const val DB_NAME = "echoes_of_choice.db"
    private const val DB_VERSION = 1
  }
}
