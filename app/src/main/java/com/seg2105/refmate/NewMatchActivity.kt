package com.seg2105.refmate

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

class NewMatchActivity : AppCompatActivity() {

    private lateinit var homeInput: EditText
    private lateinit var awayInput: EditText
    private lateinit var fieldInput: EditText
    private lateinit var halfInput: EditText
    private lateinit var halfTimeInput: EditText
    private var lastPosition = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showScreen(R.layout.activity_new_match)

        homeInput = findViewById(R.id.homeInput)
        awayInput = findViewById(R.id.awayInput)
        fieldInput = findViewById(R.id.fieldInput)
        halfInput = findViewById(R.id.halfInput)
        halfTimeInput = findViewById(R.id.halfTimeInput)
        lastPosition = savedInstanceState?.getInt("lastPosition") ?: -1

        val spinner = findViewById<Spinner>(R.id.ageSpinner)
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            ageGroups.map { it.name }
        )

        // Picking an age group fills in its pay and times
        val payText = findViewById<TextView>(R.id.payText)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                payText.text = "Your pay: ${money(ageGroups[position].payCents)}"
                if (position == lastPosition) return
                lastPosition = position
                halfInput.setText(ageGroups[position].halfMinutes.toString())
                halfTimeInput.setText(ageGroups[position].halfTimeMinutes.toString())
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.startMatchButton).setOnClickListener {
            createMatch(ageGroups[spinner.selectedItemPosition])
        }
    }

    private fun createMatch(ageGroup: AgeGroup) {
        val home = homeInput.text.toString().trim()
        val away = awayInput.text.toString().trim()
        val half = halfInput.text.toString().toIntOrNull()
        val halfTime = halfTimeInput.text.toString().toIntOrNull()

        if (home.isEmpty()) {
            homeInput.error = "Enter the home team"
            return
        }
        if (away.isEmpty()) {
            awayInput.error = "Enter the away team"
            return
        }
        if (half == null || half !in 1..60) {
            halfInput.error = "Enter 1 to 60"
            return
        }
        if (halfTime == null || halfTime !in 1..30) {
            halfTimeInput.error = "Enter 1 to 30"
            return
        }

        val id = MatchDatabase(this).addMatch(
            Match(
                home = home,
                away = away,
                date = LocalDate.now().toString(),
                field = fieldInput.text.toString().trim(),
                ageGroup = ageGroup.name,
                halfMinutes = half,
                halfTimeMinutes = halfTime,
                feeCents = ageGroup.payCents
            )
        )
        startActivity(Intent(this, MatchActivity::class.java).putExtra("matchId", id))
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("lastPosition", lastPosition)
    }
}
