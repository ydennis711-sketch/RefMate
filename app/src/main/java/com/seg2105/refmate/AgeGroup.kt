package com.seg2105.refmate

// Pay is in cents, so 4500 is $45.00
data class AgeGroup(
    val name: String,
    val halfMinutes: Int,
    val halfTimeMinutes: Int,
    val payCents: Int
)

// Times and pay for London, Ontario.
// Youth is from the Elgin Middlesex District Soccer League (centre referee).
// Adult is from the London & Area Women's Soccer League (one referee).
// When the league changes its fees, change the last number on each line.
val ageGroups = listOf(
    AgeGroup("U8 - U9", 20, 5, 2500),
    AgeGroup("U10 - U11", 25, 5, 3000),
    AgeGroup("U12", 35, 5, 3500),
    AgeGroup("U13 - U14", 40, 5, 4500),
    AgeGroup("U15 - U16", 45, 5, 5000),
    AgeGroup("U17 - U18", 45, 5, 5500),
    AgeGroup("Adult", 45, 15, 10000)
)
