package com.seg2105.refmate

import android.Manifest
import android.os.Build
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Shows a layout and keeps it clear of the status bar, buttons and keyboard
fun AppCompatActivity.showScreen(layout: Int) {
    enableEdgeToEdge()
    setContentView(layout)
    ViewCompat.setOnApplyWindowInsetsListener(findViewById<View>(R.id.main)) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime()
        )
        view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}

fun AppCompatActivity.confirm(question: String, onYes: () -> Unit) {
    AlertDialog.Builder(this)
        .setMessage(question)
        .setPositiveButton("Yes") { _, _ -> onYes() }
        .setNegativeButton("No", null)
        .show()
}

// Newer phones ask before an app can show notifications
fun AppCompatActivity.askForNotifications() {
    if (Build.VERSION.SDK_INT >= 33 && !MatchAlarm.canNotify(this)) {
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}
