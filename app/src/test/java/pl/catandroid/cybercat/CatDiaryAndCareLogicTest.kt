package pl.catandroid.cybercat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatDiaryAndCareLogicTest {

    @Test
    fun diaryDedupesOncePerDayKinds() {
        assertTrue(CatDiaryLogic.shouldRecord("play", emptySet()))
        assertFalse(CatDiaryLogic.shouldRecord("play", setOf("play")))
        assertTrue(CatDiaryLogic.shouldRecord("level_up", setOf("level_up")))
        assertFalse(CatDiaryLogic.shouldRecord("", emptySet()))
    }

    @Test
    fun diaryNarrativesUseCatNameAndDetail() {
        assertTrue(CatDiaryLogic.narrative("play", "Luna").contains("Luna"))
        assertTrue(
            CatDiaryLogic.narrative("level_up", "Luna", "poziom 3 — Przyjaciele")
                .contains("poziom 3")
        )
        assertTrue(CatDiaryLogic.narrative("trip", "Luna", "Ogród").contains("Ogród"))
        assertTrue(CatDiaryLogic.narrative("unknown", "").startsWith("Kotek"))
    }

    @Test
    fun diaryEncodeDecodeRoundTripAndLimit() {
        val entries = (1..40).map { index ->
            CatDiaryEntry(index.toLong(), "play", "Wpis $index | z separatorem")
        }
        val encoded = CatDiaryLogic.encode(entries)
        val decoded = CatDiaryLogic.decode(encoded)
        assertEquals(CatDiaryLogic.MAX_ENTRIES, decoded.size)
        assertEquals(40L, decoded.last().timestamp)
        assertFalse(decoded.last().text.contains("|"))
        assertTrue(CatDiaryLogic.decode(null).isEmpty())
        assertTrue(CatDiaryLogic.decode("uszkodzona linia").isEmpty())
    }

    @Test
    fun diaryAppendKeepsNewestEntries() {
        var entries = emptyList<CatDiaryEntry>()
        repeat(35) { index ->
            entries = CatDiaryLogic.append(entries, CatDiaryEntry(index.toLong(), "feed", "x"))
        }
        assertEquals(CatDiaryLogic.MAX_ENTRIES, entries.size)
        assertEquals(34L, entries.last().timestamp)
    }

    @Test
    fun careReminderWaitsForLongSessionAndCooldown() {
        val start = 1_000_000L
        assertNull(CatCareLogic.reminder(start, start + 10 * 60_000L, 0L))

        val first = CatCareLogic.reminder(
            start,
            start + CatCareLogic.SESSION_REMINDER_MS,
            0L
        )
        assertNotNull(first)
        assertTrue(first!!.contains("45 min"))

        // Cooldown: no repeat right after showing one.
        assertNull(
            CatCareLogic.reminder(
                start,
                start + CatCareLogic.SESSION_REMINDER_MS + 60_000L,
                start + CatCareLogic.SESSION_REMINDER_MS
            )
        )

        val longSession = CatCareLogic.reminder(
            start,
            start + CatCareLogic.LONG_SESSION_MS,
            0L
        )
        assertNotNull(longSession)
        assertTrue(longSession!!.contains("dłuższą przerwę"))
    }

    @Test
    fun careReminderIgnoresInvalidSessions() {
        assertNull(CatCareLogic.reminder(0L, 10_000_000L, 0L))
        assertNull(CatCareLogic.reminder(5_000L, 4_000L, 0L))
    }
}
