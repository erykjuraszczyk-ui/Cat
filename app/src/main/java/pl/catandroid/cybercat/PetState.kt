package pl.catandroid.cybercat

import android.content.Context
import kotlin.random.Random

object PetState {
    private const val PREFS = "cyber_cat_state"
    private const val HUNGER_PERIOD = 2L * 60L * 60L * 1000L
    private const val ENERGY_PERIOD = 90L * 60L * 1000L
    private const val SLEEP_RECOVERY_PERIOD = 12L * 60L * 1000L
    private const val HAPPINESS_PERIOD = 4L * 60L * 60L * 1000L

    data class Snapshot(
        val hunger: Int, val energy: Int, val happiness: Int,
        val affection: Int, val sleeping: Boolean, val mood: CatMood
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun snapshot(context: Context): Snapshot {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val previous = p.getLong("last_tick", now)
        val elapsed = (now - previous).coerceAtLeast(0L)
        var hunger = p.getInt("hunger", 18)
        var energy = p.getInt("energy", 86)
        var happiness = p.getInt("happiness", 82)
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

        if (elapsed > 0L) {
            p.edit()
                .putInt("hunger", hunger).putInt("energy", energy).putInt("happiness", happiness)
                .putLong("hunger_clock", hungerClock).putLong("energy_clock", energyClock)
                .putLong("happiness_clock", happinessClock % HAPPINESS_PERIOD)
                .putLong("last_tick", now).apply()
        }

        val stored = CatMood.fromName(p.getString("mood", CatMood.CALM.name))
        val effective = when {
            sleeping -> CatMood.SLEEPY
            hunger >= 88 -> CatMood.SAD
            energy <= 14 -> CatMood.SLEEPY
            happiness <= 20 -> CatMood.BORED
            else -> stored
        }
        return Snapshot(hunger, energy, happiness, affection, sleeping, effective)
    }

    fun act(context: Context, action: String) {
        snapshot(context)
        val p = prefs(context)
        val h = p.getInt("hunger", 18)
        val e = p.getInt("energy", 86)
        val j = p.getInt("happiness", 82)
        val a = p.getInt("affection", 45)
        val edit = p.edit()
        when (action) {
            "feed" -> edit.putInt("hunger", (h - 30).coerceAtLeast(0))
                .putInt("happiness", (j + 7).coerceAtMost(100)).putString("mood", CatMood.JOY.name)
            "pet" -> edit.putInt("affection", (a + 9).coerceAtMost(100))
                .putInt("happiness", (j + 4).coerceAtMost(100)).putString("mood", CatMood.LOVE.name)
            "play" -> edit.putInt("hunger", (h + 6).coerceAtMost(100))
                .putInt("energy", (e - 12).coerceAtLeast(0))
                .putInt("happiness", (j + 12).coerceAtMost(100)).putString("mood", CatMood.EXCITED.name)
            "sleep" -> {
                val asleep = !p.getBoolean("sleeping", false)
                edit.putBoolean("sleeping", asleep)
                    .putString("mood", if (asleep) CatMood.SLEEPY.name else CatMood.CALM.name)
            }
        }
        edit.apply()
    }

    fun setMood(context: Context, mood: CatMood) {
        prefs(context).edit().putString("mood", mood.name).apply()
    }

    fun autonomousMood(context: Context) {
        val s = snapshot(context)
        if (s.sleeping) return
        val options = when {
            s.hunger >= 75 -> listOf(CatMood.SAD, CatMood.CURIOUS, CatMood.BORED)
            s.energy <= 25 -> listOf(CatMood.SLEEPY, CatMood.CALM, CatMood.BORED)
            s.happiness >= 75 -> listOf(CatMood.CALM, CatMood.CURIOUS, CatMood.PROUD, CatMood.JOY, CatMood.LOVE, CatMood.EXCITED)
            else -> listOf(CatMood.CALM, CatMood.CURIOUS, CatMood.BORED, CatMood.DETERMINED, CatMood.SURPRISED)
        }
        setMood(context, options[Random.nextInt(options.size)])
    }
}
