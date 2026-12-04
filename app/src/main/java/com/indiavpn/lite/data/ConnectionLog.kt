package com.indiavpn.lite.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class LogEntry(
    val time: Long,
    val connected: Boolean,
    val serverName: String,
    val code: String,
    val bytes: Long
)

/** Small history kept only on the phone (last 100 entries). */
class ConnectionLog(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("log", Context.MODE_PRIVATE)

    @Synchronized
    fun all(): List<LogEntry> {
        val raw = prefs.getString("entries", "[]") ?: "[]"
        val out = ArrayList<LogEntry>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    LogEntry(
                        o.optLong("t"), o.optBoolean("c"), o.optString("s"),
                        o.optString("cc"), o.optLong("b")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    @Synchronized
    fun add(entry: LogEntry) {
        val list = ArrayList(all())
        list.add(0, entry)
        val arr = JSONArray()
        for (e in list.take(MAX)) {
            arr.put(
                JSONObject().put("t", e.time).put("c", e.connected)
                    .put("s", e.serverName).put("cc", e.code).put("b", e.bytes)
            )
        }
        prefs.edit().putString("entries", arr.toString()).apply()
    }

    @Synchronized
    fun clear() {
        prefs.edit().remove("entries").apply()
    }

    companion object {
        private const val MAX = 100
    }
}
