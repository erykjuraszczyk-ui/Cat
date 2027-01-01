package pl.catandroid.cybercat

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.abs
import kotlin.random.Random

class PetOverlayService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private var petView: CyberCatView? = null
    private var params: WindowManager.LayoutParams? = null
    private var x=0f
    private var y=0f
    private var targetX=0f
    private var targetY=0f
    private var nextWanderAt=0L
    private var nextMoodAt=0L
    private var behaviorUntil=0L
    private var previousSleepingState: Boolean? = null
    private var dotView: LightDotView? = null
    private var dotParams: WindowManager.LayoutParams? = null
    private var dotX = 0f
    private var dotY = 0f
    private var dotTargetX = 0f
    private var dotTargetY = 0f
    private var dotOverlayUnavailable = false
    private var chaseUntil = 0L
    private var behavior=CatBehavior.IDLE
    private val microBehaviorEngine = CatMicroBehaviorEngine()
    private var bondLevelCache = 1
    private var bondLevelCheckedAt = 0L
    private var behaviorMoodOverride: CatMood? = null
    private var behaviorMoodOverrideUntil = 0L
    private var hideSeekActive = false
    private var hideSeekHidden = false
    private var hideSeekUntil = 0L
    private var nextHideSeekAt = 0L
    private var revealHideSeekAt = 0L
    private var nextPlaceRecordAt = 0L
    private var nextWorldVisitAt = 0L
    private var receiverRegistered=false
    private var dashboardReceiverRegistered=false
    private var hasSavedPosition=false

    private val dashboardReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_DASHBOARD_VISIBLE -> hidePetOverlay()
                ACTION_DASHBOARD_HIDDEN -> {
                    if (Settings.canDrawOverlays(this@PetOverlayService)) {
                        addOverlay()
                        startPendingHideSeekIfNeeded()
                    }
                }
            }
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                if (hideSeekActive) finishHideSeek()
                petView?.visibility = View.VISIBLE
                handler.removeCallbacks(frameLoop)
            }
            if (intent.action == Intent.ACTION_SCREEN_ON) handler.post(frameLoop)
        }
    }

    private val frameLoop = object : Runnable {
        override fun run() {
            val view = petView ?: return
            val state = PetState.snapshot(this@PetOverlayService)
            val now = SystemClock.uptimeMillis()
            val wasSleeping = previousSleepingState
            previousSleepingState = state.sleeping
            if (state.sleeping) {
                behaviorMoodOverride = null
                behaviorMoodOverrideUntil = 0L
            }

            if (CatWorldAutonomy.isEnabled(this@PetOverlayService) &&
                now >= nextWorldVisitAt && !hideSeekActive && behavior != CatBehavior.CHASE) {
                val destination = CatWorldAutonomy.chooseNextSpot(state, CatWorldMemory.lastSpot(this@PetOverlayService))
                CatWorldMemory.recordAutonomousVisit(this@PetOverlayService, destination)
                CatBondMemory.addDiaryEntry(
                    this@PetOverlayService, "trip", destination.title
                )
                nextWorldVisitAt = now + CatWorldAutonomy.nextIntervalMs(state)
            }

            if (hideSeekActive && (state.sleeping || now >= hideSeekUntil)) {
                finishHideSeek()
            }

            if (hideSeekActive && !hideSeekHidden && now >= nextHideSeekAt) {
                hideSeekHidden = true
                view.visibility = View.INVISIBLE
                chooseMovementTarget()
                revealHideSeekAt = now + HIDE_SEEK_HIDE_MS
                nextHideSeekAt = now + Random.nextLong(HIDE_SEEK_MIN_GAP_MS, HIDE_SEEK_MAX_GAP_MS)
            }
            if (hideSeekActive && hideSeekHidden && now >= revealHideSeekAt) {
                updatePosition()
                view.visibility = View.VISIBLE
                hideSeekHidden = false
                revealHideSeekAt = 0L
            }

            if (wasSleeping == true && !state.sleeping) {
                behavior = CatBehavior.STRETCH
                behaviorUntil = now + 2_650L
                targetX = x
                targetY = y
                PetState.setBehavior(this@PetOverlayService, behavior)
            }

            if (behavior == CatBehavior.CHASE && (state.sleeping || now >= chaseUntil)) {
                hideChaseDot()
                behavior = if (state.sleeping) CatBehavior.NAP else CatBehavior.IDLE
                behaviorUntil = now + 1_000L
                targetX = x
                targetY = y
                PetState.setBehavior(this@PetOverlayService, behavior)
            }

            if (now >= behaviorUntil && !hideSeekActive) {
                val ritual = CatDailyRitualMemory.claimNext(
                    this@PetOverlayService, state, System.currentTimeMillis()
                )
                if (ritual != null) {
                    CatBondMemory.addDiaryEntry(
                        this@PetOverlayService, "ritual", ritual.title
                    )
                    behavior = ritual.behavior
                    behaviorUntil = now + ritual.durationMs
                    behaviorMoodOverride = ritual.mood
                    behaviorMoodOverrideUntil = behaviorUntil
                } else {
                    behaviorMoodOverride = null
                    behaviorMoodOverrideUntil = 0L
                    val canOfferPlay = !state.sleeping &&
                        state.energy >= MIN_INVITE_ENERGY &&
                        state.hunger < MAX_INVITE_HUNGER &&
                        CatDailyRhythm.currentPhase() != CatDayPhase.NIGHT &&
                        CatPersonalityMemory.shouldInviteForPlay(this@PetOverlayService)

                    behavior = if (canOfferPlay) CatBehavior.INVITE else CatBehaviorBrain.choose(state)
                    behaviorUntil = now + Random.nextLong(behavior.minDurationMs, behavior.maxDurationMs)
                    if (behavior == CatBehavior.INVITE) {
                        CatPersonalityMemory.recordPlayInvite(this@PetOverlayService)
                    }
                }
                if (behavior.moves) chooseMovementTarget() else {
                    targetX = x
                    targetY = y
                }
                PetState.setBehavior(this@PetOverlayService, behavior)
            }

            if (behavior == CatBehavior.INVITE) {
                view.mood = CatMood.CURIOUS
            } else if (behaviorMoodOverride != null && now < behaviorMoodOverrideUntil) {
                view.mood = behaviorMoodOverride!!
            } else {
                behaviorMoodOverride = null
                behaviorMoodOverrideUntil = 0L
                view.mood = state.mood
            }
            view.behavior = behavior
            view.personality = state.personality
            view.isSleeping = state.sleeping
            if (now - bondLevelCheckedAt >= 30_000L) {
                bondLevelCheckedAt = now
                bondLevelCache = CatBondMemory.levelNumber(this@PetOverlayService)
            }
            view.microPose = microBehaviorEngine.update(
                now, view.mood, behavior, state.personality, state.sleeping,
                CatInteractionContextMemory.read(this@PetOverlayService),
                bondLevelCache
            )
            CatVoiceEngine.maybeVocalize(
                this@PetOverlayService, view.mood, behavior, state.sleeping,
                state.hunger, state.energy, now
            )

            if (behavior == CatBehavior.CHASE && !state.sleeping) {
                updateChaseGame(view)
            } else if (behavior.moves && !state.sleeping) {
                if (now >= nextWanderAt && !hideSeekHidden) chooseMovementTarget()
                val dx = targetX - x
                val dy = targetY - y
                view.isWalking = (abs(dx) + abs(dy)) > dp(5).toFloat()
                val moodFactor = when (state.mood) {
                    CatMood.EXCITED -> 1.22f
                    CatMood.CURIOUS -> 1.08f
                    CatMood.BORED -> 0.78f
                    else -> 1f
                }
                val pace = behavior.speed * moodFactor * view.motionProfile.walkSpeed
                if (abs(dx) > dp(1).toFloat()) view.lookDirection = if (dx > 0f) 1f else -1f
                x += dx * pace
                y += dy * pace
                if (abs(targetX - x) < 1f) x = targetX
                if (abs(targetY - y) < 1f) y = targetY
                updatePosition()
            } else {
                view.isWalking = false
                targetX = x
                targetY = y
            }

            if (now >= nextMoodAt && !state.sleeping &&
                behavior != CatBehavior.CHASE && behavior != CatBehavior.HIDE_SEEK) {
                PetState.autonomousMood(this@PetOverlayService)
                nextMoodAt = now + Random.nextLong(12_000L, 24_000L)
            }
            if (!view.isWalking && !state.sleeping && now >= nextPlaceRecordAt) {
                val bounds = movementBounds()
                CatScreenMemory.recordVisit(
                    this@PetOverlayService, x, y, bounds.first,
                    dp(72), bounds.second
                )
                nextPlaceRecordAt = now + PLACE_RECORD_INTERVAL_MS
            }
            dotView?.invalidate()
            view.invalidate()
            handler.postDelayed(this, 33L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        wm=getSystemService(WINDOW_SERVICE) as WindowManager
        createChannel()
        val filter=IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        if (Build.VERSION.SDK_INT>=33) registerReceiver(screenReceiver,filter,Context.RECEIVER_NOT_EXPORTED)
        else { @Suppress("DEPRECATION") registerReceiver(screenReceiver,filter) }
        receiverRegistered=true

        val dashboardFilter = IntentFilter().apply {
            addAction(ACTION_DASHBOARD_VISIBLE)
            addAction(ACTION_DASHBOARD_HIDDEN)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(dashboardReceiver, dashboardFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(dashboardReceiver, dashboardFilter)
        }
        dashboardReceiverRegistered = true

        val uiPrefs = getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
        hasSavedPosition = uiPrefs.contains(KEY_CAT_X) && uiPrefs.contains(KEY_CAT_Y)
        if (hasSavedPosition) {
            x = uiPrefs.getFloat(KEY_CAT_X, dp(12).toFloat())
            y = uiPrefs.getFloat(KEY_CAT_Y, dp(150).toFloat())
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action==ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        val requestHideSeek = intent?.action == ACTION_START_HIDE_SEEK
        if (requestHideSeek) {
            getSharedPreferences(PREFS_UI, MODE_PRIVATE).edit()
                .putBoolean(KEY_PENDING_HIDE_SEEK, true).apply()
        }
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        startAsForeground()
        val uiPrefs = getSharedPreferences(PREFS_UI, MODE_PRIVATE)
        uiPrefs.edit().putBoolean(KEY_SERVICE_RUNNING, true).apply()
        if (uiPrefs.getBoolean(KEY_DASHBOARD_VISIBLE, false)) {
            hidePetOverlay()
        } else {
            addOverlay()
            startPendingHideSeekIfNeeded()
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        val open=PendingIntent.getActivity(this,10,Intent(this,MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop=PendingIntent.getService(this,11,
            Intent(this,PetOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n=Notification.Builder(this,CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cat)
            .setContentTitle("Cyber Kotek jest na ekranie")
            .setContentText("Dotknij kotka, aby go pogłaskać. Zatrzymaj w dowolnej chwili.")
            .setContentIntent(open).setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .addAction(R.drawable.ic_cat,"Zatrzymaj",stop).build()
        if (Build.VERSION.SDK_INT>=34)
            startForeground(NOTIFICATION_ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIFICATION_ID,n)
    }

    private fun addOverlay() {
        if (petView!=null) return
        val size=dp(CAT_SIZE_DP)
        val layout=WindowManager.LayoutParams(
            size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity=Gravity.TOP or Gravity.START
            val bounds = movementBounds()
            x = if (hasSavedPosition) x.toInt().coerceIn(0, bounds.first) else dp(12)
            y = if (hasSavedPosition) y.toInt().coerceIn(dp(24), bounds.second) else dp(150)
            alpha=1f; title="Cyber Kotek"
        }
        val view=CyberCatView(this).apply {
            importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_YES
            contentDescription="Cyber Kotek. Dotknij, aby pogłaskać. Przytrzymaj, aby otworzyć panel."
            onPointerMotion = { normalizedX, normalizedY ->
                lookDirection = ((normalizedX - 0.5f) * 2f).coerceIn(-1f, 1f)
                showPointerAttention(normalizedX, normalizedY)
            }
            onTouchZone = { zone ->
                behaviorMoodOverride = null
                behaviorMoodOverrideUntil = 0L
                if (hideSeekActive) finishHideSeek()
                if (behavior == CatBehavior.CHASE && zone != CatTouchZone.PAW) hideChaseDot()
                animateReaction(zone)
                when (zone) {
                    CatTouchZone.HEAD, CatTouchZone.FOREHEAD -> {
                        animatePet()
                        PetState.act(this@PetOverlayService, "pet")
                    }
                    CatTouchZone.EAR_LEFT, CatTouchZone.EAR_RIGHT -> {
                        PetState.act(this@PetOverlayService, "ear")
                        behavior = CatBehavior.OBSERVE
                    }
                    CatTouchZone.CHEEK_LEFT, CatTouchZone.CHEEK_RIGHT -> {
                        animatePet()
                        PetState.act(this@PetOverlayService, "cheek")
                    }
                    CatTouchZone.NOSE -> {
                        animatePet()
                        PetState.act(this@PetOverlayService, "boop")
                    }
                    CatTouchZone.BODY -> {
                        animatePet()
                        PetState.act(this@PetOverlayService, "tickle")
                    }
                    CatTouchZone.BACK -> PetState.act(this@PetOverlayService, "back")
                    CatTouchZone.BELLY -> PetState.act(this@PetOverlayService, "belly")
                    CatTouchZone.PAW -> startChaseGame()
                    CatTouchZone.TAIL -> {
                        animateTailFlick()
                        PetState.act(this@PetOverlayService, "tail")
                    }
                }
                if (zone != CatTouchZone.PAW) {
                    val snapshot = PetState.snapshot(this@PetOverlayService)
                    behavior = snapshot.behavior
                    PetState.setBehavior(this@PetOverlayService, behavior)
                    petView?.mood = snapshot.mood
                    behaviorUntil = SystemClock.uptimeMillis() + when (zone) {
                        CatTouchZone.EAR_LEFT, CatTouchZone.EAR_RIGHT, CatTouchZone.TAIL -> 1_250L
                        CatTouchZone.NOSE -> 1_450L
                        CatTouchZone.BODY, CatTouchZone.BELLY -> 1_900L
                        else -> 2_200L
                    }
                }
                nextMoodAt = SystemClock.uptimeMillis() + 10_000L
            }
            onDoubleTap = { startChaseGame() }
            onOpenPanel={
                startActivity(Intent(this@PetOverlayService,MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            }
            onDrag={dx,dy->moveBy(dx,dy)}
        }
        try {
            wm.addView(view,layout)
            petView=view; params=layout
            x=layout.x.toFloat(); y=layout.y.toFloat(); targetX=x; targetY=y
            hasSavedPosition = true
            saveOverlayPosition()
            nextWanderAt=SystemClock.uptimeMillis()+1_800L
            nextWorldVisitAt=SystemClock.uptimeMillis()+Random.nextLong(75_000L, 135_000L)
            nextMoodAt=SystemClock.uptimeMillis()+9_000L
            handler.removeCallbacks(frameLoop); handler.post(frameLoop)
        } catch (_: SecurityException) { stopSelf() }
        catch (_: WindowManager.BadTokenException) { stopSelf() }
    }

    private fun startPendingHideSeekIfNeeded() {
        val prefs = getSharedPreferences(PREFS_UI, MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_PENDING_HIDE_SEEK, false) || petView == null) return
        prefs.edit().putBoolean(KEY_PENDING_HIDE_SEEK, false).apply()
        startHideSeekGame()
    }

    private fun startHideSeekGame() {
        val state = PetState.snapshot(this)
        if (state.sleeping || state.energy < MIN_HIDE_SEEK_ENERGY || state.hunger >= MAX_HIDE_SEEK_HUNGER) {
            petView?.visibility = View.VISIBLE
            return
        }
        val now = SystemClock.uptimeMillis()
        hideChaseDot()
        hideSeekActive = true
        hideSeekHidden = false
        hideSeekUntil = now + HIDE_SEEK_DURATION_MS
        nextHideSeekAt = now + HIDE_SEEK_FIRST_HIDE_MS
        nextMoodAt = hideSeekUntil + 1_000L
        revealHideSeekAt = 0L
        PetState.act(this, "hide_seek")
        behavior = CatBehavior.HIDE_SEEK
        behaviorUntil = hideSeekUntil
        targetX = x
        targetY = y
        petView?.apply {
            visibility = View.VISIBLE
            mood = CatMood.CURIOUS
            behavior = CatBehavior.HIDE_SEEK
            isWalking = false
            animatePlay()
        }
        PetState.setBehavior(this, behavior)
    }

    private fun finishHideSeek() {
        hideSeekActive = false
        hideSeekHidden = false
        revealHideSeekAt = 0L
        nextHideSeekAt = 0L
        petView?.visibility = View.VISIBLE
        behavior = CatBehavior.IDLE
        behaviorUntil = SystemClock.uptimeMillis() + 900L
        targetX = x
        targetY = y
        PetState.setBehavior(this, behavior)
    }

    private fun startChaseGame() {
        behaviorMoodOverride = null
        behaviorMoodOverrideUntil = 0L
        if (hideSeekActive) finishHideSeek()
        val state = PetState.snapshot(this)
        if (state.sleeping) return
        val now = SystemClock.uptimeMillis()
        PetState.act(this, "chase")
        PetState.setMood(this, CatMood.EXCITED)
        behavior = CatBehavior.CHASE
        behaviorUntil = now + CHASE_DURATION_MS
        chaseUntil = behaviorUntil
        nextMoodAt = chaseUntil + 1_000L

        val bounds = movementBounds()
        dotX = (x + dp(CAT_SIZE_DP / 2)).coerceIn(dp(24).toFloat(), (resources.displayMetrics.widthPixels - dp(24)).toFloat())
        dotY = (y + dp(CAT_SIZE_DP / 2)).coerceIn(dp(80).toFloat(), (resources.displayMetrics.heightPixels - dp(100)).toFloat())
        ensureChaseDot()
        chooseChaseDotTarget()
        petView?.apply {
            mood = CatMood.EXCITED
            behavior = CatBehavior.CHASE
            isWalking = true
            animatePlay()
        }
        targetX = (dotX - dp(CAT_SIZE_DP / 2)).coerceIn(0f, bounds.first.toFloat())
        targetY = (dotY - dp(CAT_SIZE_DP / 2)).coerceIn(dp(24).toFloat(), bounds.second.toFloat())
        PetState.setBehavior(this, behavior)
    }

    private fun ensureChaseDot() {
        if (dotView != null || dotOverlayUnavailable) return
        val size = dp(DOT_SIZE_DP)
        val layout = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dotX.toInt()
            y = dotY.toInt()
            title = "Cyber Kotek — światełko"
        }
        val view = LightDotView(this)
        try {
            wm.addView(view, layout)
            dotView = view
            dotParams = layout
        } catch (_: SecurityException) {
            dotView = null
            dotParams = null
            dotOverlayUnavailable = true
        } catch (_: WindowManager.BadTokenException) {
            dotView = null
            dotParams = null
            dotOverlayUnavailable = true
        }
    }

    private fun chooseChaseDotTarget() {
        val metrics = resources.displayMetrics
        val minX = dp(26)
        val maxX = (metrics.widthPixels - dp(26)).coerceAtLeast(minX)
        val minY = dp(92)
        val maxY = (metrics.heightPixels - dp(112)).coerceAtLeast(minY)
        dotTargetX = Random.nextInt(minX, maxX + 1).toFloat()
        dotTargetY = Random.nextInt(minY, maxY + 1).toFloat()
    }

    private fun updateChaseGame(view: CyberCatView) {
        if (dotView == null) ensureChaseDot()
        if (dotView == null) {
            behavior = CatBehavior.PLAY
            behaviorUntil = SystemClock.uptimeMillis() + 1_800L
            return
        }

        dotX += (dotTargetX - dotX) * DOT_DRIFT_FACTOR
        dotY += (dotTargetY - dotY) * DOT_DRIFT_FACTOR
        updateChaseDotPosition()

        val bounds = movementBounds()
        targetX = (dotX - dp(CAT_SIZE_DP / 2)).coerceIn(0f, bounds.first.toFloat())
        targetY = (dotY - dp(CAT_SIZE_DP / 2)).coerceIn(dp(24).toFloat(), bounds.second.toFloat())
        val dx = targetX - x
        val dy = targetY - y
        val distance = abs(dx) + abs(dy)
        view.isWalking = distance > dp(5).toFloat()
        if (abs(dx) > dp(1).toFloat()) view.lookDirection = if (dx > 0f) 1f else -1f

        if (distance < dp(48).toFloat()) {
            view.animatePlay()
            chooseChaseDotTarget()
        }

        val personalizedPace = CHASE_CAT_PACE * view.motionProfile.walkSpeed
        x += dx * personalizedPace
        y += dy * personalizedPace
        if (abs(targetX - x) < 1f) x = targetX
        if (abs(targetY - y) < 1f) y = targetY
        updatePosition()
    }

    private fun updateChaseDotPosition() {
        val layout = dotParams ?: return
        val nx = dotX.toInt()
        val ny = dotY.toInt()
        if (layout.x == nx && layout.y == ny) return
        layout.x = nx
        layout.y = ny
        try {
            dotView?.let { wm.updateViewLayout(it, layout) }
        } catch (_: IllegalArgumentException) {
            hideChaseDot()
        }
    }

    private fun saveOverlayPosition() {
        if (!hasSavedPosition) return
        getSharedPreferences(PREFS_UI, MODE_PRIVATE).edit()
            .putFloat(KEY_CAT_X, x)
            .putFloat(KEY_CAT_Y, y)
            .apply()
    }

    private fun hidePetOverlay() {
        handler.removeCallbacks(frameLoop)
        hideChaseDot()
        saveOverlayPosition()
        petView?.let {
            try { wm.removeView(it) } catch (_: IllegalArgumentException) { }
        }
        petView = null
        params = null
    }

    private fun hideChaseDot() {
        dotView?.let {
            try { wm.removeView(it) } catch (_: IllegalArgumentException) { }
        }
        dotView = null
        dotParams = null
        chaseUntil = 0L
    }

    private fun chooseMovementTarget() {
        val bounds = movementBounds()
        val favorite = CatScreenMemory.favoriteCell(this)
        if (favorite != null && Random.nextFloat() < FAVORITE_PLACE_BIAS) {
            val cellWidth = (bounds.first + 1).toFloat() / 3f
            val safeHeight = (bounds.second - dp(72)).coerceAtLeast(1).toFloat()
            val minX = (favorite.column * cellWidth).toInt().coerceIn(0, bounds.first)
            val maxX = (((favorite.column + 1) * cellWidth).toInt() - 1).coerceIn(minX, bounds.first)
            val minY = (dp(72) + favorite.row * safeHeight / 3f).toInt()
                .coerceIn(dp(72), bounds.second)
            val maxY = (dp(72) + (favorite.row + 1) * safeHeight / 3f).toInt()
                .coerceIn(minY, bounds.second)
            targetX = Random.nextInt(minX, maxX + 1).toFloat()
            targetY = Random.nextInt(minY, maxY + 1).toFloat()
        } else {
            targetX = Random.nextInt(0, bounds.first + 1).toFloat()
            targetY = Random.nextInt(dp(72), bounds.second + 1).toFloat()
        }
        nextWanderAt = SystemClock.uptimeMillis() + Random.nextLong(2_000L, 5_500L)
    }

    private fun moveBy(dx: Float,dy: Float) {
        val layout=params ?: return
        val b=movementBounds()
        x=(x+dx).coerceIn(0f,b.first.toFloat())
        y=(y+dy).coerceIn(dp(24).toFloat(),b.second.toFloat())
        targetX=x; targetY=y
        layout.x=x.toInt(); layout.y=y.toInt()
        try { petView?.let { wm.updateViewLayout(it,layout) } }
        catch (_: IllegalArgumentException) { stopSelf() }
    }

    private fun updatePosition() {
        val layout=params ?: return
        val nx=x.toInt(); val ny=y.toInt()
        if (layout.x==nx && layout.y==ny) return
        layout.x=nx; layout.y=ny
        try { petView?.let { wm.updateViewLayout(it,layout) } }
        catch (_: IllegalArgumentException) { stopSelf() }
    }

    private fun movementBounds(): Pair<Int,Int> {
        val m=resources.displayMetrics
        return (m.widthPixels-dp(CAT_SIZE_DP)).coerceAtLeast(0) to
            (m.heightPixels-dp(CAT_SIZE_DP + 40)).coerceAtLeast(dp(80))
    }

    private fun dp(value: Int)= (value*resources.displayMetrics.density).toInt()

    private fun createChannel() {
        if (Build.VERSION.SDK_INT>=26) {
            val c=NotificationChannel(CHANNEL_ID,"Cyber Kotek",NotificationManager.IMPORTANCE_LOW)
            c.description="Status uruchomionego wirtualnego kotka"
            getSystemService(NotificationManager::class.java).createNotificationChannel(c)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (receiverRegistered) try { unregisterReceiver(screenReceiver) } catch (_: IllegalArgumentException) { }
        if (dashboardReceiverRegistered) try { unregisterReceiver(dashboardReceiver) } catch (_: IllegalArgumentException) { }
        saveOverlayPosition()
        hideChaseDot()
        petView?.let { try { wm.removeView(it) } catch (_: IllegalArgumentException) { } }
        petView=null; params=null
        getSharedPreferences(PREFS_UI, MODE_PRIVATE).edit()
            .putBoolean(KEY_SERVICE_RUNNING, false).apply()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder?=null

    companion object {
        const val ACTION_STOP="pl.catandroid.cybercat.STOP_PET"
        const val ACTION_DASHBOARD_VISIBLE="pl.catandroid.cybercat.DASHBOARD_VISIBLE"
        const val ACTION_DASHBOARD_HIDDEN="pl.catandroid.cybercat.DASHBOARD_HIDDEN"
        const val ACTION_START_HIDE_SEEK="pl.catandroid.cybercat.START_HIDE_SEEK"
        const val PREFS_UI="cyber_cat_ui"
        private const val KEY_PENDING_HIDE_SEEK="pending_hide_seek"
        const val KEY_DASHBOARD_VISIBLE="dashboard_visible"
        const val KEY_SERVICE_RUNNING="service_running"
        private const val KEY_CAT_X="cat_overlay_x"
        private const val KEY_CAT_Y="cat_overlay_y"
        private const val CAT_SIZE_DP = 196
        private const val DOT_SIZE_DP = 26
        private const val CHASE_DURATION_MS = 11_000L
        private const val HIDE_SEEK_DURATION_MS = 16_000L
        private const val HIDE_SEEK_FIRST_HIDE_MS = 1_500L
        private const val HIDE_SEEK_HIDE_MS = 620L
        private const val HIDE_SEEK_MIN_GAP_MS = 2_100L
        private const val HIDE_SEEK_MAX_GAP_MS = 3_600L
        private const val MIN_HIDE_SEEK_ENERGY = 28
        private const val MAX_HIDE_SEEK_HUNGER = 78
        private const val PLACE_RECORD_INTERVAL_MS = 18_000L
        private const val FAVORITE_PLACE_BIAS = 0.28f
        private const val DOT_DRIFT_FACTOR = 0.025f
        private const val CHASE_CAT_PACE = 0.075f
        private const val MIN_INVITE_ENERGY = 35
        private const val MAX_INVITE_HUNGER = 78
        private const val CHANNEL_ID="cyber_cat_service"
        private const val NOTIFICATION_ID=7001
    }
}
