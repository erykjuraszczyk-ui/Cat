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
    private var receiverRegistered=false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) handler.removeCallbacks(frameLoop)
            if (intent.action == Intent.ACTION_SCREEN_ON) handler.post(frameLoop)
        }
    }

    private val frameLoop = object : Runnable {
        override fun run() {
            val view=petView ?: return
            val state=PetState.snapshot(this@PetOverlayService)
            view.mood=state.mood
            view.isSleeping=state.sleeping
            val now=SystemClock.uptimeMillis()
            if (!state.sleeping) {
                if (now>=nextWanderAt) {
                    val b=movementBounds()
                    targetX=Random.nextInt(0,b.first+1).toFloat()
                    targetY=Random.nextInt(dp(72),b.second+1).toFloat()
                    val pause = when (state.mood) {
                        CatMood.EXCITED -> 2_500L
                        CatMood.CURIOUS -> 4_500L
                        CatMood.BORED -> 9_000L
                        else -> 6_000L
                    }
                    nextWanderAt=now+Random.nextLong(pause,pause+3_500L)
                }
                val dx=targetX-x
                val dy=targetY-y
                view.isWalking=(abs(dx)+abs(dy))>dp(5).toFloat()
                val pace=when (state.mood) {
                    CatMood.EXCITED -> 0.060f
                    CatMood.CURIOUS -> 0.043f
                    CatMood.BORED -> 0.024f
                    else -> 0.035f
                }
                x+=dx*pace
                y+=dy*pace
                if (abs(targetX-x)<1f) x=targetX
                if (abs(targetY-y)<1f) y=targetY
                updatePosition()
                if (now>=nextMoodAt) {
                    PetState.autonomousMood(this@PetOverlayService)
                    nextMoodAt=now+Random.nextLong(12_000L,24_000L)
                }
            } else {
                view.isWalking=false
            }
            view.invalidate()
            handler.postDelayed(this,33L)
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
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action==ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        startAsForeground()
        addOverlay()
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
        val size=dp(156)
        val layout=WindowManager.LayoutParams(
            size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity=Gravity.TOP or Gravity.START
            x=dp(12); y=dp(150); alpha=1f; title="Cyber Kotek"
        }
        val view=CyberCatView(this).apply {
            importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_YES
            contentDescription="Cyber Kotek. Dotknij, aby pogłaskać. Przytrzymaj, aby otworzyć panel."
            onPet={
                animatePet()
                PetState.act(this@PetOverlayService,"pet")
                nextMoodAt=SystemClock.uptimeMillis()+10_000L
            }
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
            nextWanderAt=SystemClock.uptimeMillis()+1_800L
            nextMoodAt=SystemClock.uptimeMillis()+9_000L
            handler.removeCallbacks(frameLoop); handler.post(frameLoop)
        } catch (_: SecurityException) { stopSelf() }
        catch (_: WindowManager.BadTokenException) { stopSelf() }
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
        return (m.widthPixels-dp(156)).coerceAtLeast(0) to
            (m.heightPixels-dp(196)).coerceAtLeast(dp(80))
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
        petView?.let { try { wm.removeView(it) } catch (_: IllegalArgumentException) { } }
        petView=null; params=null
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder?=null

    companion object {
        const val ACTION_STOP="pl.catandroid.cybercat.STOP_PET"
        private const val CHANNEL_ID="cyber_cat_service"
        private const val NOTIFICATION_ID=7001
    }
}
