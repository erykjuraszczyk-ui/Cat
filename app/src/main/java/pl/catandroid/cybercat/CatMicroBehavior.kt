package pl.catandroid.cybercat

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class CatMicroAction(val title: String, val durationMs: Long) {
    NONE("Spokojne czuwanie", 0L),
    SLOW_BLINK("Powolne mrugnięcie", 900L),
    LEFT_EAR_FLICK("Drgnięcie lewego ucha", 620L),
    RIGHT_EAR_FLICK("Drgnięcie prawego ucha", 620L),
    HEAD_TILT("Przechylenie głowy", 1_050L),
    NOSE_TWITCH("Poruszenie noskiem", 680L),
    WHISKER_TWITCH("Drgnięcie wąsów", 760L),
    PAW_FLEX("Poruszenie łapką", 900L),
    TAIL_TWITCH("Drgnięcie ogona", 780L),
    DREAM_TWITCH("Drgnięcie we śnie", 520L),
    HAPPY_SPARK("Radosny błysk", 850L),
    FAMILIAR_NUDGE("Delikatne szturchnięcie głową", 760L)
}

data class CatMicroPose(
    val action: CatMicroAction = CatMicroAction.NONE,
    val startedAt: Long = 0L,
    val durationMs: Long = 0L
) {
    fun progress(now: Long): Float {
        if (durationMs <= 0L) return 0f
        return ((now - startedAt).toFloat() / durationMs).coerceIn(0f, 1f)
    }

    fun intensity(now: Long): Float =
        sin(progress(now) * PI).toFloat().coerceIn(0f, 1f)
}

/**
 * Selects short, non-invasive feline micro-gestures.
 * It is intentionally state-free across process restarts and never changes pet needs.
 */
class CatMicroBehaviorEngine {
    private var nextActionAt = 0L
    private var activePose = CatMicroPose()

    fun update(
        now: Long,
        mood: CatMood,
        behavior: CatBehavior,
        personality: CatPersonality,
        sleeping: Boolean,
        interactionContext: CatInteractionContext = CatInteractionContext(),
        bondLevel: Int = 1
    ): CatMicroPose {
        if (activePose.action != CatMicroAction.NONE &&
            now >= activePose.startedAt + activePose.durationMs
        ) {
            activePose = CatMicroPose()
        }
        if (now < nextActionAt) return activePose

        val options = mutableListOf<Pair<CatMicroAction, Int>>()
        fun add(action: CatMicroAction, weight: Int) {
            if (weight > 0) options += action to weight
        }

        if (sleeping || behavior == CatBehavior.NAP) {
            add(CatMicroAction.DREAM_TWITCH, 5)
            add(CatMicroAction.SLOW_BLINK, 2)
        } else {
            add(CatMicroAction.SLOW_BLINK, 7 + personality.trust / 18)
            add(CatMicroAction.LEFT_EAR_FLICK, 3 + personality.curiosity / 22)
            add(CatMicroAction.RIGHT_EAR_FLICK, 3 + personality.curiosity / 22)

            when (mood) {
                CatMood.CURIOUS, CatMood.SURPRISED, CatMood.AMAZED -> {
                    add(CatMicroAction.HEAD_TILT, 8 + personality.curiosity / 10)
                    add(CatMicroAction.NOSE_TWITCH, 5 + personality.curiosity / 20)
                    add(CatMicroAction.WHISKER_TWITCH, 3)
                }
                CatMood.JOY, CatMood.EXCITED, CatMood.LOVE, CatMood.PROUD -> {
                    add(CatMicroAction.PAW_FLEX, 4 + personality.playfulness / 18)
                    add(CatMicroAction.TAIL_TWITCH, 4 + personality.playfulness / 22)
                    add(CatMicroAction.HAPPY_SPARK, 7)
                }
                CatMood.FEAR, CatMood.SHY, CatMood.EMBARRASSED -> {
                    add(CatMicroAction.HEAD_TILT, 2)
                    add(CatMicroAction.LEFT_EAR_FLICK, 5)
                    add(CatMicroAction.RIGHT_EAR_FLICK, 5)
                }
                else -> {
                    add(CatMicroAction.NOSE_TWITCH, 2 + personality.curiosity / 30)
                    add(CatMicroAction.WHISKER_TWITCH, 2 + personality.trust / 30)
                    if (personality.playfulness >= 55) {
                        add(CatMicroAction.PAW_FLEX, personality.playfulness / 28)
                    }
                }
            }

            if (behavior == CatBehavior.PLAY || behavior == CatBehavior.BOUNCE ||
                behavior == CatBehavior.CHASE
            ) {
                add(CatMicroAction.PAW_FLEX, 7 + personality.playfulness / 15)
                add(CatMicroAction.HAPPY_SPARK, 5)
            }
            if (behavior == CatBehavior.GROOM || behavior == CatBehavior.OBSERVE) {
                add(CatMicroAction.HEAD_TILT, 3 + personality.curiosity / 25)
            }

            // 2.4.0: a stronger bond unlocks trust gestures more often.
            if (bondLevel >= 3) {
                add(CatMicroAction.FAMILIAR_NUDGE, 3 + bondLevel)
                add(CatMicroAction.SLOW_BLINK, 3 + bondLevel)
            }
            if (bondLevel >= 5) {
                add(CatMicroAction.HAPPY_SPARK, 5)
                add(CatMicroAction.WHISKER_TWITCH, 3)
            }
            if (mood == CatMood.ANGRY) add(CatMicroAction.TAIL_TWITCH, 5)

            // Long-term favorites gently shape spontaneous gestures.
            // Counts are already stored locally by CatPersonalityMemory.
            if (personality.favoriteActionCount > 0) {
                val preference = 2 + personality.favoriteActionCount.coerceAtMost(12) / 3
                when (personality.favoriteAction) {
                    "pet", "cheek", "back", "greet", "quiet" -> {
                        add(CatMicroAction.SLOW_BLINK, preference + 2)
                        add(CatMicroAction.WHISKER_TWITCH, preference)
                    }
                    "play", "tickle", "chase", "hide_seek" -> {
                        add(CatMicroAction.PAW_FLEX, preference + 2)
                        add(CatMicroAction.TAIL_TWITCH, preference)
                    }
                    "ear", "boop", "sniff" -> {
                        add(CatMicroAction.HEAD_TILT, preference + 2)
                        add(CatMicroAction.NOSE_TWITCH, preference)
                    }
                    "feed" -> add(CatMicroAction.NOSE_TWITCH, preference + 2)
                    "tail" -> add(CatMicroAction.TAIL_TWITCH, preference + 2)
                    "rest" -> add(CatMicroAction.SLOW_BLINK, preference + 2)
                    "praise" -> add(CatMicroAction.HAPPY_SPARK, preference + 2)
                }
            }

            // Repetition becomes familiarity instead of a mechanical copy of the last response.
            if (interactionContext.repeatStreak >= 3) {
                when (interactionContext.lastAction) {
                    "pet", "cheek", "back", "greet" ->
                        add(CatMicroAction.FAMILIAR_NUDGE,
                            5 + interactionContext.repeatStreak.coerceAtMost(7))
                    "play", "tickle", "chase", "hide_seek" -> {
                        add(CatMicroAction.PAW_FLEX, 4 + interactionContext.repeatStreak)
                        add(CatMicroAction.HAPPY_SPARK, 3)
                    }
                    "boop", "ear", "sniff" -> {
                        add(CatMicroAction.HEAD_TILT, 4 + interactionContext.repeatStreak)
                        add(CatMicroAction.NOSE_TWITCH, 3)
                    }
                    "tail" -> add(CatMicroAction.TAIL_TWITCH, 4 + interactionContext.repeatStreak)
                }
            }
        }

        val selected = weighted(options)
        if (selected == CatMicroAction.NONE) {
            nextActionAt = now + Random.nextLong(2_500L, 5_000L)
            return activePose
        }

        activePose = CatMicroPose(
            action = selected,
            startedAt = now,
            durationMs = selected.durationMs + Random.nextLong(0L, 220L)
        )
        nextActionAt = now + activePose.durationMs + Random.nextLong(2_200L, 5_800L)
        return activePose
    }

    private fun weighted(options: List<Pair<CatMicroAction, Int>>): CatMicroAction {
        val safe = options.filter { it.second > 0 }
        if (safe.isEmpty()) return CatMicroAction.NONE
        var roll = Random.nextInt(safe.sumOf { it.second })
        for ((action, weight) in safe) {
            roll -= weight
            if (roll < 0) return action
        }
        return safe.last().first
    }
}
