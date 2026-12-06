package com.cxencowner.boostgame

import android.content.Context

/** Penyimpanan daftar game dan status monitor sesi. */
object GameStore {
    private const val PREFS = "boost_prefs"
    private const val KEY_GAMES = "games"
    private const val KEY_MONITOR = "monitor_on"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun games(c: Context): List<String> =
        (prefs(c).getString(KEY_GAMES, "") ?: "").split(",").filter { it.isNotBlank() }

    fun add(c: Context, pkgs: Collection<String>) {
        val cur = games(c).toMutableList()
        pkgs.forEach { if (it !in cur) cur.add(it) }
        save(c, cur)
    }

    fun remove(c: Context, pkg: String) {
        save(c, games(c).filter { it != pkg })
    }

    private fun save(c: Context, list: List<String>) {
        prefs(c).edit().putString(KEY_GAMES, list.joinToString(",")).apply()
    }

    fun isMonitorOn(c: Context): Boolean = prefs(c).getBoolean(KEY_MONITOR, false)

    fun setMonitorOn(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean(KEY_MONITOR, on).apply()
    }
}
