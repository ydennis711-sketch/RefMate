package com.seg2105.refmate

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView

// One card in the match list
class MatchAdapter(
    context: Context,
    private val matches: List<Match>,
    private val db: MatchDatabase
) : ArrayAdapter<Match>(context, R.layout.row_match_card, matches) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        // Android hands back a card that scrolled away, so it can be used again
        val row = convertView
            ?: LayoutInflater.from(context).inflate(R.layout.row_match_card, parent, false)
        val match = matches[position]
        val events = db.getEvents(match.id)

        row.findViewById<TextView>(R.id.rowHome).text = match.home
        row.findViewById<TextView>(R.id.rowAway).text = match.away
        row.findViewById<TextView>(R.id.rowHomeGoals).text = "${goalsFor(Team.HOME, events)}"
        row.findViewById<TextView>(R.id.rowAwayGoals).text = "${goalsFor(Team.AWAY, events)}"
        row.findViewById<View>(R.id.rowLive).visibility =
            if (match.isLive()) View.VISIBLE else View.GONE

        val status = when {
            match.isLive() -> ""
            match.phase == Phase.BEFORE -> ", not started"
            else -> ", full time"
        }
        row.findViewById<TextView>(R.id.rowDetails).text = "${whenText(match)}, ${match.ageGroup}$status"
        return row
    }
}
