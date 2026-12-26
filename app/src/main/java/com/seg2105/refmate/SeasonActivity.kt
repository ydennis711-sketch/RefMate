package com.seg2105.refmate

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SeasonActivity : AppCompatActivity() {

    private lateinit var db: MatchDatabase
    private lateinit var yearSpinner: Spinner
    private var years = listOf<String>()
    private var chosenYear = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showScreen(R.layout.activity_season)
        db = MatchDatabase(this)
        chosenYear = savedInstanceState?.getString("year") ?: ""
        yearSpinner = findViewById(R.id.yearSpinner)

        yearSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                chosenYear = years[position]
                showYear()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    // Also runs after ticking off a payment, so the totals stay right
    override fun onResume() {
        super.onResume()
        // Dates look like 2026-12-25, so the first 4 letters are the year
        years = finishedMatches().map { it.date.take(4) }.distinct().sortedDescending()
        yearSpinner.visibility = if (years.isEmpty()) View.GONE else View.VISIBLE
        yearSpinner.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, years)
        if (chosenYear !in years) chosenYear = years.firstOrNull() ?: ""
        if (years.isNotEmpty()) yearSpinner.setSelection(years.indexOf(chosenYear))
        showYear()
    }

    private fun finishedMatches() = db.getMatches().filter { it.phase == Phase.FULL_TIME }

    private fun showYear() {
        val matches = finishedMatches().filter { it.date.startsWith(chosenYear) }
        val totals = seasonTotals(matches, matches.flatMap { db.getEvents(it.id) })

        findViewById<TextView>(R.id.totalsText).text = listOf(
            "Matches: ${totals.matches}",
            "Earned: ${money(totals.earnedCents)}",
            "Still owed: ${money(totals.owedCents)}",
            "Goals: ${totals.goals}",
            "Yellow cards: ${totals.yellows}",
            "Red cards: ${totals.reds}"
        ).joinToString("\n")

        val box = findViewById<LinearLayout>(R.id.matchesBox)
        box.removeAllViews()
        for (match in matches) {
            val row = layoutInflater.inflate(R.layout.row_match, box, false) as TextView
            val pay = when {
                match.feeCents == 0 -> "No pay set"
                match.paid -> "${money(match.feeCents)}, paid"
                else -> "${money(match.feeCents)}, not paid yet"
            }
            row.text = "${match.date}  ${match.home} v ${match.away}\n$pay"
            row.setOnClickListener {
                startActivity(Intent(this, ReportActivity::class.java).putExtra("matchId", match.id))
            }
            box.addView(row)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("year", chosenYear)
    }
}
