package pl.catandroid.cybercat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatMotionProfileTest {

    @Test
    fun shyCatMovesCarefully() {
        val profile = CatMotionProfile.from(CatPersonality(confidence = 20))
        assertEquals("Ostrożny i delikatny", profile.title)
        assertTrue(profile.walkSpeed < 1f)
    }

    @Test
    fun playfulCatIsBouncy() {
        val profile = CatMotionProfile.from(
            CatPersonality(confidence = 60, playfulness = 85)
        )
        assertEquals("Sprężysty i figlarny", profile.title)
        assertTrue(profile.bounceScale > 1f)
    }

    @Test
    fun curiousCatTiltsHeadMore() {
        val profile = CatMotionProfile.from(
            CatPersonality(confidence = 60, playfulness = 40, curiosity = 85)
        )
        assertEquals("Ciekawski odkrywca", profile.title)
        assertTrue(profile.headTilt > 1.2f)
    }

    @Test
    fun defaultProfileIsBalanced() {
        val profile = CatMotionProfile.from(CatPersonality())
        assertEquals("Zrównoważony", profile.title)
        assertEquals(1f, profile.walkSpeed, 0.001f)
    }
}
