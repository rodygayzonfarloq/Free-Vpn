package com.indiavpn.lite.data

import java.util.Locale

/** One OpenVPN server from servers.json. The .ovpn profile itself is downloaded from [url] on demand. */
data class Server(
    val name: String,          // e.g. "KR-125-133-234-181"
    val ip: String,
    val country: String,       // as written in servers.json, e.g. "Korea Republic of"
    val code: String,          // ISO 3166-1 alpha-2, taken from the name prefix ("KR"); "" if unknown
    val speedMbps: Double,
    val pingMs: Int,
    val connectSeconds: Double,
    val url: String
) {
    /** Higher is better: fast servers with low ping first. */
    val score: Double get() = speedMbps / (pingMs + 20.0)

    val isIndia: Boolean get() = code.equals("IN", ignoreCase = true)

    /** 1..4 bars. */
    val signalLevel: Int
        get() = when {
            pingMs <= 60 -> 4
            pingMs <= 120 -> 3
            pingMs <= 250 -> 2
            else -> 1
        }

    fun flag(): String = flagFor(code)

    fun countryDisplay(locale: Locale = Locale.getDefault()): String {
        if (code.length == 2) {
            val n = Locale("", code).getDisplayCountry(locale)
            if (n.isNotBlank() && !n.equals(code, ignoreCase = true)) return n
        }
        return country
    }

    companion object {
        fun flagFor(code: String): String {
            if (code.length != 2 || !code.all { it.isLetter() }) return "🌐"
            val up = code.uppercase(Locale.ROOT)
            val base = 0x1F1E6
            val a = base + (up[0] - 'A')
            val b = base + (up[1] - 'A')
            return String(Character.toChars(a)) + String(Character.toChars(b))
        }
    }
}

/** All servers of one country, best server first. */
data class CountryGroup(val code: String, val country: String, val servers: List<Server>) {
    val best: Server get() = servers.first()
    val bestPing: Int get() = servers.minOf { it.pingMs }
    val bestSpeed: Double get() = servers.maxOf { it.speedMbps }
    fun flag(): String = best.flag()
    fun displayName(): String = best.countryDisplay()

    companion object {
        /** India is pinned to the top, then the countries by their best server. */
        fun group(servers: List<Server>): List<CountryGroup> =
            servers.groupBy { it.code.ifEmpty { it.country } }
                .map { (key, list) ->
                    val sorted = list.sortedByDescending { it.score }
                    CountryGroup(key, sorted.first().country, sorted)
                }
                .sortedWith(
                    compareByDescending<CountryGroup> { it.code.equals("IN", ignoreCase = true) }
                        .thenByDescending { it.best.score }
                )
    }
}
