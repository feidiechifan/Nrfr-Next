package com.github.nrfr.data

import android.content.Context
import com.github.nrfr.R
import com.github.nrfr.model.SimCardInfo

enum class Startup(val label: Int, val hint: Int) {
    First(R.string.default_sim_one, R.string.first_hint), Second(R.string.default_sim_two, R.string.second_hint),
    Last(R.string.last_sim, R.string.last_hint), Ask(R.string.ask_sim, R.string.ask_hint);

    fun preferred(last: Int): Int? = when (this) {
        First -> 1
        Second -> 2
        Last -> last.takeIf { it in 1..2 }
        Ask -> null
    }

    fun resolve(cards: List<SimCardInfo>, last: Int): SimCardInfo? {
        if (this == Ask) return null
        return cards.find { it.slot == preferred(last) } ?: cards.singleOrNull()
    }
}

class StartupPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("startup", Context.MODE_PRIVATE)
    var mode: Startup
        get() = Startup.entries.find { it.name == prefs.getString("mode", null) } ?: Startup.Ask
        set(value) { prefs.edit().putString("mode", value.name).apply() }
    var last: Int
        get() = prefs.getInt("last_slot", 0)
        set(value) { prefs.edit().putInt("last_slot", value).apply() }
}
