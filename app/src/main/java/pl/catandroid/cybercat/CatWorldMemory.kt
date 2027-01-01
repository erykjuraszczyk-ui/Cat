package pl.catandroid.cybercat

import android.content.Context

enum class CatWorldRoom(
    val title: String,
    val shortTitle: String,
    val number: String
) {
    BEDROOM("Sypialnia", "SYPIALNIA", "01"),
    PLAYROOM("Pokój zabaw", "ZABAWA", "02"),
    GARDEN("Ogród", "OGRÓD", "03");

    companion object {
        fun fromName(name: String?): CatWorldRoom =
            entries.firstOrNull { it.name == name } ?: BEDROOM
    }
}

enum class CatWorldSpot(
    val title: String,
    val hint: String,
    val room: CatWorldRoom,
    val targetX: Float,
    val targetY: Float
) {
    BED("Legowisko", "odpocznij", CatWorldRoom.BEDROOM, 72f, 159f),
    MAT("Mata", "spokojna chwila", CatWorldRoom.BEDROOM, 188f, 132f),
    BOWL("Miseczka", "posiłek", CatWorldRoom.BEDROOM, 294f, 157f),
    TOY("Zabawka", "zabawa", CatWorldRoom.PLAYROOM, 174f, 128f),
    SCRATCHER("Drapak", "podrap i pobaw się", CatWorldRoom.PLAYROOM, 287f, 143f),
    BUTTERFLY("Motyl", "gonitwa", CatWorldRoom.GARDEN, 98f, 111f),
    FLOWER("Kwiaty", "poznawaj zapachy", CatWorldRoom.GARDEN, 274f, 147f)
}

object CatWorldMemory {
    private const val PREFS = "cyber_cat_world"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun recordVisit(context: Context, spot: CatWorldSpot) {
        val p = prefs(context)
        val key = "visits_${spot.name.lowercase()}"
        p.edit()
            .putInt(key, p.getInt(key, 0) + 1)
            .putString("last_spot", spot.name)
            .putString("last_room", spot.room.name)
            .putLong("last_visit_at", System.currentTimeMillis())
            .apply()
    }

    fun visitCounts(context: Context): Map<CatWorldSpot, Int> {
        val p = prefs(context)
        return CatWorldSpot.entries.associateWith { spot ->
            p.getInt("visits_${spot.name.lowercase()}", 0) +
                p.getInt("autonomous_spot_visits_${spot.name.lowercase()}", 0)
        }
    }

    fun favoriteSpot(context: Context): CatWorldSpot? =
        visitCounts(context)
            .filterValues { it > 0 }
            .maxByOrNull { it.value }
            ?.key

    fun recordRoomVisit(context: Context, room: CatWorldRoom) {
        val p = prefs(context)
        val key = "room_visits_${room.name.lowercase()}"
        p.edit()
            .putInt(key, p.getInt(key, 0) + 1)
            .putString("last_room", room.name)
            .putLong("last_room_visit_at", System.currentTimeMillis())
            .apply()
    }

    fun roomVisitCounts(context: Context): Map<CatWorldRoom, Int> {
        val p = prefs(context)
        return CatWorldRoom.entries.associateWith { room ->
            p.getInt("room_visits_${room.name.lowercase()}", 0) +
                p.getInt("autonomous_room_visits_${room.name.lowercase()}", 0)
        }
    }

    fun favoriteRoom(context: Context): CatWorldRoom? =
        roomVisitCounts(context)
            .filterValues { it > 0 }
            .maxByOrNull { it.value }
            ?.key

    fun lastRoom(context: Context): CatWorldRoom =
        CatWorldRoom.fromName(prefs(context).getString("last_room", CatWorldRoom.BEDROOM.name))

    fun lastSpot(context: Context): CatWorldSpot? =
        CatWorldSpot.entries.firstOrNull {
            it.name == prefs(context).getString("last_spot", null)
        }

    fun recordAutonomousVisit(context: Context, spot: CatWorldSpot) {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val spotKey = "autonomous_spot_visits_${spot.name.lowercase()}"
        val roomKey = "autonomous_room_visits_${spot.room.name.lowercase()}"
        p.edit()
            .putInt(spotKey, p.getInt(spotKey, 0) + 1)
            .putInt(roomKey, p.getInt(roomKey, 0) + 1)
            .putString("last_spot", spot.name)
            .putString("last_room", spot.room.name)
            .putLong("last_autonomous_visit_at", now)
            .putString("last_autonomous_spot", spot.name)
            .apply()
    }

    fun autonomousVisitCount(context: Context): Int {
        val p = prefs(context)
        return CatWorldSpot.entries.sumOf {
            p.getInt("autonomous_spot_visits_${it.name.lowercase()}", 0)
        }
    }

    fun lastAutonomousVisitAt(context: Context): Long =
        prefs(context).getLong("last_autonomous_visit_at", 0L)

    fun totalVisits(context: Context): Int =
        visitCounts(context).values.sum()

    fun summary(context: Context): String {
        val p = prefs(context)
        val favoriteObject = favoriteSpot(context)
        val favoriteLocation = favoriteRoom(context)
        val roomVisits = roomVisitCounts(context).values.sum()
        val objectSummary = favoriteObject?.let {
            "Ulubiony obiekt: ${it.title.lowercase()} (${visitCounts(context)[it] ?: 0})"
        } ?: "Odkryj obiekty w każdej lokacji"
        val roomSummary = favoriteLocation?.let {
            "Ulubiona lokacja: ${it.title.lowercase()}"
        } ?: "Odwiedzone lokacje: 0/3"
        val lastRoom = CatWorldRoom.fromName(p.getString("last_room", null))
        val autonomousVisits = autonomousVisitCount(context)
        val autonomousSummary = if (autonomousVisits > 0) {
            "Samodzielne wyprawy: $autonomousVisits"
        } else {
            "Kotek zaczyna poznawać świat"
        }
        return "$roomSummary • $roomVisits odwiedzin • $objectSummary • Ostatnio: ${lastRoom.title.lowercase()} • $autonomousSummary"
    }
}
