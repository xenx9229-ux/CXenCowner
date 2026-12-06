package com.cxencowner.boostgame

import android.content.Intent
import android.graphics.Color
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

/** Halaman Setelan: fitur khusus Free Fire, Mobile Legends, dan VPN. */
object SettingsPage {

    fun build(a: MainActivity): View {
        val root = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        val body = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        val tabs = listOf("Free Fire", "Mobile Legends", "VPN")
        fun show(i: Int) {
            body.removeAllViews()
            body.addView(when (i) { 0 -> freeFire(a); 1 -> mobileLegends(a); else -> vpn(a) })
            Prefs.setInt(a, "settings_tab", i)
        }
        root.addView(a.chipRow(tabs, Prefs.int(a, "settings_tab", 0)) { show(it) }, lin(MATCH, WRAP, 0f, b = a.dp(4)))
        root.addView(body)
        show(Prefs.int(a, "settings_tab", 0))
        return root
    }

    // ------------------------------------------------------------------ Free Fire
    private fun freeFire(a: MainActivity): View {
        val root = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }

        root.addView(a.section("Layar"))
        val scr = a.card()
        val dpi = Prefs.int(a, "ff_dpi", 420)
        var curDpi = dpi
        scr.addView(a.sliderRow("DPI", 240, 640, dpi, "") { curDpi = it; Prefs.setInt(a, "ff_dpi", it) })
        val resList = listOf("720p", "900p", "1080p", "1440p")
        val resSize = mapOf(0 to "720x1600", 1 to "900x2000", 2 to "1080x2400", 3 to "1440x3200")
        var curRes = Prefs.int(a, "ff_res", 2)
        scr.addView(a.label("Resolusi", 13f, Theme.SOFT).apply { setPadding(0, a.dp(10), 0, a.dp(6)) })
        scr.addView(a.chipRow(resList, curRes) { curRes = it; Prefs.setInt(a, "ff_res", it) })
        scr.addView(a.label(
            "Android tidak mengizinkan aplikasi mengubah DPI/resolusi layar. Tekan Terapkan untuk menyalin perintah ADB yang bisa dijalankan dari komputer. Kembalikan dengan: adb shell wm size reset && adb shell wm density reset",
            11f, Theme.MUTED).apply { setPadding(0, a.dp(10), 0, a.dp(8)) })
        scr.addView(a.glassButton("Terapkan (salin perintah ADB)", true) {
            val cmd = "adb shell wm density $curDpi && adb shell wm size ${resSize[curRes]}"
            a.copyText("adb", cmd)
            a.toast("Disalin:\n$cmd")
        })
        root.addView(scr, lin(MATCH, WRAP))

        root.addView(a.section("Sensitivitas Headshot"))
        val sens = a.card()
        sens.addView(a.label("Atur nilai referensi, lalu salin dan samakan di Pengaturan > Sensitivitas dalam game.", 11f, Theme.MUTED)
            .apply { setPadding(0, 0, 0, a.dp(6)) })
        val groups = listOf(
            Triple("Smooth Headshot", "ff_smooth", 70),
            Triple("Drag Headshot", "ff_drag", 85),
            Triple("Filter Headshot", "ff_filter", 60)
        )
        for ((title, key, def) in groups) {
            sens.addView(a.label(title, 14f, Theme.TEXT, true).apply { setPadding(0, a.dp(10), 0, 0) })
            sens.addView(a.sliderRow("Umum", 0, 100, Prefs.int(a, "${key}_gen", def)) { Prefs.setInt(a, "${key}_gen", it) })
            sens.addView(a.sliderRow("Red dot", 0, 100, Prefs.int(a, "${key}_dot", def)) { Prefs.setInt(a, "${key}_dot", it) })
            sens.addView(a.sliderRow("Scope 2x / 4x", 0, 100, Prefs.int(a, "${key}_scope", def - 10)) { Prefs.setInt(a, "${key}_scope", it) })
        }
        sens.addView(a.glassButton("Salin nilai sensitivitas") {
            val sb = StringBuilder()
            for ((title, key, def) in groups) {
                sb.append("$title: umum ${Prefs.int(a, "${key}_gen", def)}, red dot ${Prefs.int(a, "${key}_dot", def)}, scope ${Prefs.int(a, "${key}_scope", def - 10)}\n")
            }
            a.copyText("sens", sb.toString()); a.toast("Nilai disalin")
        }, lin(MATCH, WRAP, 0f, t = a.dp(12)))
        root.addView(sens, lin(MATCH, WRAP))

        root.addView(a.section("Performa"))
        val perf = a.card()
        perf.addView(a.toggleRow("Boost FPS", "Bersihkan RAM berkala selama bermain", R.drawable.ic_fps, Tweaks.isOn(a, "tw_fps")) { on ->
            a.withOverlay({ Prefs.setBool(a, "tw_fps", false) }) { Tweaks.set(a, "tw_fps", on) }
        })
        perf.addView(a.glassButton("Boost lalu buka Free Fire", true) { a.openByPackages(listOf(GameData.PKG_FF_MAX, GameData.PKG_FF), "Free Fire") },
            lin(MATCH, WRAP, 0f, t = a.dp(10)))
        root.addView(perf, lin(MATCH, WRAP))
        return root
    }

    // ------------------------------------------------------------------ Mobile Legends
    private fun mobileLegends(a: MainActivity): View {
        val root = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }

        root.addView(a.section("Performa & Sinyal"))
        val perf = a.card()
        perf.addView(a.toggleRow("Boost Signal", "Kunci Wi-Fi latensi rendah agar ping stabil", R.drawable.ic_bolt, Tweaks.isOn(a, "tw_lag")) { on ->
            a.withOverlay({ Prefs.setBool(a, "tw_lag", false) }) { Tweaks.set(a, "tw_lag", on) }
        })
        perf.addView(a.toggleRow("RW", "Respons cepat: CPU tetap aktif & RAM dibersihkan", R.drawable.ic_settings, Tweaks.isOn(a, "tw_resp")) { on ->
            a.withOverlay({ Prefs.setBool(a, "tw_resp", false) }) { Tweaks.set(a, "tw_resp", on) }
        })
        perf.addView(a.toggleRow("Boost FPS", "Bersihkan RAM berkala selama bermain", R.drawable.ic_fps, Tweaks.isOn(a, "tw_fps")) { on ->
            a.withOverlay({ Prefs.setBool(a, "tw_fps", false) }) { Tweaks.set(a, "tw_fps", on) }
        })
        root.addView(perf, lin(MATCH, WRAP))

        root.addView(a.section("Akun"))
        val acc = a.card()
        var id = Prefs.str(a, "ml_id")
        var sv = Prefs.str(a, "ml_server")
        acc.addView(a.input("ID", id, true) { id = it; Prefs.setStr(a, "ml_id", it) }, lin(MATCH, WRAP, 0f, b = a.dp(8)))
        acc.addView(a.input("ID Server", sv, true) { sv = it; Prefs.setStr(a, "ml_server", it) }, lin(MATCH, WRAP, 0f, b = a.dp(10)))
        acc.addView(a.glassButton("Connect", true) {
            if (id.isBlank() || sv.isBlank()) a.toast("Isi ID dan ID Server dulu")
            else {
                a.copyText("ml", "$id ($sv)")
                a.toast("ID tersimpan & disalin: $id ($sv)")
                a.openByPackages(listOf(GameData.PKG_ML), "Mobile Legends")
            }
        })
        root.addView(acc, lin(MATCH, WRAP))

        root.addView(a.section("Room"))
        val room = a.card()
        var rid = Prefs.str(a, "ml_room")
        room.addView(a.input("ID Room", rid, true) { rid = it; Prefs.setStr(a, "ml_room", it) }, lin(MATCH, WRAP, 0f, b = a.dp(10)))
        room.addView(a.glassButton("Auto", true) {
            if (rid.isBlank()) a.toast("Isi ID Room dulu")
            else {
                a.copyText("room", rid)
                a.toast("ID Room disalin. Tempel di kolom room di dalam game.")
                a.openByPackages(listOf(GameData.PKG_ML), "Mobile Legends")
            }
        })
        root.addView(room, lin(MATCH, WRAP))

        root.addView(a.section("Rank"))
        val rk = a.card()
        val cur = a.label("Rank dipilih: ${Prefs.str(a, "ml_rank", "Epic V")}", 13f, Theme.ORANGE, true)
        rk.addView(cur, lin(MATCH, WRAP, 0f, b = a.dp(8)))
        val idx = GameData.ML_RANKS.indexOf(Prefs.str(a, "ml_rank", "Epic V")).coerceAtLeast(0)
        rk.addView(a.chipRow(GameData.ML_RANKS, idx) {
            Prefs.setStr(a, "ml_rank", GameData.ML_RANKS[it]); cur.text = "Rank dipilih: ${GameData.ML_RANKS[it]}"
        })
        rk.addView(a.label("Disimpan sebagai profil rank di aplikasi ini; tidak mengubah rank akun game.", 11f, Theme.MUTED).apply { setPadding(0, a.dp(8), 0, 0) })
        root.addView(rk, lin(MATCH, WRAP))
        return root
    }

    // ------------------------------------------------------------------ VPN
    private fun vpn(a: MainActivity): View {
        val root = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        val card = a.card()
        val sel = Prefs.str(a, "vpn_country")
        val status = a.label(if (sel.isEmpty()) "Negara belum dipilih" else "Negara: ${nameOf(sel)}", 14f, Theme.ORANGE, true)
        card.addView(status, lin(MATCH, WRAP, 0f, b = a.dp(6)))
        card.addView(a.label(
            "Pilih negara, lalu tekan Hubungkan. Koneksi dibuat oleh layanan VPN (WireGuard/OpenVPN/penyedia VPN) yang terpasang di HP. Aplikasi ini tidak menyediakan server VPN sendiri.",
            11f, Theme.MUTED).apply { setPadding(0, 0, 0, a.dp(8)) })
        card.addView(a.glassButton("Hubungkan", true) {
            if (Prefs.str(a, "vpn_country").isEmpty()) a.toast("Pilih negara dulu")
            else {
                a.copyText("vpn", nameOf(Prefs.str(a, "vpn_country")))
                a.toast("Membuka pengaturan VPN. Pilih server ${nameOf(Prefs.str(a, "vpn_country"))}.")
                try { a.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) } catch (e: Exception) { a.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
        })
        root.addView(card, lin(MATCH, WRAP))

        root.addView(a.section("Negara (${GameData.COUNTRIES.size})"))
        val list = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        fun render(q: String) {
            list.removeAllViews()
            val cur = Prefs.str(a, "vpn_country")
            for ((code, name) in GameData.COUNTRIES) {
                if (q.isNotBlank() && !name.contains(q, true) && !code.contains(q, true)) continue
                val row = LinearLayout(a).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = GlassDrawable(a.dpf(10f), Theme.RED, if (code == cur) 1 else 0)
                    setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(10))
                    isClickable = true
                    setOnClickListener {
                        Prefs.setStr(a, "vpn_country", code)
                        status.text = "Negara: $name"
                        render(q)
                    }
                }
                row.addView(a.label(GameData.flag(code), 22f, Color.WHITE), lin(a.dp(34), WRAP))
                row.addView(a.label(name, 14f, Theme.TEXT, true), lin(0, WRAP, 1f))
                row.addView(a.label(code, 11f, Theme.MUTED))
                list.addView(row, lin(MATCH, WRAP, 0f, b = a.dp(6)))
            }
        }
        root.addView(a.input("Cari negara", "") { render(it) }, lin(MATCH, WRAP, 0f, b = a.dp(10)))
        render("")
        root.addView(list)
        return root
    }

    private fun nameOf(code: String) = GameData.COUNTRIES.firstOrNull { it.first == code }?.second ?: code
}
