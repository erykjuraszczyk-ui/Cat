package pl.catandroid.cybercat

import org.junit.Assert.assertEquals
import org.junit.Test

class CatDailyRhythmTest {

    @Test
    fun phasesFollowHours() {
        assertEquals(CatDayPhase.NIGHT, CatDailyRhythm.phaseForHour(0))
        assertEquals(CatDayPhase.NIGHT, CatDailyRhythm.phaseForHour(5))
        assertEquals(CatDayPhase.MORNING, CatDailyRhythm.phaseForHour(6))
        assertEquals(CatDayPhase.MORNING, CatDailyRhythm.phaseForHour(9))
        assertEquals(CatDayPhase.DAY, CatDailyRhythm.phaseForHour(10))
        assertEquals(CatDayPhase.DAY, CatDailyRhythm.phaseForHour(16))
        assertEquals(CatDayPhase.EVENING, CatDailyRhythm.phaseForHour(17))
        assertEquals(CatDayPhase.EVENING, CatDailyRhythm.phaseForHour(21))
        assertEquals(CatDayPhase.NIGHT, CatDailyRhythm.phaseForHour(22))
        assertEquals(CatDayPhase.NIGHT, CatDailyRhythm.phaseForHour(23))
    }

    @Test
    fun hoursAreClamped() {
        assertEquals(CatDayPhase.NIGHT, CatDailyRhythm.phaseForHour(-3))
        assertEquals(CatDayPhase.NIGHT, CatDailyRhythm.phaseForHour(99))
    }
}
