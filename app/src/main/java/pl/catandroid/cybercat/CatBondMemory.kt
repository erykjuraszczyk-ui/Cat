package pl.catandroid.cybercat

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local persistence for the 2.4.0 bond level, cat diary and care reminders.
 * SharedPreferences only, on-device only, no new permissions.
 */
object CatBondMemory {
    private const val PREFS = "cyber_cat_bond"
    private const val PANEL_SESSION_GAP_MS = 10L * 60L * 1000L

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun dayKey(now: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(now))

    /** One-time migration so an existing cat keeps the bond it already earned. */
    @Synchronized
    fun ensureSeeded(context: Context) {
        val p = prefs(context)
        if (p.getBoolean("seeded", false)) return
        val personality = CatPersonalityMemory.read(context)
        val seed = CatBondLogic.seedPoints(
            personality.totalInteractionCount,
            personality.trust
        )
        p.edit()
            .putInt("points", maxOf(p.getInt("points", 0), seed))
            .putBoolean("seeded", true)
            .apply()
    }

    fun state(context: Context): CatBondState {
        ensureSeeded(context)
        return CatBondLogic.state(prefs(context).getInt("points", 0))
    }

    /** Cheap read for the overlay frame loop; seeding happens in panel/action paths. */
    fun levelNumber(context: Context): Int =
        CatBondLogic.levelForPoints(prefs(context).getInt("points", 0)).number

    @Synchronized
    fun record(context: Context, action: String, now: Long = System.currentTimeMillis()): CatBondState {
        ensureSeeded(context)
        val p = prefs(context)
        val today = dayKey(now)
        val awardedToday = if (p.getString("award_day", "") == today) {
            p.getInt("awarded_today", 0)
        } else 0
        val award = CatBondLogic.award(p.getInt("points", 0), action, awardedToday)
        p.edit()
            .putInt("points", award.state.points)
            .putString("award_day", today)
            .putInt("awarded_today", awardedToday + award.grantedPoints)
            .apply()

        if (p.getString("diary_first_day", "") != today && action != "sleep") {
            p.edit().putString("diary_first_day", today).apply()
            addDiaryEntry(context, "first_today", "", now)
        }
        val diaryKind = when (action) {
            "play", "chase", "hide_seek", "tickle" -> "play"
            "feed" -> "feed"
            "quiet" -> "quiet"
            "greet" -> "greet"
            else -> null
        }
        if (diaryKind != null) addDiaryEntry(context, diaryKind, "", now)
        if (award.leveledUp) {
            addDiaryEntry(
                context,
                "level_up",
                "poziom ${award.state.level.number} — ${award.state.level.title}",
                now
            )
        }
        return award.state
    }

    @Synchronized
    fun addDiaryEntry(
        context: Context,
        kind: String,
        detail: String = "",
        now: Long = System.currentTimeMillis()
    ) {
        val p = prefs(context)
        val entries = CatDiaryLogic.decode(p.getString("diary_entries", ""))
        val today = dayKey(now)
        val kindsToday = entries
            .filter { dayKey(it.timestamp) == today }
            .map { it.kind }
            .toSet()
        // Trips and rituals may repeat, but not the identical one twice a day.
        val seenKeysToday = entries
            .filter { dayKey(it.timestamp) == today }
            .map { entry ->
                if (entry.kind == "trip" || entry.kind == "ritual") {
                    "${entry.kind}:${entry.text}"
                } else entry.kind
            }
            .toSet()
        val narrative = CatDiaryLogic.narrative(kind, CatVoiceEngine.catName(context), detail)
        val alreadyToday = when (kind) {
            "trip", "ritual" -> "$kind:$narrative" in seenKeysToday
            else -> !CatDiaryLogic.shouldRecord(kind, kindsToday)
        }
        if (alreadyToday) return
        val updated = CatDiaryLogic.append(entries, CatDiaryEntry(now, kind, narrative))
        p.edit().putString("diary_entries", CatDiaryLogic.encode(updated)).apply()
    }

    fun diaryEntries(context: Context, limit: Int = 6): List<CatDiaryEntry> =
        CatDiaryLogic.decode(prefs(context).getString("diary_entries", ""))
            .takeLast(limit.coerceIn(0, CatDiaryLogic.MAX_ENTRIES))
            .asReversed()

    fun clearDiary(context: Context) {
        prefs(context).edit().remove("diary_entries").apply()
    }

    fun summary(context: Context): String {
        val state = state(context)
        val nextLine = if (state.nextLevel == null) {
            "Najwyższy poziom więzi osiągnięty."
        } else {
            "Do poziomu ${state.nextLevel.number} (${state.nextLevel.title}) brakuje " +
                "${state.pointsToNext} pkt. Odblokuje: ${state.nextLevel.unlock.lowercase()}."
        }
        return "Poziom więzi ${state.level.number}/5 — ${state.level.title} " +
            "(${state.points} pkt, ${state.progressPercent}% do kolejnego)\n" +
            "Aktywne: ${state.level.unlock}.\n$nextLine"
    }

    /** Panel session tracking for the gentle break reminder; panel-only, nothing else observed. */
    @Synchronized
    fun notePanelSession(context: Context, now: Long = System.currentTimeMillis()) {
        val p = prefs(context)
        val lastSeen = p.getLong("panel_last_seen_at", 0L)
        val sessionStart = p.getLong("panel_session_started_at", 0L)
        val edit = p.edit().putLong("panel_last_seen_at", now)
        if (sessionStart <= 0L || lastSeen <= 0L || now - lastSeen > PANEL_SESSION_GAP_MS) {
            edit.putLong("panel_session_started_at", now)
        }
        edit.apply()
    }

    fun careReminder(context: Context, now: Long = System.currentTimeMillis()): String? {
        val p = prefs(context)
        val reminder = CatCareLogic.reminder(
            sessionStartedAt = p.getLong("panel_session_started_at", 0L),
            now = now,
            lastReminderAt = p.getLong("care_reminder_shown_at", 0L)
        )
        if (reminder != null) {
            p.edit().putLong("care_reminder_shown_at", now).apply()
        }
        return reminder
    }

    @Synchronized
    fun recordCareBreak(context: Context, now: Long = System.currentTimeMillis()) {
        prefs(context).edit()
            .putLong("panel_session_started_at", now)
            .putLong("panel_last_seen_at", now)
            .putLong("care_reminder_shown_at", now)
            .apply()
        addDiaryEntry(context, "care_break", "", now)
    }
}
