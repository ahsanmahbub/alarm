package com.netspherebd.daybreak.domain

import java.time.*

enum class Mission(val title: String, val help: String, val counts: List<Int>, val unit: String) {
    MATH("Quick maths", "Choose the correct sum.", listOf(1, 2, 3), "answers"),
    MEMORY("Memory tiles", "Watch the tiles, then repeat the sequence.", listOf(3, 4, 5), "tiles"),
    PUSH("Push-ups", "Let your phone count a down-and-up movement.", listOf(3, 5, 8), "reps"),
    SHAKE("Gentle shakes", "Move your phone, pause, and repeat.", listOf(4, 6, 8), "shakes")
}
enum class Tone(val title: String) { DAWN("Daylight"), BELL("Soft bell"), SYSTEM("Phone default") }
val days = listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
fun repeats(mask: Int): String = when(mask) {
    0 -> "Once"; 31 -> "Weekdays"; 96 -> "Weekend"; 127 -> "Every day"
    else -> days.filterIndexed { i,_ -> mask and (1 shl i) != 0 }.joinToString(" · ")
}
fun nextAt(hour:Int, minute:Int, mask:Int, after:Long, zone:ZoneId=ZoneId.systemDefault()):Long {
    require(mask in 0..127)
    val local=Instant.ofEpochMilli(after).atZone(zone).toLocalDate()
    for(day in 0L..7L) {
        val d=local.plusDays(day)
        if(mask!=0 && mask and (1 shl (d.dayOfWeek.value-1))==0) continue
        val candidate=d.atTime(hour,minute).atZone(zone).toInstant().toEpochMilli()
        if(candidate>after) return candidate
    }
    error("Invalid repeat configuration")
}
