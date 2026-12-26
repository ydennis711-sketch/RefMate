package com.seg2105.refmate

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.time.LocalDate
import java.time.LocalTime

// Makes a new match, or changes one that hasn't started yet
class NewMatchActivity : AppCompatActivity() {

    private lateinit var db: MatchDatabase
    private lateinit var ageGroups: List<AgeGroup>
    private lateinit var homeInput: EditText
    private lateinit var awayInput: EditText
    private lateinit var fieldInput: EditText
    private lateinit var halfInput: EditText
    private lateinit var halfTimeInput: EditText
    private lateinit var ageSpinner: Spinner

    private var editing: Match? = null   // null means this is a new match
    private var date = LocalDate.now().toString()
    private var kickoff = ""
    private var payCents = 0
    private var lastPosition = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showScreen(R.layout.activity_new_match)
        db = MatchDatabase(this)
        ageGroups = AppSettings.ageGroups(this)
        editing = db.getMatch(intent.getLongExtra("matchId", 0))

        homeInput = findViewById(R.id.homeInput)
        awayInput = findViewById(R.id.awayInput)
        fieldInput = findViewById(R.id.fieldInput)
        halfInput = findViewById(R.id.halfInput)
        halfTimeInput = findViewById(R.id.halfTimeInput)
        ageSpinner = findViewById(R.id.ageSpinner)

        val old = editing
        if (savedInstanceState != null) {
            date = savedInstanceState.getString("date") ?: date
            kickoff = savedInstanceState.getString("kickoff") ?: ""
            payCents = savedInstanceState.getInt("payCents")
            lastPosition = savedInstanceState.getInt("lastPosition")
        } else if (old != null) {
            homeInput.setText(old.home)
            awayInput.setText(old.away)
            fieldInput.setText(old.field)
            halfInput.setText(old.halfMinutes.toString())
            halfTimeInput.setText(old.halfTimeMinutes.toString())
            date = old.date
            kickoff = old.kickoff
            payCents = old.feeCents
            lastPosition = ageGroups.indexOfFirst { it.name == old.ageGroup }
        }

        setUpAgeGroups()
        setUpDateAndTime()

        val startButton = findViewById<Button>(R.id.startMatchButton)
        val laterButton = findViewById<Button>(R.id.saveLaterButton)
        if (old != null) {
            findViewById<TextView>(R.id.titleText).text = "Change match"
            startButton.text = "Save changes"
            laterButton.visibility = View.GONE
        }
        startButton.setOnClickListener {
            val id = save()
            if (id != null) {
                if (old == null) {
                    startActivity(Intent(this, MatchActivity::class.java).putExtra("matchId", id))
                }
                finish()
            }
        }
        laterButton.setOnClickListener {
            if (save() != null) finish()
        }

        if (savedInstanceState == null) askForNotifications()
    }

    private fun setUpAgeGroups() {
        ageSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            ageGroups.map { it.name }
        )
        if (lastPosition >= 0) ageSpinner.setSelection(lastPosition)

        // Picking an age group fills in its pay and times
        ageSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position != lastPosition) {
                    lastPosition = position
                    payCents = ageGroups[position].payCents
                    halfInput.setText(ageGroups[position].halfMinutes.toString())
                    halfTimeInput.setText(ageGroups[position].halfTimeMinutes.toString())
                }
                findViewById<TextView>(R.id.payText).text = "Your pay: ${money(payCents)}"
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setUpDateAndTime() {
        val dateButton = findViewById<Button>(R.id.dateButton)
        val timeButton = findViewById<Button>(R.id.timeButton)

        fun showBoth() {
            dateButton.text = if (date == LocalDate.now().toString()) "Date: today" else "Date: $date"
            timeButton.text = if (kickoff.isEmpty()) "Kickoff: not set" else "Kickoff: $kickoff"
        }
        showBoth()

        dateButton.setOnClickListener {
            val shown = LocalDate.parse(date)
            // Android counts months from 0, so January is 0
            DatePickerDialog(this, { _, year, month, day ->
                date = LocalDate.of(year, month + 1, day).toString()
                showBoth()
            }, shown.year, shown.monthValue - 1, shown.dayOfMonth).show()
        }
        timeButton.setOnClickListener {
            val shown = if (kickoff.isEmpty()) LocalTime.of(18, 0) else LocalTime.parse(kickoff)
            TimePickerDialog(this, { _, hour, minute ->
                kickoff = LocalTime.of(hour, minute).toString()
                showBoth()
            }, shown.hour, shown.minute, true).show()
        }
    }

    // Returns the match's id, or null when something is missing
    private fun save(): Long? {
        val home = homeInput.text.toString().trim()
        val away = awayInput.text.toString().trim()
        val half = halfInput.text.toString().toIntOrNull()
        val halfTime = halfTimeInput.text.toString().toIntOrNull()

        if (home.isEmpty()) {
            homeInput.error = "Enter the home team"
            return null
        }
        if (away.isEmpty()) {
            awayInput.error = "Enter the away team"
            return null
        }
        if (half == null || half !in 1..60) {
            halfInput.error = "Enter 1 to 60"
            return null
        }
        if (halfTime == null || halfTime !in 1..30) {
            halfTimeInput.error = "Enter 1 to 30"
            return null
        }

        val match = Match(
            id = editing?.id ?: 0,
            home = home,
            away = away,
            date = date,
            kickoff = kickoff,
            field = fieldInput.text.toString().trim(),
            ageGroup = ageGroups[ageSpinner.selectedItemPosition].name,
            halfMinutes = half,
            halfTimeMinutes = halfTime,
            feeCents = payCents
        )
        val id = if (editing == null) {
            db.addMatch(match)
        } else {
            db.updateMatch(match)
            match.id
        }
        Reminders.scheduleAll(this)
        return id
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("date", date)
        outState.putString("kickoff", kickoff)
        outState.putInt("payCents", payCents)
        outState.putInt("lastPosition", lastPosition)
    }
}
