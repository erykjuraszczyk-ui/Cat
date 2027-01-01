package pl.catandroid.cybercat

import kotlin.random.Random

enum class CatBehavior(
    val title: String,
    val minDurationMs: Long,
    val maxDurationMs: Long,
    val moves: Boolean,
    val speed: Float
) {
    IDLE("Odpoczywa", 2_500L, 5_000L, false, 0f),
    WANDER("Spaceruje", 5_000L, 9_000L, true, 0.035f),
    SNEAK("Skrada się", 3_000L, 5_000L, true, 0.018f),
    PLAY("Bawi się", 2_500L, 4_500L, true, 0.060f),
    SNIFF("Węszy", 3_000L, 5_500L, true, 0.022f),
    OBSERVE("Obserwuje", 2_500L, 5_000L, false, 0f),
    GROOM("Myje futerko", 3_000L, 5_000L, false, 0f),
    STRETCH("Przeciąga się", 1_800L, 2_800L, false, 0f),
    PURR("Mruczy", 1_500L, 2_800L, false, 0f),
    REST("Odpoczywa", 4_000L, 8_000L, false, 0f),
    NAP("Drzemie", 8_000L, 15_000L, false, 0f);

    companion object {
        fun fromName(name: String?): CatBehavior =
            entries.firstOrNull { it.name == name } ?: IDLE
    }
}

object CatBehaviorBrain {
    fun choose(state: PetState.Snapshot): CatBehavior {
        if (state.sleeping) return CatBehavior.NAP
        if (state.energy <= 14) return CatBehavior.REST
        if (state.hunger >= 82) return CatBehavior.SNIFF

        return when (state.mood) {
            CatMood.EXCITED, CatMood.JOY -> weighted(
                CatBehavior.PLAY, CatBehavior.WANDER, CatBehavior.OBSERVE
            )
            CatMood.CURIOUS, CatMood.SURPRISED, CatMood.AMAZED -> weighted(
                CatBehavior.OBSERVE, CatBehavior.SNIFF, CatBehavior.WANDER
            )
            CatMood.FEAR, CatMood.SHY -> weighted(
                CatBehavior.SNEAK, CatBehavior.OBSERVE, CatBehavior.REST
            )
            CatMood.BORED -> weighted(
                CatBehavior.GROOM, CatBehavior.STRETCH, CatBehavior.SNEAK, CatBehavior.IDLE
            )
            CatMood.SLEEPY -> weighted(
                CatBehavior.REST, CatBehavior.NAP, CatBehavior.GROOM
            )
            else -> weighted(
                CatBehavior.WANDER, CatBehavior.GROOM, CatBehavior.STRETCH,
                CatBehavior.OBSERVE, CatBehavior.IDLE
            )
        }
    }

    private fun weighted(vararg options: CatBehavior): CatBehavior =
        options[Random.nextInt(options.size)]
}
