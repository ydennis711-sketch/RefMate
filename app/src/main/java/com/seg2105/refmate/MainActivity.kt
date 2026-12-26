package com.seg2105.refmate

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var halfInput: EditText
    private lateinit var halfTimeInput: EditText
    private var lastPosition = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        halfInput = findViewById(R.id.halfInput)
        halfTimeInput = findViewById(R.id.halfTimeInput)
        lastPosition = savedInstanceState?.getInt("lastPosition") ?: -1

        val spinner = findViewById<Spinner>(R.id.ageSpinner)
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            ageGroups.map { it.name }
        )

        // Picking an age group fills in its times
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == lastPosition) return
                lastPosition = position
                halfInput.setText(ageGroups[position].halfMinutes.toString())
                halfTimeInput.setText(ageGroups[position].halfTimeMinutes.toString())
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.startMatchButton).setOnClickListener {
            startMatch(ageGroups[spinner.selectedItemPosition].name)
        }
    }

    private fun startMatch(ageGroup: String) {
        val half = halfInput.text.toString().toIntOrNull()
        val halfTime = halfTimeInput.text.toString().toIntOrNull()

        if (half == null || half !in 1..60) {
            halfInput.error = "Enter 1 to 60"
            return
        }
        if (halfTime == null || halfTime !in 1..30) {
            halfTimeInput.error = "Enter 1 to 30"
            return
        }

        val intent = Intent(this, MatchActivity::class.java)
        intent.putExtra("ageGroup", ageGroup)
        intent.putExtra("halfMinutes", half)
        intent.putExtra("halfTimeMinutes", halfTime)
        startActivity(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("lastPosition", lastPosition)
    }
}
