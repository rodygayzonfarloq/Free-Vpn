package com.indiavpn.lite.data

import org.json.JSONObject

/** Parses the servers.json published on GitHub. Pure function, covered by a unit test. */
object ServerParser {

    fun parse(json: String): List<Server> {
        val out = ArrayList<Server>()
        val arr = JSONObject(json).optJSONArray("servers") ?: return out
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name", "")
            val url = o.optString("url", "")
            if (name.isEmpty() || url.isEmpty()) continue
            val prefix = name.substringBefore('-', "")
            val code = if (prefix.length == 2 && prefix.all { it.isLetter() }) prefix.uppercase() else ""
            val ping = o.optString("ping_ms", "").trim().toDoubleOrNull()?.toInt() ?: 999
            out.add(
                Server(
                    name = name,
                    ip = o.optString("ip", ""),
                    country = o.optString("country", code),
                    code = code,
                    speedMbps = o.optDouble("speed_mbps", 0.0),
                    pingMs = ping,
                    connectSeconds = o.optDouble("connect_seconds", 0.0),
                    url = url
                )
            )
        }
        return out
    }

    fun updatedLabel(json: String): String = JSONObject(json).optString("updated", "")
}
