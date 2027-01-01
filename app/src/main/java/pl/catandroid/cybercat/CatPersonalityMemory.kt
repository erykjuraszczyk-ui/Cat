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
)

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
        val edit = prefs(context).edit()
            .putLong("last_interaction_at", System.currentTimeMillis())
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
        }
        edit.apply()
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

    private const val INVITE_IDLE_MS = 7L * 60L * 1000L
    private const val INVITE_COOLDOWN_MS = 25L * 60L * 1000L
}
