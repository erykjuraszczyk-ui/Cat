package pl.catandroid.cybercat

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import kotlin.math.sin

class LightDotView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val pulse = (sin(System.nanoTime() / 180_000_000.0) * 1.8).toFloat()
        paint.style = Paint.Style.FILL
        paint.color = 0x4435E9F8
        canvas.drawCircle(cx, cy, 13f + pulse, paint)
        paint.color = 0x8835E9F8.toInt()
        canvas.drawCircle(cx, cy, 8f + pulse * 0.45f, paint)
        paint.color = 0xFFFFF2B0.toInt()
        canvas.drawCircle(cx, cy, 4.5f, paint)
        paint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(cx - 1f, cy - 1f, 1.7f, paint)
    }
}
