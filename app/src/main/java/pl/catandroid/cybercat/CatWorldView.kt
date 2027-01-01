package pl.catandroid.cybercat

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.sin

class CatWorldView(context: Context) : View(context) {
    var onSpotSelected: ((CatWorldSpot) -> Unit)? = null
    var onRoomSelected: ((CatWorldRoom) -> Unit)? = null

    var room: CatWorldRoom = CatWorldRoom.BEDROOM
        set(value) {
            if (field == value) return
            field = value
            selectedSpot = null
            targetX = 180f
            targetY = 155f
            invalidate()
        }

    var isSleeping: Boolean = false
        set(value) { field = value; invalidate() }

    var favoriteSpot: CatWorldSpot? = null
        set(value) { field = value; invalidate() }

    var visitCounts: Map<CatWorldSpot, Int> = emptyMap()
        set(value) { field = value; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var catX = 180f
    private var catY = 164f
    private var targetX = catX
    private var targetY = catY
    private var selectedSpot: CatWorldSpot? = null

    init {
        isClickable = true
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        canvas.save()
        canvas.scale(width / WORLD_WIDTH, height / WORLD_HEIGHT)
        val now = System.currentTimeMillis() / 1000.0
        drawBackdrop(canvas, now)
        drawNavigation(canvas)
        when (room) {
            CatWorldRoom.BEDROOM -> drawBedroom(canvas, now)
            CatWorldRoom.PLAYROOM -> drawPlayroom(canvas, now)
            CatWorldRoom.GARDEN -> drawGarden(canvas, now)
        }
        drawRoomCaptions(canvas)
        val dx = targetX - catX
        val dy = targetY - catY
        val moving = abs(dx) + abs(dy) > 1.8f
        if (moving) {
            catX += dx * 0.12f
            catY += dy * 0.12f
        } else {
            catX = targetX
            catY = targetY
        }
        drawCat(canvas, catX, catY, now, moving, isSleeping)
        if (moving) postInvalidateDelayed(16L)
        canvas.restore()
    }

    private fun drawBackdrop(canvas: Canvas, time: Double) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, WORLD_HEIGHT,
            intArrayOf(0xFF101A2D.toInt(), 0xFF182A42.toInt(), 0xFF24334A.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, WORLD_WIDTH, WORLD_HEIGHT, paint)
        paint.shader = null
        canvas.drawRoundRect(RectF(12f, 9f, 348f, 13f), 2f, 2f, fill(0x5535E9F8))
        canvas.drawRect(0f, 176f, WORLD_WIDTH, WORLD_HEIGHT, fill(0xFF111827.toInt()))
        canvas.drawLine(0f, 176f, WORLD_WIDTH, 176f, stroke(0xFF3B5875.toInt(), 2f))
        for (i in 0..7) {
            val x = i * 52f + 12f
            canvas.drawLine(x, 180f, x - 12f, WORLD_HEIGHT, stroke(0x2235E9F8, 1f))
        }
        for (i in 0..4) {
            val pulse = (sin(time * 1.3 + i) * 0.5 + 0.5).toFloat()
            canvas.drawCircle(155f + i * 14f, 28f, 1.2f + pulse, fill(0x8835E9F8.toInt()))
        }
        canvas.drawText("CYBER CAT WORLD", 18f, 28f, textPaint(0xFFB5D9EA.toInt(), 9f, true))
        canvas.drawText("EXPLORE / 1.7", 278f, 28f, textPaint(0xFF8A9BB4.toInt(), 8f, false))
    }

    private fun drawNavigation(canvas: Canvas) {
        val tabs = listOf(
            Triple(CatWorldRoom.BEDROOM, 15f, 119f),
            Triple(CatWorldRoom.PLAYROOM, 128f, 232f),
            Triple(CatWorldRoom.GARDEN, 241f, 345f)
        )
        tabs.forEach { (entry, left, right) ->
            val selected = room == entry
            canvas.drawRoundRect(
                RectF(left, 37f, right, 64f), 9f, 9f,
                fill(if (selected) 0xFF24445C.toInt() else 0xFF18283D.toInt())
            )
            canvas.drawRoundRect(
                RectF(left, 37f, right, 64f), 9f, 9f,
                stroke(if (selected) 0xFF35E9F8.toInt() else 0xFF40536D.toInt(), 1.3f)
            )
            val label = entry.shortTitle
            val labelPaint = textPaint(
                if (selected) 0xFF9CEFFF.toInt() else 0xFF9AAEC5.toInt(), 8.5f, true
            )
            canvas.drawText(label, (left + right) / 2f - labelPaint.measureText(label) / 2f, 54f, labelPaint)
        }
    }

    private fun drawBedroom(canvas: Canvas, time: Double) {
        canvas.drawRoundRect(RectF(24f, 76f, 119f, 126f), 9f, 9f, fill(0xFF243B58.toInt()))
        canvas.drawRoundRect(RectF(28f, 80f, 115f, 122f), 7f, 7f, fill(0xFF10253C.toInt()))
        canvas.drawLine(72f, 80f, 72f, 122f, stroke(0xFF54718D.toInt(), 2f))
        canvas.drawLine(28f, 101f, 115f, 101f, stroke(0xFF54718D.toInt(), 2f))
        for (i in 0..4) {
            val pulse = (sin(time * 1.7 + i * 1.6) * 0.5 + 0.5).toFloat()
            canvas.drawCircle(39f + i * 16f, 89f + (i % 2) * 20f, 1.2f + pulse, fill(0xFF9CEFFF.toInt()))
        }
        canvas.drawRoundRect(RectF(20f, 145f, 126f, 206f), 17f, 17f, fill(0xFF34445C.toInt()))
        canvas.drawRoundRect(RectF(26f, 150f, 120f, 201f), 14f, 14f, fill(0xFF526783.toInt()))
        canvas.drawRoundRect(RectF(35f, 153f, 76f, 176f), 8f, 8f, fill(0xFFB7C7DA.toInt()))
        drawSpotOutline(canvas, CatWorldSpot.BED, RectF(20f, 145f, 126f, 206f))
        canvas.drawRoundRect(RectF(139f, 128f, 238f, 159f), 13f, 13f, fill(0xFF374D6B.toInt()))
        canvas.drawRoundRect(RectF(139f, 128f, 238f, 159f), 13f, 13f, stroke(0xFF7189A8.toInt(), 1.5f))
        for (i in 0..4) {
            canvas.drawLine(151f + i * 17f, 132f, 145f + i * 17f, 153f, stroke(0x5535E9F8, 1.2f))
        }
        drawSpotOutline(canvas, CatWorldSpot.MAT, RectF(139f, 128f, 238f, 159f))
        drawBowl(canvas)
    }

    private fun drawBowl(canvas: Canvas) {
        val bowl = Path().apply {
            moveTo(255f, 153f)
            lineTo(333f, 153f)
            lineTo(321f, 183f)
            quadTo(294f, 195f, 267f, 183f)
            close()
        }
        canvas.drawPath(bowl, fill(0xFF465B76.toInt()))
        canvas.drawPath(bowl, stroke(0xFF90A5BE.toInt(), 2f))
        canvas.drawOval(RectF(255f, 148f, 333f, 160f), fill(0xFF192A3F.toInt()))
        canvas.drawOval(RectF(267f, 151f, 320f, 158f), fill(0xFFFFD166.toInt()))
        drawSpotOutline(canvas, CatWorldSpot.BOWL, RectF(251f, 145f, 337f, 194f))
    }

    private fun drawPlayroom(canvas: Canvas, time: Double) {
        canvas.drawRoundRect(RectF(24f, 80f, 119f, 154f), 20f, 20f, fill(0xFF243B58.toInt()))
        canvas.drawRoundRect(RectF(33f, 89f, 110f, 153f), 18f, 18f, fill(0xFF101A2D.toInt()))
        canvas.drawRoundRect(RectF(42f, 99f, 101f, 153f), 15f, 15f, stroke(0xFF35E9F8.toInt(), 2f))
        canvas.drawRoundRect(RectF(248f, 82f, 330f, 161f), 12f, 12f, fill(0xFF283D56.toInt()))
        canvas.drawRoundRect(RectF(257f, 91f, 321f, 153f), 9f, 9f, stroke(0xFFFF4AD9.toInt(), 2f))
        canvas.drawLine(289f, 93f, 289f, 151f, stroke(0xFF9AAEC5.toInt(), 4f))
        canvas.drawLine(263f, 108f, 315f, 108f, stroke(0xFF9AAEC5.toInt(), 4f))
        canvas.drawLine(263f, 136f, 315f, 136f, stroke(0xFF9AAEC5.toInt(), 4f))
        drawSpotOutline(canvas, CatWorldSpot.SCRATCHER, RectF(248f, 82f, 330f, 161f))
        val pulse = (sin(time * 4.0) * 0.5 + 0.5).toFloat()
        canvas.drawCircle(174f, 126f, 22f + pulse * 2f, fill(0x2235E9F8.toInt()))
        canvas.drawCircle(174f, 126f, 16f, fill(0xFF263B59.toInt()))
        canvas.drawCircle(174f, 126f, 16f, stroke(0xFF8CA4C1.toInt(), 2f))
        canvas.drawArc(RectF(162f, 114f, 186f, 138f), 35f, 245f, false, stroke(0xFF35E9F8.toInt(), 2f))
        canvas.drawCircle(169f, 121f, 3f, fill(0xFFFFD166.toInt()))
        drawSpotOutline(canvas, CatWorldSpot.TOY, RectF(148f, 100f, 202f, 153f))
    }

    private fun drawGarden(canvas: Canvas, time: Double) {
        for (i in 0..11) {
            val pulse = (sin(time * 1.5 + i * 0.9) * 0.5 + 0.5).toFloat()
            val x = 26f + (i % 6) * 61f
            val y = 81f + (i / 6) * 37f
            canvas.drawCircle(x, y, 1.2f + pulse * 1.2f, fill(0xFFB9E8FF.toInt()))
        }
        canvas.drawRoundRect(RectF(20f, 144f, 154f, 170f), 12f, 12f, fill(0xFF244C45.toInt()))
        canvas.drawRoundRect(RectF(205f, 145f, 341f, 171f), 12f, 12f, fill(0xFF244C45.toInt()))
        for (i in 0..4) {
            val x = 34f + i * 23f
            canvas.drawLine(x, 155f, x - 4f, 130f, stroke(0xFF5ABF91.toInt(), 3f))
            canvas.drawCircle(x - 6f, 129f, 6f, fill(0xFF54C99A.toInt()))
            canvas.drawCircle(x + 2f, 133f, 5f, fill(0xFF3D9D7A.toInt()))
        }
        for (i in 0..4) {
            val x = 220f + i * 24f
            canvas.drawLine(x, 156f, x + 3f, 134f, stroke(0xFF5ABF91.toInt(), 3f))
            canvas.drawCircle(x, 132f, 6f, fill(0xFFFF8ECF.toInt()))
            canvas.drawCircle(x + 7f, 137f, 5f, fill(0xFFFFD166.toInt()))
        }
        val butterflyX = 98f + sin(time * 2.4).toFloat() * 7f
        val butterflyY = 104f + sin(time * 3.1).toFloat() * 5f
        canvas.drawCircle(butterflyX - 7f, butterflyY, 6f, fill(0xFF9CEFFF.toInt()))
        canvas.drawCircle(butterflyX + 7f, butterflyY, 6f, fill(0xFFFF4AD9.toInt()))
        canvas.drawLine(butterflyX, butterflyY - 5f, butterflyX, butterflyY + 6f, stroke(0xFFFFD166.toInt(), 2f))
        drawSpotOutline(canvas, CatWorldSpot.BUTTERFLY, RectF(32f, 75f, 160f, 139f))
        drawSpotOutline(canvas, CatWorldSpot.FLOWER, RectF(205f, 125f, 342f, 174f))
    }

    private fun drawRoomCaptions(canvas: Canvas) {
        val spots = CatWorldSpot.entries.filter { it.room == room }
        spots.forEach { spot ->
            val (x, y) = when (spot) {
                CatWorldSpot.BED -> 72f to 217f
                CatWorldSpot.MAT -> 188f to 170f
                CatWorldSpot.BOWL -> 294f to 206f
                CatWorldSpot.TOY -> 174f to 160f
                CatWorldSpot.SCRATCHER -> 288f to 176f
                CatWorldSpot.BUTTERFLY -> 97f to 145f
                CatWorldSpot.FLOWER -> 274f to 190f
            }
            val count = visitCounts[spot] ?: 0
            val color = when {
                favoriteSpot == spot -> 0xFF65F0FF.toInt()
                selectedSpot == spot -> 0xFFFFB8ED.toInt()
                else -> 0xFFB3C4D8.toInt()
            }
            val caption = if (count > 0) "${spot.title} · $count" else spot.title
            val labelPaint = textPaint(color, 9f, true)
            canvas.drawText(caption, x - labelPaint.measureText(caption) / 2f, y, labelPaint)
        }
    }

    private fun drawSpotOutline(canvas: Canvas, spot: CatWorldSpot, rect: RectF) {
        if (selectedSpot == spot) {
            canvas.drawRoundRect(rect, 13f, 13f, stroke(0xFFFF4AD9.toInt(), 2f))
            canvas.drawCircle(rect.centerX(), rect.centerY(), 4f, fill(0xAA35E9F8.toInt()))
        } else if (favoriteSpot == spot) {
            canvas.drawRoundRect(rect, 13f, 13f, stroke(0x6635E9F8, 1.5f))
        }
    }

    private fun drawCat(canvas: Canvas, x: Float, y: Float, time: Double, moving: Boolean, sleeping: Boolean) {
        val bob = if (moving) sin(time * 13.0).toFloat() * 2.5f else sin(time * 2.3).toFloat() * 1.2f
        canvas.drawOval(RectF(x - 24f, y - 2f, x + 24f, y + 7f), fill(0x55000000))
        val tail = Path().apply {
            moveTo(x + 13f, y - 17f)
            cubicTo(x + 35f, y - 30f, x + 38f, y - 5f, x + 25f, y - 8f + bob)
        }
        canvas.drawPath(tail, stroke(0xFF778BA7.toInt(), 5f))
        canvas.drawPath(tail, stroke(0xFF35DFF4.toInt(), 2f))
        canvas.drawOval(RectF(x - 22f, y - 25f + bob, x + 18f, y - 5f + bob), fill(0xFF35465F.toInt()))
        canvas.drawOval(RectF(x - 22f, y - 25f + bob, x + 18f, y - 5f + bob), stroke(0xFF9AAEC7.toInt(), 1.5f))
        canvas.drawLine(x - 12f, y - 7f + bob, x - 15f, y + 1f, stroke(0xFF35E9F8.toInt(), 3f))
        canvas.drawLine(x + 7f, y - 7f + bob, x + 10f, y + 1f, stroke(0xFFFF4AD9.toInt(), 3f))
        canvas.drawCircle(x - 8f, y - 31f + bob, 15f, fill(0xFF465A75.toInt()))
        val leftEar = Path().apply {
            moveTo(x - 19f, y - 40f + bob)
            lineTo(x - 18f, y - 56f + bob)
            lineTo(x - 7f, y - 45f + bob)
            close()
        }
        val rightEar = Path().apply {
            moveTo(x + 1f, y - 45f + bob)
            lineTo(x + 10f, y - 57f + bob)
            lineTo(x + 13f, y - 36f + bob)
            close()
        }
        canvas.drawPath(leftEar, fill(0xFF8295AF.toInt()))
        canvas.drawPath(rightEar, fill(0xFF8295AF.toInt()))
        if (sleeping) {
            canvas.drawLine(x - 18f, y - 33f + bob, x - 11f, y - 33f + bob, stroke(0xFF35E9F8.toInt(), 2f))
            canvas.drawLine(x - 6f, y - 33f + bob, x + 1f, y - 33f + bob, stroke(0xFFFF4AD9.toInt(), 2f))
            canvas.drawText("z z", x + 13f, y - 53f + bob, textPaint(0xFF9CEFFF.toInt(), 8f, true))
        } else {
            canvas.drawCircle(x - 13f, y - 32f + bob, 2f, fill(0xFF35E9F8.toInt()))
            canvas.drawCircle(x - 3f, y - 32f + bob, 2f, fill(0xFFFF4AD9.toInt()))
        }
        canvas.drawLine(x - 8f, y - 23f + bob, x - 8f, y - 20f + bob, stroke(0xFFFFD166.toInt(), 1.4f))
    }

    fun focusOnSpot(spot: CatWorldSpot?) {
        if (spot == null || spot.room != room) return
        if (selectedSpot == spot && targetX == spot.targetX && targetY == spot.targetY) return
        selectedSpot = spot
        targetX = spot.targetX
        targetY = spot.targetY
        invalidate()
    }

    private fun spotAt(x: Float, y: Float): CatWorldSpot? = when (room) {
        CatWorldRoom.BEDROOM -> when {
            RectF(14f, 140f, 132f, 216f).contains(x, y) -> CatWorldSpot.BED
            RectF(132f, 118f, 245f, 174f).contains(x, y) -> CatWorldSpot.MAT
            RectF(248f, 140f, 344f, 216f).contains(x, y) -> CatWorldSpot.BOWL
            else -> null
        }
        CatWorldRoom.PLAYROOM -> when {
            RectF(112f, 91f, 230f, 169f).contains(x, y) -> CatWorldSpot.TOY
            RectF(242f, 76f, 341f, 180f).contains(x, y) -> CatWorldSpot.SCRATCHER
            else -> null
        }
        CatWorldRoom.GARDEN -> when {
            RectF(24f, 72f, 167f, 148f).contains(x, y) -> CatWorldSpot.BUTTERFLY
            RectF(196f, 122f, 348f, 179f).contains(x, y) -> CatWorldSpot.FLOWER
            else -> null
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> return true
            MotionEvent.ACTION_UP -> {
                if (width > 0 && height > 0) {
                    val x = event.x * WORLD_WIDTH / width.toFloat()
                    val y = event.y * WORLD_HEIGHT / height.toFloat()
                    if (y in 34f..68f) {
                        val selectedRoom = when (x) {
                            in 15f..119f -> CatWorldRoom.BEDROOM
                            in 128f..232f -> CatWorldRoom.PLAYROOM
                            in 241f..345f -> CatWorldRoom.GARDEN
                            else -> null
                        }
                        if (selectedRoom != null && selectedRoom != room) {
                            room = selectedRoom
                            onRoomSelected?.invoke(selectedRoom)
                            invalidate()
                            performClick()
                        }
                        return true
                    }
                    val spot = spotAt(x, y)
                    if (spot != null) {
                        selectedSpot = spot
                        targetX = spot.targetX
                        targetY = spot.targetY
                        onSpotSelected?.invoke(spot)
                        invalidate()
                        performClick()
                    }
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun fill(color: Int): Paint {
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.strokeWidth = 1f
        return paint
    }

    private fun stroke(color: Int, width: Float): Paint {
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.color = color
        paint.strokeWidth = width
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        return paint
    }

    private fun textPaint(color: Int, size: Float, bold: Boolean): Paint {
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textSize = size
        paint.typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        return paint
    }

    companion object {
        private const val WORLD_WIDTH = 360f
        private const val WORLD_HEIGHT = 236f
    }
}
