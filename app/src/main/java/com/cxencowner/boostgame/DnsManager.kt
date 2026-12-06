package com.cxencowner.boostgame

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * DNS pribadi (Private DNS / DNS-over-TLS) dan Anti Iklan berbasis DNS.
 * Mengubah Private DNS butuh izin WRITE_SECURE_SETTINGS, yang hanya bisa diberikan lewat ADB:
 *   adb shell pm grant com.cxencowner.boostgame android.permission.WRITE_SECURE_SETTINGS
 * Tanpa izin itu, aplikasi menyalin nama host dan membuka pengaturan agar bisa ditempel manual.
 */
object DnsManager {
    class Preset(val name: String, val host: String, val note: String)

    val PRESETS = listOf(
        Preset("Google", "dns.google", "Cepat & stabil"),
        Preset("Cloudflare", "one.one.one.one", "Latensi rendah"),
        Preset("Quad9", "dns.quad9.net", "Blokir situs berbahaya"),
        Preset("AdGuard (Anti Iklan)", "dns.adguard-dns.com", "Blokir iklan & pelacak"),
        Preset("AdGuard Family", "family.adguard-dns.com", "Anti iklan + konten dewasa"),
        Preset("NextDNS", "dns.nextdns.io", "Anti iklan, bisa diatur")
    )

    const val ADB_CMD = "adb shell pm grant com.cxencowner.boostgame android.permission.WRITE_SECURE_SETTINGS"
    private const val ADS_HOST = "dns.adguard-dns.com"

    fun canWrite(c: Context): Boolean =
        c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED

    /** Mengembalikan true jika berhasil diterapkan langsung. */
    fun apply(c: Context, host: String): Boolean {
        if (!canWrite(c)) return false
        return try {
            Settings.Global.putString(c.contentResolver, "private_dns_specifier", host)
            Settings.Global.putString(c.contentResolver, "private_dns_mode", "hostname")
            Prefs.setStr(c, "dns_host", host)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun disable(c: Context): Boolean {
        if (!canWrite(c)) return false
        return try {
            Settings.Global.putString(c.contentResolver, "private_dns_mode", "opportunistic")
            Prefs.setStr(c, "dns_host", "")
            true
        } catch (e: Exception) {
            false
        }
    }

    /** DNS yang sedang aktif di sistem, atau teks pengganti. */
    fun current(c: Context): String {
        val mode = Settings.Global.getString(c.contentResolver, "private_dns_mode") ?: "opportunistic"
        return when (mode) {
            "hostname" -> Settings.Global.getString(c.contentResolver, "private_dns_specifier") ?: "-"
            "off" -> "Mati"
            else -> "Otomatis"
        }
    }

    fun adsBlockOn(c: Context): Boolean = current(c) == ADS_HOST

    fun setAdsBlock(c: Context, on: Boolean): Boolean = if (on) apply(c, ADS_HOST) else disable(c)
}
