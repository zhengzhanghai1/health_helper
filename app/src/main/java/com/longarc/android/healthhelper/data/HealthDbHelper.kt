package com.longarc.android.healthhelper.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.longarc.android.healthhelper.model.BloodPressureRecord
import com.longarc.android.healthhelper.model.BloodPressureStats
import com.longarc.android.healthhelper.model.BloodPressureType
import com.longarc.android.healthhelper.model.BloodSugarRecord
import com.longarc.android.healthhelper.model.BloodSugarState
import com.longarc.android.healthhelper.model.BloodSugarStats
import com.longarc.android.healthhelper.model.BloodSugarType
import com.longarc.android.healthhelper.model.HeartRateRecord
import com.longarc.android.healthhelper.model.RecordKind
import com.longarc.android.healthhelper.model.Reminder
import com.longarc.android.healthhelper.util.HealthRules

// 本地数据层：负责建表、增删改查和统计查询。
class HealthDbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        // 首次安装建表：心率、血压、血糖和提醒。
        db.execSQL(
            """
            CREATE TABLE heart_rate_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                bpm INTEGER NOT NULL,
                measured_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE blood_pressure_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                systolic INTEGER NOT NULL,
                diastolic INTEGER NOT NULL,
                pulse INTEGER NOT NULL,
                measured_at INTEGER NOT NULL,
                type TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE blood_sugar_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                value_mmol_l REAL NOT NULL,
                state TEXT NOT NULL,
                measured_at INTEGER NOT NULL,
                type TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE reminders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                kind TEXT NOT NULL,
                hour INTEGER NOT NULL,
                minute INTEGER NOT NULL,
                weekdays_mask INTEGER NOT NULL,
                enabled INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // 当前版本使用重建表策略，适合本地轻量健康记录场景。
        db.execSQL("DROP TABLE IF EXISTS heart_rate_records")
        db.execSQL("DROP TABLE IF EXISTS blood_pressure_records")
        db.execSQL("DROP TABLE IF EXISTS blood_sugar_records")
        db.execSQL("DROP TABLE IF EXISTS reminders")
        onCreate(db)
    }

    fun addHeartRate(bpm: Int, measuredAt: Long): Long {
        val values = ContentValues().apply {
            put("bpm", bpm)
            put("measured_at", measuredAt)
        }
        return writableDatabase.insert("heart_rate_records", null, values)
    }

    fun getHeartRateHistory(limit: Int = 200): List<HeartRateRecord> {
        val cursor = readableDatabase.rawQuery(
            "SELECT id,bpm,measured_at FROM heart_rate_records ORDER BY measured_at DESC LIMIT ?",
            arrayOf(limit.toString())
        )
        return cursor.use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        HeartRateRecord(
                            id = c.getLong(0),
                            bpm = c.getInt(1),
                            measuredAt = c.getLong(2)
                        )
                    )
                }
            }
        }
    }

    fun getLatestHeartRate(): HeartRateRecord? {
        return getHeartRateHistory(1).firstOrNull()
    }

    fun addBloodPressure(systolic: Int, diastolic: Int, pulse: Int, measuredAt: Long): Long {
        // 保存时固化血压类型，后续历史页和图表可直接使用。
        val type = HealthRules.classifyBloodPressure(systolic, diastolic)
        val values = ContentValues().apply {
            put("systolic", systolic)
            put("diastolic", diastolic)
            put("pulse", pulse)
            put("measured_at", measuredAt)
            put("type", type.name)
        }
        return writableDatabase.insert("blood_pressure_records", null, values)
    }

    fun getBloodPressureHistory(limit: Int = 200): List<BloodPressureRecord> {
        val cursor = readableDatabase.rawQuery(
            "SELECT id,systolic,diastolic,pulse,measured_at,type FROM blood_pressure_records ORDER BY measured_at DESC LIMIT ?",
            arrayOf(limit.toString())
        )
        return cursor.use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        BloodPressureRecord(
                            id = c.getLong(0),
                            systolic = c.getInt(1),
                            diastolic = c.getInt(2),
                            pulse = c.getInt(3),
                            measuredAt = c.getLong(4),
                            type = BloodPressureType.valueOf(c.getString(5))
                        )
                    )
                }
            }
        }
    }

    fun getLatestBloodPressure(): BloodPressureRecord? {
        return getBloodPressureHistory(1).firstOrNull()
    }

    fun getBloodPressureById(id: Long): BloodPressureRecord? {
        val c = readableDatabase.rawQuery(
            "SELECT id,systolic,diastolic,pulse,measured_at,type FROM blood_pressure_records WHERE id=? LIMIT 1",
            arrayOf(id.toString())
        )
        return c.use {
            if (!it.moveToFirst()) return@use null
            BloodPressureRecord(
                id = it.getLong(0),
                systolic = it.getInt(1),
                diastolic = it.getInt(2),
                pulse = it.getInt(3),
                measuredAt = it.getLong(4),
                type = BloodPressureType.valueOf(it.getString(5))
            )
        }
    }

    fun deleteBloodPressure(id: Long) {
        writableDatabase.delete("blood_pressure_records", "id=?", arrayOf(id.toString()))
    }

    fun getBloodPressureStats(start: Long, end: Long): BloodPressureStats {
        // 统计在 SQL 层一次聚合完成，减少内存遍历。
        val c = readableDatabase.rawQuery(
            """
            SELECT
                COALESCE(MAX(systolic), 0),
                COALESCE(MIN(systolic), 0),
                COALESCE(AVG(systolic), 0),
                COALESCE(MAX(diastolic), 0),
                COALESCE(MIN(diastolic), 0),
                COALESCE(AVG(diastolic), 0),
                COUNT(*)
            FROM blood_pressure_records
            WHERE measured_at BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(start.toString(), end.toString())
        )
        return c.use {
            it.moveToFirst()
            BloodPressureStats(
                maxSystolic = it.getInt(0),
                minSystolic = it.getInt(1),
                avgSystolic = it.getDouble(2),
                maxDiastolic = it.getInt(3),
                minDiastolic = it.getInt(4),
                avgDiastolic = it.getDouble(5),
                total = it.getInt(6)
            )
        }
    }

    fun getBloodPressureTypeCounts(start: Long, end: Long): Map<BloodPressureType, Int> {
        // 先补齐全部类型为 0，避免图表缺项。
        val counts = mutableMapOf<BloodPressureType, Int>().apply {
            BloodPressureType.entries.forEach { put(it, 0) }
        }
        val c = readableDatabase.rawQuery(
            """
            SELECT type, COUNT(*)
            FROM blood_pressure_records
            WHERE measured_at BETWEEN ? AND ?
            GROUP BY type
            """.trimIndent(),
            arrayOf(start.toString(), end.toString())
        )
        c.use {
            while (it.moveToNext()) {
                counts[BloodPressureType.valueOf(it.getString(0))] = it.getInt(1)
            }
        }
        return counts
    }

    fun addBloodSugar(valueMmolL: Double, state: BloodSugarState, measuredAt: Long): Long {
        // 血糖类型依赖测量状态，入库时一并计算更稳定。
        val type = HealthRules.classifyBloodSugar(valueMmolL, state)
        val values = ContentValues().apply {
            put("value_mmol_l", valueMmolL)
            put("state", state.name)
            put("measured_at", measuredAt)
            put("type", type.name)
        }
        return writableDatabase.insert("blood_sugar_records", null, values)
    }

    fun getBloodSugarHistory(state: BloodSugarState = BloodSugarState.ALL, limit: Int = 200): List<BloodSugarRecord> {
        // ALL 表示不过滤状态，其它状态走 WHERE 精确筛选。
        val (sql, args) = if (state == BloodSugarState.ALL) {
            "SELECT id,value_mmol_l,state,measured_at,type FROM blood_sugar_records ORDER BY measured_at DESC LIMIT ?" to
                arrayOf(limit.toString())
        } else {
            "SELECT id,value_mmol_l,state,measured_at,type FROM blood_sugar_records WHERE state=? ORDER BY measured_at DESC LIMIT ?" to
                arrayOf(state.name, limit.toString())
        }

        val cursor = readableDatabase.rawQuery(sql, args)
        return cursor.use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        BloodSugarRecord(
                            id = c.getLong(0),
                            valueMmolL = c.getDouble(1),
                            state = BloodSugarState.valueOf(c.getString(2)),
                            measuredAt = c.getLong(3),
                            type = BloodSugarType.valueOf(c.getString(4))
                        )
                    )
                }
            }
        }
    }

    fun getLatestBloodSugar(state: BloodSugarState = BloodSugarState.ALL): BloodSugarRecord? {
        return getBloodSugarHistory(state, 1).firstOrNull()
    }

    fun getBloodSugarById(id: Long): BloodSugarRecord? {
        val c = readableDatabase.rawQuery(
            "SELECT id,value_mmol_l,state,measured_at,type FROM blood_sugar_records WHERE id=? LIMIT 1",
            arrayOf(id.toString())
        )
        return c.use {
            if (!it.moveToFirst()) return@use null
            BloodSugarRecord(
                id = it.getLong(0),
                valueMmolL = it.getDouble(1),
                state = BloodSugarState.valueOf(it.getString(2)),
                measuredAt = it.getLong(3),
                type = BloodSugarType.valueOf(it.getString(4))
            )
        }
    }

    fun deleteBloodSugar(id: Long) {
        writableDatabase.delete("blood_sugar_records", "id=?", arrayOf(id.toString()))
    }

    fun getBloodSugarStats(state: BloodSugarState = BloodSugarState.ALL): BloodSugarStats {
        // 汇总“当前状态”下的最新值、3日均值、总均值和总条数。
        val baseWhere = if (state == BloodSugarState.ALL) "" else "WHERE state='${state.name}'"
        val latest = getLatestBloodSugar(state)?.valueMmolL ?: 0.0
        val c = readableDatabase.rawQuery(
            "SELECT COALESCE(AVG(value_mmol_l),0), COUNT(*) FROM blood_sugar_records $baseWhere",
            emptyArray()
        )
        val totalAvgAndCount = c.use {
            it.moveToFirst()
            it.getDouble(0) to it.getInt(1)
        }

        val since3Days = System.currentTimeMillis() - 3L * 24 * 60 * 60 * 1000
        val c3 = if (state == BloodSugarState.ALL) {
            readableDatabase.rawQuery(
                "SELECT COALESCE(AVG(value_mmol_l),0) FROM blood_sugar_records WHERE measured_at >= ?",
                arrayOf(since3Days.toString())
            )
        } else {
            readableDatabase.rawQuery(
                "SELECT COALESCE(AVG(value_mmol_l),0) FROM blood_sugar_records WHERE measured_at >= ? AND state=?",
                arrayOf(since3Days.toString(), state.name)
            )
        }
        val avg3Days = c3.use {
            it.moveToFirst()
            it.getDouble(0)
        }

        return BloodSugarStats(
            latest = latest,
            avg3Days = avg3Days,
            avgTotal = totalAvgAndCount.first,
            total = totalAvgAndCount.second
        )
    }

    fun getBloodSugarTypeCounts(state: BloodSugarState = BloodSugarState.ALL): Map<BloodSugarType, Int> {
        // 统计血糖类型分布，用于环形统计图。
        val counts = mutableMapOf<BloodSugarType, Int>().apply {
            BloodSugarType.entries.forEach { put(it, 0) }
        }

        val (sql, args) = if (state == BloodSugarState.ALL) {
            "SELECT type, COUNT(*) FROM blood_sugar_records GROUP BY type" to emptyArray<String>()
        } else {
            "SELECT type, COUNT(*) FROM blood_sugar_records WHERE state=? GROUP BY type" to arrayOf(state.name)
        }

        val c = readableDatabase.rawQuery(sql, args)
        c.use {
            while (it.moveToNext()) {
                counts[BloodSugarType.valueOf(it.getString(0))] = it.getInt(1)
            }
        }
        return counts
    }

    fun addReminder(kind: RecordKind, hour: Int, minute: Int, weekdaysMask: Int, enabled: Boolean = true): Long {
        // 新建提醒默认启用，减少用户额外一步操作。
        val values = ContentValues().apply {
            put("kind", kind.name)
            put("hour", hour)
            put("minute", minute)
            put("weekdays_mask", weekdaysMask)
            put("enabled", if (enabled) 1 else 0)
        }
        return writableDatabase.insert("reminders", null, values)
    }

    fun getReminders(): List<Reminder> {
        val c = readableDatabase.rawQuery(
            "SELECT id,kind,hour,minute,weekdays_mask,enabled FROM reminders ORDER BY hour, minute",
            emptyArray()
        )
        return c.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.toReminder())
                }
            }
        }
    }

    fun deleteReminder(id: Long) {
        writableDatabase.delete("reminders", "id=?", arrayOf(id.toString()))
    }

    fun updateReminderEnabled(id: Long, enabled: Boolean) {
        val values = ContentValues().apply {
            put("enabled", if (enabled) 1 else 0)
        }
        writableDatabase.update("reminders", values, "id=?", arrayOf(id.toString()))
    }

    fun seedIfEmpty() {
        // 仅在全新安装无数据时写入演示数据，方便首次体验。
        if (getBloodPressureHistory(1).isNotEmpty() || getBloodSugarHistory(limit = 1).isNotEmpty()) return

        val now = System.currentTimeMillis()
        addBloodPressure(121, 86, 60, now - 60 * 60 * 1000)
        addBloodPressure(101, 69, 60, now - 2 * 60 * 60 * 1000)
        addBloodPressure(94, 69, 60, now - 3 * 60 * 60 * 1000)

        addBloodSugar(8.5, BloodSugarState.BEFORE_WORKOUT, now - 10 * 60 * 1000)
        addBloodSugar(6.5, BloodSugarState.AFTER_EATING_1H, now - 30 * 60 * 1000)
        addBloodSugar(4.0, BloodSugarState.DEFAULT, now - 3L * 24 * 60 * 60 * 1000)
    }

    private fun Cursor.toReminder(): Reminder {
        return Reminder(
            id = getLong(0),
            kind = RecordKind.valueOf(getString(1)),
            hour = getInt(2),
            minute = getInt(3),
            weekdaysMask = getInt(4),
            enabled = getInt(5) == 1
        )
    }

    companion object {
        private const val DB_NAME = "health_helper.db"
        private const val DB_VERSION = 1
    }
}
