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
    CHASE("Goni światełko", 8_000L, 12_000L, true, 0.085f),
    INVITE("Zaprasza do kontaktu", 2_800L, 3_600L, false, 0f),
    LOOK_AROUND("Rozgląda się", 2_200L, 4_200L, false, 0f),
    PAW_TAP("Stuka łapką", 1_600L, 2_700L, false, 0f),
    BOUNCE("Podskakuje", 1_700L, 2_800L, false, 0f),
    HIDE_SEEK("Bawi się w chowanego", 12_000L, 16_000L, true, 0.058f),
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

        val p = state.personality
        val options = mutableListOf<Pair<CatBehavior, Int>>()
        fun add(behavior: CatBehavior, weight: Int) {
            if (weight > 0) options += behavior to weight
        }

        when (state.mood) {
            CatMood.EXCITED, CatMood.JOY -> {
                add(CatBehavior.PLAY, 12 + p.playfulness / 4)
                add(CatBehavior.WANDER, 8 + p.independence / 8)
                add(CatBehavior.OBSERVE, 4 + p.curiosity / 12)
                add(CatBehavior.BOUNCE, 2 + p.playfulness / 22)
                add(CatBehavior.PAW_TAP, 2 + p.playfulness / 24)
            }
            CatMood.CURIOUS, CatMood.SURPRISED, CatMood.AMAZED -> {
                add(CatBehavior.OBSERVE, 10 + p.curiosity / 4)
                add(CatBehavior.SNIFF, 8 + p.curiosity / 5)
                add(CatBehavior.WANDER, 8 + p.independence / 10)
                add(CatBehavior.LOOK_AROUND, 5 + p.curiosity / 12)
            }
            CatMood.FEAR, CatMood.SHY -> {
                add(CatBehavior.SNEAK, 10 + (100 - p.confidence) / 4)
                add(CatBehavior.OBSERVE, 10 + p.curiosity / 12)
                add(CatBehavior.LOOK_AROUND, 3 + p.curiosity / 20)
                add(CatBehavior.REST, 6 + (100 - p.confidence) / 12)
            }
            CatMood.BORED -> {
                add(CatBehavior.GROOM, 8 + (100 - p.confidence) / 10)
                add(CatBehavior.STRETCH, 10 + state.energy / 12)
                add(CatBehavior.SNEAK, 5 + p.curiosity / 12)
                add(CatBehavior.IDLE, 4)
            }
            CatMood.SLEEPY -> {
                add(CatBehavior.REST, 14)
                add(CatBehavior.NAP, 10)
                add(CatBehavior.GROOM, 3)
            }
            else -> {
                add(CatBehavior.WANDER, 8 + p.curiosity / 5 + p.independence / 9)
                add(CatBehavior.GROOM, 7 + (100 - p.confidence) / 12)
                add(CatBehavior.STRETCH, 8 + state.energy / 10)
                add(CatBehavior.OBSERVE, 5 + p.curiosity / 6)
                add(CatBehavior.LOOK_AROUND, 2 + p.curiosity / 18)
                add(CatBehavior.PAW_TAP, if (state.energy > 40) p.playfulness / 18 else 0)
                add(CatBehavior.BOUNCE, if (state.energy > 60) p.playfulness / 24 else 0)
                add(CatBehavior.PLAY, if (state.energy > 35) 3 + p.playfulness / 7 else 0)
                add(CatBehavior.PURR, 2 + p.trust / 12)
                add(CatBehavior.IDLE, 4)
            }
        }

        // Local clock gently shifts behavior probabilities without forcing a sleep schedule.
        when (CatDailyRhythm.currentPhase()) {
            CatDayPhase.MORNING -> {
                add(CatBehavior.OBSERVE, 3 + p.curiosity / 20)
                add(CatBehavior.WANDER, 3 + p.independence / 25)
            }
            CatDayPhase.DAY -> {
                add(CatBehavior.PLAY, 2 + p.playfulness / 25)
                add(CatBehavior.WANDER, 3)
            }
            CatDayPhase.EVENING -> {
                add(CatBehavior.PURR, 3 + p.trust / 25)
                add(CatBehavior.GROOM, 2)
            }
            CatDayPhase.NIGHT -> {
                add(CatBehavior.REST, 7)
                add(CatBehavior.NAP, 4)
            }
        }

        // Long-term favorites gently bias the chooser; needs and mood still take priority.
        when (p.favoriteAction) {
            "play", "chase", "tickle", "hide_seek" -> add(CatBehavior.PLAY, 3 + p.playfulness / 20)
            "pet", "cheek", "back" -> add(CatBehavior.PURR, 3 + p.trust / 20)
            "ear", "boop", "tail" -> add(CatBehavior.OBSERVE, 3 + p.curiosity / 20)
            "feed" -> add(CatBehavior.SNIFF, 2)
        }
        if (p.curiosity >= 60) add(CatBehavior.LOOK_AROUND, 2 + p.curiosity / 18)
        if (p.playfulness >= 65 && state.energy > 40) {
            add(CatBehavior.PAW_TAP, 2 + p.playfulness / 22)
        }
        if (p.playfulness >= 78 && state.energy > 60) {
            add(CatBehavior.BOUNCE, 2 + p.playfulness / 25)
        }
        if (p.playCount >= p.petCount + 3) add(CatBehavior.PLAY, 3 + p.playfulness / 20)
        if (p.petCount >= p.playCount + 3) add(CatBehavior.PURR, 3 + p.trust / 25)

        if (state.energy < 35) {
            for (index in options.indices) {
                val (behavior, weight) = options[index]
                options[index] = behavior to when (behavior) {
                    CatBehavior.PLAY, CatBehavior.WANDER, CatBehavior.BOUNCE -> weight / 2
                    CatBehavior.PAW_TAP -> weight * 3 / 4
                    CatBehavior.REST, CatBehavior.NAP -> weight + 8
                    else -> weight
                }
            }
        }
        return weighted(options)
    }

    private fun weighted(options: List<Pair<CatBehavior, Int>>): CatBehavior {
        val safe = options.filter { it.second > 0 }
        if (safe.isEmpty()) return CatBehavior.IDLE
        var roll = Random.nextInt(safe.sumOf { it.second })
        for ((behavior, weight) in safe) {
            roll -= weight
            if (roll < 0) return behavior
        }
        return safe.last().first
    }
}
