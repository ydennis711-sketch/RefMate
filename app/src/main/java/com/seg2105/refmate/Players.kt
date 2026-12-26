package com.seg2105.refmate

data class Player(val team: Team, val number: String, val name: String)

// Reads a team list with one player on each line, like: 9 Sam Lee
// The name is optional. Returns the players, or a message about the line that is wrong.
class TeamList(val players: List<Player>, val problem: String?)

fun parseTeamList(team: Team, text: String): TeamList {
    val players = mutableListOf<Player>()
    for (line in text.lines().map { it.trim() }.filter { it.isNotEmpty() }) {
        val found = Regex("^#?(\\d{1,2})(?:[\\s.,:-]+(.*))?$").find(line)
            ?: return TeamList(emptyList(), "Start each line with a number: \"$line\"")
        val number = found.groupValues[1].toInt().toString()   // 07 and 7 are the same
        if (players.any { it.number == number }) {
            return TeamList(emptyList(), "Number $number is there twice")
        }
        players.add(Player(team, number, found.groupValues[2].trim()))
    }
    return TeamList(players.sortedBy { it.number.toInt() }, null)
}

fun teamListText(team: Team, players: List<Player>): String {
    return players.filter { it.team == team }.joinToString("\n") { "${it.number} ${it.name}".trim() }
}

// #9 Sam Lee, or just #9 when there is no name
fun playerLabel(team: Team, number: String, players: List<Player>): String {
    val name = players.find { it.team == team && it.number == number }?.name ?: ""
    return "#$number $name".trim()
}
