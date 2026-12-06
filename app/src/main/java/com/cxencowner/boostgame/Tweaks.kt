package com.cxencowner.boostgame

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager

/** Definisi empat fitur panel: BOOST FPS, ANTI LAG, NO GLITCH, RESPONSIVE. */
object Tweaks {
    class Def(val key: String, val title: String, val desc: String, val icon: Int)

    val ALL = listOf(
        Def("tw_fps", "BOOST FPS", "Bersihkan RAM berkala agar frame stabil", R.drawable.ic_fps),
        Def("tw_lag", "ANTI LAG", "Kunci Wi-Fi mode latensi rendah", R.drawable.ic_bolt),
        Def("tw_glitch", "NO GLITCH", "Layar tetap menyala & CPU tidak tidur", R.drawable.ic_shield),
        Def("tw_resp", "RESPONSIVE", "Prioritas sistem untuk sesi game", R.drawable.ic_settings)
    )

    fun isOn(c: Context, key: String) = Prefs.bool(c, key)
    fun set(c: Context, key: String, on: Boolean) {
        Prefs.setBool(c, key, on)
        OverlayService.sync(c)
    }
}

/** Menjalankan efek nyata dari tiap fitur selama OverlayService hidup. */
class TweakEngine(private val ctx: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var wifiLock: WifiManager.WifiLock? = null
    private var cpuLock: PowerManager.WakeLock? = null
    private var screenLock: PowerManager.WakeLock? = null

    private val cleaner = object : Runnable {
        override fun run() {
            Booster.boost(ctx, null) { }
            handler.postDelayed(this, 60_000)
        }
    }
    private var cleaning = false

    @Suppress("DEPRECATION")
    fun apply() {
        // BOOST FPS: bersihkan RAM tiap 60 detik
        val fps = Tweaks.isOn(ctx, "tw_fps") || Tweaks.isOn(ctx, "tw_resp")
        if (fps && !cleaning) {
            cleaning = true
            handler.post(cleaner)
        } else if (!fps && cleaning) {
            cleaning = false
            handler.removeCallbacks(cleaner)
        }

        // ANTI LAG: Wi-Fi low latency / high perf
        try {
            val want = Tweaks.isOn(ctx, "tw_lag")
            if (want && wifiLock == null) {
                val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                val mode = if (Build.VERSION.SDK_INT >= 29) WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                else WifiManager.WIFI_MODE_FULL_HIGH_PERF
                wifiLock = wm.createWifiLock(mode, "boostgame:lag").apply { acquire() }
            } else if (!want) {
                wifiLock?.let { if (it.isHeld) it.release() }
                wifiLock = null
            }
        } catch (e: Exception) {
        }

        // NO GLITCH / RESPONSIVE: CPU & layar tetap aktif
        try {
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
            val cpuWant = Tweaks.isOn(ctx, "tw_glitch") || Tweaks.isOn(ctx, "tw_resp")
            if (cpuWant && cpuLock == null) {
                cpuLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "boostgame:cpu").apply { acquire() }
            } else if (!cpuWant) {
                cpuLock?.let { if (it.isHeld) it.release() }
                cpuLock = null
            }
            val scrWant = Tweaks.isOn(ctx, "tw_glitch")
            if (scrWant && screenLock == null) {
                screenLock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE, "boostgame:screen")
                    .apply { acquire() }
            } else if (!scrWant) {
                screenLock?.let { if (it.isHeld) it.release() }
                screenLock = null
            }
        } catch (e: Exception) {
        }
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        cleaning = false
        try { wifiLock?.let { if (it.isHeld) it.release() } } catch (e: Exception) {}
        try { cpuLock?.let { if (it.isHeld) it.release() } } catch (e: Exception) {}
        try { screenLock?.let { if (it.isHeld) it.release() } } catch (e: Exception) {}
        wifiLock = null; cpuLock = null; screenLock = null
    }
}
