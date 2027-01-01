package pl.catandroid.cybercat

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CatInteractionContext(
    val lastAction: String = "",
    val repeatStreak: Int = 0,
    val recentBurstCount: Int = 0
)

object CatInteractionContextMemory {
    private const val PREFS = "cyber_cat_interaction_context"
    private const val ACTIVE_WINDOW_MS = 18_000L
    private const val SESSION_WINDOW_MS = 10L * 60L * 1000L

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun record(context: Context, action: String, now: Long = System.currentTimeMillis()) {
        val p = prefs(context)
        val previousAction = p.getString("last_action", "").orEmpty()
        val previousAt = p.getLong("last_at", 0L)
        val active = previousAt > 0L && now - previousAt in 0L..ACTIVE_WINDOW_MS
        val streak = if (active && previousAction == action) {
            (p.getInt("repeat_streak", 0) + 1).coerceAtMost(30)
        } else 1
        val burst = if (previousAt > 0L && now - previousAt in 0L..SESSION_WINDOW_MS) {
            (p.getInt("recent_burst", 0) + 1).coerceAtMost(60)
        } else 1
        p.edit()
            .putString("last_action", action)
            .putLong("last_at", now)
            .putInt("repeat_streak", streak)
            .putInt("recent_burst", burst)
            .apply()
    }

    fun read(context: Context): CatInteractionContext {
        val p = prefs(context)
        val lastAt = p.getLong("last_at", 0L)
        val fresh = lastAt > 0L && System.currentTimeMillis() - lastAt in 0L..SESSION_WINDOW_MS
        return if (!fresh) CatInteractionContext() else CatInteractionContext(
            lastAction = p.getString("last_action", "").orEmpty(),
            repeatStreak = p.getInt("repeat_streak", 0).coerceIn(0, 30),
            recentBurstCount = p.getInt("recent_burst", 0).coerceIn(0, 60)
        )
    }

    fun summary(context: Context): String {
        val state = read(context)
        if (state.lastAction.isBlank()) return "Kotek poznaje jeszcze rytm wspólnych interakcji."
        val name = when (state.lastAction) {
            "pet" -> "głaskanie"
            "cheek" -> "głaskanie policzka"
            "back" -> "głaskanie grzbietu"
            "play", "tickle" -> "zabawa"
            "boop" -> "dotknięcie noska"
            "ear" -> "dotknięcie ucha"
            "sniff" -> "węszenie"
            "feed" -> "karmienie"
            "quiet" -> "spokojny kontakt"
            "greet" -> "powitanie"
            "praise" -> "pochwała"
            "tail" -> "dotknięcie ogona"
            else -> "wspólny gest"
        }
        return "Ostatni gest: " + name +
            if (state.repeatStreak > 1) " • powtórzony " + state.repeatStreak + " razy" else ""
    }
}

data class CatDailyRitual(
    val phase: CatDayPhase,
    val mood: CatMood,
    val behavior: CatBehavior,
    val durationMs: Long,
    val title: String
)

/** Offers one short visual ritual per phase; it never alters needs or sleep state. */
object CatDailyRitualMemory {
    private const val PREFS = "cyber_cat_daily_rituals"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun dayKey(now: Long): String =
        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(now))

    fun claimNext(
        context: Context,
        petSnapshot: PetState.Snapshot,
        now: Long = System.currentTimeMillis()
    ): CatDailyRitual? {
        if (petSnapshot.sleeping || petSnapshot.hunger >= 88 || petSnapshot.energy <= 14) return null
        val phase = CatDailyRhythm.currentPhase()
        if (phase != CatDayPhase.NIGHT && petSnapshot.energy < 22) return null

        val day = dayKey(now)
        val p = prefs(context)
        val doneKey = "done_" + day + "_" + phase.name
        if (p.getBoolean(doneKey, false)) return null

        val favorite = petSnapshot.personality.favoriteAction
        val ritual = when (phase) {
            CatDayPhase.MORNING -> CatDailyRitual(
                phase, CatMood.CURIOUS, CatBehavior.STRETCH, 2_500L,
                "Poranne przeciąganie i rozbudzenie ciekawości"
            )
            CatDayPhase.DAY -> {
                val playfulFavorite = favorite in setOf("play", "tickle", "chase", "hide_seek")
                val explore = petSnapshot.personality.curiosity >= 60 ||
                    favorite in setOf("sniff", "boop", "ear")
                when {
                    playfulFavorite && petSnapshot.energy >= 48 && petSnapshot.hunger < 76 ->
                        CatDailyRitual(phase, CatMood.JOY, CatBehavior.PLAY, 2_700L,
                            "Krótka dzienna chwila zabawy")
                    explore ->
                        CatDailyRitual(phase, CatMood.CURIOUS, CatBehavior.SNIFF, 3_400L,
                            "Dzienna eksploracja i węszenie")
                    else ->
                        CatDailyRitual(phase, CatMood.CURIOUS, CatBehavior.OBSERVE, 3_000L,
                            "Dzienna chwila obserwacji")
                }
            }
            CatDayPhase.EVENING -> {
                val affectionate = favorite in setOf("pet", "cheek", "back", "quiet", "greet")
                CatDailyRitual(
                    phase,
                    if (affectionate) CatMood.LOVE else CatMood.CALM,
                    if (affectionate) CatBehavior.PURR else CatBehavior.GROOM,
                    3_600L,
                    if (affectionate) "Wieczorne mruczenie i spokojny kontakt"
                    else "Wieczorna pielęgnacja futerka"
                )
            }
            CatDayPhase.NIGHT -> CatDailyRitual(
                phase, CatMood.SLEEPY, CatBehavior.REST, 4_200L,
                "Nocne wyciszenie przed odpoczynkiem"
            )
        }

        p.edit()
            .putBoolean(doneKey, true)
            .putString("last_title", ritual.title)
            .putString("last_phase", ritual.phase.name)
            .putString("last_day", day)
            .putLong("last_at", now)
            .apply()
        return ritual
    }

    fun summary(context: Context, now: Long = System.currentTimeMillis()): String {
        val p = prefs(context)
        val phaseTitle = when (CatDailyRhythm.currentPhase()) {
            CatDayPhase.MORNING -> "Poranek"
            CatDayPhase.DAY -> "Dzień"
            CatDayPhase.EVENING -> "Wieczór"
            CatDayPhase.NIGHT -> "Noc"
        }
        val lastTitle = p.getString("last_title", "").orEmpty()
        val ritualLine = if (p.getString("last_day", "").orEmpty() == dayKey(now) &&
            lastTitle.isNotBlank()
        ) "Ostatni rytuał: " + lastTitle
        else "Rytuał tej pory dnia jeszcze przed nami."
        return "Rytm dobowy: " + phaseTitle + "\n" + ritualLine
    }
}
