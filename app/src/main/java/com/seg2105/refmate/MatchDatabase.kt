package com.seg2105.refmate

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MatchDatabase(context: Context) : SQLiteOpenHelper(context, "refmate.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE matches (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "home TEXT NOT NULL, away TEXT NOT NULL, date TEXT NOT NULL, field TEXT NOT NULL, " +
                "age_group TEXT NOT NULL, half_minutes INTEGER NOT NULL, " +
                "half_time_minutes INTEGER NOT NULL, phase TEXT NOT NULL, " +
                "phase_started_at INTEGER NOT NULL, stoppage_started_at INTEGER NOT NULL, " +
                "lost_ms INTEGER NOT NULL, alerted INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE events (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "match_id INTEGER NOT NULL, type TEXT NOT NULL, team TEXT NOT NULL, " +
                "minute TEXT NOT NULL, player TEXT NOT NULL, player_on TEXT NOT NULL, " +
                "reason TEXT NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Nothing yet. When a table changes, raise the version and update it here.
    }

    fun addMatch(match: Match): Long = writableDatabase.insertOrThrow("matches", null, values(match))

    fun updateMatch(match: Match) {
        writableDatabase.update("matches", values(match), "id = ?", arrayOf(match.id.toString()))
    }

    fun deleteMatch(id: Long) {
        writableDatabase.delete("events", "match_id = ?", arrayOf(id.toString()))
        writableDatabase.delete("matches", "id = ?", arrayOf(id.toString()))
    }

    fun getMatch(id: Long): Match? = getMatches().find { it.id == id }

    // Newest first
    fun getMatches(): List<Match> {
        val matches = mutableListOf<Match>()
        readableDatabase.rawQuery("SELECT * FROM matches ORDER BY id DESC", null).use { c ->
            while (c.moveToNext()) {
                matches.add(
                    Match(
                        id = c.long("id"),
                        home = c.text("home"),
                        away = c.text("away"),
                        date = c.text("date"),
                        field = c.text("field"),
                        ageGroup = c.text("age_group"),
                        halfMinutes = c.long("half_minutes").toInt(),
                        halfTimeMinutes = c.long("half_time_minutes").toInt(),
                        phase = Phase.valueOf(c.text("phase")),
                        phaseStartedAt = c.long("phase_started_at"),
                        stoppageStartedAt = c.long("stoppage_started_at"),
                        lostMs = c.long("lost_ms"),
                        alerted = c.long("alerted") == 1L
                    )
                )
            }
        }
        return matches
    }

    fun addEvent(event: MatchEvent) {
        val values = ContentValues()
        values.put("match_id", event.matchId)
        values.put("type", event.type.name)
        values.put("team", event.team.name)
        values.put("minute", event.minute)
        values.put("player", event.player)
        values.put("player_on", event.playerOn)
        values.put("reason", event.reason)
        writableDatabase.insertOrThrow("events", null, values)
    }

    fun deleteEvent(id: Long) {
        writableDatabase.delete("events", "id = ?", arrayOf(id.toString()))
    }

    // In the order they happened
    fun getEvents(matchId: Long): List<MatchEvent> {
        val events = mutableListOf<MatchEvent>()
        readableDatabase.rawQuery(
            "SELECT * FROM events WHERE match_id = ? ORDER BY id", arrayOf(matchId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                events.add(
                    MatchEvent(
                        id = c.long("id"),
                        matchId = c.long("match_id"),
                        type = EventType.valueOf(c.text("type")),
                        team = Team.valueOf(c.text("team")),
                        minute = c.text("minute"),
                        player = c.text("player"),
                        playerOn = c.text("player_on"),
                        reason = c.text("reason")
                    )
                )
            }
        }
        return events
    }

    private fun values(match: Match): ContentValues {
        val values = ContentValues()
        values.put("home", match.home)
        values.put("away", match.away)
        values.put("date", match.date)
        values.put("field", match.field)
        values.put("age_group", match.ageGroup)
        values.put("half_minutes", match.halfMinutes)
        values.put("half_time_minutes", match.halfTimeMinutes)
        values.put("phase", match.phase.name)
        values.put("phase_started_at", match.phaseStartedAt)
        values.put("stoppage_started_at", match.stoppageStartedAt)
        values.put("lost_ms", match.lostMs)
        values.put("alerted", if (match.alerted) 1 else 0)
        return values
    }

    private fun Cursor.text(column: String): String = getString(getColumnIndexOrThrow(column))
    private fun Cursor.long(column: String): Long = getLong(getColumnIndexOrThrow(column))
}
