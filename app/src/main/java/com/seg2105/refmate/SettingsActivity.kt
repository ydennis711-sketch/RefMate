package com.seg2105.refmate

import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch
import java.io.IOException
import java.time.LocalDate

class SettingsActivity : AppCompatActivity() {

    private lateinit var db: MatchDatabase

    // Android shows its own screen to choose a place or a file, then calls us back
    private val saveFile =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) saveBackup(uri)
        }
    private val openFile =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) loadBackup(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showScreen(R.layout.activity_settings)
        db = MatchDatabase(this)

        val soundSwitch = findViewById<MaterialSwitch>(R.id.soundSwitch)
        soundSwitch.isChecked = AppSettings.soundOn(this)
        soundSwitch.setOnCheckedChangeListener { _, on -> AppSettings.setSoundOn(this, on) }

        val warningSwitch = findViewById<MaterialSwitch>(R.id.warningSwitch)
        warningSwitch.isChecked = AppSettings.warningOn(this)
        warningSwitch.setOnCheckedChangeListener { _, on -> AppSettings.setWarningOn(this, on) }

        findViewById<Button>(R.id.resetButton).setOnClickListener {
            confirm("Go back to London's times and pay?") {
                AppSettings.resetAgeGroups(this)
                showAgeGroups()
            }
        }
        findViewById<Button>(R.id.saveBackupButton).setOnClickListener {
            if (db.getMatches().any { it.isLive() }) {
                say("Finish the live match first")
            } else {
                saveFile.launch("refmate-backup-${LocalDate.now()}.json")
            }
        }
        findViewById<Button>(R.id.loadBackupButton).setOnClickListener {
            openFile.launch(arrayOf("*/*"))
        }
        showAgeGroups()
    }

    private fun showAgeGroups() {
        val box = findViewById<LinearLayout>(R.id.ageGroupsBox)
        box.removeAllViews()
        for (group in AppSettings.ageGroups(this)) {
            val row = layoutInflater.inflate(R.layout.row_match, box, false) as TextView
            row.text = "${group.name}\n2 x ${group.halfMinutes} min, " +
                "${group.halfTimeMinutes} min break, ${money(group.payCents)}"
            row.setOnClickListener { editAgeGroup(group) }
            box.addView(row)
        }
    }

    private fun editAgeGroup(group: AgeGroup) {
        val view = layoutInflater.inflate(R.layout.dialog_age_group, null)
        val halfInput = view.findViewById<EditText>(R.id.groupHalfInput)
        val breakInput = view.findViewById<EditText>(R.id.groupBreakInput)
        val payInput = view.findViewById<EditText>(R.id.groupPayInput)
        halfInput.setText(group.halfMinutes.toString())
        breakInput.setText(group.halfTimeMinutes.toString())
        payInput.setText(money(group.payCents).removePrefix("$"))

        val dialog = AlertDialog.Builder(this)
            .setTitle(group.name)
            .setView(view)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()

        // Set here and not above, so the box stays open when a number is wrong
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val half = halfInput.text.toString().toIntOrNull()
            val rest = breakInput.text.toString().toIntOrNull()
            val pay = parseMoney(payInput.text.toString())
            if (half == null || half !in 1..60) {
                halfInput.error = "Enter 1 to 60"
            } else if (rest == null || rest !in 1..30) {
                breakInput.error = "Enter 1 to 30"
            } else if (pay == null) {
                payInput.error = "Enter an amount like 35 or 35.50"
            } else {
                AppSettings.saveAgeGroup(
                    this,
                    group.copy(halfMinutes = half, halfTimeMinutes = rest, payCents = pay)
                )
                showAgeGroups()
                dialog.dismiss()
            }
        }
    }

    private fun saveBackup(uri: Uri) {
        val saved = db.getMatches().map {
            SavedMatch(it, db.getEvents(it.id), db.getPlayers(it.id))
        }
        try {
            val file = contentResolver.openOutputStream(uri, "wt") ?: throw IOException()
            file.use { it.write(Backup.write(saved).toByteArray()) }
            say("Saved ${saved.size} matches")
        } catch (e: IOException) {
            say("The backup couldn't be saved. Try another place.")
        }
    }

    private fun loadBackup(uri: Uri) {
        val text = try {
            contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
        } catch (e: IOException) {
            null
        }
        val saved = text?.let { Backup.read(it) }
        if (saved == null) {
            say("That isn't a RefMate backup file")
            return
        }
        val added = db.importMatches(saved)
        Reminders.scheduleAll(this)
        say("Added $added matches. ${saved.size - added} were already here.")
    }

    private fun say(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
