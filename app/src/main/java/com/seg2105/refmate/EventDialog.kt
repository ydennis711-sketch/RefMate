package com.seg2105.refmate

import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

enum class EventKind(val title: String) { GOAL("Goal"), CARD("Card"), SUB("Substitution") }

// Asks for the details of a goal, card or sub, then hands back the finished event
fun AppCompatActivity.askForEvent(
    match: Match, kind: EventKind, minute: String, onSave: (MatchEvent) -> Unit
) {
    val view = layoutInflater.inflate(R.layout.dialog_event, null)
    val teamGroup = view.findViewById<RadioGroup>(R.id.teamGroup)
    val cardGroup = view.findViewById<RadioGroup>(R.id.cardGroup)
    val reasonSpinner = view.findViewById<Spinner>(R.id.reasonSpinner)
    val playerInput = view.findViewById<EditText>(R.id.playerInput)
    val playerOnInput = view.findViewById<EditText>(R.id.playerOnInput)
    val errorText = view.findViewById<TextView>(R.id.errorText)

    view.findViewById<RadioButton>(R.id.homeRadio).text = match.home
    view.findViewById<RadioButton>(R.id.awayRadio).text = match.away
    if (kind != EventKind.CARD) {
        cardGroup.visibility = View.GONE
        reasonSpinner.visibility = View.GONE
    }
    if (kind != EventKind.SUB) playerOnInput.visibility = View.GONE
    playerInput.hint = when (kind) {
        EventKind.GOAL -> "Scorer's number (optional)"
        EventKind.CARD -> "Player number"
        EventKind.SUB -> "Player going off"
    }

    fun showReasons() {
        val reasons = if (cardGroup.checkedRadioButtonId == R.id.redRadio) redReasons else yellowReasons
        reasonSpinner.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, reasons)
    }
    showReasons()
    cardGroup.setOnCheckedChangeListener { _, _ -> showReasons() }

    val dialog = AlertDialog.Builder(this)
        .setTitle("${kind.title}, minute $minute")
        .setView(view)
        .setPositiveButton("Save", null)
        .setNegativeButton("Cancel", null)
        .create()
    dialog.show()

    // Set here and not above, so the box stays open when something is missing
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
        val player = playerInput.text.toString()
        val playerOn = playerOnInput.text.toString()
        val problem = when {
            teamGroup.checkedRadioButtonId == View.NO_ID -> "Choose a team"
            kind != EventKind.GOAL && player.isEmpty() -> "Enter the player number"
            kind == EventKind.SUB && playerOn.isEmpty() -> "Enter the player coming on"
            else -> null
        }
        if (problem != null) {
            errorText.text = problem
            return@setOnClickListener
        }

        val red = cardGroup.checkedRadioButtonId == R.id.redRadio
        val hasReason = kind == EventKind.CARD && reasonSpinner.selectedItemPosition > 0
        onSave(
            MatchEvent(
                matchId = match.id,
                type = when (kind) {
                    EventKind.GOAL -> EventType.GOAL
                    EventKind.SUB -> EventType.SUB
                    EventKind.CARD -> if (red) EventType.RED else EventType.YELLOW
                },
                team = if (teamGroup.checkedRadioButtonId == R.id.homeRadio) Team.HOME else Team.AWAY,
                minute = minute,
                player = player,
                playerOn = playerOn,
                reason = if (hasReason) reasonSpinner.selectedItem.toString() else ""
            )
        )
        dialog.dismiss()
    }
}
