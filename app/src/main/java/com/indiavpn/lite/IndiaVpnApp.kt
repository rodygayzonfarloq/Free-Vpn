package com.indiavpn.lite

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.indiavpn.lite.data.AppSettings
import com.indiavpn.lite.data.ServerRepository

class IndiaVpnApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ServerRepository.init(this)
        applyTheme(AppSettings(this).themeMode)
    }

    companion object {
        fun applyTheme(mode: String) {
            AppCompatDelegate.setDefaultNightMode(
                when (mode) {
                    "light" -> AppCompatDelegate.MODE_NIGHT_NO
                    "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                    else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                }
            )
        }
    }
}
