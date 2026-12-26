package com.seg2105.refmate

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider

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
        val events = db.getEvents(match.id)
        val players = db.getPlayers(match.id)
        val report = reportText(match, events, players)
        findViewById<TextView>(R.id.reportText).text = report

        // The pay comes from the age group. The ref only ticks it off, and that saves right away.
        findViewById<TextView>(R.id.payText).text = "Your pay: ${money(match.feeCents)}"
        val paidBox = findViewById<CheckBox>(R.id.paidBox)
        paidBox.isChecked = match.paid
        paidBox.setOnClickListener {
            match.paid = paidBox.isChecked
            db.updateMatch(match)
        }

        findViewById<Button>(R.id.pdfButton).setOnClickListener {
            val file = ReportPdf(match, events, players).create(this)
            // Lets the app you pick read this one file and nothing else
            val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
            val send = Intent(Intent.ACTION_SEND)
            send.type = "application/pdf"
            send.putExtra(Intent.EXTRA_STREAM, uri)
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(Intent.createChooser(send, "Share PDF report"))
        }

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
