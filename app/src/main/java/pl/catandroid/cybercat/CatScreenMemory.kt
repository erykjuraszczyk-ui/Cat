package pl.catandroid.cybercat

import android.content.Context

object CatScreenMemory {
    private const val PREFS = "cyber_cat_screen_memory"
    private const val GRID = 3

    data class FavoriteCell(val column: Int, val row: Int, val visits: Int) {
        fun title(): String {
            val horizontal = when (column) {
                0 -> "lewa strona"
                1 -> "środek"
                else -> "prawa strona"
            }
            val vertical = when (row) {
                0 -> "górna część"
                1 -> "środkowa część"
                else -> "dolna część"
            }
            return if (column == 1 && row == 1) "środek ekranu"
            else "$vertical · $horizontal"
        }
    }

    fun recordVisit(
        context: Context,
        x: Float,
        y: Float,
        maxX: Int,
        minY: Int,
        maxY: Int
    ) {
        if (maxX <= 0 || maxY <= minY) return
        val column = ((x / maxX.toFloat()) * GRID).toInt().coerceIn(0, GRID - 1)
        val row = (((y - minY) / (maxY - minY).toFloat()) * GRID)
            .toInt().coerceIn(0, GRID - 1)
        val key = "visits_${row}_${column}"
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(key, prefs.getInt(key, 0) + 1)
            .putLong("last_visit_at", System.currentTimeMillis())
            .apply()
    }

    fun favoriteCell(context: Context): FavoriteCell? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        var favorite: FavoriteCell? = null
        for (row in 0 until GRID) {
            for (column in 0 until GRID) {
                val visits = prefs.getInt("visits_${row}_${column}", 0)
                if (visits > (favorite?.visits ?: 0)) {
                    favorite = FavoriteCell(column, row, visits)
                }
            }
        }
        return favorite
    }

    fun summary(context: Context): String {
        val favorite = favoriteCell(context)
            ?: return "Kotek poznaje ekran podczas swoich spacerów."
        return "Ulubione miejsce: ${favorite.title()} • ${favorite.visits} wizyt."
    }
}
