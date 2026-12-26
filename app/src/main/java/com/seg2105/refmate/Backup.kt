package com.seg2105.refmate

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

// A match with everything that belongs to it
data class SavedMatch(val match: Match, val events: List<MatchEvent>, val players: List<Player>)

// Turns matches into text for a backup file, and back again
object Backup {

    fun write(saved: List<SavedMatch>): String {
        val list = JSONArray()
        for (item in saved) {
            val m = item.match
            val events = JSONArray()
            for (e in item.events) {
                events.put(
                    JSONObject()
                        .put("type", e.type.name).put("team", e.team.name)
                        .put("minute", e.minute).put("player", e.player)
                        .put("playerOn", e.playerOn).put("reason", e.reason)
                )
            }
            val players = JSONArray()
            for (p in item.players) {
                players.put(
                    JSONObject().put("team", p.team.name).put("number", p.number).put("name", p.name)
                )
            }
            list.put(
                JSONObject()
                    .put("home", m.home).put("away", m.away)
                    .put("date", m.date).put("kickoff", m.kickoff)
                    .put("field", m.field).put("ageGroup", m.ageGroup)
                    .put("halfMinutes", m.halfMinutes).put("halfTimeMinutes", m.halfTimeMinutes)
                    .put("phase", m.phase.name).put("phaseStartedAt", m.phaseStartedAt)
                    .put("feeCents", m.feeCents).put("paid", m.paid)
                    .put("events", events).put("players", players)
            )
        }
        return JSONObject().put("app", "RefMate").put("version", 1).put("matches", list).toString(2)
    }

    // Null means the file is not a RefMate backup, or it is damaged
    fun read(text: String): List<SavedMatch>? {
        return try {
            val root = JSONObject(text)
            require(root.getString("app") == "RefMate" && root.getInt("version") == 1)
            objects(root.getJSONArray("matches")).map { readMatch(it) }
        } catch (e: JSONException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        } catch (e: java.time.DateTimeException) {
            null
        }
    }

    private fun readMatch(o: JSONObject): SavedMatch {
        val match = Match(
            home = o.getString("home"),
            away = o.getString("away"),
            date = o.getString("date"),
            field = o.getString("field"),
            ageGroup = o.getString("ageGroup"),
            halfMinutes = o.getInt("halfMinutes"),
            halfTimeMinutes = o.getInt("halfTimeMinutes"),
            phase = Phase.valueOf(o.getString("phase")),
            phaseStartedAt = o.getLong("phaseStartedAt"),
            alerted = true,
            warned = true,
            feeCents = o.getInt("feeCents"),
            paid = o.getBoolean("paid"),
            kickoff = o.getString("kickoff")
        )
        // Check it here, so one bad match can't break the app later
        require(!match.isLive() && match.halfMinutes in 1..60 && match.halfTimeMinutes in 1..30)
        java.time.LocalDate.parse(match.date)
        kickoffTime(match)

        return SavedMatch(
            match,
            objects(o.getJSONArray("events")).map {
                MatchEvent(
                    matchId = 0,
                    type = EventType.valueOf(it.getString("type")),
                    team = Team.valueOf(it.getString("team")),
                    minute = it.getString("minute"),
                    player = it.getString("player"),
                    playerOn = it.getString("playerOn"),
                    reason = it.getString("reason")
                )
            },
            objects(o.getJSONArray("players")).map {
                Player(Team.valueOf(it.getString("team")), it.getString("number"), it.getString("name"))
            }
        )
    }

    private fun objects(array: JSONArray) = (0 until array.length()).map { array.getJSONObject(it) }

    // Loading the same backup twice must not add every match twice
    fun isSame(a: Match, b: Match): Boolean {
        return a.home == b.home && a.away == b.away && a.date == b.date &&
            a.kickoff == b.kickoff && a.ageGroup == b.ageGroup && a.phaseStartedAt == b.phaseStartedAt
    }
}
