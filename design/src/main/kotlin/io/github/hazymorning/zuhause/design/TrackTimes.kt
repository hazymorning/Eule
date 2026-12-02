package io.github.hazymorning.zuhause.design

/** A time in a track, from whole [seconds]: "4:05", from an hour on "1:02:03". */
public fun Formats.trackTime(seconds: Long): String {
    val whole = seconds.coerceAtLeast(0)
    val hours = whole / SECONDS_PER_HOUR
    val minutes = whole % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val rest = whole % SECONDS_PER_MINUTE
    return if (hours > 0) "$hours:${twoDigits(minutes)}:${twoDigits(rest)}" else "$minutes:${twoDigits(rest)}"
}

/** The time a track has left, from whole [seconds], with the minus: "−2:45". */
public fun Formats.trackTimeLeft(seconds: Long): String = MINUS + trackTime(seconds)

private fun twoDigits(value: Long): String = value.toString().padStart(length = 2, padChar = '0')

private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_HOUR = 3600
private const val MINUS = "−"
