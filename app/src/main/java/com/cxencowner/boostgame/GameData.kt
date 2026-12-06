package com.cxencowner.boostgame

import java.util.Locale

/** Data statis: paket game, rank Mobile Legends, dan daftar negara. */
object GameData {
    const val PKG_FF = "com.dts.freefireth"
    const val PKG_FF_MAX = "com.dts.freefiremax"
    const val PKG_ML = "com.mobile.legends"

    val ML_RANKS = listOf(
        "Warrior III", "Warrior II", "Warrior I",
        "Elite III", "Elite II", "Elite I",
        "Master IV", "Master III", "Master II", "Master I",
        "Grandmaster V", "Grandmaster IV", "Grandmaster III", "Grandmaster II", "Grandmaster I",
        "Epic V", "Epic IV", "Epic III", "Epic II", "Epic I",
        "Legend V", "Legend IV", "Legend III", "Legend II", "Legend I",
        "Mythic", "Mythical Honor", "Mythical Glory", "Mythical Immortal"
    )

    val ML_ROOM_MODES = listOf("Classic", "Ranked", "Brawl", "Custom")

    /** Seluruh negara (kode ISO 3166-1) dari data Java, diurutkan menurut nama. */
    val COUNTRIES: List<Pair<String, String>> by lazy {
        Locale.getISOCountries()
            .map { code ->
                val name = Locale("", code).getDisplayCountry(Locale("id"))
                code to name
            }
            .filter { it.second.isNotBlank() && it.second != it.first }
            .sortedBy { it.second }
    }

    fun flag(code: String): String {
        if (code.length != 2) return ""
        val a = Character.codePointAt(code.uppercase(), 0) - 'A'.code + 0x1F1E6
        val b = Character.codePointAt(code.uppercase(), 1) - 'A'.code + 0x1F1E6
        return String(Character.toChars(a)) + String(Character.toChars(b))
    }
}
