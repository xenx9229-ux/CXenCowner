package com.cxencowner.boostgame

import android.content.Context

/** Penyimpanan pengaturan sederhana (boolean / int / string). */
object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("boost_settings", Context.MODE_PRIVATE)

    fun bool(c: Context, k: String, def: Boolean = false) = p(c).getBoolean(k, def)
    fun setBool(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean(k, v).apply()

    fun int(c: Context, k: String, def: Int = 0) = p(c).getInt(k, def)
    fun setInt(c: Context, k: String, v: Int) = p(c).edit().putInt(k, v).apply()

    fun str(c: Context, k: String, def: String = "") = p(c).getString(k, def) ?: def
    fun setStr(c: Context, k: String, v: String) = p(c).edit().putString(k, v).apply()

    // kunci
    const val CH_ON = "ch_on"
    const val CH_STYLE = "ch_style"
    const val CH_SIZE = "ch_size"
    const val CH_THICK = "ch_thick"
    const val CH_GAP = "ch_gap"
    const val CH_OPACITY = "ch_opacity"
    const val CH_COLOR = "ch_color"
    const val CH_X = "ch_x"
    const val CH_Y = "ch_y"
    const val CH_DOT = "ch_dot"
    const val CH_OUTLINE = "ch_outline"
    const val PANEL_ON = "panel_on"
    const val SHOW_CPU = "show_cpu"
    const val SHOW_GPU = "show_gpu"
    const val SHOW_RAM = "show_ram"
    const val SHOW_BAT = "show_bat"
    const val SHOW_TEMP = "show_temp"
    const val SHOW_FPS = "show_fps"
    const val SHOW_CLOCK = "show_clock"
}
