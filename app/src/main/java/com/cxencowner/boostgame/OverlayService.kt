package com.cxencowner.boostgame

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import kotlin.math.abs

/**
 * Monitor sesi: panel kecil melayang (bisa digeser) di atas aplikasi/game lain.
 * Ketuk kotak ikon plus-segitiga untuk membuka/menutup, ikon X untuk mematikan.
 */
class OverlayService : Service() {

    companion object {
        @Volatile
        var running = false
        const val ACTION_STOP = "com.cxencowner.boostgame.STOP"
        private const val CHANNEL = "monitor_session"
        private const val NOTIF_ID = 1001

        private val GREEN = Color.rgb(0, 230, 118)
        private val AMBER = Color.rgb(255, 193, 7)
        private val RED = Color.rgb(255, 82, 82)
        private val GREY = Color.rgb(160, 168, 184)
    }

    private lateinit var wm: WindowManager
    private lateinit var stats: SystemStats
    private lateinit var params: WindowManager.LayoutParams
    private var root: View? = null
    private var body: View? = null
    private var slop = 8
    private val handler = Handler(Looper.getMainLooper())
    private val valueViews = ArrayList<TextView>()
    private var frames = 0
    private var lastTick = 0L

    private val icons = intArrayOf(
        R.drawable.ic_cpu, R.drawable.ic_gpu, R.drawable.ic_ram,
        R.drawable.ic_battery, R.drawable.ic_temp, R.drawable.ic_fps
    )
    private val accents = intArrayOf(
        Color.rgb(0, 229, 255), Color.rgb(124, 77, 255), Color.rgb(255, 171, 64),
        Color.rgb(105, 240, 174), Color.rgb(255, 112, 67), Color.rgb(255, 255, 255)
    )

    override fun onBind(intent: Intent?): IBinder? = null

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            frames++
            if (running) Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            val elapsed = (now - lastTick).coerceAtLeast(1)
            val fps = (frames * 1000L / elapsed).toInt()
            frames = 0
            lastTick = now

            val cpu = stats.cpuPercent()
            val gpu = stats.gpuPercent()
            val ram = stats.ramPercent()
            val (level, temp) = stats.battery()

            show(0, cpu?.let { "$it%" } ?: "N/A", loadColor(cpu))
            show(1, gpu?.let { "$it%" } ?: "N/A", loadColor(gpu))
            show(2, "$ram%", loadColor(ram))
            show(3, "$level%", batteryColor(level))
            show(4, temp?.let { String.format(Locale.US, "%.1f°", it) } ?: "N/A", tempColor(temp))
            show(5, "$fps", fpsColor(fps))

            handler.postDelayed(this, 1000)
        }
    }

    // --------------------------------------------------------- lifecycle
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        if (intent?.action == ACTION_STOP) {
            stopMonitor()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (root == null) {
            stats = SystemStats(this)
            buildOverlay()
            running = true
            lastTick = SystemClock.elapsedRealtime()
            frames = 0
            Choreographer.getInstance().postFrameCallback(frameCallback)
            handler.post(tick)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        try {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
        } catch (e: Exception) {
        }
        root?.let {
            try {
                wm.removeView(it)
            } catch (e: Exception) {
            }
        }
        root = null
        super.onDestroy()
    }

    private fun stopMonitor() {
        GameStore.setMonitorOn(this, false)
        stopSelf()
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Monitor Sesi", NotificationManager.IMPORTANCE_LOW)
        )
        val stopPi = PendingIntent.getService(
            this, 0,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val openPi = PendingIntent.getActivity(
            this, 1, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_rocket)
            .setContentTitle("Boost Game")
            .setContentText("Monitor sesi aktif")
            .setContentIntent(openPi)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_close), "Matikan", stopPi
                ).build()
            )
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    // ------------------------------------------------------------- UI
    private fun buildOverlay() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        slop = ViewConfiguration.get(this).scaledTouchSlop
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val wrap = ViewGroup.LayoutParams.WRAP_CONTENT

        // Persegi panjang kecil
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = GradientDrawable().apply {
                setColor(Color.argb(215, 14, 17, 23))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.argb(130, 0, 229, 255))
            }
        }

        // Persegi ikon plus dengan segitiga di ujung-ujungnya (gagang geser / buka-tutup)
        val handle = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.rgb(38, 50, 72))
                cornerRadius = dp(6).toFloat()
            }
        }
        val move = ImageView(this).apply {
            setImageResource(R.drawable.ic_move)
            setColorFilter(Color.WHITE)
        }
        handle.addView(move, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
        panel.addView(handle, LinearLayout.LayoutParams(dp(32), dp(32)))
        handle.setOnTouchListener(DragTouch { toggle() })

        // Baris data: CPU, GPU, RAM, baterai, suhu baterai, FPS
        val bodyLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (i in icons.indices) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), dp(5), dp(2), 0)
            }
            val iv = ImageView(this).apply {
                setImageResource(icons[i])
                setColorFilter(accents[i])
            }
            row.addView(iv, LinearLayout.LayoutParams(dp(16), dp(16)))
            val tv = TextView(this).apply {
                text = "--"
                textSize = 11f
                setTextColor(GREY)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                minWidth = dp(40)
                setPadding(dp(5), 0, 0, 0)
            }
            row.addView(tv, wrap, wrap)
            valueViews.add(tv)
            bodyLayout.addView(row)
        }
        val close = ImageView(this).apply {
            setImageResource(R.drawable.ic_close)
            setColorFilter(GREY)
            setPadding(dp(3), dp(3), dp(3), dp(3))
            setOnClickListener { stopMonitor() }
        }
        bodyLayout.addView(close, LinearLayout.LayoutParams(dp(26), dp(26)).apply {
            topMargin = dp(6)
            gravity = Gravity.CENTER_HORIZONTAL
        })
        bodyLayout.setOnTouchListener(DragTouch(null))
        panel.addView(bodyLayout, wrap, wrap)

        params = WindowManager.LayoutParams(
            wrap, wrap,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(6)
            y = dp(90)
        }
        wm.addView(panel, params)
        root = panel
        body = bodyLayout
    }

    private fun toggle() {
        val b = body ?: return
        b.visibility = if (b.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun show(i: Int, s: String, color: Int) {
        if (i < valueViews.size) {
            valueViews[i].text = s
            valueViews[i].setTextColor(color)
        }
    }

    private fun loadColor(p: Int?): Int = when {
        p == null -> GREY
        p >= 85 -> RED
        p >= 60 -> AMBER
        else -> GREEN
    }

    private fun batteryColor(p: Int): Int = when {
        p <= 15 -> RED
        p <= 30 -> AMBER
        else -> GREEN
    }

    private fun tempColor(t: Float?): Int = when {
        t == null -> GREY
        t >= 43f -> RED
        t >= 38f -> AMBER
        else -> GREEN
    }

    private fun fpsColor(f: Int): Int = when {
        f >= 55 -> GREEN
        f >= 30 -> AMBER
        else -> RED
    }

    /** Geser panel dengan jari; ketukan singkat memanggil [onTap]. */
    private inner class DragTouch(private val onTap: (() -> Unit)?) : View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var touchX = 0f
        private var touchY = 0f
        private var moved = false

        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = e.rawX
                    touchY = e.rawY
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - touchX).toInt()
                    val dy = (e.rawY - touchY).toInt()
                    if (!moved && (abs(dx) > slop || abs(dy) > slop)) moved = true
                    if (moved) {
                        params.x = startX + dx
                        params.y = startY + dy
                        root?.let { wm.updateViewLayout(it, params) }
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onTap?.invoke()
                }
            }
            return true
        }
    }
}
