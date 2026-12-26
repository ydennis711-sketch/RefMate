package com.seg2105.refmate

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ReportActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showScreen(R.layout.activity_report)

        val db = MatchDatabase(this)
        val match = db.getMatch(intent.getLongExtra("matchId", 0))
        if (match == null) {
            finish()
            return
        }

        val report = reportText(match, db.getEvents(match.id))
        findViewById<TextView>(R.id.reportText).text = report

        findViewById<Button>(R.id.shareButton).setOnClickListener {
            val send = Intent(Intent.ACTION_SEND)
            send.type = "text/plain"
            send.putExtra(Intent.EXTRA_TEXT, report)
            startActivity(Intent.createChooser(send, "Share match report"))
        }

        findViewById<Button>(R.id.deleteButton).setOnClickListener {
            confirm("Delete this match? This can't be undone.") {
                db.deleteMatch(match.id)
                finish()
            }
        }
    }
}
