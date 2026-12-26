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
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

enum class EventKind(val title: String) { GOAL("Goal"), CARD("Card"), SUB("Substitution") }

// Asks for the details of a goal, card or sub, then hands back the finished event
fun AppCompatActivity.askForEvent(
    match: Match, players: List<Player>, kind: EventKind, minute: String, onSave: (MatchEvent) -> Unit
) {
    val view = layoutInflater.inflate(R.layout.dialog_event, null)
    val teamGroup = view.findViewById<RadioGroup>(R.id.teamGroup)
    val cardGroup = view.findViewById<RadioGroup>(R.id.cardGroup)
    val reasonSpinner = view.findViewById<Spinner>(R.id.reasonSpinner)
    val playerInput = view.findViewById<EditText>(R.id.playerInput)
    val playerOnInput = view.findViewById<EditText>(R.id.playerOnInput)
    val playerChips = view.findViewById<ChipGroup>(R.id.playerChips)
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

    // Shows the chosen team's players, so the ref can tap one instead of typing
    fun showPlayers() {
        val team = if (teamGroup.checkedRadioButtonId == R.id.homeRadio) Team.HOME else Team.AWAY
        playerChips.removeAllViews()
        for (player in players.filter { it.team == team }) {
            val chip = Chip(this)
            chip.text = "${player.number} ${player.name}".trim()
            chip.setOnClickListener {
                // For a sub, the first tap is the player off and the second is the player on
                val pickingOn = kind == EventKind.SUB &&
                    playerInput.text.toString().isNotEmpty() &&
                    playerOnInput.text.toString().isEmpty()
                if (pickingOn) {
                    playerOnInput.setText(player.number)
                } else {
                    playerInput.setText(player.number)
                    playerOnInput.setText("")
                }
            }
            playerChips.addView(chip)
        }
    }
    teamGroup.setOnCheckedChangeListener { _, _ ->
        playerInput.setText("")
        playerOnInput.setText("")
        showPlayers()
    }

    val dialog = AlertDialog.Builder(this)
        .setTitle("${kind.title}, minute $minute")
        .setView(view)
        .setPositiveButton("Save", null)
        .setNegativeButton("Cancel", null)
        .create()
    dialog.show()

    // Set here and not above, so the box stays open when something is missing
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
        val player = cleanNumber(playerInput.text.toString())
        val playerOn = cleanNumber(playerOnInput.text.toString())
        val problem = when {
            teamGroup.checkedRadioButtonId == View.NO_ID -> "Choose a team"
            kind != EventKind.GOAL && player.isEmpty() -> "Enter the player number"
            kind == EventKind.SUB && playerOn.isEmpty() -> "Enter the player coming on"
            kind == EventKind.SUB && playerOn == player -> "Choose two different players"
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

// 07 and 7 are the same player
private fun cleanNumber(text: String): String = text.toIntOrNull()?.toString() ?: ""
