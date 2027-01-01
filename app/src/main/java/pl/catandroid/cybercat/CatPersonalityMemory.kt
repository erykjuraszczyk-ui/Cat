package pl.catandroid.cybercat

import android.content.Context

data class CatPersonality(
    val curiosity: Int = 50,
    val playfulness: Int = 50,
    val trust: Int = 50,
    val confidence: Int = 50,
    val independence: Int = 50,
    val petCount: Int = 0,
    val playCount: Int = 0,
    val feedCount: Int = 0
) {
    fun archetype(): String = when {
        curiosity >= 70 && independence >= 65 -> "Samodzielny odkrywca"
        playfulness >= 70 -> "Łowca zabaw"
        trust >= 70 -> "Towarzyski mruczek"
        confidence < 35 -> "Nieśmiały kociak"
        else -> "Spokojny obserwator"
    }

    fun bondTitle(): String = when {
        trust >= 85 -> "Silna więź"
        trust >= 65 -> "Duże zaufanie"
        trust >= 40 -> "Buduje zaufanie"
        else -> "Dopiero się poznajecie"
    }
}

object CatPersonalityMemory {
    private const val PREFS = "cyber_cat_personality"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun read(context: Context): CatPersonality {
        val p = prefs(context)
        return CatPersonality(
            curiosity = p.getInt("curiosity", 50),
            playfulness = p.getInt("playfulness", 50),
            trust = p.getInt("trust", 50),
            confidence = p.getInt("confidence", 50),
            independence = p.getInt("independence", 50),
            petCount = p.getInt("pet_count", 0),
            playCount = p.getInt("play_count", 0),
            feedCount = p.getInt("feed_count", 0)
        )
    }

    fun record(context: Context, action: String) {
        val current = read(context)
        val now = System.currentTimeMillis()
        val p = prefs(context)
        val previousHistory = p.getString("interaction_history", "").orEmpty()
            .lineSequence()
            .filter { it.isNotBlank() }
            .toList()
        val nextHistory = (previousHistory + "$now|$action").takeLast(MAX_HISTORY_ENTRIES)
            .joinToString("\n")
        val edit = p.edit()
            .putLong("last_interaction_at", now)
            .putString("interaction_history", nextHistory)
        fun value(key: String, old: Int, delta: Int) {
            edit.putInt(key, (old + delta).coerceIn(0, 100))
        }

        when (action) {
            "feed" -> {
                value("curiosity", current.curiosity, 1)
                value("trust", current.trust, 1)
                edit.putInt("feed_count", current.feedCount + 1)
            }
            "pet" -> {
                value("trust", current.trust, 4)
                value("confidence", current.confidence, 2)
                edit.putInt("pet_count", current.petCount + 1)
            }
            "play", "chase" -> {
                value("playfulness", current.playfulness, 4)
                value("curiosity", current.curiosity, 2)
                value("independence", current.independence, 1)
                edit.putInt("play_count", current.playCount + 1)
            }
            "tickle" -> {
                value("playfulness", current.playfulness, 2)
                value("trust", current.trust, 1)
            }
            "ear" -> {
                value("curiosity", current.curiosity, 2)
                value("confidence", current.confidence, 1)
            }
            "cheek", "back" -> {
                value("trust", current.trust, 3)
                value("confidence", current.confidence, 1)
            }
            "boop" -> {
                value("curiosity", current.curiosity, 3)
                value("playfulness", current.playfulness, 1)
            }
            "belly" -> {
                value("trust", current.trust, 1)
                value("confidence", current.confidence, 1)
            }
            "tail" -> value("curiosity", current.curiosity, 1)
        }
        edit.apply()
    }

    data class Interaction(val action: String, val timestamp: Long) {
        fun title(): String = when (action) {
            "feed" -> "Nakarmiono kotka"
            "pet" -> "Głaskanie"
            "play" -> "Wspólna zabawa"
            "tickle" -> "Łaskotanie"
            "ear" -> "Delikatne dotknięcie ucha"
            "cheek" -> "Głaskanie policzka"
            "boop" -> "Dotknięcie noska"
            "back" -> "Głaskanie grzbietu"
            "belly" -> "Dotknięcie brzuszka"
            "tail" -> "Dotknięcie ogona"
            "chase" -> "Polowanie na światełko"
            "sleep" -> "Zmiana pory odpoczynku"
            else -> "Interakcja"
        }
    }

    fun recentHistory(context: Context, limit: Int = 6): List<Interaction> {
        return prefs(context).getString("interaction_history", "").orEmpty()
            .lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val separator = line.indexOf('|')
                if (separator <= 0) null
                else {
                    val timestamp = line.substring(0, separator).toLongOrNull()
                    val action = line.substring(separator + 1)
                    if (timestamp == null || action.isBlank()) null
                    else Interaction(action, timestamp)
                }
            }
            .toList()
            .takeLast(limit.coerceIn(0, MAX_HISTORY_ENTRIES))
            .asReversed()
    }

    fun clearHistory(context: Context) {
        prefs(context).edit().remove("interaction_history").apply()
    }

    fun shouldInviteForPlay(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val p = prefs(context)
        if (!p.contains("last_interaction_at")) {
            // Start the inactivity timer on first launch after this update.
            p.edit().putLong("last_interaction_at", now).apply()
            return false
        }
        val lastInteraction = p.getLong("last_interaction_at", now)
        val lastInvite = p.getLong("last_invite_at", 0L)
        return now - lastInteraction >= INVITE_IDLE_MS &&
            now - lastInvite >= INVITE_COOLDOWN_MS
    }

    fun recordPlayInvite(context: Context, now: Long = System.currentTimeMillis()) {
        prefs(context).edit().putLong("last_invite_at", now).apply()
    }

    fun reset(context: Context) {
        prefs(context).edit().clear().apply()
    }

    private const val MAX_HISTORY_ENTRIES = 20
    private const val INVITE_IDLE_MS = 7L * 60L * 1000L
    private const val INVITE_COOLDOWN_MS = 25L * 60L * 1000L
}
