package com.seg2105.refmate

import android.Manifest
import android.content.Intent
import android.content.res.ColorStateList
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MatchActivity : AppCompatActivity() {

    private lateinit var db: MatchDatabase
    private lateinit var match: Match
    private var events = listOf<MatchEvent>()
    private var players = listOf<Player>()

    private lateinit var homeText: TextView
    private lateinit var awayText: TextView
    private lateinit var scoreText: TextView
    private lateinit var phaseText: TextView
    private lateinit var timerText: TextView
    private lateinit var infoText: TextView
    private lateinit var lostTimeText: TextView
    private lateinit var eventsBox: LinearLayout
    private lateinit var goalButton: Button
    private lateinit var cardButton: Button
    private lateinit var subButton: Button
    private lateinit var stoppageButton: Button
    private lateinit var mainButton: Button
    private lateinit var normalColor: ColorStateList

    private var phaseStartedAt = 0L      // when this half or break started
    private var stoppageStartedAt = 0L   // 0 means no stoppage right now
    private var tone: ToneGenerator? = null

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            showMatch()
            handler.postDelayed(this, 200)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showScreen(R.layout.activity_match)

        db = MatchDatabase(this)
        val saved = db.getMatch(intent.getLongExtra("matchId", 0))
        if (saved == null) {
            finish()
            return
        }
        match = saved
        phaseStartedAt = toTimerClock(match.phaseStartedAt)
        stoppageStartedAt = toTimerClock(match.stoppageStartedAt)

        homeText = findViewById(R.id.homeText)
        awayText = findViewById(R.id.awayText)
        scoreText = findViewById(R.id.scoreText)
        phaseText = findViewById(R.id.phaseText)
        timerText = findViewById(R.id.timerText)
        infoText = findViewById(R.id.infoText)
        lostTimeText = findViewById(R.id.lostTimeText)
        eventsBox = findViewById(R.id.eventsBox)
        goalButton = findViewById(R.id.goalButton)
        cardButton = findViewById(R.id.cardButton)
        subButton = findViewById(R.id.subButton)
        stoppageButton = findViewById(R.id.stoppageButton)
        mainButton = findViewById(R.id.mainButton)
        normalColor = timerText.textColors

        goalButton.setOnClickListener { addEvent(EventKind.GOAL) }
        cardButton.setOnClickListener { addEvent(EventKind.CARD) }
        subButton.setOnClickListener { addEvent(EventKind.SUB) }
        stoppageButton.setOnClickListener { stoppagePressed() }
        mainButton.setOnClickListener { mainButtonPressed() }
        findViewById<Button>(R.id.playersButton).setOnClickListener {
            startActivity(Intent(this, PlayersActivity::class.java).putExtra("matchId", match.id))
        }

        // Newer phones ask before an app can show notifications
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= 33 && !MatchAlarm.canNotify(this)) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    // ---- Time ----

    // The timer clock never jumps, but it restarts with the phone.
    // The database keeps the real date and time, so we change between the two.
    private fun now() = SystemClock.elapsedRealtime()

    private fun toTimerClock(realTime: Long): Long {
        return if (realTime == 0L) 0L else now() - (System.currentTimeMillis() - realTime)
    }

    private fun toRealTime(timerTime: Long): Long {
        return if (timerTime == 0L) 0L else System.currentTimeMillis() - (now() - timerTime)
    }

    private fun saveMatch() {
        match.phaseStartedAt = toRealTime(phaseStartedAt)
        match.stoppageStartedAt = toRealTime(stoppageStartedAt)
        db.updateMatch(match)
    }

    // 0 means this phase has no time limit
    private fun phaseLengthMs(): Long {
        return when (match.phase) {
            Phase.FIRST_HALF, Phase.SECOND_HALF -> match.halfMinutes * 60_000L
            Phase.HALF_TIME -> match.halfTimeMinutes * 60_000L
            else -> 0L
        }
    }

    // ---- Buttons ----

    private fun mainButtonPressed() {
        when (match.phase) {
            Phase.BEFORE -> startPhase(Phase.FIRST_HALF)
            Phase.FIRST_HALF -> confirm("End the first half?") { startPhase(Phase.HALF_TIME) }
            Phase.HALF_TIME -> startPhase(Phase.SECOND_HALF)
            Phase.SECOND_HALF -> confirm("End the match?") { startPhase(Phase.FULL_TIME) }
            Phase.FULL_TIME -> {
                startActivity(Intent(this, ReportActivity::class.java).putExtra("matchId", match.id))
                finish()
            }
        }
    }

    private fun startPhase(newPhase: Phase) {
        match.phase = newPhase
        match.lostMs = 0L
        match.alerted = false
        phaseStartedAt = now()
        stoppageStartedAt = 0L
        saveMatch()
        stopAlert()
        showMatch()
    }

    // Only measures lost time. The match clock never stops.
    private fun stoppagePressed() {
        if (stoppageStartedAt == 0L) {
            stoppageStartedAt = now()
        } else {
            match.lostMs += now() - stoppageStartedAt
            stoppageStartedAt = 0L
        }
        saveMatch()
        showMatch()
    }

    // ---- Goals, cards and subs ----

    private fun addEvent(kind: EventKind) {
        // The minute is taken now, not after the ref finishes typing
        val minute = minuteLabel(match.phase, now() - phaseStartedAt, match.halfMinutes)
        askForEvent(match, players, kind, minute) { event ->
            val secondYellow = isSecondYellow(event, events)
            db.addEvent(event)
            showEvents()
            if (secondYellow) {
                confirm("Second yellow for ${playerLabel(event.team, event.player, players)}. Add a red card?") {
                    db.addEvent(event.copy(type = EventType.RED, reason = "Second yellow card"))
                    showEvents()
                }
            }
        }
    }

    private fun showEvents() {
        events = db.getEvents(match.id)
        homeText.text = match.home
        awayText.text = match.away
        scoreText.text = "${goalsFor(Team.HOME, events)} - ${goalsFor(Team.AWAY, events)}"
        eventsBox.removeAllViews()
        for (event in events.reversed()) {
            val row = layoutInflater.inflate(R.layout.row_match, eventsBox, false) as TextView
            row.text = eventLine(match, event, players)
            row.setOnClickListener {
                confirm("Delete this?\n${eventLine(match, event, players)}") {
                    db.deleteEvent(event.id)
                    showEvents()
                }
            }
            eventsBox.addView(row)
        }
    }

    // ---- Screen ----

    private fun showMatch() {
        val phase = match.phase
        val elapsed = now() - phaseStartedAt
        val halfMs = match.halfMinutes * 60_000L
        val playing = phase == Phase.FIRST_HALF || phase == Phase.SECOND_HALF

        stoppageButton.visibility = if (playing) View.VISIBLE else View.GONE
        lostTimeText.visibility = if (playing) View.VISIBLE else View.GONE
        stoppageButton.text = if (stoppageStartedAt == 0L) "Stoppage" else "Play restarted"
        val stoppage = if (stoppageStartedAt == 0L) 0L else now() - stoppageStartedAt
        lostTimeText.text = "Time to add: ${format(match.lostMs + stoppage)}"
        turnOn(goalButton, playing)
        turnOn(cardButton, match.isLive())
        turnOn(subButton, match.isLive())

        val timeUp = phaseLengthMs() > 0 && elapsed >= phaseLengthMs()
        if (timeUp) timerText.setTextColor(getColor(R.color.time_up_red)) else timerText.setTextColor(normalColor)
        if (timeUp && !match.alerted) {
            match.alerted = true
            saveMatch()
            startAlert()
        }

        when (phase) {
            Phase.BEFORE -> show("Ready", format(0), match.ageGroup, "Start first half")
            Phase.FIRST_HALF -> show("First half", format(elapsed), overtime(elapsed), "End first half")
            Phase.HALF_TIME -> {
                val left = phaseLengthMs() - elapsed
                val info = if (left <= 0) "Half-time is over" else "Break time left"
                show("Half-time", format(maxOf(left, 0L)), info, "Start second half")
            }
            // The second half carries on from the end of the first, like 45:00
            Phase.SECOND_HALF -> show("Second half", format(halfMs + elapsed), overtime(elapsed), "End match")
            Phase.FULL_TIME -> show("Full time", format(halfMs * 2), "", "See report")
        }
    }

    // A button that can't be used right now looks faded
    private fun turnOn(button: Button, on: Boolean) {
        button.isEnabled = on
        button.alpha = if (on) 1f else 0.4f
    }

    private fun overtime(elapsed: Long): String {
        return if (elapsed < phaseLengthMs()) "" else "Added time +${format(elapsed - phaseLengthMs())}"
    }

    private fun show(title: String, time: String, info: String, button: String) {
        phaseText.text = title
        timerText.text = time
        infoText.text = info
        mainButton.text = button
    }

    private fun format(ms: Long): String {
        val seconds = ms / 1000
        return "%02d:%02d".format(seconds / 60, seconds % 60)
    }

    // ---- Alert ----

    // Vibrates and beeps so the ref notices without looking
    private fun startAlert() {
        val pattern = longArrayOf(0, 800, 300, 800, 300, 800, 300, 800)
        getSystemService(Vibrator::class.java)
            ?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        try {
            // The alarm volume is separate from the ringer
            tone = ToneGenerator(AudioManager.STREAM_ALARM, 100)
            tone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 4000)
        } catch (e: RuntimeException) {
            // No sound available, the vibration still works
        }
    }

    private fun stopAlert() {
        getSystemService(Vibrator::class.java)?.cancel()
        tone?.release()
        tone = null
    }

    override fun onResume() {
        super.onResume()
        // The screen is open again, so the alarm isn't needed
        MatchAlarm.cancel(this)
        LiveNotification.hide(this)
        // The team lists may have just been changed
        players = db.getPlayers(match.id)
        showEvents()
        val timeUp = phaseLengthMs() > 0 && now() >= phaseStartedAt + phaseLengthMs()
        if (timeUp && !match.alerted && MatchAlarm.canNotify(this)) {
            match.alerted = true   // it already rang in the pocket
            saveMatch()
        }
        handler.post(tick)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
        if (match.isLive()) showOnLockScreen()
        // Phone locked or app hidden: let Android ring when the time is up
        if (phaseLengthMs() > 0 && !match.alerted) {
            val message = when (match.phase) {
                Phase.FIRST_HALF -> "First half time is up"
                Phase.HALF_TIME -> "Half-time is over"
                else -> "Second half time is up"
            }
            MatchAlarm.schedule(this, phaseStartedAt + phaseLengthMs(), message)
        }
    }

    private fun showOnLockScreen() {
        val started = toRealTime(phaseStartedAt)
        val score = scoreLine(match, events)
        when (match.phase) {
            Phase.FIRST_HALF -> LiveNotification.show(this, "First half", score, started, false)
            // The clock starts at 45:00, so its zero is one half earlier
            Phase.SECOND_HALF ->
                LiveNotification.show(this, "Second half", score, started - phaseLengthMs(), false)
            else -> LiveNotification.show(this, "Half-time", score, started + phaseLengthMs(), true)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlert()
    }
}
