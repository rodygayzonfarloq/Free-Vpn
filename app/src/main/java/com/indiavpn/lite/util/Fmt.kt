package com.indiavpn.lite.util

import java.util.Locale

object Fmt {
    fun bytes(b: Long): String {
        val v = b.coerceAtLeast(0).toDouble()
        return when {
            v >= 1024.0 * 1024 * 1024 -> String.format(Locale.US, "%.2f GB", v / (1024.0 * 1024 * 1024))
            v >= 1024.0 * 1024 -> String.format(Locale.US, "%.1f MB", v / (1024.0 * 1024))
            v >= 1024.0 -> String.format(Locale.US, "%.0f KB", v / 1024.0)
            else -> "${v.toLong()} B"
        }
    }

    fun duration(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d:%02d", total / 3600, (total / 60) % 60, total % 60)
    }
}
