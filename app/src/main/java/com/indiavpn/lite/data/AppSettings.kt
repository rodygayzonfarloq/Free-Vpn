package com.indiavpn.lite.data

import android.content.Context
import android.content.SharedPreferences

class AppSettings(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Connect automatically (fastest server) every time the app is opened. */
    var autoConnect: Boolean
        get() = prefs.getBoolean("auto_connect", false)
        set(v) = prefs.edit().putBoolean("auto_connect", v).apply()

    /** "system", "light" or "dark". */
    var themeMode: String
        get() = prefs.getString("theme", "system") ?: "system"
        set(v) = prefs.edit().putString("theme", v).apply()

    /** What the user picked: "" = fastest (auto), "country:IN" = best server of a country, otherwise a server name. */
    var selection: String
        get() = prefs.getString("selection", "country:IN") ?: "country:IN"
        set(v) = prefs.edit().putString("selection", v).apply()

    /** Name of the server of the last successful connection. */
    var lastConnected: String
        get() = prefs.getString("last_connected", "") ?: ""
        set(v) = prefs.edit().putString("last_connected", v).apply()
}
