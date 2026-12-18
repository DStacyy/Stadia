package com.belajar.spoint.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.belajar.spoint.model.KmSplit
import com.belajar.spoint.model.RoutePoint
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import org.json.JSONArray
import org.json.JSONObject

class WorkoutDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_SESSIONS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TITLE TEXT NOT NULL,
                $COL_SPORT_TYPE TEXT NOT NULL,
                $COL_START_TIME INTEGER NOT NULL,
                $COL_END_TIME INTEGER NOT NULL,
                $COL_MOVING_SECONDS INTEGER NOT NULL,
                $COL_ELAPSED_SECONDS INTEGER NOT NULL,
                $COL_DISTANCE_METERS REAL NOT NULL,
                $COL_AVG_SPEED REAL NOT NULL,
                $COL_MAX_SPEED REAL NOT NULL,
                $COL_SPLITS_JSON TEXT NOT NULL,
                $COL_FUN_FACT_TEXT TEXT NOT NULL,
                $COL_FUN_FACT_CAT TEXT NOT NULL,
                $COL_STEPS INTEGER NOT NULL DEFAULT 0,
                $COL_ROUTE_JSON TEXT NOT NULL DEFAULT '[]'
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_SESSIONS ADD COLUMN $COL_STEPS INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE $TABLE_SESSIONS ADD COLUMN $COL_ROUTE_JSON TEXT NOT NULL DEFAULT '[]'")
        }
    }

    fun insertSession(session: WorkoutSession): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_TITLE, session.title)
            put(COL_SPORT_TYPE, session.sportType.name)
            put(COL_START_TIME, session.startTimeMillis)
            put(COL_END_TIME, session.endTimeMillis)
            put(COL_MOVING_SECONDS, session.movingSeconds)
            put(COL_ELAPSED_SECONDS, session.elapsedSeconds)
            put(COL_DISTANCE_METERS, session.distanceMeters)
            put(COL_AVG_SPEED, session.avgSpeedKmh)
            put(COL_MAX_SPEED, session.maxSpeedKmh)
            put(COL_SPLITS_JSON, encodeSplits(session.splits))
            put(COL_FUN_FACT_TEXT, session.funFactText)
            put(COL_FUN_FACT_CAT, session.funFactCategory)
            put(COL_STEPS, session.steps)
            put(COL_ROUTE_JSON, encodeRoute(session.routePoints))
        }
        return db.insert(TABLE_SESSIONS, null, values)
    }

    fun updateTitle(id: Long, newTitle: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_TITLE, newTitle)
        }
        db.update(TABLE_SESSIONS, values, "$COL_ID = ?", arrayOf(id.toString()))
    }

    fun deleteSession(id: Long) {
        writableDatabase.delete(TABLE_SESSIONS, "$COL_ID = ?", arrayOf(id.toString()))
    }

    fun exportAllToJson(): String {
        val sessions = getAllSessions()
        val root = JSONObject()
        root.put("app", "Stadia")
        root.put("version", 2)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val arr = JSONArray()
        sessions.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("title", s.title)
                    put("sportType", s.sportType.name)
                    put("startTimeMillis", s.startTimeMillis)
                    put("endTimeMillis", s.endTimeMillis)
                    put("movingSeconds", s.movingSeconds)
                    put("elapsedSeconds", s.elapsedSeconds)
                    put("distanceMeters", s.distanceMeters)
                    put("avgSpeedKmh", s.avgSpeedKmh)
                    put("maxSpeedKmh", s.maxSpeedKmh)
                    put("splits", JSONArray(encodeSplits(s.splits)))
                    put("funFactText", s.funFactText)
                    put("funFactCategory", s.funFactCategory)
                    put("steps", s.steps)
                    put("routePoints", JSONArray(encodeRoute(s.routePoints)))
                }
            )
        }
        root.put("sessions", arr)
        return root.toString(2)
    }

    fun importFromJson(jsonString: String): Int {
        val existingKeys = getAllSessions()
            .map { "${it.startTimeMillis}_${it.sportType.name}" }
            .toHashSet()

        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("sessions") ?: return 0
        var imported = 0

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val sportRaw = obj.optString("sportType", SportType.RUNNING.name)
            val sport = runCatching { SportType.valueOf(sportRaw) }.getOrDefault(SportType.RUNNING)
            val startMillis = obj.optLong("startTimeMillis", 0L)
            if (startMillis <= 0L) continue

            val key = "${startMillis}_${sport.name}"
            if (key in existingKeys) continue

            val splitsArr = obj.optJSONArray("splits")?.toString() ?: "[]"
            val routeArr = obj.optJSONArray("routePoints")?.toString() ?: "[]"
            val session = WorkoutSession(
                title = obj.optString("title", Formatters.defaultSessionTitle(sport, startMillis)),
                sportType = sport,
                startTimeMillis = startMillis,
                endTimeMillis = obj.optLong("endTimeMillis", startMillis),
                movingSeconds = obj.optLong("movingSeconds", 0L),
                elapsedSeconds = obj.optLong("elapsedSeconds", 0L),
                distanceMeters = obj.optDouble("distanceMeters", 0.0),
                avgSpeedKmh = obj.optDouble("avgSpeedKmh", 0.0),
                maxSpeedKmh = obj.optDouble("maxSpeedKmh", 0.0),
                splits = decodeSplits(splitsArr),
                funFactText = obj.optString("funFactText", ""),
                funFactCategory = obj.optString("funFactCategory", "track"),
                steps = obj.optInt("steps", 0),
                routePoints = decodeRoute(routeArr)
            )
            insertSession(session)
            existingKeys.add(key)
            imported++
        }
        return imported
    }

    fun getAllSessions(): List<WorkoutSession> {
        val list = mutableListOf<WorkoutSession>()
        val db = readableDatabase
        db.query(
            TABLE_SESSIONS,
            null,
            null,
            null,
            null,
            null,
            "$COL_START_TIME DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(readCursor(cursor))
            }
        }
        return list
    }

    fun getSessionById(id: Long): WorkoutSession? {
        val db = readableDatabase
        db.query(
            TABLE_SESSIONS,
            null,
            "$COL_ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) readCursor(cursor) else null
        }
    }

    private fun readCursor(cursor: android.database.Cursor): WorkoutSession {
        val stepsIdx = cursor.getColumnIndex(COL_STEPS)
        val routeIdx = cursor.getColumnIndex(COL_ROUTE_JSON)
        return WorkoutSession(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
            title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
            sportType = SportType.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(COL_SPORT_TYPE))),
            startTimeMillis = cursor.getLong(cursor.getColumnIndexOrThrow(COL_START_TIME)),
            endTimeMillis = cursor.getLong(cursor.getColumnIndexOrThrow(COL_END_TIME)),
            movingSeconds = cursor.getLong(cursor.getColumnIndexOrThrow(COL_MOVING_SECONDS)),
            elapsedSeconds = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ELAPSED_SECONDS)),
            distanceMeters = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_DISTANCE_METERS)),
            avgSpeedKmh = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AVG_SPEED)),
            maxSpeedKmh = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_MAX_SPEED)),
            splits = decodeSplits(cursor.getString(cursor.getColumnIndexOrThrow(COL_SPLITS_JSON))),
            funFactText = cursor.getString(cursor.getColumnIndexOrThrow(COL_FUN_FACT_TEXT)),
            funFactCategory = cursor.getString(cursor.getColumnIndexOrThrow(COL_FUN_FACT_CAT)),
            steps = if (stepsIdx >= 0) cursor.getInt(stepsIdx) else 0,
            routePoints = if (routeIdx >= 0) decodeRoute(cursor.getString(routeIdx)) else emptyList()
        )
    }

    private fun encodeSplits(splits: List<KmSplit>): String {
        val arr = JSONArray()
        splits.forEach { split ->
            arr.put(
                JSONObject().apply {
                    put("kmIndex", split.kmIndex)
                    put("durationSeconds", split.durationSeconds)
                    put("avgSpeedKmh", split.avgSpeedKmh)
                    put("paceSecondsPerKm", split.paceSecondsPerKm)
                    put("isPartial", split.isPartial)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeSplits(json: String): List<KmSplit> {
        val result = mutableListOf<KmSplit>()
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                KmSplit(
                    kmIndex = obj.getInt("kmIndex"),
                    durationSeconds = obj.getLong("durationSeconds"),
                    avgSpeedKmh = obj.getDouble("avgSpeedKmh"),
                    paceSecondsPerKm = obj.getLong("paceSecondsPerKm"),
                    isPartial = obj.optBoolean("isPartial", false)
                )
            )
        }
        return result
    }

    private fun encodeRoute(points: List<RoutePoint>): String {
        val arr = JSONArray()
        points.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("lat", p.latitude)
                    put("lon", p.longitude)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeRoute(json: String): List<RoutePoint> {
        val result = mutableListOf<RoutePoint>()
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return result
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(RoutePoint(obj.getDouble("lat"), obj.getDouble("lon")))
        }
        return result
    }

    companion object {
        private const val DB_NAME = "spoint_workouts.db"
        private const val DB_VERSION = 2

        private const val TABLE_SESSIONS = "workout_sessions"
        private const val COL_ID = "id"
        private const val COL_TITLE = "title"
        private const val COL_SPORT_TYPE = "sport_type"
        private const val COL_START_TIME = "start_time"
        private const val COL_END_TIME = "end_time"
        private const val COL_MOVING_SECONDS = "moving_seconds"
        private const val COL_ELAPSED_SECONDS = "elapsed_seconds"
        private const val COL_DISTANCE_METERS = "distance_meters"
        private const val COL_AVG_SPEED = "avg_speed"
        private const val COL_MAX_SPEED = "max_speed"
        private const val COL_SPLITS_JSON = "splits_json"
        private const val COL_FUN_FACT_TEXT = "fun_fact_text"
        private const val COL_FUN_FACT_CAT = "fun_fact_cat"
        private const val COL_STEPS = "steps"
        private const val COL_ROUTE_JSON = "route_json"
    }
}
