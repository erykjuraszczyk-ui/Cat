package pl.catandroid.cybercat

import java.util.Calendar

enum class CatDayPhase {
    MORNING,
    DAY,
    EVENING,
    NIGHT
}

object CatDailyRhythm {
    fun phaseForHour(hour: Int): CatDayPhase = when (hour.coerceIn(0, 23)) {
        in 6..9 -> CatDayPhase.MORNING
        in 10..16 -> CatDayPhase.DAY
        in 17..21 -> CatDayPhase.EVENING
        else -> CatDayPhase.NIGHT
    }

    fun currentPhase(): CatDayPhase {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return phaseForHour(hour)
    }
}
