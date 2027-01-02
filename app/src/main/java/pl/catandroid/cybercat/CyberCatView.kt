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
import kotlin.random.Random

enum class CatTouchZone { HEAD, FOREHEAD, EAR_LEFT, EAR_RIGHT, CHEEK_LEFT, CHEEK_RIGHT, NOSE, BODY, BACK, BELLY, PAW, TAIL }

class CyberCatView(context: Context) : View(context) {
    private var previousMoodForTransition: CatMood = CatMood.CALM
    private var moodTransitionStartedAt: Long = SystemClock.uptimeMillis()
    var mood: CatMood = CatMood.CALM
        set(value) {
            if (field != value) {
                previousMoodForTransition = field
                field = value
                moodTransitionStartedAt = SystemClock.uptimeMillis()
                invalidate()
            }
        }
    var behavior: CatBehavior = CatBehavior.IDLE
    var microPose: CatMicroPose = CatMicroPose()
    var motionProfile: CatMotionProfile = CatMotionProfile.from(CatPersonality())
        private set
    var personality: CatPersonality = CatPersonality()
        set(value) {
            if (field != value) {
                field = value
                motionProfile = CatMotionProfile.from(value)
            }
        }
    var isWalking = false
    var isSleeping = false
    var lookDirection = 0f
    var onPet: (() -> Unit)? = null
    var onTouchZone: ((CatTouchZone) -> Unit)? = null
    var onDoubleTap: (() -> Unit)? = null
    var onOpenPanel: (() -> Unit)? = null
    var onDrag: ((Float, Float) -> Unit)? = null
    var onPointerMotion: ((Float, Float) -> Unit)? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val src = Rect()
    private val dst = RectF()
    private val headAtlas: Bitmap? = runCatching {
        context.assets.open("cyber_cat_heads.webp").use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
    private val oldAtlas: Bitmap? = runCatching {
        context.assets.open("cyber_cat_emotions.webp").use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
    private val heroSprite: Bitmap? = runCatching {
        context.assets.open("cyber_cat_hero.webp").use { BitmapFactory.decodeStream(it) }
    }.getOrNull()

    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var moved = false
    private var longPressed = false
    private var lastTapAt = 0L
    private var pendingTap = false
    private var hopUntil = 0L
    private var tailFlickUntil = 0L
    private var downZone = CatTouchZone.HEAD
    private var reactionZone = CatTouchZone.HEAD
    private var reactionUntil = 0L
    private var pointerX = 90f
    private var pointerY = 90f
    private var pointerUntil = 0L
    private var nextBlinkAt = SystemClock.uptimeMillis() + Random.nextLong(2_800L, 5_200L)
    private var blinkUntil = 0L

    private val tapTask = Runnable {
        if (pendingTap) {
            pendingTap = false
            if (onTouchZone != null) onTouchZone?.invoke(downZone) else onPet?.invoke()
        }
    }
    private val longPressTask = Runnable {
        if (!moved) {
            longPressed = true
            handler.removeCallbacks(tapTask)
            pendingTap = false
            onOpenPanel?.invoke()
        }
    }

    fun animatePet() {
        hopUntil = SystemClock.uptimeMillis() + 620L
        invalidate()
    }

    fun animatePlay() {
        hopUntil = SystemClock.uptimeMillis() + 1_400L
        invalidate()
    }

    fun animateTailFlick() {
        tailFlickUntil = SystemClock.uptimeMillis() + 850L
        invalidate()
    }

    fun animateReaction(zone: CatTouchZone) {
        reactionZone = zone
        reactionUntil = SystemClock.uptimeMillis() + 720L
        invalidate()
    }

    fun showPointerAttention(normalizedX: Float, normalizedY: Float) {
        pointerX = normalizedX.coerceIn(0f, 1f) * 180f
        pointerY = normalizedY.coerceIn(0f, 1f) * 180f
        pointerUntil = SystemClock.uptimeMillis() + 460L
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = SystemClock.uptimeMillis()
        if (now >= nextBlinkAt) {
            blinkUntil = now + 125L
            nextBlinkAt = now + Random.nextLong(2_600L, 5_400L)
        }
        val blinking = now < blinkUntil
        val t = now / 1000.0
        val hop = if (now < hopUntil) {
            -abs(sin((hopUntil - now) / 620.0 * Math.PI)).toFloat() * 8f
        } else 0f
        val motion = motionProfile
        val gaitSpeed = when (behavior) {
            CatBehavior.PLAY, CatBehavior.BOUNCE -> 13.5
            CatBehavior.HIDE_SEEK -> 11.5
            CatBehavior.CHASE -> 16.0
            CatBehavior.SNEAK -> 5.0
            CatBehavior.PAW_TAP -> 8.0
            else -> 9.0
        } * motion.gaitFrequency
        val bob = when {
            behavior == CatBehavior.NAP || behavior == CatBehavior.REST ->
                (sin(t * 1.35) * 0.7).toFloat()
            behavior == CatBehavior.PLAY -> (sin(t * 9.5) * 4.5 * motion.bounceScale).toFloat()
            behavior == CatBehavior.BOUNCE -> (sin(t * 8.2) * 6.2 * motion.bounceScale).toFloat()
            isWalking -> (sin(t * gaitSpeed) * 3.2 * motion.idleSway).toFloat()
            else -> (sin(t * 2.6) * 1.3 * motion.idleSway).toFloat()
        }

        canvas.save()
        canvas.scale(width / 180f, height / 180f)
        canvas.translate(0f, bob + hop)
        if (behavior == CatBehavior.NAP || behavior == CatBehavior.REST || isSleeping) {
            canvas.scale(0.965f, 0.965f, 90f, 145f)
        }
        if (behavior == CatBehavior.STRETCH) {
            val stretchPulse = sin(t * 2.4).toFloat()
            canvas.scale(1.025f + stretchPulse * 0.018f, 1f - stretchPulse * 0.012f, 90f, 145f)
        }
        if (behavior == CatBehavior.SNEAK) canvas.rotate(2.2f, 90f, 145f)

        val hero = heroSprite
        val fullBodyAtlas = oldAtlas
        if (hero != null) {
            drawHeroSprite(canvas, hero)
        } else if (fullBodyAtlas != null) {
            drawLegacySprite(canvas, fullBodyAtlas)
        } else {
            // Articulated procedural renderer remains available when the atlas is absent.
            drawTail(canvas, t)
            // Diagonal gait: left forepaw moves with right hind paw, then swaps.
            val curled = behavior == CatBehavior.NAP || behavior == CatBehavior.REST || isSleeping
            drawLeg(canvas, 62f, 119f,
                if (curled) -16f else legAngle(t, Math.PI, false),
                if (curled) 21f else 25f, 9.5f, false,
                if (curled) 0f else legLift(t, Math.PI, false))
            drawLeg(canvas, 118f, 119f,
                if (curled) 16f else legAngle(t, 0.0, false),
                if (curled) 21f else 25f, 9.5f, false,
                if (curled) 0f else legLift(t, 0.0, false))
            drawBody(canvas, t)

            val grooming = behavior == CatBehavior.GROOM
            val groomWave = (sin(t * 6.5) * 7f).toFloat()
            val pawTapWave = sin(t * 8.0).toFloat()
            val leftAngle = when {
                curled -> -24f
                behavior == CatBehavior.PAW_TAP -> -28f + pawTapWave * 8f
                grooming -> -40f + groomWave
                behavior == CatBehavior.STRETCH -> -18f
                else -> legAngle(t, 0.0, true)
            }
            val rightAngle = when {
                curled -> 24f
                behavior == CatBehavior.PAW_TAP -> 18f - pawTapWave * 5f
                grooming -> 34f - groomWave
                behavior == CatBehavior.STRETCH -> 18f
                else -> legAngle(t, Math.PI, true)
            }
            val leftLift = when {
                curled -> 0f
                behavior == CatBehavior.PAW_TAP -> 5f + maxOf(0f, pawTapWave) * 9f
                grooming -> 5f + abs(groomWave) * 0.45f
                behavior == CatBehavior.STRETCH -> 1.5f
                else -> legLift(t, 0.0, true)
            }
            val rightLift = when {
                curled -> 0f
                behavior == CatBehavior.PAW_TAP -> 2f + maxOf(0f, -pawTapWave) * 5f
                grooming -> 5f + abs(groomWave) * 0.45f
                behavior == CatBehavior.STRETCH -> 1.5f
                else -> legLift(t, Math.PI, true)
            }
            val frontLength = if (curled) 25f else 31f
            drawLeg(canvas, 79f, 122f, leftAngle, frontLength, 7.5f, true, leftLift)
            drawLeg(canvas, 101f, 122f, rightAngle, frontLength, 7.5f, true, rightLift)
            drawHead(canvas, t, blinking)
        }
        drawVectorMoodAccent(canvas)
        drawBehaviorAccents(canvas, t)
        drawMicroAccents(canvas)
        drawTouchReactionAccent(canvas)
        drawPointerAttention(canvas)
        canvas.restore()
    }

    private fun gaitSpeed(): Double = when (behavior) {
        CatBehavior.PLAY, CatBehavior.BOUNCE -> 13.5
        CatBehavior.SNEAK -> 5.0
        else -> 9.0
    }

    private fun gaitActive(): Boolean =
        isWalking || behavior == CatBehavior.PLAY || behavior == CatBehavior.CHASE ||
            behavior == CatBehavior.SNEAK || behavior == CatBehavior.BOUNCE

    private fun legAngle(time: Double, phase: Double, front: Boolean): Float {
        val amplitude = when {
            !gaitActive() -> 1.4
            behavior == CatBehavior.PLAY -> 30.0
            behavior == CatBehavior.BOUNCE -> 22.0
            behavior == CatBehavior.HIDE_SEEK -> 27.0
            behavior == CatBehavior.CHASE -> 35.0
            behavior == CatBehavior.SNEAK -> 10.0
            else -> 22.0
        }
        val forepawFactor = if (front) 1.0 else 0.88
        val motion = motionProfile
        return (sin(time * gaitSpeed() * motion.gaitFrequency + phase) *
            amplitude * forepawFactor * motion.strideScale).toFloat()
    }

    private fun legLift(time: Double, phase: Double, front: Boolean): Float {
        if (!gaitActive()) return 0f
        val motion = motionProfile
        val wave = sin(time * gaitSpeed() * motion.gaitFrequency + phase).toFloat()
        val liftAmplitude = when {
            behavior == CatBehavior.PLAY -> if (front) 12f else 9f
            behavior == CatBehavior.BOUNCE -> if (front) 10f else 7f
            behavior == CatBehavior.HIDE_SEEK -> if (front) 12f else 8f
            behavior == CatBehavior.CHASE -> if (front) 16f else 11f
            behavior == CatBehavior.SNEAK -> if (front) 3.5f else 2.5f
            else -> if (front) 8.5f else 6.5f
        }
        return (if (wave > 0f) wave else 0f) * liftAmplitude * motion.strideScale
    }

    private fun drawTail(canvas: Canvas, time: Double) {
        val now = SystemClock.uptimeMillis()
        val microTailFlick = microPose.action == CatMicroAction.TAIL_TWITCH &&
            now < microPose.startedAt + microPose.durationMs
        val tailFlicking = now < tailFlickUntil || microTailFlick
        val motion = motionProfile
        val speed = (when {
            tailFlicking -> 8.5
            mood == CatMood.ANGRY -> 5.8
            behavior == CatBehavior.CHASE -> 5.6
            behavior == CatBehavior.PLAY -> 4.9
            mood == CatMood.EXCITED || mood == CatMood.JOY || mood == CatMood.LOVE -> 3.8
            mood == CatMood.SLEEPY -> 0.9
            else -> 2.3
        }) * motion.tailEnergy
        val amplitude = (when {
            tailFlicking -> 20f
            mood == CatMood.ANGRY -> 17f
            behavior == CatBehavior.CHASE -> 16f
            behavior == CatBehavior.PLAY -> 15f
            mood == CatMood.EXCITED || mood == CatMood.JOY || mood == CatMood.LOVE -> 12f
            mood == CatMood.FEAR -> 2.5f
            mood == CatMood.SLEEPY -> 1.8f
            else -> 6f
        }) * motion.tailEnergy
        val sway = (sin(time * speed) * amplitude).toFloat()
        val droop = when {
            mood == CatMood.SLEEPY || behavior == CatBehavior.NAP || behavior == CatBehavior.REST -> 15f
            mood == CatMood.FEAR || mood == CatMood.SAD -> 5f
            mood == CatMood.EXCITED || behavior == CatBehavior.PLAY -> -3f
            else -> 0f
        }
        val path = Path().apply {
            moveTo(116f, 126f)
            cubicTo(151f, 148f, 169f + sway, 113f, 151f + sway, 91f + droop)
            cubicTo(139f + sway, 76f + droop, 129f, 91f + droop, 139f, 100f + droop)
        }
        canvas.drawPath(path, stroke(0xFF080B14.toInt(), 17f))
        canvas.drawPath(path, stroke(0xFF63758F.toInt(), 12f))
        paint.shader = LinearGradient(
            116f, 126f, 164f + sway, 90f + droop,
            intArrayOf(0xFF20DDF0.toInt(), 0xFF7659FF.toInt(), 0xFFFF39D5.toInt()),
            null, Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 9.5f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(path, paint)
        paint.shader = null

        val p0 = 116f to 126f
        val p1 = 151f to 148f
        val p2 = (169f + sway) to 113f
        val p3 = (151f + sway) to (91f + droop)
        for (u in listOf(0.23, 0.43, 0.63, 0.82)) {
            val point = cubicPoint(p0, p1, p2, p3, u)
            canvas.drawCircle(point.first, point.second, 4f, fill(0xFF202A3A.toInt()))
            canvas.drawCircle(point.first, point.second, 4f, stroke(0xFF36DFF2.toInt(), 1.4f))
        }
        canvas.drawCircle(139f, 100f + droop, 3f, fill(0xFFFF42D8.toInt()))
    }

    private fun cubicPoint(
        p0: Pair<Float, Float>,
        p1: Pair<Float, Float>,
        p2: Pair<Float, Float>,
        p3: Pair<Float, Float>,
        u: Double
    ): Pair<Float, Float> {
        val t = 1.0 - u
        val x = t*t*t*p0.first + 3*t*t*u*p1.first + 3*t*u*u*p2.first + u*u*u*p3.first
        val y = t*t*t*p0.second + 3*t*t*u*p1.second + 3*t*u*u*p2.second + u*u*u*p3.second
        return x.toFloat() to y.toFloat()
    }

    private fun drawBody(canvas: Canvas, time: Double) {
        val breath = when {
            behavior == CatBehavior.NAP || behavior == CatBehavior.REST || isSleeping -> 0.028f
            behavior == CatBehavior.PURR -> 0.022f
            else -> 0.010f
        } * sin(time * 2.45).toFloat()
        canvas.save()
        canvas.scale(1f, 1f + breath, 90f, 132f)
        // Brighter, fuller graphite armour: the old dark fill was disappearing on
        // dark phone wallpapers, leaving mostly the neon contour visible.
        val bodyRect = RectF(39f, 94f, 141f, 170f)
        paint.shader = LinearGradient(
            42f, 96f, 137f, 170f,
            intArrayOf(0xFF69758B.toInt(), 0xFF354157.toInt(), 0xFF182235.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawOval(bodyRect, paint)
        paint.shader = null
        canvas.drawOval(bodyRect, stroke(0xFF9AAAC2.toInt(), 3f))
        canvas.drawArc(RectF(48f, 103f, 132f, 157f), 198f, 145f, false,
            stroke(0xFF657D9C.toInt(), 1.8f))

        val chest = Path().apply {
            moveTo(51f, 105f)
            quadTo(90f, 122f, 129f, 105f)
            lineTo(118f, 148f)
            quadTo(90f, 164f, 62f, 148f)
            close()
        }
        paint.shader = LinearGradient(
            54f, 107f, 126f, 153f,
            intArrayOf(0xFF43516A.toInt(), 0xFF263348.toInt(), 0xFF182438.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawPath(chest, paint)
        paint.shader = null
        canvas.drawPath(chest, stroke(0xFF7489A6.toInt(), 2f))
        canvas.drawPath(
            Path().apply { moveTo(66f, 109f); lineTo(90f, 132f); lineTo(114f, 109f) },
            stroke(0xFF35E9F8.toInt(), 4.5f)
        )
        canvas.drawLine(62f, 137f, 72f, 159f, stroke(0xFF35DFF4.toInt(), 2.8f))
        canvas.drawLine(118f, 137f, 108f, 159f, stroke(0xFFFF4AD9.toInt(), 2.8f))
        canvas.drawCircle(90f, 143f + (sin(time * 2.0) * 1.1).toFloat(), 4f, fill(0xFF40F2FF.toInt()))
        canvas.drawCircle(50f, 121f, 8f, fill(0xFF27354B.toInt()))
        canvas.drawCircle(130f, 121f, 8f, fill(0xFF27354B.toInt()))
        canvas.drawCircle(50f, 121f, 8f, stroke(0xFF91A4BF.toInt(), 2f))
        canvas.drawCircle(130f, 121f, 8f, stroke(0xFF91A4BF.toInt(), 2f))
        canvas.drawLine(63f, 111f, 69f, 121f, stroke(0xFFB4C4D8.toInt(), 1.5f))
        canvas.drawLine(117f, 111f, 111f, 121f, stroke(0xFFFF8AE8.toInt(), 1.5f))
        canvas.restore()
    }

    private fun drawLeg(
        canvas: Canvas,
        pivotX: Float,
        pivotY: Float,
        angle: Float,
        length: Float,
        width: Float,
        front: Boolean,
        lift: Float = 0f
    ) {
        canvas.save()
        canvas.rotate(angle, pivotX, pivotY)
        canvas.translate(0f, -lift)
        val rect = RectF(pivotX - width, pivotY, pivotX + width, pivotY + length)
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(0xFF75839A.toInt(), 0xFF3B4960.toInt(), 0xFF19263A.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, width + 1f, width + 1f, paint)
        paint.shader = null
        canvas.drawRoundRect(rect, width + 1f, width + 1f, stroke(0xFFA0B1C9.toInt(), 2f))
        canvas.drawLine(
            pivotX - width * 0.35f, pivotY + 5f,
            pivotX - width * 0.35f, pivotY + length - 9f,
            stroke(0xFFB8C6D9.toInt(), 1.2f)
        )

        val paw = RectF(
            pivotX - width - 5f, pivotY + length - 5f,
            pivotX + width + 5f, pivotY + length + 11f
        )
        canvas.drawOval(paw, fill(0xFF202C40.toInt()))
        canvas.drawOval(paw, stroke(0xFFA0B1C9.toInt(), 2f))
        val toeColor = if (front && pivotX < 90f) 0xFF25E6F4.toInt() else 0xFFFF48D8.toInt()
        for (toe in -1..1) {
            val tx = pivotX + toe.toFloat() * 4.2f
            canvas.drawLine(tx, pivotY + length + 1f, tx, pivotY + length + 5.5f, stroke(toeColor, 1.6f))
        }
        if (front) {
            val pulse = (sin(SystemClock.uptimeMillis() / 1000.0 * 3.0 + pivotX) * 0.5 + 0.5).toFloat()
            val color = if (pivotX < 90f) 0xFF2DDFF0.toInt() else 0xFFFF44D5.toInt()
            canvas.drawLine(
                pivotX, pivotY + 5f, pivotX, pivotY + length - 10f,
                stroke(color, 1.4f + pulse * 0.8f)
            )
        }
        canvas.restore()
    }

    private fun drawHead(canvas: Canvas, time: Double, blinking: Boolean) {
        val motion = motionProfile
        val nudge = if (microPose.action == CatMicroAction.FAMILIAR_NUDGE) {
            microPose.intensity(SystemClock.uptimeMillis())
        } else 0f
        canvas.scale(1f + 0.018f * nudge, 1f + 0.012f * nudge, 90f, 112f)
        val curiosityTilt = if (mood == CatMood.CURIOUS || behavior == CatBehavior.OBSERVE ||
            behavior == CatBehavior.LOOK_AROUND) {
            (4f * sin(time * 1.4).toFloat()) * motion.headTilt
        } else 0f
        val scanTilt = if (behavior == CatBehavior.LOOK_AROUND) {
            6f * sin(time * 2.35).toFloat() * motion.headTilt
        } else 0f
        val inviteTilt = if (behavior == CatBehavior.INVITE) 5f * sin(time * 2.2).toFloat() else 0f
        val directionTilt = lookDirection.coerceIn(-1f, 1f) * 2.5f
        val microTilt = if (microPose.action == CatMicroAction.HEAD_TILT) {
            8f * microPose.intensity(SystemClock.uptimeMillis())
        } else 0f
        val groomTilt = if (behavior == CatBehavior.GROOM) 2f * sin(time * 5.5).toFloat() else 0f
        val reactionTilt = if (SystemClock.uptimeMillis() < reactionUntil) {
            val pulse = sin((720L - (reactionUntil - SystemClock.uptimeMillis())).coerceAtLeast(0L) / 720.0 * Math.PI).toFloat()
            when (reactionZone) {
                CatTouchZone.EAR_LEFT -> -7f * pulse
                CatTouchZone.EAR_RIGHT -> 7f * pulse
                CatTouchZone.NOSE -> 3f * pulse
                CatTouchZone.BELLY -> -2f * pulse
                else -> 1.5f * pulse
            }
        } else 0f
        canvas.save()
        canvas.rotate(curiosityTilt + scanTilt + inviteTilt + directionTilt + groomTilt + reactionTilt + microTilt, 90f, 112f)
        // The previous head filled almost the entire 180x180 canvas and hid the chest
        // and front paws. Scale only the head layer so the body remains readable.
        canvas.scale(0.82f, 0.82f, 90f, 88f)
        canvas.translate(0f, (sin(time * 1.8) * 1.25).toFloat())
        val heads = headAtlas
        if (heads != null) {
            val w = heads.width / 4
            val h = heads.height / 4
            val col = mood.ordinal % 4
            val row = mood.ordinal / 4
            src.set(col * w, row * h, (col + 1) * w, (row + 1) * h)
            val shift = lookDirection.coerceIn(-1f, 1f) * 2.5f
            dst.set(25f + shift, 3f, 155f + shift, 132f)
            canvas.drawBitmap(heads, src, dst, bitmapPaint)
        } else {
            drawVectorHead(canvas, time)
            drawVectorFace(canvas, time, blinking)
            drawVectorMoodAccent(canvas)
        }
        canvas.restore()
    }

    private fun drawVectorHead(canvas: Canvas, time: Double) {
        val motion = motionProfile
        val listeningTwitch = if (behavior == CatBehavior.LOOK_AROUND) sin(time * 7.0) * 4.5f else 0.0
        val earWave = (sin(time * 2.15) * 2.4f * motion.headTilt + listeningTwitch).toFloat()
        val microProgress = microPose.progress(SystemClock.uptimeMillis())
        val microWave = sin(microProgress * Math.PI * 2.0).toFloat() *
            microPose.intensity(SystemClock.uptimeMillis())
        val leftEarFlick = if (microPose.action == CatMicroAction.LEFT_EAR_FLICK) 10f * microWave else 0f
        val rightEarFlick = if (microPose.action == CatMicroAction.RIGHT_EAR_FLICK) 10f * microWave else 0f
        val leftEarTilt = earWave + leftEarFlick + lookDirection.coerceIn(-1f, 1f) * 2.5f +
            if (mood == CatMood.CURIOUS) -5f else 0f
        val rightEarTilt = -earWave + rightEarFlick - lookDirection.coerceIn(-1f, 1f) * 2.5f +
            if (mood == CatMood.FEAR) 5f else 0f
        val leftEar = Path().apply { moveTo(39f, 61f); lineTo(44f, 3f); lineTo(85f, 44f); close() }
        val rightEar = Path().apply { moveTo(95f, 44f); lineTo(138f, 3f); lineTo(143f, 62f); close() }

        // Ears move independently: small listening twitches, not a rigid helmet.
        canvas.save()
        canvas.rotate(leftEarTilt, 60f, 47f)
        canvas.drawPath(leftEar, fill(0xFF26344A.toInt()))
        canvas.drawPath(leftEar, stroke(0xFF35E9F8.toInt(), 3.5f))
        canvas.drawPath(
            Path().apply { moveTo(49f, 44f); lineTo(47f, 15f); lineTo(72f, 43f); close() },
            fill(0xFF12AFC8.toInt())
        )
        canvas.restore()

        canvas.save()
        canvas.rotate(rightEarTilt, 122f, 47f)
        canvas.drawPath(rightEar, fill(0xFF30233F.toInt()))
        canvas.drawPath(rightEar, stroke(0xFFFF4AD9.toInt(), 3.5f))
        canvas.drawPath(
            Path().apply { moveTo(109f, 43f); lineTo(135f, 15f); lineTo(132f, 47f); close() },
            fill(0xFFB72C9F.toInt())
        )
        canvas.restore()

        val headRect = RectF(27f, 25f, 153f, 140f)
        paint.shader = LinearGradient(
            42f, 30f, 135f, 140f,
            intArrayOf(0xFF737E93.toInt(), 0xFF3B465D.toInt(), 0xFF1C2739.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawOval(headRect, paint)
        paint.shader = null
        canvas.drawOval(headRect, stroke(0xFF9BAAC1.toInt(), 3f))
        canvas.drawArc(RectF(39f, 38f, 140f, 99f), 205f, 130f, false,
            stroke(0xFF657B9B.toInt(), 1.8f))
        canvas.drawLine(51f, 44f, 73f, 36f, stroke(0xFFB5C4D8.toInt(), 1.8f))
        canvas.drawLine(128f, 44f, 108f, 36f, stroke(0xFFFF8BE6.toInt(), 1.8f))
        canvas.drawCircle(42f, 105f, 10f, fill(0xFF26364B.toInt()))
        canvas.drawCircle(42f, 105f, 10f, stroke(0xFF35E9F8.toInt(), 2.6f))
        canvas.drawCircle(42f, 105f, 4f, fill(0xFF35E9F8.toInt()))
    }

    private fun eyeOpenness(forMood: CatMood): Float = when (forMood) {
        CatMood.JOY, CatMood.CALM, CatMood.LOVE, CatMood.SLEEPY -> 0.12f
        CatMood.SHY, CatMood.EMBARRASSED -> 0.22f
        CatMood.ANGRY, CatMood.DETERMINED, CatMood.BORED -> 0.58f
        else -> 1f
    }

    private fun mouthCurve(forMood: CatMood): Float = when (forMood) {
        CatMood.ANGRY -> -3.5f
        CatMood.SAD, CatMood.FEAR -> 2.5f
        CatMood.JOY, CatMood.EXCITED, CatMood.AMAZED, CatMood.LOVE, CatMood.PROUD -> 12f
        CatMood.SHY, CatMood.EMBARRASSED -> 4f
        else -> 6f
    }

    private fun drawVectorFace(canvas: Canvas, time: Double, blinking: Boolean) {
        val now = SystemClock.uptimeMillis()
        val transition = ((now - moodTransitionStartedAt) / 560f).coerceIn(0f, 1f)
        val eased = transition * transition * (3f - 2f * transition)
        val previousOpen = eyeOpenness(previousMoodForTransition)
        val targetOpen = eyeOpenness(mood)
        val open = if (blinking || microPose.action == CatMicroAction.SLOW_BLINK &&
            microPose.progress(now) in 0.18f..0.82f
        ) 0.035f else previousOpen + (targetOpen - previousOpen) * eased
        val h = 2f + 23f * open
        val gazeOffset = pointerGazeOffset(now)
        val gazeX = gazeOffset.first
        val gazeY = gazeOffset.second
        val amber = 0xFFFFA52E.toInt()
        val pink = 0xFFFF4AD9.toInt()

        // Eye aperture eases from the previous mood to the next over roughly half a second.
        canvas.drawOval(RectF(56f, 63f, 82f, 63f + h), fill(amber))
        canvas.drawOval(RectF(98f, 63f, 124f, 63f + h), fill(pink))
        if (open <= 0.24f) {
            canvas.drawArc(RectF(55f, 65f, 81f, 86f), 190f, 160f, false, stroke(amber, 3.2f))
            canvas.drawArc(RectF(99f, 65f, 125f, 86f), 190f, 160f, false, stroke(pink, 3.2f))
        } else {
            val pupilHeight = (h - 5f).coerceAtLeast(2f)
            canvas.drawOval(
                RectF(65f + gazeX, 66f + gazeY, 75f + gazeX, 66f + pupilHeight + gazeY),
                fill(0xFF11111B.toInt())
            )
            canvas.drawOval(
                RectF(107f + gazeX, 66f + gazeY, 117f + gazeX, 66f + pupilHeight + gazeY),
                fill(0xFF11111B.toInt())
            )
            canvas.drawCircle(69f + gazeX, 68f + gazeY, 3f, fill(0xFFFFFFFF.toInt()))
            canvas.drawCircle(111f + gazeX, 68f + gazeY, 3f, fill(0xFFFFFFFF.toInt()))
        }

        val previousBrowAlpha = ((1f - eased) * 230f).toInt().coerceIn(0, 230)
        val targetBrowAlpha = (eased * 230f).toInt().coerceIn(0, 230)
        if (previousMoodForTransition == CatMood.ANGRY ||
            previousMoodForTransition == CatMood.DETERMINED
        ) {
            val color = (previousBrowAlpha shl 24) or 0x0012131C
            canvas.drawLine(55f, 59f, 82f, 66f, stroke(color, 4f))
            canvas.drawLine(98f, 66f, 125f, 59f, stroke(color, 4f))
        }
        if (mood == CatMood.ANGRY || mood == CatMood.DETERMINED) {
            val color = (targetBrowAlpha shl 24) or 0x0012131C
            canvas.drawLine(55f, 59f, 82f, 66f, stroke(color, 4f))
            canvas.drawLine(98f, 66f, 125f, 59f, stroke(color, 4f))
        }

        canvas.drawCircle(83f, 93f, 2.2f, fill(0xFF090D16.toInt()))
        canvas.drawCircle(97f, 93f, 2.2f, fill(0xFF090D16.toInt()))
        val curveFrom = mouthCurve(previousMoodForTransition)
        val curveTo = mouthCurve(mood)
        val curve = curveFrom + (curveTo - curveFrom) * eased
        val mouth = Path().apply {
            moveTo(86f, 99f)
            quadTo(90f, 99f + curve, 94f, 99f)
        }
        canvas.drawPath(mouth, stroke(0xFFFF9DBB.toInt(), 2.5f))
        if (mood == CatMood.SAD || mood == CatMood.FEAR) {
            canvas.drawCircle(122f, 100f, 3f, fill(0xFF39DFF2.toInt()))
        }
    }

        private fun drawVectorMoodAccent(canvas: Canvas) {
        when (mood) {
            CatMood.LOVE -> {
                val heart = Path().apply {
                    moveTo(90f, 20f); cubicTo(78f, 10f, 73f, 23f, 90f, 34f)
                    cubicTo(107f, 23f, 102f, 10f, 90f, 20f); close()
                }
                canvas.drawPath(heart, fill(0xFFFF4AD9.toInt()))
            }
            CatMood.SURPRISED, CatMood.AMAZED -> {
                canvas.drawCircle(143f, 49f, 4f, fill(0xFFFFD166.toInt()))
                canvas.drawCircle(151f, 38f, 2.5f, fill(0xFF35E9F8.toInt()))
            }
            CatMood.CURIOUS -> canvas.drawCircle(140f, 54f, 4f, stroke(0xFF35E9F8.toInt(), 2f))
            else -> Unit
        }
    }

    private fun drawBehaviorAccents(canvas: Canvas, time: Double) {
        when (behavior) {
            CatBehavior.GROOM -> canvas.drawArc(RectF(126f, 42f, 145f, 62f), 210f, 260f, false, stroke(0xFF35E9F8.toInt(), 2.4f))
            CatBehavior.OBSERVE, CatBehavior.LOOK_AROUND -> {
                val pulse = if (behavior == CatBehavior.LOOK_AROUND) 2f + sin(time * 4.5).toFloat() else 0f
                canvas.drawCircle(151f, 70f, 4f + pulse, stroke(0xFF35E9F8.toInt(), 2f))
                canvas.drawLine(154f, 73f, 159f, 78f, stroke(0xFF35E9F8.toInt(), 2f))
            }
            CatBehavior.PAW_TAP -> {
                val tap = 4f + abs(sin(time * 8.0) * 5f).toFloat()
                canvas.drawCircle(73f, 161f, tap, stroke(0xFFFF4AD9.toInt(), 1.8f))
                canvas.drawCircle(73f, 161f, 2.3f, fill(0xFFFFD166.toInt()))
            }
            CatBehavior.BOUNCE -> {
                val sparkle = 3f + abs(sin(time * 8.0) * 2f).toFloat()
                canvas.drawCircle(39f, 43f, sparkle, fill(0xFFFFD166.toInt()))
                canvas.drawCircle(140f, 35f, sparkle * 0.8f, stroke(0xFF35E9F8.toInt(), 1.5f))
            }
            CatBehavior.HIDE_SEEK -> {
                val wink = 3f + abs(sin(time * 5.0) * 2f).toFloat()
                canvas.drawCircle(34f, 39f, wink, stroke(0xFFFF4AD9.toInt(), 1.8f))
                canvas.drawCircle(146f, 44f, wink * 0.75f, fill(0xFF35E9F8.toInt()))
            }
            CatBehavior.STRETCH -> {
                canvas.drawArc(RectF(29f, 126f, 46f, 144f), 190f, 150f, false, stroke(0xFFFF48D8.toInt(), 2f))
                canvas.drawArc(RectF(134f, 126f, 151f, 144f), 200f, 150f, false, stroke(0xFF35E9F8.toInt(), 2f))
            }
            CatBehavior.PLAY -> {
                val pulse = 3f + (sin(time * 8.0) * 2f).toFloat()
                canvas.drawCircle(150f, 35f, pulse, fill(0xFFFFD166.toInt()))
            }
            CatBehavior.CHASE -> {
                val pulse = 4f + (sin(time * 12.0) * 2f).toFloat()
                canvas.drawCircle(148f, 42f, pulse, fill(0xFFFFE58A.toInt()))
                canvas.drawCircle(148f, 42f, pulse + 4f, stroke(0xFF35E9F8.toInt(), 1.4f))
            }
            CatBehavior.INVITE -> {
                val pulse = 1.5f + (sin(time * 3.2) * 1.5f).toFloat()
                paint.style = Paint.Style.FILL
                paint.color = 0xFF35E9F8.toInt()
                paint.textSize = 12f
                paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
                canvas.drawText("?", 146f, 31f, paint)
                canvas.drawCircle(136f, 44f, 3f + pulse, stroke(0xFFFF4AD9.toInt(), 1.8f))
                canvas.drawCircle(151f, 48f, 2f + pulse * 0.5f, fill(0xFFFFD166.toInt()))
            }
            CatBehavior.PURR -> {
                val pulse = (sin(time * 5.0) * 2.5f).toFloat()
                canvas.drawArc(RectF(17f, 80f - pulse, 28f, 104f + pulse), 270f, 180f, false, stroke(0xFF35E9F8.toInt(), 2f))
                canvas.drawArc(RectF(152f, 80f - pulse, 163f, 104f + pulse), 90f, 180f, false, stroke(0xFF35E9F8.toInt(), 2f))
            }
            CatBehavior.NAP -> {
                paint.color = 0xFF35E9F8.toInt()
                paint.textSize = 13f
                paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
                canvas.drawText("z", 143f, 36f, paint)
                canvas.drawText("z", 153f, 25f, paint)
            }
            CatBehavior.SNIFF -> {
                canvas.drawCircle(151f, 91f, 3f, stroke(0xFFFFD166.toInt(), 1.6f))
                canvas.drawCircle(158f, 83f, 2f, stroke(0xFFFFD166.toInt(), 1.4f))
            }
            else -> Unit
        }
    }

    private fun drawHeroSprite(canvas: Canvas, bitmap: Bitmap) {
        dst.set(0f, 0f, 180f, 180f)
        canvas.drawBitmap(bitmap, null, dst, bitmapPaint)
    }

    private fun drawLegacySprite(canvas: Canvas, bitmap: Bitmap) {
        val w = bitmap.width / 4
        val h = bitmap.height / 4
        val col = mood.ordinal % 4
        val row = mood.ordinal / 4
        src.set(col * w, row * h, (col + 1) * w, (row + 1) * h)
        dst.set(1f, 1f, 179f, 179f)
        canvas.drawBitmap(bitmap, src, dst, bitmapPaint)
    }

    private fun fill(color: Int): Paint {
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.strokeWidth = 1f
        paint.clearShadowLayer()
        return paint
    }

    private fun stroke(color: Int, width: Float): Paint {
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.color = color
        paint.strokeWidth = width
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.clearShadowLayer()
        return paint
    }

    private fun drawMicroAccents(canvas: Canvas) {
        val pose = microPose
        val now = SystemClock.uptimeMillis()
        val pulse = pose.intensity(now)
        if (pulse <= 0f) return
        when (pose.action) {
            CatMicroAction.NOSE_TWITCH -> {
                canvas.drawCircle(90f, 94f + sin(now / 70.0).toFloat() * 1.8f * pulse,
                    2.6f, fill(0xFFFF9DBB.toInt()))
            }
            CatMicroAction.WHISKER_TWITCH -> {
                val twitch = 2.5f * pulse
                canvas.drawLine(48f, 98f - twitch, 34f, 94f + twitch,
                    stroke(0xFFB7C7DA.toInt(), 1.5f))
                canvas.drawLine(132f, 98f + twitch, 146f, 94f - twitch,
                    stroke(0xFFB7C7DA.toInt(), 1.5f))
            }
            CatMicroAction.PAW_FLEX -> {
                val glow = 3f + 3f * pulse
                canvas.drawCircle(75f, 162f, glow, stroke(0xFF35E9F8.toInt(), 1.7f))
                canvas.drawCircle(105f, 162f, glow * 0.8f, stroke(0xFFFF4AD9.toInt(), 1.5f))
            }
            CatMicroAction.HAPPY_SPARK -> {
                val radius = 2.5f + 2.5f * pulse
                canvas.drawCircle(36f, 42f, radius, fill(0xFFFFD166.toInt()))
                canvas.drawCircle(145f, 36f, radius * 0.8f, stroke(0xFF35E9F8.toInt(), 1.6f))
            }
            CatMicroAction.FAMILIAR_NUDGE -> {
                val radius = 2.5f + 4f * pulse
                canvas.drawCircle(54f, 91f, radius, stroke(0xFFFF4AD9.toInt(), 1.6f))
                canvas.drawCircle(126f, 91f, radius, stroke(0xFF35E9F8.toInt(), 1.6f))
            }
            CatMicroAction.DREAM_TWITCH -> {
                canvas.drawCircle(145f, 39f, 2.2f + 2f * pulse, fill(0xFF8C7BFF.toInt()))
                canvas.drawCircle(154f, 29f, 1.6f + pulse, fill(0xFF35E9F8.toInt()))
            }
            else -> Unit
        }
    }

    private fun drawTouchReactionAccent(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        if (now >= reactionUntil) return
        val elapsed = (720L - (reactionUntil - now)).coerceAtLeast(0L)
        val pulse = sin(elapsed / 720.0 * Math.PI).toFloat()
        val point = when (reactionZone) {
            CatTouchZone.EAR_LEFT -> 49f to 17f
            CatTouchZone.EAR_RIGHT -> 132f to 17f
            CatTouchZone.FOREHEAD -> 90f to 42f
            CatTouchZone.CHEEK_LEFT -> 49f to 91f
            CatTouchZone.CHEEK_RIGHT -> 131f to 91f
            CatTouchZone.NOSE -> 90f to 96f
            CatTouchZone.BACK -> 90f to 126f
            CatTouchZone.BELLY -> 90f to 150f
            CatTouchZone.PAW -> 90f to 165f
            CatTouchZone.TAIL -> 153f to 104f
            CatTouchZone.BODY -> 90f to 116f
            CatTouchZone.HEAD -> 90f to 72f
        }
        val color = if (reactionZone.ordinal % 2 == 0) 0xFF35E9F8.toInt() else 0xFFFF4AD9.toInt()
        canvas.drawCircle(point.first, point.second, 5f + pulse * 8f, stroke(color, 2f))
        canvas.drawCircle(point.first, point.second, 2f + pulse * 2f, fill(0xFFFFF1B8.toInt()))
    }

    private fun pointerGazeOffset(now: Long): Pair<Float, Float> {
        val attention = ((pointerUntil - now) / 460f).coerceIn(0f, 1f)
        if (attention <= 0f) return 0f to 0f
        val horizontal = ((pointerX - 90f) / 90f).coerceIn(-1f, 1f) * 3.2f * attention
        val vertical = ((pointerY - 90f) / 90f).coerceIn(-1f, 1f) * 2.2f * attention
        return horizontal to vertical
    }

    private fun drawPointerAttention(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        if (now >= pointerUntil) return
        val progress = (pointerUntil - now) / 460f
        val radius = 4f + (1f - progress) * 11f
        val alpha = (progress * 210f).toInt().coerceIn(0, 210)
        val color = (alpha shl 24) or 0x0035E9F8
        canvas.drawCircle(pointerX, pointerY, radius, stroke(color, 2f))
        canvas.drawCircle(pointerX, pointerY, 2f, fill(0xFFFFD166.toInt()))
    }

    private fun touchZoneAt(localX: Float, localY: Float): CatTouchZone {
        val scale = if (width > 0) 180f / width.toFloat() else 1f
        val px = localX * scale
        val py = localY * scale
        return when {
            px >= 132f && py >= 78f -> CatTouchZone.TAIL
            py < 35f && px < 90f -> CatTouchZone.EAR_LEFT
            py < 35f -> CatTouchZone.EAR_RIGHT
            py < 61f && px in 66f..114f -> CatTouchZone.FOREHEAD
            py in 82f..108f && px in 78f..102f -> CatTouchZone.NOSE
            py in 76f..120f && px < 66f -> CatTouchZone.CHEEK_LEFT
            py in 76f..120f && px > 114f -> CatTouchZone.CHEEK_RIGHT
            py >= 156f -> CatTouchZone.PAW
            py >= 137f -> CatTouchZone.BELLY
            py in 112f..136f && px in 58f..126f -> CatTouchZone.BACK
            py >= 88f -> CatTouchZone.BODY
            else -> CatTouchZone.HEAD
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                downZone = touchZoneAt(event.x, event.y)
                if (width > 0 && height > 0) {
                    onPointerMotion?.invoke(event.x / width.toFloat(), event.y / height.toFloat())
                }
                lastX = downX
                lastY = downY
                moved = false
                longPressed = false
                handler.postDelayed(longPressTask, ViewConfiguration.getLongPressTimeout().toLong())
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (width > 0 && height > 0) {
                    onPointerMotion?.invoke(event.x / width.toFloat(), event.y / height.toFloat())
                }
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!moved && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    moved = true
                    handler.removeCallbacks(longPressTask)
                    handler.removeCallbacks(tapTask)
                    pendingTap = false
                }
                if (moved) {
                    onDrag?.invoke(event.rawX - lastX, event.rawY - lastY)
                    lastX = event.rawX
                    lastY = event.rawY
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressTask)
                if (!moved && !longPressed) {
                    val now = SystemClock.uptimeMillis()
                    if (pendingTap && now - lastTapAt <= DOUBLE_TAP_TIMEOUT) {
                        handler.removeCallbacks(tapTask)
                        pendingTap = false
                        lastTapAt = 0L
                        onDoubleTap?.invoke()
                    } else {
                        pendingTap = true
                        lastTapAt = now
                        handler.postDelayed(tapTask, DOUBLE_TAP_TIMEOUT)
                    }
                    performClick()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressTask)
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    companion object {
        private const val DOUBLE_TAP_TIMEOUT = 320L
    }
}
