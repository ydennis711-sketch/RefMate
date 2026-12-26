package com.seg2105.refmate

data class AgeGroup(val name: String, val halfMinutes: Int, val halfTimeMinutes: Int)

val ageGroups = listOf(
    AgeGroup("U8 - U9", 20, 5),
    AgeGroup("U10 - U11", 25, 5),
    AgeGroup("U12", 35, 5),
    AgeGroup("U13 - U14", 40, 5),
    AgeGroup("U15 and older", 45, 5),
    AgeGroup("Adult", 45, 15)
)
