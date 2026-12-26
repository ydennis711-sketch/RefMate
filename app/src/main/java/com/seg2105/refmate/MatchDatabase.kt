package com.seg2105.refmate

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MatchDatabase(context: Context) : SQLiteOpenHelper(context, "refmate.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE matches (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "home TEXT NOT NULL, away TEXT NOT NULL, date TEXT NOT NULL, field TEXT NOT NULL, " +
                "age_group TEXT NOT NULL, half_minutes INTEGER NOT NULL, " +
                "half_time_minutes INTEGER NOT NULL, phase TEXT NOT NULL, " +
                "phase_started_at INTEGER NOT NULL, stoppage_started_at INTEGER NOT NULL, " +
                "lost_ms INTEGER NOT NULL, alerted INTEGER NOT NULL, " +
                "fee_cents INTEGER NOT NULL DEFAULT 0, paid INTEGER NOT NULL DEFAULT 0, " +
                "kickoff TEXT NOT NULL DEFAULT '', warned INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE events (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "match_id INTEGER NOT NULL, type TEXT NOT NULL, team TEXT NOT NULL, " +
                "minute TEXT NOT NULL, player TEXT NOT NULL, player_on TEXT NOT NULL, " +
                "reason TEXT NOT NULL)"
        )
        createPlayers(db)
    }

    private fun createPlayers(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE players (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "match_id INTEGER NOT NULL, team TEXT NOT NULL, number TEXT NOT NULL, " +
                "name TEXT NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 2 added pay and team lists. Matches saved before that are kept.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE matches ADD COLUMN fee_cents INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE matches ADD COLUMN paid INTEGER NOT NULL DEFAULT 0")
            createPlayers(db)
        }
        // Version 3 added kickoff times and the 2 minute warning
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE matches ADD COLUMN kickoff TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE matches ADD COLUMN warned INTEGER NOT NULL DEFAULT 0")
        }
    }

    fun addMatch(match: Match): Long = writableDatabase.insertOrThrow("matches", null, values(match))

    fun updateMatch(match: Match) {
        writableDatabase.update("matches", values(match), "id = ?", arrayOf(match.id.toString()))
    }

    fun deleteMatch(id: Long) {
        writableDatabase.delete("events", "match_id = ?", arrayOf(id.toString()))
        writableDatabase.delete("players", "match_id = ?", arrayOf(id.toString()))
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
                        alerted = c.long("alerted") == 1L,
                        feeCents = c.long("fee_cents").toInt(),
                        paid = c.long("paid") == 1L,
                        kickoff = c.text("kickoff"),
                        warned = c.long("warned") == 1L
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

    // Replaces both team lists. All of it is saved, or none of it.
    fun savePlayers(matchId: Long, players: List<Player>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("players", "match_id = ?", arrayOf(matchId.toString()))
            for (player in players) {
                val values = ContentValues()
                values.put("match_id", matchId)
                values.put("team", player.team.name)
                values.put("number", player.number)
                values.put("name", player.name)
                db.insertOrThrow("players", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // Adds matches from a backup and returns how many were new. All of it is saved, or none of it.
    fun importMatches(saved: List<SavedMatch>): Int {
        val existing = getMatches()
        val fresh = saved.filter { item -> existing.none { Backup.isSame(it, item.match) } }
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (item in fresh) {
                val id = addMatch(item.match)
                item.events.forEach { addEvent(it.copy(matchId = id)) }
                savePlayers(id, item.players)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return fresh.size
    }

    fun getPlayers(matchId: Long): List<Player> {
        val players = mutableListOf<Player>()
        readableDatabase.rawQuery(
            "SELECT * FROM players WHERE match_id = ? ORDER BY id", arrayOf(matchId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                players.add(Player(Team.valueOf(c.text("team")), c.text("number"), c.text("name")))
            }
        }
        return players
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
        values.put("fee_cents", match.feeCents)
        values.put("paid", if (match.paid) 1 else 0)
        values.put("kickoff", match.kickoff)
        values.put("warned", if (match.warned) 1 else 0)
        return values
    }

    private fun Cursor.text(column: String): String = getString(getColumnIndexOrThrow(column))
    private fun Cursor.long(column: String): Long = getLong(getColumnIndexOrThrow(column))
}
