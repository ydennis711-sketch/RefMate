package com.seg2105.refmate

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.enableEdgeToEdge
class MainActivity : AppCompatActivity() {

    private lateinit var timerText: TextView
    private lateinit var startPauseButton: Button

    private var running = false
    private var startedAt = 0L   // clock time when Start was pressed
    private var savedMs = 0L     // time counted before the last pause

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            showTime()
            handler.postDelayed(this, 200)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        timerText = findViewById(R.id.timerText)
        startPauseButton = findViewById(R.id.startPauseButton)

        // Bring the timer back after the screen rotates
        if (savedInstanceState != null) {
            running = savedInstanceState.getBoolean("running")
            startedAt = savedInstanceState.getLong("startedAt")
            savedMs = savedInstanceState.getLong("savedMs")
        }

        startPauseButton.setOnClickListener {
            if (running) pauseTimer() else startTimer()
        }
        findViewById<Button>(R.id.resetButton).setOnClickListener { resetTimer() }
    }

    private fun elapsedMs(): Long {
        return if (running) savedMs + SystemClock.elapsedRealtime() - startedAt
        else savedMs
    }

    private fun startTimer() {
        startedAt = SystemClock.elapsedRealtime()
        running = true
        showTime()
    }

    private fun pauseTimer() {
        savedMs = elapsedMs()
        running = false
        showTime()
    }

    private fun resetTimer() {
        running = false
        savedMs = 0L
        showTime()
    }

    private fun showTime() {
        val seconds = elapsedMs() / 1000
        timerText.text = "%02d:%02d".format(seconds / 60, seconds % 60)
        startPauseButton.text = when {
            running -> "Pause"
            savedMs > 0 -> "Resume"
            else -> "Start"
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(tick)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("running", running)
        outState.putLong("startedAt", startedAt)
        outState.putLong("savedMs", savedMs)
    }
}