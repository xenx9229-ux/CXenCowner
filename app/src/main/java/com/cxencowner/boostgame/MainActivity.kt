package com.cxencowner.boostgame

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val bg = Color.parseColor("#0E1117")
    private val cardColor = Color.parseColor("#161B26")
    private val cyan = Color.parseColor("#00E5FF")
    private val muted = Color.parseColor("#8B93A7")
    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private lateinit var gameList: LinearLayout
    private lateinit var monitorSwitch: Switch
    private var ignoreSwitch = false
    private var pendingEnable = false

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, r: Int = 16) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(r).toFloat()
    }

    private fun tv(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun pill(label: String, bgColor: Int, fg: Int, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(fg)
        setTypeface(typeface, Typeface.BOLD)
        background = rounded(bgColor, 24)
        setPadding(dp(18), 0, dp(18), 0)
        setOnClickListener { onClick() }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        buildUi()
    }

    private fun buildUi() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }

        // ---- Beranda: logo vektor + nama CXenCowner + ikon roket + "Game Space"
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(ImageView(this).apply { setImageResource(R.drawable.ic_logo) },
            LinearLayout.LayoutParams(dp(64), dp(64)))
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        titleCol.addView(tv("CXenCowner", 26f, Color.WHITE, true))
        val sub = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        sub.addView(ImageView(this).apply { setImageResource(R.drawable.ic_rocket) },
            LinearLayout.LayoutParams(dp(20), dp(20)))
        sub.addView(tv("Game Space", 15f, cyan, true).apply { setPadding(dp(6), 0, 0, 0) })
        titleCol.addView(sub)
        header.addView(titleCol)
        content.addView(header)

        // ---- Kartu Monitor Sesi
        val monCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(cardColor)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val monText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        monText.addView(tv("Monitor Sesi", 17f, Color.WHITE, true))
        monText.addView(tv("CPU • GPU • RAM • Baterai • Suhu • FPS melayang di atas game", 12f, muted))
        monCard.addView(monText, LinearLayout.LayoutParams(0, WRAP, 1f))
        monitorSwitch = Switch(this)
        monCard.addView(monitorSwitch)
        monitorSwitch.setOnCheckedChangeListener { _, on ->
            if (!ignoreSwitch) {
                if (on) enableMonitor() else disableMonitor()
            }
        }
        content.addView(monCard, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(24) })

        // ---- Kartu Boost
        val boostCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(cardColor)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        boostCard.addView(ImageView(this).apply { setImageResource(R.drawable.ic_rocket) },
            LinearLayout.LayoutParams(dp(34), dp(34)))
        val boostText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, dp(8), 0)
        }
        boostText.addView(tv("Boost RAM", 17f, Color.WHITE, true))
        boostText.addView(tv("Tutup proses latar belakang", 12f, muted))
        boostCard.addView(boostText, LinearLayout.LayoutParams(0, WRAP, 1f))
        boostCard.addView(pill("BOOST", cyan, bg) {
            Booster.boost(this, null) { freed ->
                toast("Boost selesai • RAM bebas ± ${freed / (1024 * 1024)} MB")
            }
        }, LinearLayout.LayoutParams(WRAP, dp(40)))
        content.addView(boostCard, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) })

        // ---- Judul daftar game + tombol Tambah Game
        val gamesHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        gamesHeader.addView(tv("Game Saya", 18f, Color.WHITE, true), LinearLayout.LayoutParams(0, WRAP, 1f))
        gamesHeader.addView(pill("+ Tambah Game", Color.parseColor("#7C4DFF"), Color.WHITE) {
            startActivity(Intent(this, GamePickerActivity::class.java))
        }, LinearLayout.LayoutParams(WRAP, dp(40)))
        content.addView(gamesHeader, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(28) })

        gameList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(gameList, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4) })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
            addView(content)
        })
    }

    override fun onResume() {
        super.onResume()
        val canDraw = Settings.canDrawOverlays(this)
        if (pendingEnable && canDraw) {
            pendingEnable = false
            setSwitch(true)
            enableMonitor()
        } else if (GameStore.isMonitorOn(this) && canDraw) {
            setSwitch(true)
            if (!OverlayService.running) {
                startForegroundService(Intent(this, OverlayService::class.java))
            }
        } else {
            setSwitch(false)
        }
        renderGames()
    }

    private fun setSwitch(v: Boolean) {
        ignoreSwitch = true
        monitorSwitch.isChecked = v
        ignoreSwitch = false
    }

    private fun enableMonitor() {
        if (!Settings.canDrawOverlays(this)) {
            pendingEnable = true
            setSwitch(false)
            toast("Izinkan \"Tampil di atas aplikasi lain\" untuk Boost Game, lalu kembali ke sini")
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
            return
        }
        GameStore.setMonitorOn(this, true)
        startForegroundService(Intent(this, OverlayService::class.java))
    }

    private fun disableMonitor() {
        GameStore.setMonitorOn(this, false)
        stopService(Intent(this, OverlayService::class.java))
    }

    private fun renderGames() {
        gameList.removeAllViews()
        val pm = packageManager
        var shown = 0
        for (pkg in GameStore.games(this)) {
            val info = try {
                pm.getApplicationInfo(pkg, 0)
            } catch (e: PackageManager.NameNotFoundException) {
                GameStore.remove(this, pkg)
                continue
            }
            val label = pm.getApplicationLabel(info).toString()
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(cardColor)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                isClickable = true
                setOnClickListener { launchGame(pkg) }
            }
            row.addView(ImageView(this).apply { setImageDrawable(pm.getApplicationIcon(info)) },
                LinearLayout.LayoutParams(dp(46), dp(46)))
            row.addView(tv(label, 16f, Color.WHITE, true).apply {
                setPadding(dp(12), 0, dp(8), 0)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(0, WRAP, 1f))
            row.addView(pill("MAIN", cyan, bg) { launchGame(pkg) },
                LinearLayout.LayoutParams(WRAP, dp(38)))
            row.addView(ImageView(this).apply {
                setImageResource(R.drawable.ic_close)
                setColorFilter(muted)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setOnClickListener { confirmRemove(pkg, label) }
            }, LinearLayout.LayoutParams(dp(36), dp(36)).apply { leftMargin = dp(6) })
            gameList.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) })
            shown++
        }
        if (shown == 0) {
            gameList.addView(tv("Belum ada game.\nTekan \"+ Tambah Game\" untuk memilih game dari layar utama HP kamu.", 14f, muted).apply {
                setPadding(0, dp(24), 0, dp(24))
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(MATCH, WRAP))
        }
    }

    private fun confirmRemove(pkg: String, label: String) {
        AlertDialog.Builder(this)
            .setTitle("Hapus dari Game Space?")
            .setMessage(label)
            .setPositiveButton("Hapus") { _, _ ->
                GameStore.remove(this, pkg)
                renderGames()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun launchGame(pkg: String) {
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        if (launch == null) {
            toast("Game tidak bisa dibuka")
            return
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Nyalakan monitor jika diaktifkan pengguna
        if (GameStore.isMonitorOn(this) && Settings.canDrawOverlays(this) && !OverlayService.running) {
            startForegroundService(Intent(this, OverlayService::class.java))
        }
        // Boost RAM dulu, baru buka game
        Booster.boost(this, pkg) { freed ->
            toast("Boost: RAM bebas ± ${freed / (1024 * 1024)} MB")
            startActivity(launch)
        }
    }
}
