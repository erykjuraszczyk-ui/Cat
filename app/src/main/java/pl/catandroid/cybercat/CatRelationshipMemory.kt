package pl.catandroid.cybercat

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CatRelationshipMemory {
    private const val PREFS = "cyber_cat_relationship"
    private const val RETURN_GAP_MS = 25L * 60L * 1000L
    private const val HOUR_MS = 60L * 60L * 1000L
    private const val DAY_MS = 24L * HOUR_MS

    private val touchLabels = linkedMapOf(
        "pet" to "Głaskanie głowy",
        "cheek" to "Głaskanie policzka",
        "back" to "Głaskanie grzbietu",
        "ear" to "Delikatny dotyk uszu",
        "boop" to "Dotknięcie noska",
        "tickle" to "Łaskotanie",
        "belly" to "Kontakt z brzuszkiem",
        "tail" to "Zabawa ogonem"
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    fun onPresence(context: Context, now: Long = System.currentTimeMillis()): String? {
        val p = prefs(context)
        val lastSeen = p.getLong("last_presence_at", 0L)
        val firstVisit = lastSeen == 0L
        val awayFor = if (firstVisit) 0L else (now - lastSeen).coerceAtLeast(0L)

        var greeting: String? = null
        val edit = p.edit().putLong("last_presence_at", now)

        if (firstVisit) {
            edit.putLong("first_seen_at", now)
                .putInt("session_count", 1)
            greeting = "Miau! Dobrze, że jesteś. Miło spędzić z Tobą chwilę."
        } else if (awayFor >= RETURN_GAP_MS) {
            edit.putInt("session_count", p.getInt("session_count", 1) + 1)
                .putInt("return_count", p.getInt("return_count", 0) + 1)
                .putLong("last_return_at", now)
            greeting = when {
                awayFor >= DAY_MS -> "Mrr... wróciłeś! Dobrze znów Cię widzieć."
                awayFor >= 3L * HOUR_MS -> "O, jesteś znowu! Mam nadzieję, że dzień mija dobrze."
                else -> "Hej! Miło, że znów jesteś."
            }
        }

        val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(now))
        val previousDay = p.getString("last_active_day", null)
        if (previousDay != dayKey) {
            edit.putString("last_active_day", dayKey)
                .putInt("active_days", p.getInt("active_days", 0) + 1)
        }
        edit.apply()
        return greeting
    }

    fun recordInteraction(context: Context, action: String, now: Long = System.currentTimeMillis()) {
        val p = prefs(context)
        val edit = p.edit()
            .putInt("shared_moments", p.getInt("shared_moments", 0) + 1)
            .putLong("last_shared_moment_at", now)
        if (touchLabels.containsKey(action)) {
            val key = "touch_$action"
            edit.putInt(key, p.getInt(key, 0) + 1)
        }
        edit.apply()
    }

    fun favoriteContact(context: Context): String {
        val p = prefs(context)
        val favorite = touchLabels.entries
            .map { it.key to p.getInt("touch_${it.key}", 0) }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?: return "Kotek dopiero poznaje Twoje gesty"
        return "${touchLabels[favorite.first]} (${favorite.second} razy)"
    }

    fun summary(context: Context): String {
        val p = prefs(context)
        val days = p.getInt("active_days", 0)
        val returns = p.getInt("return_count", 0)
        val moments = p.getInt("shared_moments", 0)
        val sessions = p.getInt("session_count", 0)
        return "Wspólne dni: $days • Powroty: $returns • Sesje: $sessions • Chwile razem: $moments\nUlubiony kontakt: ${favoriteContact(context)}"
    }
}
