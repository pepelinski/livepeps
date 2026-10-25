package com.example.epeps_live.util

/** 75 -> "1:15", 5 -> "0:05". Shared by every function that shows a duration. */
fun formatTime(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
