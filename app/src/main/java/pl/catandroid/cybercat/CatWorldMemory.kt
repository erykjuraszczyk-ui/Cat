package pl.catandroid.cybercat

import android.content.Context

enum class CatWorldSpot(
    val title: String,
    val hint: String,
    val targetX: Float,
    val targetY: Float
) {
    BED("Legowisko", "odpocznij", 142f, 164f),
    BOWL("Miseczka", "posiłek", 236f, 164f),
    TOY("Zabawka", "zabawa", 181f, 126f),
    MAT("Mata", "spokojna chwila", 105f, 113f)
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
            .putLong("last_visit_at", System.currentTimeMillis())
            .apply()
    }

    fun visitCounts(context: Context): Map<CatWorldSpot, Int> {
        val p = prefs(context)
        return CatWorldSpot.entries.associateWith { spot ->
            p.getInt("visits_${spot.name.lowercase()}", 0)
        }
    }

    fun favoriteSpot(context: Context): CatWorldSpot? =
        visitCounts(context)
            .filterValues { it > 0 }
            .maxByOrNull { it.value }
            ?.key

    fun totalVisits(context: Context): Int =
        visitCounts(context).values.sum()

    fun summary(context: Context): String {
        val favorite = favoriteSpot(context) ?: return
            "Dotknij legowiska, miseczki, zabawki albo maty — kotek pozna swój mały świat."
        val count = visitCounts(context)[favorite] ?: 0
        return "Ulubione miejsce: ${favorite.title.lowercase()} • ${count} wizyt • razem ${totalVisits(context)}"
    }
}
