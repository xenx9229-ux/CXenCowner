package com.cxencowner.boostgame

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

/** Memilih game dari aplikasi di layar utama (launcher) HP. */
class GamePickerActivity : Activity() {

    private class Item(val pkg: String, val label: String, val icon: Drawable, val isGame: Boolean)

    private val all = ArrayList<Item>()
    private val items = ArrayList<Item>()
    private val selected = LinkedHashSet<String>()
    private lateinit var adapter: BaseAdapter
    private lateinit var saveBtn: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val frame = FrameLayout(this)
        frame.addView(AuroraView(this), FrameLayout.LayoutParams(MATCH, MATCH))

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(34), dp(18), dp(16))
        }
        root.addView(label("Pilih Game", 26f, Theme.TEXT, true))
        root.addView(label("Aplikasi dari layar utama HP kamu. Yang bertanda GAME tampil paling atas.", 12f, Theme.MUTED)
            .apply { setPadding(0, dp(4), 0, dp(10)) })
        root.addView(input("Cari aplikasi", "") { q ->
            items.clear()
            items.addAll(all.filter { q.isBlank() || it.label.contains(q, true) })
            adapter.notifyDataSetChanged()
        }, lin(MATCH, WRAP, 0f, b = dp(10)))

        val list = ListView(this).apply { divider = null; setSelector(android.R.color.transparent) }
        adapter = object : BaseAdapter() {
            override fun getCount() = items.size
            override fun getItem(p: Int): Any = items[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, cv: View?, parent: ViewGroup?): View {
                val it = items[p]
                val sel = it.pkg in selected
                val row = LinearLayout(this@GamePickerActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = GlassDrawable(dpf(14f), Theme.RED, if (sel) 1 else 0)
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                }
                row.addView(ImageView(this@GamePickerActivity).apply { setImageDrawable(it.icon) }, lin(dp(42), dp(42)))
                row.addView(label(it.label, 15f, Theme.TEXT, true).apply {
                    maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setPadding(dp(12), 0, dp(8), 0)
                }, lin(0, WRAP, 1f))
                if (it.isGame) row.addView(label("GAME", 10f, Theme.ORANGE, true).apply { setPadding(0, 0, dp(10), 0) })
                row.addView(icon(if (sel) R.drawable.ic_shield else R.drawable.ic_close, 20, if (sel) Theme.GOOD else Color.TRANSPARENT))
                val wrap = FrameLayout(this@GamePickerActivity)
                wrap.setPadding(0, 0, 0, dp(8))
                wrap.addView(row, FrameLayout.LayoutParams(MATCH, WRAP))
                return wrap
            }
        }
        list.adapter = adapter
        list.setOnItemClickListener { _, _, pos, _ ->
            val pkg = items[pos].pkg
            if (!selected.add(pkg)) selected.remove(pkg)
            adapter.notifyDataSetChanged()
            updateSave()
        }
        root.addView(list, lin(MATCH, 0, 1f))

        saveBtn = glassButton("SELESAI", true) {
            if (selected.isNotEmpty()) GameStore.add(this, selected)
            finish()
        }
        root.addView(saveBtn, lin(MATCH, WRAP, 0f, t = dp(10)))
        updateSave()
        frame.addView(root, FrameLayout.LayoutParams(MATCH, MATCH))
        setContentView(frame)
        loadApps()
    }

    private fun updateSave() {
        saveBtn.text = if (selected.isEmpty()) "SELESAI" else "TAMBAHKAN (${selected.size})"
    }

    private fun loadApps() {
        Thread {
            val pm = packageManager
            val already = GameStore.games(this).toSet()
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val found = pm.queryIntentActivities(launcher, 0).mapNotNull { ri ->
                val pkg = ri.activityInfo.packageName
                if (pkg == packageName || pkg in already) null
                else {
                    val ai = ri.activityInfo.applicationInfo
                    @Suppress("DEPRECATION")
                    val isGame = ai.category == ApplicationInfo.CATEGORY_GAME || (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                    Item(pkg, ri.loadLabel(pm).toString(), ri.loadIcon(pm), isGame)
                }
            }.distinctBy { it.pkg }
                .sortedWith(compareByDescending<Item> { it.isGame }.thenBy { it.label.lowercase() })
            runOnUiThread {
                all.clear(); all.addAll(found)
                items.clear(); items.addAll(found)
                adapter.notifyDataSetChanged()
            }
        }.start()
    }
}
