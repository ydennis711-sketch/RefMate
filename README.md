# RefMate

An Android app for soccer referees. It keeps the time, writes down goals, cards and subs, and turns the match into a report you can share.

I referee youth soccer, and my phone stays in my pocket during a game. I wanted one app that knows the match length for each age group and tells me when time is up without me looking at it.

<img src="docs/live-match.png" width="420" alt="A live match in the second half, with the score, the clock and buttons for goals, cards and subs">

## What it does

**Before the match**
- Pick an age group and it fills in the half length, the break and the referee's pay
- Save upcoming games with a date, kickoff time and field
- Get a reminder 2 hours before kickoff, and open directions to the field

**During the match**
- The clock never pauses, like in real soccer. A stoppage button counts the time to add
- Record goals, cards and subs, with the minute filled in for you
- Get a warning when a player is given a second yellow card
- Feel a short buzz 2 minutes before a half ends, then a beep and vibration when time is up, even with the screen locked
- See the score and clock in your notifications

**After the match**
- Share the match report as a PDF or as text
- See your season: matches, goals, cards, money earned and money still owed
- Back up every match to a file and load it on a new phone

## Screenshots

| New match | Before kickoff |
|---|---|
| <img src="docs/new-match.png" width="380" alt="The new match form with teams, date, kickoff, age group and pay"> | <img src="docs/before-kickoff.png" width="380" alt="A match that is ready to start, with a directions button"> |

| My matches | Match report |
|---|---|
| <img src="docs/my-matches.png" width="380" alt="A list with one upcoming match and three finished ones"> | <img src="docs/match-report.png" width="380" alt="A finished match report with a card, a goal and a sub"> |

**The clock in your notifications**

<img src="docs/notification-clock.png" width="420" alt="A notification with the match clock and score">

The teams in these pictures are made up.

## How it works

| Part | What I used |
|---|---|
| Language | Kotlin |
| Screens | Android Views (XML) and Material 3 |
| Storage | SQLite on the phone, with upgrades that keep old matches |
| Alarms | AlarmManager, so alerts still come when the screen is off |
| PDF | Android's PdfDocument |
| Tests | JUnit |

The rules, such as match minutes, second yellows, season totals and reminder times, are in files with no Android code. That makes them easy to test:

- `MatchRules.kt`: minutes, scores, cards and the report text
- `Season.kt`: totals and money
- `Schedule.kt`: reminders and the order of the match list
- `Players.kt`: reading team lists

Everything stays on the phone. There is no account and the app doesn't use the internet.

## Run it

1. Clone this repository and open it in Android Studio.
2. Let Gradle finish syncing.
3. Press **Run**. You need a phone, tablet or emulator with Android 8.0 or newer.

To run the tests, use `./gradlew test`, or `gradlew.bat test` on Windows.

## Good to know

- Times and pay start with numbers I set for London, Ontario. Leagues change them, so check yours and edit them in Settings.
- Only one match can be live at a time.

## How it was built

I came up with the idea, chose the features and tested the app on my own device. I built it with from scratch and used Claude for touch ons and advance things (like adding the maps and locations of field to it).

Made by Dennis Boateng Yeboah, Computer Science student at the University of Ottawa.
