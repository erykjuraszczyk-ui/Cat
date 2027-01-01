package pl.catandroid.cybercat

import android.content.Context
import kotlin.random.Random

object PetState {
    private const val PREFS = "cyber_cat_state"
    private const val HUNGER_PERIOD = 2L * 60L * 60L * 1000L
    private const val ENERGY_PERIOD = 90L * 60L * 1000L
    private const val SLEEP_RECOVERY_PERIOD = 12L * 60L * 1000L
    private const val HAPPINESS_PERIOD = 4L * 60L * 60L * 1000L
    private const val CHECKPOINT_INTERVAL = 60L * 1000L

    data class Snapshot(
        val hunger: Int,
        val energy: Int,
        val happiness: Int,
        val affection: Int,
        val sleeping: Boolean,
        val mood: CatMood,
        val behavior: CatBehavior,
        val personality: CatPersonality
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun snapshot(context: Context): Snapshot = calculate(context, forceCheckpoint = false)

    private fun calculate(context: Context, forceCheckpoint: Boolean): Snapshot {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val previous = p.getLong("last_tick", now)
        val elapsed = (now - previous).coerceAtLeast(0L)

        val oldHunger = p.getInt("hunger", 18)
        val oldEnergy = p.getInt("energy", 86)
        val oldHappiness = p.getInt("happiness", 82)
        var hunger = oldHunger
        var energy = oldEnergy
        var happiness = oldHappiness
        val affection = p.getInt("affection", 45)
        val sleeping = p.getBoolean("sleeping", false)

        var hungerClock = p.getLong("hunger_clock", 0L) + elapsed
        hunger = (hunger + (hungerClock / HUNGER_PERIOD).toInt()).coerceIn(0, 100)
        hungerClock %= HUNGER_PERIOD

        var energyClock = p.getLong("energy_clock", 0L) + elapsed
        if (sleeping) {
            energy = (energy + (energyClock / SLEEP_RECOVERY_PERIOD).toInt()).coerceIn(0, 100)
            energyClock %= SLEEP_RECOVERY_PERIOD
        } else {
            energy = (energy - (energyClock / ENERGY_PERIOD).toInt()).coerceIn(0, 100)
            energyClock %= ENERGY_PERIOD
        }

        val happinessClock = p.getLong("happiness_clock", 0L) + elapsed
        happiness = (happiness - (happinessClock / HAPPINESS_PERIOD).toInt()).coerceIn(0, 100)
        val shouldCheckpoint = forceCheckpoint ||
            elapsed >= CHECKPOINT_INTERVAL ||
            hunger != oldHunger || energy != oldEnergy || happiness != oldHappiness

        if (shouldCheckpoint) {
            p.edit()
                .putInt("hunger", hunger)
                .putInt("energy", energy)
                .putInt("happiness", happiness)
                .putLong("hunger_clock", hungerClock)
                .putLong("energy_clock", energyClock)
                .putLong("happiness_clock", happinessClock % HAPPINESS_PERIOD)
                .putLong("last_tick", now)
                .apply()
        }

        val storedMood = CatMood.fromName(p.getString("mood", CatMood.CALM.name))
        val effectiveMood = when {
            sleeping -> CatMood.SLEEPY
            hunger >= 88 -> CatMood.SAD
            energy <= 14 -> CatMood.SLEEPY
            happiness <= 20 -> CatMood.BORED
            else -> storedMood
        }
        val behavior = CatBehavior.fromName(p.getString("behavior", CatBehavior.IDLE.name))
        val personality = CatPersonalityMemory.read(context)
        return Snapshot(
            hunger, energy, happiness, affection, sleeping,
            effectiveMood, behavior, personality
        )
    }

    fun act(context: Context, action: String) {
        calculate(context, forceCheckpoint = true)
        val p = prefs(context)
        val hunger = p.getInt("hunger", 18)
        val energy = p.getInt("energy", 86)
        val happiness = p.getInt("happiness", 82)
        val affection = p.getInt("affection", 45)
        val edit = p.edit()
        when (action) {
            "feed" -> edit
                .putInt("hunger", (hunger - 30).coerceAtLeast(0))
                .putInt("happiness", (happiness + 7).coerceAtMost(100))
                .putString("mood", CatMood.JOY.name)
                .putString("behavior", CatBehavior.SNIFF.name)
            "pet" -> edit
                .putInt("affection", (affection + 9).coerceAtMost(100))
                .putInt("happiness", (happiness + 4).coerceAtMost(100))
                .putString("mood", CatMood.LOVE.name)
                .putString("behavior", CatBehavior.PURR.name)
            "greet" -> edit
                .putInt("affection", (affection + 2).coerceAtMost(100))
                .putInt("happiness", (happiness + 3).coerceAtMost(100))
                .putString("mood", CatMood.JOY.name)
                .putString("behavior", CatBehavior.PURR.name)
            "praise" -> edit
                .putInt("affection", (affection + 3).coerceAtMost(100))
                .putInt("happiness", (happiness + 5).coerceAtMost(100))
                .putString("mood", CatMood.PROUD.name)
                .putString("behavior", CatBehavior.PURR.name)
            "quiet" -> edit
                .putInt("affection", (affection + 2).coerceAtMost(100))
                .putInt("happiness", (happiness + 2).coerceAtMost(100))
                .putString("mood", CatMood.CALM.name)
                .putString("behavior", CatBehavior.PURR.name)
            "play" -> edit
                .putInt("hunger", (hunger + 6).coerceAtMost(100))
                .putInt("energy", (energy - 12).coerceAtLeast(0))
                .putInt("happiness", (happiness + 12).coerceAtMost(100))
                .putString("mood", CatMood.EXCITED.name)
                .putString("behavior", CatBehavior.PLAY.name)
            "tickle" -> edit
                .putInt("happiness", (happiness + 8).coerceAtMost(100))
                .putInt("affection", (affection + 2).coerceAtMost(100))
                .putString("mood", CatMood.JOY.name)
                .putString("behavior", CatBehavior.PLAY.name)
            "ear" -> edit
                .putInt("happiness", (happiness + 2).coerceAtMost(100))
                .putString("mood", CatMood.CURIOUS.name)
                .putString("behavior", CatBehavior.OBSERVE.name)
            "cheek" -> edit
                .putInt("affection", (affection + 5).coerceAtMost(100))
                .putInt("happiness", (happiness + 4).coerceAtMost(100))
                .putString("mood", CatMood.LOVE.name)
                .putString("behavior", CatBehavior.PURR.name)
            "boop" -> edit
                .putInt("happiness", (happiness + 4).coerceAtMost(100))
                .putString("mood", CatMood.SURPRISED.name)
                .putString("behavior", CatBehavior.SNIFF.name)
            "back" -> edit
                .putInt("affection", (affection + 4).coerceAtMost(100))
                .putInt("happiness", (happiness + 2).coerceAtMost(100))
                .putString("mood", CatMood.CALM.name)
                .putString("behavior", CatBehavior.PURR.name)
            "belly" -> edit
                .putInt("happiness", (happiness + 2).coerceAtMost(100))
                .putString("mood", CatMood.SHY.name)
                .putString("behavior", CatBehavior.SNEAK.name)
            "tail" -> edit
                .putInt("happiness", (happiness + 1).coerceAtMost(100))
                .putString("mood", CatMood.SURPRISED.name)
                .putString("behavior", CatBehavior.OBSERVE.name)
            "hide_seek" -> edit
                .putInt("hunger", (hunger + 4).coerceAtMost(100))
                .putInt("energy", (energy - 8).coerceAtLeast(0))
                .putInt("happiness", (happiness + 10).coerceAtMost(100))
                .putString("mood", CatMood.JOY.name)
                .putString("behavior", CatBehavior.HIDE_SEEK.name)
            "chase" -> edit
                .putInt("hunger", (hunger + 4).coerceAtMost(100))
                .putInt("energy", (energy - 8).coerceAtLeast(0))
                .putInt("happiness", (happiness + 14).coerceAtMost(100))
                .putString("mood", CatMood.EXCITED.name)
                .putString("behavior", CatBehavior.CHASE.name)
            "rest" -> edit
                .putInt("energy", (energy + 16).coerceAtMost(100))
                .putInt("happiness", (happiness + 2).coerceAtMost(100))
                .putString("mood", CatMood.CALM.name)
                .putString("behavior", CatBehavior.REST.name)
            "sniff" -> edit
                .putInt("happiness", (happiness + 4).coerceAtMost(100))
                .putString("mood", CatMood.CURIOUS.name)
                .putString("behavior", CatBehavior.SNIFF.name)
            "sleep" -> {
                val asleep = !p.getBoolean("sleeping", false)
                edit.putBoolean("sleeping", asleep)
                    .putString("mood", if (asleep) CatMood.SLEEPY.name else CatMood.CALM.name)
                    .putString("behavior", if (asleep) CatBehavior.NAP.name else CatBehavior.IDLE.name)
            }
        }
        edit.apply()
        CatPersonalityMemory.record(context, action)
        CatRelationshipMemory.recordInteraction(context, action)
        CatInteractionContextMemory.record(context, action)
        // 2.4.0: bond points and diary first, so the voice can react to the new level.
        CatBondMemory.record(context, action)
        CatVoiceEngine.reactToAction(context, action)
    }

    fun setMood(context: Context, mood: CatMood) {
        prefs(context).edit().putString("mood", mood.name).apply()
    }

    fun setBehavior(context: Context, behavior: CatBehavior) {
        prefs(context).edit().putString("behavior", behavior.name).apply()
    }

    fun autonomousMood(context: Context) {
        val state = snapshot(context)
        if (state.sleeping) return
        val options = when {
            state.hunger >= 75 -> listOf(CatMood.SAD, CatMood.CURIOUS, CatMood.BORED)
            state.energy <= 25 -> listOf(CatMood.SLEEPY, CatMood.CALM, CatMood.BORED)
            state.happiness >= 75 -> listOf(
                CatMood.CALM, CatMood.CURIOUS, CatMood.PROUD, CatMood.JOY, CatMood.LOVE, CatMood.EXCITED
            )
            else -> listOf(
                CatMood.CALM, CatMood.CURIOUS, CatMood.BORED, CatMood.DETERMINED, CatMood.SURPRISED
            )
        }
        setMood(context, options[Random.nextInt(options.size)])
    }
}
