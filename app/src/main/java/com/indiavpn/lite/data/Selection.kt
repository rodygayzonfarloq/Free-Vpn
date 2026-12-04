package com.indiavpn.lite.data

import android.content.Context
import com.indiavpn.lite.R

/** Turns the user's choice (see [AppSettings.selection]) into the list of servers to try, and a label for the UI. */
object Selection {
    const val AUTO = ""
    private const val COUNTRY = "country:"

    fun countryKey(code: String) = COUNTRY + code

    fun candidates(selection: String): List<Server> {
        val all = ServerRepository.servers
        if (all.isEmpty()) return emptyList()
        if (selection.startsWith(COUNTRY)) {
            val code = selection.removePrefix(COUNTRY)
            val inCountry = all.filter { it.code.equals(code, true) || it.country == code }.sortedByDescending { it.score }
            if (inCountry.isNotEmpty()) return inCountry.take(3)
        } else if (selection.isNotEmpty()) {
            val one = ServerRepository.byName(selection)
            if (one != null) return listOf(one) // an exact server was chosen: do not silently switch country
        }
        return ServerRepository.ranked().take(5)
    }

    class Label(val flag: String, val title: String, val subtitle: String)

    fun label(context: Context, selection: String): Label {
        val all = ServerRepository.servers
        if (selection.startsWith(COUNTRY)) {
            val code = selection.removePrefix(COUNTRY)
            val list = all.filter { it.code.equals(code, true) }.sortedByDescending { it.score }
            if (list.isNotEmpty()) {
                val best = list.first()
                val sub = if (best.isIndia) context.getString(R.string.best_performance)
                else context.getString(R.string.servers_count, list.size)
                return Label(best.flag(), best.countryDisplay(), sub)
            }
        } else if (selection.isNotEmpty()) {
            val s = ServerRepository.byName(selection)
            if (s != null) return Label(s.flag(), s.countryDisplay(), s.ip)
        }
        return Label("⚡", context.getString(R.string.auto_fastest), context.getString(R.string.recommended))
    }
}
