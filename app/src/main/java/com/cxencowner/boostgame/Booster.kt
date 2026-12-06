package com.cxencowner.boostgame

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper

/** Membersihkan proses latar belakang agar RAM lebih lega sebelum main game. */
object Booster {

    private fun available(am: ActivityManager): Long {
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return mi.availMem
    }

    /**
     * Menghentikan proses latar belakang semua aplikasi launcher kecuali aplikasi ini
     * dan [keepPkg]. [onDone] dipanggil di main thread dengan perkiraan RAM yang dibebaskan (byte).
     */
    fun boost(ctx: Context, keepPkg: String?, onDone: (Long) -> Unit) {
        val app = ctx.applicationContext
        Thread {
            val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val before = available(am)
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            app.packageManager.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.packageName }
                .distinct()
                .filter { it != app.packageName && it != keepPkg }
                .forEach {
                    try {
                        am.killBackgroundProcesses(it)
                    } catch (e: Exception) {
                    }
                }
            try {
                Thread.sleep(500)
            } catch (e: InterruptedException) {
            }
            val freed = (available(am) - before).coerceAtLeast(0)
            Handler(Looper.getMainLooper()).post { onDone(freed) }
        }.start()
    }
}
