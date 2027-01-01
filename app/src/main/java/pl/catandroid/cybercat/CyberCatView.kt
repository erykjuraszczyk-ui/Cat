package pl.catandroid.cybercat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.sin

class CyberCatView(context: Context) : View(context) {
    var mood: CatMood = CatMood.CALM
    var behavior: CatBehavior = CatBehavior.IDLE
    var isWalking: Boolean = false
    var isSleeping: Boolean = false
    var onPet: (() -> Unit)? = null
    var onDoubleTap: (() -> Unit)? = null
    var onOpenPanel: (() -> Unit)? = null
    var onDrag: ((Float, Float) -> Unit)? = null

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val sourceRect = Rect()
    private val destinationRect = RectF()
    private val spriteSheet: Bitmap? = runCatching {
        context.assets.open("cyber_cat_emotions.webp").use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
    private val handler = Handler(Looper.getMainLooper())
    private var hopUntil = 0L
    private var lastTapAt = 0L

    fun animatePet() {
        hopUntil = SystemClock.uptimeMillis() + 620L
        invalidate()
    }

    fun animatePlay() {
        hopUntil = SystemClock.uptimeMillis() + 1_400L
        invalidate()
    }
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var moved = false
    private var longPressed = false
    private val longPressTask = Runnable {
        if (!moved) { longPressed = true; onOpenPanel?.invoke() }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = SystemClock.uptimeMillis()
        val phase = now / 1000.0
        val hop = if (now < hopUntil) -abs(sin((hopUntil - now) / 620.0 * Math.PI)).toFloat() * 8f else 0f
        val bob = when (behavior) {
            CatBehavior.PLAY -> (sin(phase * 9.5) * 5.5).toFloat()
            CatBehavior.SNEAK -> (sin(phase * 4.0) * 1.2).toFloat()
            CatBehavior.STRETCH -> (sin(phase * 2.1) * 1.8).toFloat()
            CatBehavior.GROOM -> (sin(phase * 5.2) * 1.0).toFloat()
            CatBehavior.NAP, CatBehavior.REST -> (sin(phase * 1.35) * 0.7).toFloat()
            else -> if (isWalking) (sin(phase * 10.5) * 4.2).toFloat()
                else (sin(phase * 2.6) * 1.6).toFloat()
        }

        val tilt = when (behavior) {
            CatBehavior.SNEAK -> 3.2f
            CatBehavior.OBSERVE -> (sin(phase * 1.25) * 2.5).toFloat()
            CatBehavior.GROOM -> (sin(phase * 5.2) * 5.0).toFloat()
            CatBehavior.STRETCH -> -2.5f
            else -> 0f
        }

        canvas.save()
        canvas.scale(width / 180f, height / 180f)
        canvas.translate(0f, bob + hop)
        canvas.rotate(tilt, 90f, 145f)
        val breathe = when (behavior) {
            CatBehavior.NAP, CatBehavior.REST -> 1f + (sin(phase * 1.35) * 0.022).toFloat()
            CatBehavior.STRETCH -> 1f + (sin(phase * 1.8) * 0.018).toFloat()
            else -> 1f + (sin(phase * 2.1) * 0.009).toFloat()
        }
        val widthScale = if (behavior == CatBehavior.STRETCH) 1.045f else 1f
        canvas.scale(widthScale, breathe, 90f, 145f)

        val bitmap = spriteSheet
        if (bitmap != null) drawSpriteFrame(canvas, bitmap) else drawProceduralFallback(canvas, phase)
        drawBehaviorAccent(canvas, phase)
        canvas.restore()
    }

    private fun drawBehaviorAccent(canvas: Canvas, phase: Double) {
        when (behavior) {
            CatBehavior.GROOM -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.4f
                p.color = 0xFF35E9F8.toInt()
                canvas.drawArc(RectF(127f, 42f, 145f, 62f), 210f, 260f, false, p)
                canvas.drawCircle(148f, 45f, 2.5f, fill(0xFFFF48D8.toInt()))
            }
            CatBehavior.OBSERVE -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                p.color = 0xFF35E9F8.toInt()
                canvas.drawCircle(148f, 70f, 5f, p)
                canvas.drawLine(152f, 74f, 157f, 79f, p)
            }
            CatBehavior.STRETCH -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                p.color = 0xFFFF48D8.toInt()
                canvas.drawArc(RectF(28f, 123f, 47f, 143f), 190f, 150f, false, p)
                canvas.drawArc(RectF(133f, 123f, 152f, 143f), 200f, 150f, false, p)
            }
            CatBehavior.PLAY -> {
                val pulse = 3f + (sin(phase * 8.0) * 2f).toFloat()
                canvas.drawCircle(146f, 37f, pulse, fill(0xFFFFD166.toInt()))
                canvas.drawCircle(34f, 54f, 2.5f, fill(0xFF35E9F8.toInt()))
            }
            CatBehavior.PURR -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                p.color = 0xFF35E9F8.toInt()
                val pulse = (sin(phase * 5.0) * 2.5f).toFloat()
                canvas.drawArc(RectF(18f, 80f - pulse, 28f, 104f + pulse), 270f, 180f, false, p)
                canvas.drawArc(RectF(152f, 80f - pulse, 162f, 104f + pulse), 90f, 180f, false, p)
            }
            CatBehavior.NAP -> {
                p.color = 0xFF35E9F8.toInt()
                p.textSize = 13f
                p.typeface = android.graphics.Typeface.DEFAULT_BOLD
                canvas.drawText("z", 143f, 36f, p)
                canvas.drawText("z", 153f, 25f, p)
            }
            CatBehavior.SNIFF -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                p.color = 0xFFFFD166.toInt()
                canvas.drawCircle(151f, 91f, 3f, p)
                canvas.drawCircle(158f, 83f, 2f, p)
            }
            else -> Unit
        }
    }

    private fun drawSpriteFrame(canvas: Canvas, bitmap: Bitmap) {
        val cellWidth = bitmap.width / 4
        val cellHeight = bitmap.height / 4
        val column = mood.ordinal % 4
        val row = mood.ordinal / 4
        sourceRect.set(
            column * cellWidth,
            row * cellHeight,
            (column + 1) * cellWidth,
            (row + 1) * cellHeight
        )
        destinationRect.set(1f, 1f, 179f, 179f)
        canvas.drawBitmap(bitmap, sourceRect, destinationRect, spritePaint)
    }

    private fun drawProceduralFallback(canvas: Canvas, phase: Double) {
        drawTail(canvas, phase)
        drawBody(canvas)
        drawHead(canvas)
        drawFace(canvas, phase)
        drawAccent(canvas)
    }

    private fun fill(color: Int): Paint {
        p.shader = null; p.style = Paint.Style.FILL; p.color = color
        p.strokeWidth = 1f; p.clearShadowLayer(); return p
    }

    private fun line(color: Int, width: Float): Paint {
        p.shader = null; p.style = Paint.Style.STROKE; p.color = color
        p.strokeWidth = width; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        p.clearShadowLayer(); return p
    }

    private fun drawTail(c: Canvas, phase: Double) {
        val sway = (sin(phase * 2.1) * 5.0).toFloat()
        val path = Path().apply {
            moveTo(126f, 132f)
            cubicTo(159f, 142f, 173f + sway, 111f, 164f + sway, 91f)
            cubicTo(158f, 74f, 139f, 79f, 144f, 96f)
        }
        c.drawPath(path, line(0xFF080B14.toInt(), 14f))
        p.shader = LinearGradient(126f, 132f, 170f, 82f,
            intArrayOf(0xFF24E8F7.toInt(), 0xFF9B5BFF.toInt(), 0xFFFF36D8.toInt()),
            null, Shader.TileMode.CLAMP)
        p.style = Paint.Style.STROKE; p.strokeWidth = 8f
        p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        c.drawPath(path, p); p.shader = null
        c.drawCircle(144f, 96f, 3f, fill(0xFF35E9F8.toInt()))
    }

    private fun drawBody(c: Canvas) {
        p.shader = LinearGradient(45f, 103f, 130f, 165f,
            intArrayOf(0xFF343B4E.toInt(), 0xFF111827.toInt(), 0xFF080D17.toInt()),
            null, Shader.TileMode.CLAMP)
        c.drawOval(RectF(42f, 99f, 137f, 169f), p); p.shader = null
        c.drawOval(RectF(42f, 99f, 137f, 169f), line(0xFF65748B.toInt(), 2.2f))
        val chest = Path().apply {
            moveTo(57f,109f); lineTo(90f,128f); lineTo(123f,109f)
            lineTo(110f,145f); quadTo(90f,157f,70f,145f); close()
        }
        c.drawPath(chest, fill(0xFF202A3A.toInt()))
        c.drawPath(Path().apply { moveTo(70f,112f); lineTo(90f,129f); lineTo(110f,112f) },
            line(0xFF25E6F4.toInt(), 4f))
        c.drawRoundRect(RectF(47f,140f,76f,171f),12f,12f,fill(0xFF202A3A.toInt()))
        c.drawRoundRect(RectF(104f,140f,133f,171f),12f,12f,fill(0xFF202A3A.toInt()))
        c.drawRoundRect(RectF(47f,140f,76f,171f),12f,12f,line(0xFF58687D.toInt(),1.7f))
        c.drawRoundRect(RectF(104f,140f,133f,171f),12f,12f,line(0xFF58687D.toInt(),1.7f))
        c.drawRoundRect(RectF(54f,157f,84f,176f),9f,9f,fill(0xFF090D16.toInt()))
        c.drawRoundRect(RectF(96f,157f,126f,176f),9f,9f,fill(0xFF090D16.toInt()))
        c.drawLine(61f,148f,61f,164f,line(0xFF26DDF0.toInt(),2.4f))
        c.drawLine(119f,148f,119f,164f,line(0xFFFF46D7.toInt(),2.4f))
        listOf(61f,74f,106f,119f).forEach { c.drawCircle(it,172f,3.2f,fill(0xFF65748B.toInt())) }
    }

    private fun drawHead(c: Canvas) {
        val leftEar = Path().apply { moveTo(43f,58f); lineTo(48f,7f); lineTo(82f,43f); close() }
        val rightEar = Path().apply { moveTo(98f,43f); lineTo(135f,7f); lineTo(140f,61f); close() }
        c.drawPath(leftEar,fill(0xFF101A29.toInt())); c.drawPath(leftEar,line(0xFF30E8F8.toInt(),3f))
        c.drawPath(rightEar,fill(0xFF171426.toInt())); c.drawPath(rightEar,line(0xFFFF41D8.toInt(),3f))
        c.drawPath(Path().apply { moveTo(52f,43f); lineTo(54f,18f); lineTo(72f,43f); close() },fill(0xFF10AFC7.toInt()))
        c.drawPath(Path().apply { moveTo(111f,43f); lineTo(132f,18f); lineTo(133f,46f); close() },fill(0xFFB52D9D.toInt()))
        p.shader = LinearGradient(44f,34f,135f,133f,
            intArrayOf(0xFF3A4355.toInt(),0xFF1A2232.toInt(),0xFF080D17.toInt()),
            null,Shader.TileMode.CLAMP)
        c.drawOval(RectF(31f,30f,149f,137f),p); p.shader = null
        c.drawOval(RectF(31f,30f,149f,137f),line(0xFF64738B.toInt(),2.1f))
        c.drawArc(RectF(37f,48f,65f,100f),80f,210f,false,line(0xFF1DD9F1.toInt(),2f))
        c.drawCircle(45f,104f,8f,line(0xFF25E7F5.toInt(),2.4f))
        c.drawCircle(45f,104f,3f,fill(0xFF25E7F5.toInt()))
        c.drawCircle(89f,39f,3f,fill(0xFF28E5F4.toInt()))
    }

    private fun drawFace(c: Canvas, phase: Double) {
        val closed = mood in setOf(CatMood.JOY,CatMood.CALM,CatMood.LOVE,CatMood.SLEEPY,CatMood.SHY)
        val narrow = mood in setOf(CatMood.ANGRY,CatMood.DETERMINED,CatMood.BORED)
        val blink = sin(phase * 0.72) > 0.985
        val amber = 0xFFFFA52E.toInt()
        val pink = 0xFFFF4AD9.toInt()
        if (closed || blink) {
            c.drawArc(RectF(55f,65f,81f,86f),190f,160f,false,line(amber,4f))
            c.drawArc(RectF(99f,65f,125f,86f),190f,160f,false,line(pink,4f))
        } else {
            val h = if (narrow) 14f else 25f
            c.drawOval(RectF(56f,63f,82f,63f+h),fill(amber))
            c.drawOval(RectF(98f,63f,124f,63f+h),fill(pink))
            c.drawOval(RectF(65f,66f,75f,66f+h-5f),fill(0xFF11111B.toInt()))
            c.drawOval(RectF(107f,66f,117f,66f+h-5f),fill(0xFF11111B.toInt()))
            c.drawCircle(69f,68f,3f,fill(0xFFFFFFFF.toInt()))
            c.drawCircle(111f,68f,3f,fill(0xFFFFFFFF.toInt()))
        }
        if (mood == CatMood.ANGRY || mood == CatMood.DETERMINED) {
            c.drawLine(55f,59f,82f,66f,line(0xFF12131C.toInt(),4f))
            c.drawLine(98f,66f,125f,59f,line(0xFF12131C.toInt(),4f))
        }
        c.drawCircle(83f,93f,2.2f,fill(0xFF090D16.toInt()))
        c.drawCircle(97f,93f,2.2f,fill(0xFF090D16.toInt()))
        val mouth = Path().apply {
            moveTo(86f,99f)
            if (mood == CatMood.ANGRY) { lineTo(90f,96f); lineTo(94f,99f) }
            else if (mood == CatMood.EXCITED || mood == CatMood.JOY || mood == CatMood.AMAZED) quadTo(90f,111f,96f,99f)
            else quadTo(90f,105f,94f,99f)
        }
        c.drawPath(mouth,line(0xFFFF9DBB.toInt(),2.5f))
        if (mood == CatMood.SAD || mood == CatMood.FEAR) c.drawCircle(122f,100f,3f,fill(0xFF39DFF2.toInt()))
        if (mood == CatMood.ANGRY) {
            c.drawLine(132f,43f,137f,35f,line(0xFFFF7048.toInt(),2.5f))
            c.drawLine(137f,43f,145f,43f,line(0xFFFF7048.toInt(),2.5f))
        }
    }

    private fun drawAccent(c: Canvas) {
        when (mood) {
            CatMood.LOVE -> {
                val heart = Path().apply {
                    moveTo(90f,20f); cubicTo(78f,10f,73f,23f,90f,34f)
                    cubicTo(107f,23f,102f,10f,90f,20f); close()
                }
                c.drawPath(heart,fill(0xFFFF4AD9.toInt()))
            }
            CatMood.SURPRISED, CatMood.AMAZED -> {
                c.drawCircle(143f,49f,4f,fill(0xFFFFD166.toInt()))
                c.drawCircle(151f,38f,2.5f,fill(0xFF35E9F8.toInt()))
            }
            CatMood.CURIOUS -> {
                c.drawCircle(140f,54f,4f,line(0xFF35E9F8.toInt(),2f))
                c.drawLine(140f,45f,140f,41f,line(0xFF35E9F8.toInt(),2f))
            }
            CatMood.PROUD -> c.drawCircle(145f,37f,3.5f,fill(0xFFFFD166.toInt()))
            else -> Unit
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX=event.rawX; downY=event.rawY; lastX=downX; lastY=downY
                moved=false; longPressed=false
                handler.postDelayed(longPressTask,ViewConfiguration.getLongPressTimeout().toLong())
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx=event.rawX-downX; val dy=event.rawY-downY
                if (!moved && (abs(dx)>slop || abs(dy)>slop)) { moved=true; handler.removeCallbacks(longPressTask) }
                if (moved) {
                    onDrag?.invoke(event.rawX-lastX,event.rawY-lastY)
                    lastX=event.rawX; lastY=event.rawY
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressTask)
                if (!moved && !longPressed) {
                    val now = SystemClock.uptimeMillis()
                    if (lastTapAt > 0L && now - lastTapAt <= 320L) {
                        lastTapAt = 0L
                        onDoubleTap?.invoke()
                    } else {
                        lastTapAt = now
                        onPet?.invoke()
                    }
                    performClick()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> { handler.removeCallbacks(longPressTask); return true }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}
