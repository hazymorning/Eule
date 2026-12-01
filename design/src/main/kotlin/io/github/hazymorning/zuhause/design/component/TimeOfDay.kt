package io.github.hazymorning.zuhause.design.component

import java.time.LocalTime

/** The part of the day the greeting names (components 5.1). */
public enum class TimeOfDay {
    Morning,
    Afternoon,
    Evening,
    Night,
    ;

    public companion object {
        /** Morning from 05:00, afternoon from 11:00, evening from 18:00, night from 23:00. */
        public fun from(time: LocalTime): TimeOfDay =
            when (time.hour) {
                in MORNING until AFTERNOON -> Morning
                in AFTERNOON until EVENING -> Afternoon
                in EVENING until NIGHT -> Evening
                else -> Night
            }
    }
}

private const val MORNING = 5
private const val AFTERNOON = 11
private const val EVENING = 18
private const val NIGHT = 23
