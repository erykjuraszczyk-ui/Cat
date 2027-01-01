package pl.catandroid.cybercat

/**
 * Pure bond, diary and care-reminder logic for Cyber Kotek 2.4.0.
 *
 * This file intentionally has no Android dependencies so the rules can be
 * covered by local unit tests. Persistence lives in [CatBondMemory].
 * Everything is computed on-device from the cat's own interaction history;
 * nothing here tracks other apps or leaves the phone.
 */

enum class CatBondLevel(
    val number: Int,
    val title: String,
    val threshold: Int,
    val unlock: String
) {
    GETTING_TO_KNOW(1, "Poznajemy się", 0, "Podstawowe reakcje i dialogi"),
    ACQUAINTANCES(2, "Znajomi", 40, "Cieplejsze powitania w panelu"),
    FRIENDS(3, "Przyjaciele", 120, "Szturchnięcie głową i osobiste dialogi"),
    CLOSE_BOND(4, "Bliska więź", 260, "Powitalny tryl głosowy przy zawołaniu"),
    BEST_COMPANIONS(5, "Najlepsi towarzysze", 480, "Wyjątkowe dialogi i gesty zaufania")
}

data class CatBondState(
    val points: Int,
    val level: CatBondLevel,
    val nextLevel: CatBondLevel?,
    val pointsToNext: Int,
    val progressPercent: Int
)

data class CatBondAward(
    val state: CatBondState,
    val grantedPoints: Int,
    val leveledUp: Boolean
)

object CatBondLogic {
    /** Daily cap keeps the bond a slow, honest signal instead of a farmable counter. */
    const val DAILY_POINT_CAP = 36

    /** Existing cats keep their history: seed points from past interactions and trust. */
    const val MAX_SEED_POINTS = 300

    fun pointsFor(action: String): Int = when (action) {
        "play", "chase", "hide_seek" -> 4
        "pet", "cheek", "back", "greet", "praise", "quiet" -> 3
        "feed", "tickle", "boop", "ear", "belly" -> 2
        "tail", "sniff", "rest" -> 1
        else -> 0
    }

    fun levelForPoints(points: Int): CatBondLevel {
        val safe = points.coerceAtLeast(0)
        return CatBondLevel.entries.last { safe >= it.threshold }
    }

    fun state(points: Int): CatBondState {
        val safe = points.coerceAtLeast(0)
        val level = levelForPoints(safe)
        val next = CatBondLevel.entries.firstOrNull { it.threshold > safe }
        val pointsToNext = if (next == null) 0 else next.threshold - safe
        val progress = if (next == null) {
            100
        } else {
            val span = next.threshold - level.threshold
            if (span <= 0) 100 else ((safe - level.threshold) * 100 / span).coerceIn(0, 100)
        }
        return CatBondState(safe, level, next, pointsToNext, progress)
    }

    fun award(currentPoints: Int, action: String, awardedToday: Int): CatBondAward {
        val before = state(currentPoints)
        val remainingToday = (DAILY_POINT_CAP - awardedToday.coerceAtLeast(0)).coerceAtLeast(0)
        val granted = minOf(pointsFor(action), remainingToday)
        val after = state(before.points + granted)
        return CatBondAward(
            state = after,
            grantedPoints = granted,
            leveledUp = after.level.number > before.level.number
        )
    }

    fun seedPoints(totalInteractions: Int, trust: Int): Int {
        val raw = totalInteractions.coerceAtLeast(0) * 2 + trust.coerceIn(0, 100)
        return raw.coerceIn(0, MAX_SEED_POINTS)
    }

    /** Extra panel dialogue unlocked by the bond; null while still getting to know each other. */
    fun dialogueLine(level: CatBondLevel, catName: String): String? {
        val name = catName.trim().ifBlank { "Kotek" }
        return when (level) {
            CatBondLevel.GETTING_TO_KNOW -> null
            CatBondLevel.ACQUAINTANCES ->
                "$name: Coraz lepiej Cię poznaję. Dobrze, że tu jesteś."
            CatBondLevel.FRIENDS ->
                "$name: Jesteśmy już przyjaciółmi. Poznaję Twój dotyk od razu."
            CatBondLevel.CLOSE_BOND ->
                "$name: Przy Tobie mruczę najgłośniej. To nasza bliska więź."
            CatBondLevel.BEST_COMPANIONS ->
                "$name: Najlepsi towarzysze. Gdzie Ty, tam i ja — mr-r-r."
        }
    }
}

data class CatDiaryEntry(
    val timestamp: Long,
    val kind: String,
    val text: String
)

object CatDiaryLogic {
    const val MAX_ENTRIES = 30

    /** Kinds recorded at most once per day, so the diary stays a story, not a log. */
    private val oncePerDayKinds = setOf(
        "first_today", "play", "feed", "quiet", "greet", "care_break"
    )

    fun shouldRecord(kind: String, kindsRecordedToday: Set<String>): Boolean {
        if (kind.isBlank()) return false
        if (kind in oncePerDayKinds && kind in kindsRecordedToday) return false
        return true
    }

    fun narrative(kind: String, catName: String, detail: String = ""): String {
        val name = catName.trim().ifBlank { "Kotek" }
        val safeDetail = detail.trim()
        return when (kind) {
            "first_today" -> "$name rozpoczął dziś dzień wspólną chwilą z Tobą."
            "level_up" -> "Więź urosła: $safeDetail. $name wyraźnie Ci ufa."
            "play" -> "Wspólna zabawa — $name gonił radość po całym ekranie."
            "feed" -> "$name zjadł posiłek i zadowolony oblizał wąsy."
            "quiet" -> "Spokojna chwila obok siebie. $name mruczał cichutko."
            "greet" -> "Powitanie po imieniu — $name przybiegł na zawołanie."
            "ritual" -> if (safeDetail.isBlank()) "$name odbył swój rytuał tej pory dnia."
                else "Rytuał dnia: $safeDetail."
            "trip" -> if (safeDetail.isBlank()) "$name wyruszył na samodzielną wyprawę."
                else "$name samodzielnie odwiedził: $safeDetail."
            "care_break" -> "Przerwa od ekranu. $name też poszedł odpocząć."
            else -> "$name spędził z Tobą kolejną wspólną chwilę."
        }
    }

    fun append(entries: List<CatDiaryEntry>, entry: CatDiaryEntry): List<CatDiaryEntry> =
        (entries + entry).takeLast(MAX_ENTRIES)

    fun encode(entries: List<CatDiaryEntry>): String =
        entries.takeLast(MAX_ENTRIES).joinToString("\n") { entry ->
            val safeKind = entry.kind.replace("|", "_").replace("\n", " ")
            val safeText = entry.text.replace("|", "/").replace("\n", " ").trim()
            "${entry.timestamp}|$safeKind|$safeText"
        }

    fun decode(raw: String?): List<CatDiaryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|", limit = 3)
                if (parts.size < 3) return@mapNotNull null
                val timestamp = parts[0].toLongOrNull() ?: return@mapNotNull null
                val kind = parts[1].trim()
                val text = parts[2].trim()
                if (kind.isBlank() || text.isBlank()) null
                else CatDiaryEntry(timestamp, kind, text)
            }
            .toList()
            .takeLast(MAX_ENTRIES)
    }
}

object CatCareLogic {
    const val SESSION_REMINDER_MS = 45L * 60L * 1000L
    const val LONG_SESSION_MS = 90L * 60L * 1000L
    const val REMINDER_COOLDOWN_MS = 45L * 60L * 1000L

    /**
     * Gentle in-panel break reminder based only on how long this panel
     * session has been open. No other app is observed.
     */
    fun reminder(sessionStartedAt: Long, now: Long, lastReminderAt: Long): String? {
        if (sessionStartedAt <= 0L || now < sessionStartedAt) return null
        val sessionMs = now - sessionStartedAt
        if (sessionMs < SESSION_REMINDER_MS) return null
        if (lastReminderAt > 0L && now - lastReminderAt < REMINDER_COOLDOWN_MS) return null
        val minutes = sessionMs / 60_000L
        return if (sessionMs >= LONG_SESSION_MS) {
            "Jesteśmy przy ekranie już $minutes min. Kotek proponuje dłuższą przerwę — " +
                "rozprostuj się, napij wody i popatrz w dal."
        } else {
            "Minęło $minutes min wspólnej sesji. Może krótka przerwa dla oczu? " +
                "Kotek poczeka na macie."
        }
    }
}
