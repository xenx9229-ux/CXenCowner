package com.cxencowner.boostgame

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.io.File

/**
 * Membaca statistik perangkat. Nilai yang tidak bisa dibaca di HP tertentu
 * mengembalikan null (ditampilkan sebagai "N/A").
 */
class SystemStats(private val ctx: Context) {

    private val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private var lastTotal = 0L
    private var lastIdle = 0L

    private fun readText(path: String): String? = try {
        File(path).readText().trim()
    } catch (e: Exception) {
        null
    }

    private fun firstInt(s: String): Int? =
        Regex("\\d+").find(s)?.value?.toIntOrNull()

    // ---------------------------------------------------------------- CPU
    fun cpuPercent(): Int? {
        // Cara 1: /proc/stat (diblokir di Android 8+ pada kebanyakan HP)
        try {
            val line = File("/proc/stat").bufferedReader().use { it.readLine() }
            if (line != null) {
                val p = line.trim().split(Regex("\\s+"))
                if (p.size >= 8 && p[0] == "cpu") {
                    val v = p.drop(1).map { it.toLong() }
                    val idle = v[3] + v[4]
                    val total = v.take(8).sum()
                    val dTotal = total - lastTotal
                    val dIdle = idle - lastIdle
                    val first = lastTotal == 0L
                    lastTotal = total
                    lastIdle = idle
                    if (!first && dTotal > 0) {
                        return ((dTotal - dIdle) * 100 / dTotal).toInt().coerceIn(0, 100)
                    }
                }
            }
        } catch (e: Exception) {
        }
        // Cara 2: perkiraan dari rasio frekuensi CPU saat ini terhadap maksimum
        return cpuFromFreq()
    }

    private fun cpuFromFreq(): Int? {
        val n = Runtime.getRuntime().availableProcessors()
        var sum = 0.0
        var cnt = 0
        for (i in 0 until n) {
            val base = "/sys/devices/system/cpu/cpu$i/cpufreq/"
            val cur = readText(base + "scaling_cur_freq")?.toLongOrNull() ?: continue
            val max = (readText(base + "cpuinfo_max_freq") ?: readText(base + "scaling_max_freq"))
                ?.toLongOrNull() ?: continue
            if (max > 0) {
                sum += cur.toDouble() / max
                cnt++
            }
        }
        return if (cnt > 0) (sum / cnt * 100).toInt().coerceIn(0, 100) else null
    }

    // ---------------------------------------------------------------- GPU
    fun gpuPercent(): Int? {
        // Qualcomm Adreno
        readText("/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage")?.let { s ->
            firstInt(s)?.let { return it.coerceIn(0, 100) }
        }
        readText("/sys/class/kgsl/kgsl-3d0/gpubusy")?.let { s ->
            val p = s.split(Regex("\\s+"))
            if (p.size >= 2) {
                val b = p[0].toLongOrNull()
                val t = p[1].toLongOrNull()
                if (b != null && t != null && t > 0) return (b * 100 / t).toInt().coerceIn(0, 100)
            }
        }
        // Mali / MediaTek / lainnya
        val paths = listOf(
            "/sys/kernel/gpu/gpu_busy",
            "/sys/devices/platform/mali.0/utilization",
            "/sys/class/misc/mali0/device/utilization",
            "/sys/kernel/ged/hal/gpu_utilization"
        )
        for (path in paths) {
            readText(path)?.let { s -> firstInt(s)?.let { return it.coerceIn(0, 100) } }
        }
        // Perkiraan dari rasio frekuensi GPU
        val cur = readText("/sys/class/kgsl/kgsl-3d0/gpuclk")?.toLongOrNull()
        val max = readText("/sys/class/kgsl/kgsl-3d0/max_gpuclk")?.toLongOrNull()
        if (cur != null && max != null && max > 0) return (cur * 100 / max).toInt().coerceIn(0, 100)
        try {
            File("/sys/class/devfreq").listFiles()?.forEach { d ->
                val n = d.name.lowercase()
                if (n.contains("gpu") || n.contains("mali") || n.contains("kgsl")) {
                    val c = readText(d.path + "/cur_freq")?.toLongOrNull()
                    val m = readText(d.path + "/max_freq")?.toLongOrNull()
                    if (c != null && m != null && m > 0) return (c * 100 / m).toInt().coerceIn(0, 100)
                }
            }
        } catch (e: Exception) {
        }
        return null
    }

    // ---------------------------------------------------------------- RAM
    fun ramPercent(): Int {
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        if (mi.totalMem <= 0) return 0
        return ((mi.totalMem - mi.availMem) * 100 / mi.totalMem).toInt().coerceIn(0, 100)
    }

    // ------------------------------------------------------------ Baterai
    /** Mengembalikan (level %, suhu °C atau null). */
    fun battery(): Pair<Int, Float?> {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return Pair(0, null)
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val temp = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
        return Pair(pct, if (temp == Int.MIN_VALUE) null else temp / 10f)
    }
}
