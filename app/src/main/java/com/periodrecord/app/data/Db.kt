package com.periodrecord.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

class Db(context: Context) : SQLiteOpenHelper(context.applicationContext, "period.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE periods(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "start_date TEXT NOT NULL, " +
                "end_date TEXT, " +
                "long_tip_shown INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE days(" +
                "date TEXT PRIMARY KEY, " +
                "mood INTEGER, " +
                "note TEXT, " +
                "ovulation INTEGER NOT NULL DEFAULT 0)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1，暂无升级逻辑
    }

    fun loadPeriods(): List<Period> {
        val out = ArrayList<Period>()
        readableDatabase.rawQuery(
            "SELECT id, start_date, end_date, long_tip_shown FROM periods ORDER BY start_date", null
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val start = LocalDate.parse(c.getString(1))
                val end = if (c.isNull(2)) null else LocalDate.parse(c.getString(2))
                val shown = c.getInt(3) != 0
                out.add(Period(id, start, end, shown))
            }
        }
        return out
    }

    fun loadDays(): Map<LocalDate, DayEntry> {
        val out = HashMap<LocalDate, DayEntry>()
        readableDatabase.rawQuery(
            "SELECT date, mood, note, ovulation FROM days", null
        ).use { c ->
            while (c.moveToNext()) {
                val date = LocalDate.parse(c.getString(0))
                val mood = if (c.isNull(1)) null else c.getInt(1)
                val note = if (c.isNull(2)) null else c.getString(2)
                val ov = c.getInt(3) != 0
                out[date] = DayEntry(date, mood, note?.takeIf { it.isNotEmpty() }, ov)
            }
        }
        return out
    }

    fun replacePeriods(list: List<Period>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("periods", null, null)
            for (p in list) {
                val cv = ContentValues()
                if (p.id > 0) cv.put("id", p.id)
                cv.put("start_date", p.start.toString())
                if (p.end != null) cv.put("end_date", p.end.toString()) else cv.putNull("end_date")
                cv.put("long_tip_shown", if (p.longTipShown) 1 else 0)
                db.insert("periods", null, cv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun setLongTipShown(id: Long, shown: Boolean) {
        val cv = ContentValues()
        cv.put("long_tip_shown", if (shown) 1 else 0)
        writableDatabase.update("periods", cv, "id=?", arrayOf(id.toString()))
    }

    fun setPeriodEnd(id: Long, end: LocalDate) {
        val cv = ContentValues()
        cv.put("end_date", end.toString())
        writableDatabase.update("periods", cv, "id=?", arrayOf(id.toString()))
    }

    /** 写入某天的记录；若心情/备注/排卵日都为空则删除该行。 */
    fun upsertDay(date: LocalDate, mood: Int?, note: String?, ovulation: Boolean) {
        val noteClean = note?.takeIf { it.isNotEmpty() }
        if (mood == null && noteClean == null && !ovulation) {
            writableDatabase.delete("days", "date=?", arrayOf(date.toString()))
            return
        }
        val cv = ContentValues()
        cv.put("date", date.toString())
        if (mood != null) cv.put("mood", mood) else cv.putNull("mood")
        if (noteClean != null) cv.put("note", noteClean) else cv.putNull("note")
        cv.put("ovulation", if (ovulation) 1 else 0)
        writableDatabase.insertWithOnConflict("days", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun clearAll() {
        val db = writableDatabase
        db.delete("periods", null, null)
        db.delete("days", null, null)
    }
}
