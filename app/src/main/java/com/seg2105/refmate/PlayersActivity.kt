package com.seg2105.refmate

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

// Type or paste both team lists before the match
class PlayersActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showScreen(R.layout.activity_players)

        val db = MatchDatabase(this)
        val match = db.getMatch(intent.getLongExtra("matchId", 0))
        if (match == null) {
            finish()
            return
        }

        val homeInput = findViewById<EditText>(R.id.homePlayersInput)
        val awayInput = findViewById<EditText>(R.id.awayPlayersInput)
        val errorText = findViewById<TextView>(R.id.errorText)
        findViewById<TextView>(R.id.homeLabel).text = match.home
        findViewById<TextView>(R.id.awayLabel).text = match.away

        // After a rotation Android puts back what was typed, so only fill these once
        if (savedInstanceState == null) {
            val players = db.getPlayers(match.id)
            homeInput.setText(teamListText(Team.HOME, players))
            awayInput.setText(teamListText(Team.AWAY, players))
        }

        findViewById<Button>(R.id.savePlayersButton).setOnClickListener {
            val home = parseTeamList(Team.HOME, homeInput.text.toString())
            val away = parseTeamList(Team.AWAY, awayInput.text.toString())
            val problem = when {
                home.problem != null -> "${match.home}: ${home.problem}"
                away.problem != null -> "${match.away}: ${away.problem}"
                else -> null
            }
            if (problem != null) {
                errorText.text = problem
            } else {
                db.savePlayers(match.id, home.players + away.players)
                finish()
            }
        }
    }
}
