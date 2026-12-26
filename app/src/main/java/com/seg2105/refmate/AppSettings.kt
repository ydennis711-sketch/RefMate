package com.seg2105.refmate

import android.content.Context

// Choices the ref makes once. They are kept in a small file on the phone.
object AppSettings {

    private fun file(context: Context) =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun soundOn(context: Context) = file(context).getBoolean("sound", true)

    fun setSoundOn(context: Context, on: Boolean) {
        file(context).edit().putBoolean("sound", on).apply()
    }

    fun warningOn(context: Context) = file(context).getBoolean("warning", true)

    fun setWarningOn(context: Context, on: Boolean) {
        file(context).edit().putBoolean("warning", on).apply()
    }

    // London's times and pay, with the ref's own numbers on top
    fun ageGroups(context: Context): List<AgeGroup> {
        val file = file(context)
        return londonAgeGroups.map {
            it.copy(
                halfMinutes = file.getInt("half ${it.name}", it.halfMinutes),
                halfTimeMinutes = file.getInt("break ${it.name}", it.halfTimeMinutes),
                payCents = file.getInt("pay ${it.name}", it.payCents)
            )
        }
    }

    fun saveAgeGroup(context: Context, group: AgeGroup) {
        file(context).edit()
            .putInt("half ${group.name}", group.halfMinutes)
            .putInt("break ${group.name}", group.halfTimeMinutes)
            .putInt("pay ${group.name}", group.payCents)
            .apply()
    }

    fun resetAgeGroups(context: Context) {
        val edit = file(context).edit()
        for (group in londonAgeGroups) {
            edit.remove("half ${group.name}")
            edit.remove("break ${group.name}")
            edit.remove("pay ${group.name}")
        }
        edit.apply()
    }
}
