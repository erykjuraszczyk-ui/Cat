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
    var isSleeping: Boolean = false
        set(value) {
            field = value
            invalidate()
        }
    var favoriteSpot: CatWorldSpot? = null
        set(value) {
            field = value
            invalidate()
        }
    var visitCounts: Map<CatWorldSpot, Int> = emptyMap()
        set(value) {
            field = value
            invalidate()
        }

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

        drawRoom(canvas, now)
        drawWindow(canvas, now)
        drawMat(canvas)
        drawBed(canvas)
        drawBowl(canvas)
        drawToy(canvas, now)
        drawSpotCaption(canvas, CatWorldSpot.MAT, 67f, 150f)
        drawSpotCaption(canvas, CatWorldSpot.BED, 70f, 215f)
        drawSpotCaption(canvas, CatWorldSpot.TOY, 183f, 165f)
        drawSpotCaption(canvas, CatWorldSpot.BOWL, 285f, 215f)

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

    private fun drawRoom(canvas: Canvas, time: Double) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, WORLD_HEIGHT,
            intArrayOf(0xFF101A2D.toInt(), 0xFF182A42.toInt(), 0xFF24334A.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, WORLD_WIDTH, WORLD_HEIGHT, paint)
        paint.shader = null

        // Soft neon ceiling strips and wall panels.
        canvas.drawRoundRect(RectF(12f, 9f, 348f, 13f), 2f, 2f, fill(0x5535E9F8))
        canvas.drawRoundRect(RectF(15f, 18f, 18f, 157f), 2f, 2f, fill(0x5535E9F8))
        canvas.drawRoundRect(RectF(342f, 18f, 345f, 157f), 2f, 2f, fill(0x55FF4AD9))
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
        canvas.drawText("CYBER CAT WORLD", 18f, 31f, textPaint(0xFFB5D9EA.toInt(), 9f, true))
        canvas.drawText("HOME / 01", 286f, 31f, textPaint(0xFF8A9BB4.toInt(), 8f, false))
    }

    private fun drawWindow(canvas: Canvas, time: Double) {
        canvas.drawRoundRect(RectF(28f, 42f, 124f, 107f), 10f, 10f, fill(0xFF243B58.toInt()))
        canvas.drawRoundRect(RectF(32f, 46f, 120f, 103f), 7f, 7f, fill(0xFF10253C.toInt()))
        canvas.drawLine(76f, 46f, 76f, 103f, stroke(0xFF54718D.toInt(), 2f))
        canvas.drawLine(32f, 75f, 120f, 75f, stroke(0xFF54718D.toInt(), 2f))
        for (i in 0..4) {
            val pulse = (sin(time * 1.7 + i * 1.6) * 0.5 + 0.5).toFloat()
            canvas.drawCircle(42f + i * 17f, 56f + (i % 2) * 22f, 1.3f + pulse, fill(0xFF9CEFFF.toInt()))
        }
        canvas.drawRoundRect(RectF(22f, 105f, 130f, 111f), 3f, 3f, fill(0xFF425A73.toInt()))
    }

    private fun drawMat(canvas: Canvas) {
        val rect = RectF(27f, 116f, 120f, 147f)
        val selected = selectedSpot == CatWorldSpot.MAT
        canvas.drawRoundRect(RectF(23f, 121f, 124f, 150f), 13f, 13f, fill(0xFF101827.toInt()))
        canvas.drawRoundRect(rect, 12f, 12f, fill(0xFF374D6B.toInt()))
        canvas.drawRoundRect(rect, 12f, 12f, stroke(if (selected) 0xFFFF4AD9.toInt() else 0xFF7189A8.toInt(), 2f))
        for (i in 0..4) {
            canvas.drawLine(39f + i * 17f, 123f, 32f + i * 17f, 140f, stroke(0x5535E9F8, 1.2f))
        }
        if (selected) drawSelectionGlow(canvas, 74f, 132f, 43f)
    }

    private fun drawBed(canvas: Canvas) {
        val selected = selectedSpot == CatWorldSpot.BED
        canvas.drawOval(RectF(24f, 183f, 126f, 208f), fill(0x55000000))
        val bed = RectF(26f, 156f, 123f, 202f)
        canvas.drawRoundRect(bed, 17f, 17f, fill(0xFF34445C.toInt()))
        canvas.drawRoundRect(RectF(31f, 161f, 118f, 197f), 14f, 14f, fill(0xFF526783.toInt()))
        canvas.drawRoundRect(RectF(38f, 164f, 78f, 184f), 8f, 8f, fill(0xFFB7C7DA.toInt()))
        canvas.drawRoundRect(bed, 17f, 17f, stroke(if (selected) 0xFF35E9F8.toInt() else 0xFF8296B0.toInt(), 2f))
        canvas.drawCircle(106f, 174f, 3f, fill(0xFFFF4AD9.toInt()))
        if (selected) drawSelectionGlow(canvas, 76f, 178f, 43f)
    }

    private fun drawBowl(canvas: Canvas) {
        val selected = selectedSpot == CatWorldSpot.BOWL
        canvas.drawOval(RectF(241f, 185f, 332f, 207f), fill(0x55000000))
        val bowl = Path().apply {
            moveTo(248f, 169f)
            lineTo(325f, 169f)
            lineTo(313f, 198f)
            quadTo(286f, 211f, 260f, 198f)
            close()
        }
        canvas.drawPath(bowl, fill(0xFF465B76.toInt()))
        canvas.drawPath(bowl, stroke(if (selected) 0xFF35E9F8.toInt() else 0xFF90A5BE.toInt(), 2f))
        canvas.drawOval(RectF(248f, 164f, 325f, 177f), fill(0xFF192A3F.toInt()))
        canvas.drawOval(RectF(261f, 167f, 312f, 175f), fill(0xFFFFD166.toInt()))
        canvas.drawCircle(286f, 171f, 3f, fill(0xFFFFF1B8.toInt()))
        if (selected) drawSelectionGlow(canvas, 285f, 184f, 43f)
    }

    private fun drawToy(canvas: Canvas, time: Double) {
        val selected = selectedSpot == CatWorldSpot.TOY
        val pulse = (sin(time * 4.0) * 0.5 + 0.5).toFloat()
        canvas.drawCircle(181f, 124f, 21f + pulse * 2f, fill(0x2235E9F8.toInt()))
        canvas.drawCircle(181f, 124f, 16f, fill(0xFF263B59.toInt()))
        canvas.drawCircle(181f, 124f, 16f, stroke(if (selected) 0xFFFF4AD9.toInt() else 0xFF8CA4C1.toInt(), 2f))
        canvas.drawArc(RectF(169f, 112f, 193f, 136f), 35f, 245f, false, stroke(0xFF35E9F8.toInt(), 2f))
        canvas.drawCircle(176f, 119f, 3f, fill(0xFFFFD166.toInt()))
        if (selected) drawSelectionGlow(canvas, 181f, 124f, 36f)
    }

    private fun drawSelectionGlow(canvas: Canvas, x: Float, y: Float, radius: Float) {
        canvas.drawCircle(x, y, radius, stroke(0x5535E9F8, 2.2f))
        canvas.drawCircle(x, y, 4f, fill(0xAA35E9F8.toInt()))
    }

    private fun drawSpotCaption(canvas: Canvas, spot: CatWorldSpot, x: Float, y: Float) {
        val count = visitCounts[spot] ?: 0
        val color = when {
            favoriteSpot == spot -> 0xFF65F0FF.toInt()
            selectedSpot == spot -> 0xFFFFB8ED.toInt()
            else -> 0xFFB3C4D8.toInt()
        }
        val text = if (count > 0) "${spot.title} · $count" else spot.title
        val labelPaint = textPaint(color, 10f, true)
        canvas.drawText(text, x - labelPaint.measureText(text) / 2f, y, labelPaint)
    }

    private fun drawCat(
        canvas: Canvas, x: Float, y: Float, time: Double, moving: Boolean, sleeping: Boolean
    ) {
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

    private fun spotAt(x: Float, y: Float): CatWorldSpot? = when {
        RectF(18f, 150f, 132f, 218f).contains(x, y) -> CatWorldSpot.BED
        RectF(236f, 154f, 342f, 218f).contains(x, y) -> CatWorldSpot.BOWL
        RectF(145f, 88f, 220f, 161f).contains(x, y) -> CatWorldSpot.TOY
        RectF(16f, 108f, 132f, 150f).contains(x, y) -> CatWorldSpot.MAT
        else -> null
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> return true
            MotionEvent.ACTION_UP -> {
                if (width > 0 && height > 0) {
                    val x = event.x * WORLD_WIDTH / width.toFloat()
                    val y = event.y * WORLD_HEIGHT / height.toFloat()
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
