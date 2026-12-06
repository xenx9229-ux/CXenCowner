package com.cxencowner.boostgame

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout

/** Halaman "Game-Labs": panel game, crosshair, DNS & anti iklan. */
object LabsPage {

    fun build(a: MainActivity): View {
        val root = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }

        // ---------------- Panel game
        root.addView(a.section("Panel Game"))
        val panel = a.card()
        panel.addView(a.toggleRow("Tombol Panel Melayang", "Lingkaran di layar; ketuk untuk buka panel. Geser dari tepi atas ke bawah untuk drawer kiri & kanan.",
            R.drawable.ic_panel, Prefs.bool(a, Prefs.PANEL_ON)) { on ->
            a.withOverlay({ Prefs.setBool(a, Prefs.PANEL_ON, false); OverlayService.sync(a) }) {
                Prefs.setBool(a, Prefs.PANEL_ON, on); OverlayService.sync(a)
            }
        })
        for (t in Tweaks.ALL) {
            panel.addView(a.toggleRow(t.title, t.desc, t.icon, Tweaks.isOn(a, t.key)) { on ->
                a.withOverlay({ Prefs.setBool(a, t.key, false) }) { Tweaks.set(a, t.key, on) }
            })
        }
        root.addView(panel, lin(MATCH, WRAP))

        // ---------------- Crosshair
        root.addView(a.section("Crosshair"))
        val ch = a.card()
        ch.addView(a.toggleRow("Tampilkan Crosshair", "Titik bidik di tengah layar, tidak menghalangi sentuhan",
            R.drawable.ic_crosshair, Prefs.bool(a, Prefs.CH_ON)) { on ->
            a.withOverlay({ Prefs.setBool(a, Prefs.CH_ON, false) }) { Prefs.setBool(a, Prefs.CH_ON, on); OverlayService.sync(a) }
        })

        // pratinjau langsung
        val preview = FrameLayout(a).apply {
            background = GlassDrawable(a.dpf(14f), Theme.CYAN, 2)
        }
        val pv = CrosshairView(a)
        preview.addView(pv, FrameLayout.LayoutParams(MATCH, MATCH))
        ch.addView(preview, lin(MATCH, a.dp(130), 0f, t = a.dp(8), b = a.dp(6)))

        fun changed() { pv.invalidate(); if (Prefs.bool(a, Prefs.CH_ON)) OverlayService.sync(a) }

        ch.addView(a.label("Gaya", 13f, Theme.SOFT).apply { setPadding(0, a.dp(6), 0, a.dp(6)) })
        ch.addView(a.chipRow(CrosshairView.STYLES, Prefs.int(a, Prefs.CH_STYLE, 1)) { Prefs.setInt(a, Prefs.CH_STYLE, it); changed() })
        ch.addView(a.sliderRow("Ukuran", 4, 60, Prefs.int(a, Prefs.CH_SIZE, 14), " dp") { Prefs.setInt(a, Prefs.CH_SIZE, it); changed() })
        ch.addView(a.sliderRow("Ketebalan", 1, 8, Prefs.int(a, Prefs.CH_THICK, 2), " dp") { Prefs.setInt(a, Prefs.CH_THICK, it); changed() })
        ch.addView(a.sliderRow("Celah tengah", 0, 20, Prefs.int(a, Prefs.CH_GAP, 4), " dp") { Prefs.setInt(a, Prefs.CH_GAP, it); changed() })
        ch.addView(a.sliderRow("Transparansi", 10, 100, Prefs.int(a, Prefs.CH_OPACITY, 100), " %") { Prefs.setInt(a, Prefs.CH_OPACITY, it); changed() })
        ch.addView(a.sliderRow("Posisi horizontal", -100, 100, Prefs.int(a, Prefs.CH_X, 0), "") { Prefs.setInt(a, Prefs.CH_X, it); changed() })
        ch.addView(a.sliderRow("Posisi vertikal", -100, 100, Prefs.int(a, Prefs.CH_Y, 0), "") { Prefs.setInt(a, Prefs.CH_Y, it); changed() })

        ch.addView(a.label("Warna", 13f, Theme.SOFT).apply { setPadding(0, a.dp(10), 0, a.dp(6)) })
        val colors = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL }
        val swatches = ArrayList<View>()
        fun paintSwatches() {
            val cur = Prefs.int(a, Prefs.CH_COLOR, CrosshairView.COLORS[0])
            swatches.forEachIndexed { i, v ->
                v.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(CrosshairView.COLORS[i])
                    setStroke(a.dp(if (CrosshairView.COLORS[i] == cur) 3 else 1), if (CrosshairView.COLORS[i] == cur) Color.WHITE else Color.argb(90, 255, 255, 255))
                }
            }
        }
        CrosshairView.COLORS.forEachIndexed { i, col ->
            val v = View(a).apply {
                setOnClickListener { Prefs.setInt(a, Prefs.CH_COLOR, col); paintSwatches(); changed() }
            }
            swatches.add(v)
            colors.addView(v, lin(a.dp(34), a.dp(34), 0f, r = a.dp(10)))
        }
        paintSwatches()
        ch.addView(colors)
        ch.addView(a.toggleRow("Titik tengah", null, null, Prefs.bool(a, Prefs.CH_DOT)) { Prefs.setBool(a, Prefs.CH_DOT, it); changed() })
        ch.addView(a.toggleRow("Outline hitam", "Agar tetap terlihat di latar terang", null, Prefs.bool(a, Prefs.CH_OUTLINE, true)) { Prefs.setBool(a, Prefs.CH_OUTLINE, it); changed() })
        root.addView(ch, lin(MATCH, WRAP))

        // ---------------- Anti iklan & DNS
        root.addView(a.section("Anti Iklan & DNS"))
        val dns = a.card()
        val status = a.label("DNS aktif: ${DnsManager.current(a)}", 12f, Theme.ORANGE, true)
        lateinit var adsToggle: GlassToggle
        val adsRow = a.toggleRow("Anti Iklan", "Blokir iklan & pelacak lewat DNS AdGuard (berlaku ke semua aplikasi)", R.drawable.ic_shield,
            DnsManager.adsBlockOn(a)) { on ->
            if (!DnsManager.setAdsBlock(a, on)) {
                adsToggle.set(false, true)
                fallback(a, "dns.adguard-dns.com")
            } else status.text = "DNS aktif: ${DnsManager.current(a)}"
        }
        adsToggle = adsRow.getChildAt(adsRow.childCount - 1) as GlassToggle
        dns.addView(adsRow)
        dns.addView(status, lin(MATCH, WRAP, 0f, t = a.dp(4), b = a.dp(8)))
        for (p in DnsManager.PRESETS) {
            val row = LinearLayout(a).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = GlassDrawable(a.dpf(12f), Theme.RED, 0)
                setPadding(a.dp(14), a.dp(11), a.dp(14), a.dp(11))
                isClickable = true
                setOnClickListener {
                    if (DnsManager.apply(a, p.host)) { status.text = "DNS aktif: ${DnsManager.current(a)}"; a.toast("DNS ${p.name} diterapkan") }
                    else fallback(a, p.host)
                }
            }
            val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
            col.addView(a.label(p.name, 14f, Theme.TEXT, true))
            col.addView(a.label("${p.host} • ${p.note}", 11f, Theme.MUTED))
            row.addView(col, lin(0, WRAP, 1f))
            row.addView(a.icon(R.drawable.ic_globe, 20, Theme.ORANGE))
            dns.addView(row, lin(MATCH, WRAP, 0f, t = a.dp(8)))
        }
        dns.addView(a.glassButton("Matikan DNS Pribadi") {
            if (DnsManager.disable(a)) { status.text = "DNS aktif: ${DnsManager.current(a)}"; adsToggle.set(false, true) }
            else fallback(a, "")
        }, lin(MATCH, WRAP, 0f, t = a.dp(12)))
        root.addView(dns, lin(MATCH, WRAP))
        return root
    }

    /** Dipakai bila izin WRITE_SECURE_SETTINGS belum ada. */
    private fun fallback(a: MainActivity, host: String) {
        if (host.isNotEmpty()) a.copyText("DNS", host)
        AlertDialog.Builder(a)
            .setTitle("Perlu izin sekali saja")
            .setMessage(
                (if (host.isNotEmpty()) "Nama host \"$host\" sudah disalin.\n\n" else "") +
                    "Android hanya mengizinkan aplikasi mengubah DNS jika diberi izin lewat ADB (sekali saja):\n\n${DnsManager.ADB_CMD}\n\n" +
                    "Atau atur manual: Pengaturan > Jaringan > DNS pribadi > Nama host penyedia DNS, lalu tempel."
            )
            .setPositiveButton("Salin perintah ADB") { _, _ -> a.copyText("adb", DnsManager.ADB_CMD); a.toast("Perintah disalin") }
            .setNeutralButton("Buka pengaturan") { _, _ ->
                try { a.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) } catch (e: Exception) { a.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
            .setNegativeButton("Tutup", null)
            .show()
    }
}
