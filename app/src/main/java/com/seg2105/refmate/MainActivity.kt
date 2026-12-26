package com.seg2105.refmate

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

// The first screen: all saved matches
class MainActivity : AppCompatActivity() {

    private lateinit var db: MatchDatabase
    private var matches = listOf<Match>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showScreen(R.layout.activity_main)
        db = MatchDatabase(this)

        findViewById<Button>(R.id.newMatchButton).setOnClickListener {
            if (matches.any { it.isLive() }) {
                Toast.makeText(this, "Finish the live match first", Toast.LENGTH_LONG).show()
            } else {
                startActivity(Intent(this, NewMatchActivity::class.java))
            }
        }

        findViewById<ListView>(R.id.matchList).setOnItemClickListener { _, _, position, _ ->
            val match = matches[position]
            val screen = if (match.phase == Phase.FULL_TIME) ReportActivity::class.java
                else MatchActivity::class.java
            startActivity(Intent(this, screen).putExtra("matchId", match.id))
        }

        findViewById<Button>(R.id.seasonButton).setOnClickListener {
            startActivity(Intent(this, SeasonActivity::class.java))
        }

        // Hold a match to delete it
        findViewById<ListView>(R.id.matchList).setOnItemLongClickListener { _, _, position, _ ->
            val match = matches[position]
            if (match.isLive()) {
                Toast.makeText(this, "End the match before deleting it", Toast.LENGTH_LONG).show()
            } else {
                confirm("Delete ${match.home} v ${match.away}? This can't be undone.") {
                    db.deleteMatch(match.id)
                    showMatches()
                }
            }
            true
        }
    }

    // Runs every time this screen comes back, so the list is always up to date
    override fun onResume() {
        super.onResume()
        showMatches()
    }

    private fun showMatches() {
        matches = db.getMatches()
        findViewById<View>(R.id.emptyText).visibility =
            if (matches.isEmpty()) View.VISIBLE else View.GONE
        findViewById<ListView>(R.id.matchList).adapter =
            ArrayAdapter(this, R.layout.row_match, matches.map { describe(it) })
    }

    private fun describe(match: Match): String {
        val status = when {
            match.isLive() -> "LIVE"
            match.phase == Phase.BEFORE -> "Not started"
            else -> "Full time"
        }
        return "${scoreLine(match, db.getEvents(match.id))}\n${match.date}, ${match.ageGroup}, $status"
    }
}
