package pl.catandroid.cybercat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatBondLogicTest {

    @Test
    fun pointsForPositiveInteractions() {
        assertEquals(4, CatBondLogic.pointsFor("play"))
        assertEquals(3, CatBondLogic.pointsFor("pet"))
        assertEquals(3, CatBondLogic.pointsFor("greet"))
        assertEquals(2, CatBondLogic.pointsFor("feed"))
        assertEquals(0, CatBondLogic.pointsFor("sleep"))
        assertEquals(0, CatBondLogic.pointsFor("unknown"))
    }

    @Test
    fun levelsFollowThresholds() {
        assertEquals(1, CatBondLogic.levelForPoints(0).number)
        assertEquals(1, CatBondLogic.levelForPoints(39).number)
        assertEquals(2, CatBondLogic.levelForPoints(40).number)
        assertEquals(3, CatBondLogic.levelForPoints(120).number)
        assertEquals(4, CatBondLogic.levelForPoints(260).number)
        assertEquals(5, CatBondLogic.levelForPoints(480).number)
        assertEquals(5, CatBondLogic.levelForPoints(10_000).number)
        assertEquals(1, CatBondLogic.levelForPoints(-50).number)
    }

    @Test
    fun stateReportsProgressToNextLevel() {
        val state = CatBondLogic.state(80)
        assertEquals(2, state.level.number)
        assertEquals(3, state.nextLevel?.number)
        assertEquals(40, state.pointsToNext)
        assertEquals(50, state.progressPercent)

        val maxed = CatBondLogic.state(999)
        assertEquals(5, maxed.level.number)
        assertNull(maxed.nextLevel)
        assertEquals(0, maxed.pointsToNext)
        assertEquals(100, maxed.progressPercent)
    }

    @Test
    fun awardRespectsDailyCap() {
        val award = CatBondLogic.award(
            currentPoints = 100,
            action = "play",
            awardedToday = CatBondLogic.DAILY_POINT_CAP - 1
        )
        assertEquals(1, award.grantedPoints)
        assertEquals(101, award.state.points)

        val capped = CatBondLogic.award(100, "play", CatBondLogic.DAILY_POINT_CAP)
        assertEquals(0, capped.grantedPoints)
        assertEquals(100, capped.state.points)
    }

    @Test
    fun awardDetectsLevelUp() {
        val award = CatBondLogic.award(currentPoints = 38, action = "pet", awardedToday = 0)
        assertEquals(3, award.grantedPoints)
        assertTrue(award.leveledUp)
        assertEquals(2, award.state.level.number)

        val noLevelUp = CatBondLogic.award(currentPoints = 0, action = "pet", awardedToday = 0)
        assertFalse(noLevelUp.leveledUp)
    }

    @Test
    fun seedPointsKeepExistingHistoryButStayCapped() {
        assertEquals(0, CatBondLogic.seedPoints(0, 0))
        assertEquals(85, CatBondLogic.seedPoints(0, 85))
        assertEquals(
            CatBondLogic.MAX_SEED_POINTS,
            CatBondLogic.seedPoints(10_000, 100)
        )
    }

    @Test
    fun dialogueUnlocksWithBondLevel() {
        assertNull(CatBondLogic.dialogueLine(CatBondLevel.GETTING_TO_KNOW, "Pixel"))
        val line = CatBondLogic.dialogueLine(CatBondLevel.FRIENDS, "Pixel")
        assertNotNull(line)
        assertTrue(line!!.startsWith("Pixel:"))
        assertTrue(
            CatBondLogic.dialogueLine(CatBondLevel.BEST_COMPANIONS, "  ")!!
                .startsWith("Kotek:")
        )
    }
}
