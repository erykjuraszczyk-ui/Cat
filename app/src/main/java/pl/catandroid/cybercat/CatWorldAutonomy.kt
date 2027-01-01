package pl.catandroid.cybercat

import android.content.Context
import kotlin.random.Random

/**
 * Selects quiet, need-aware destinations for the pet's background world routine.
 * It only records a virtual visit; it never feeds, wakes, or spends the pet's resources.
 */
object CatWorldAutonomy {
    fun chooseNextSpot(
        state: PetState.Snapshot,
        lastSpot: CatWorldSpot? = null,
        phase: CatDayPhase = CatDailyRhythm.currentPhase()
    ): CatWorldSpot {
        val candidates = when {
            state.sleeping ->
                listOf(CatWorldSpot.BED)
            state.hunger >= 72 ->
                listOf(CatWorldSpot.BOWL, CatWorldSpot.BOWL, CatWorldSpot.FLOWER)
            phase == CatDayPhase.NIGHT ->
                listOf(CatWorldSpot.BED)
            state.energy <= 22 ->
                listOf(CatWorldSpot.MAT, CatWorldSpot.BED)
            state.energy <= 38 ->
                listOf(CatWorldSpot.MAT, CatWorldSpot.FLOWER, CatWorldSpot.BED)
            state.personality.playfulness >= 70 &&
                state.energy >= 48 && state.hunger < 72 ->
                listOf(CatWorldSpot.TOY, CatWorldSpot.SCRATCHER, CatWorldSpot.BUTTERFLY)
            state.personality.curiosity >= 65 || phase == CatDayPhase.MORNING ->
                listOf(CatWorldSpot.FLOWER, CatWorldSpot.BUTTERFLY, CatWorldSpot.FLOWER)
            phase == CatDayPhase.EVENING ->
                listOf(CatWorldSpot.MAT, CatWorldSpot.BED, CatWorldSpot.FLOWER)
            state.personality.favoriteAction in setOf("play", "chase", "hide_seek") ->
                listOf(CatWorldSpot.TOY, CatWorldSpot.SCRATCHER, CatWorldSpot.BUTTERFLY)
            state.personality.favoriteAction == "sniff" ->
                listOf(CatWorldSpot.FLOWER, CatWorldSpot.BUTTERFLY)
            else ->
                listOf(CatWorldSpot.MAT, CatWorldSpot.FLOWER, CatWorldSpot.TOY, CatWorldSpot.BOWL)
        }
        val fresh = candidates.filter { it != lastSpot }
        return (fresh.ifEmpty { candidates }).random()
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences("cyber_cat_world", Context.MODE_PRIVATE)
            .getBoolean("autonomy_enabled", true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("cyber_cat_world", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("autonomy_enabled", enabled)
            .apply()
    }

    fun nextIntervalMs(state: PetState.Snapshot): Long = when {
        state.sleeping -> Random.nextLong(4 * MINUTE_MS, 7 * MINUTE_MS)
        state.hunger >= 80 || state.energy <= 20 ->
            Random.nextLong(110_000L, 190_000L)
        else -> Random.nextLong(100_000L, 220_000L)
    }

    private const val MINUTE_MS = 60_000L
}
