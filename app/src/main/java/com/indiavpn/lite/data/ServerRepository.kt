package com.indiavpn.lite.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.indiavpn.lite.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/**
 * The whole "backend": downloads servers.json from GitHub (it is regenerated there every 3 hours),
 * caches it on the phone, and downloads the small .ovpn profile of the server being connected.
 */
object ServerRepository {

    private val io = Executors.newFixedThreadPool(2)
    private val main = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    @Volatile
    var servers: List<Server> = emptyList()
        private set

    @Volatile
    var updatedLabel: String = ""
        private set

    @Volatile
    var loading: Boolean = false
        private set

    @Volatile
    var lastError: Boolean = false
        private set

    private val prefs get() = app.getSharedPreferences("servers", Context.MODE_PRIVATE)
    private val cacheFile get() = File(app.filesDir, "servers.json")

    @Synchronized
    fun init(context: Context) {
        if (this::app.isInitialized) return
        app = context.applicationContext
        try {
            if (cacheFile.exists()) {
                val json = cacheFile.readText()
                servers = ServerParser.parse(json)
                updatedLabel = ServerParser.updatedLabel(json)
            }
        } catch (_: Exception) {
        }
    }

    fun addListener(l: () -> Unit) {
        listeners.add(l)
    }

    fun removeListener(l: () -> Unit) {
        listeners.remove(l)
    }

    private fun notifyChanged() = main.post { listeners.forEach { it() } }

    fun isStale(): Boolean {
        val at = prefs.getLong("fetched_at", 0L)
        return servers.isEmpty() || System.currentTimeMillis() - at >= BuildConfig.SERVERS_REFRESH_MS
    }

    /** Downloads the list when the cached one is older than 3 hours (or when [force] is true). */
    fun refresh(force: Boolean, done: ((Boolean) -> Unit)? = null) {
        if (!force && !isStale()) {
            done?.invoke(true)
            return
        }
        if (loading) return
        loading = true
        notifyChanged()
        io.execute {
            var ok = false
            try {
                val json = httpGet(BuildConfig.SERVERS_URL)
                val parsed = ServerParser.parse(json)
                if (parsed.isNotEmpty()) {
                    cacheFile.writeText(json)
                    prefs.edit().putLong("fetched_at", System.currentTimeMillis()).apply()
                    servers = parsed
                    updatedLabel = ServerParser.updatedLabel(json)
                    ok = true
                }
            } catch (_: Exception) {
            }
            lastError = !ok
            loading = false
            notifyChanged()
            if (done != null) main.post { done(ok) }
        }
    }

    /** Best servers first (speed vs. ping). */
    fun ranked(): List<Server> = servers.sortedByDescending { it.score }

    fun byName(name: String): Server? = servers.firstOrNull { it.name == name }

    /** Downloads (or reuses a < 3 h old copy of) the .ovpn text for [server]. Callback runs on the main thread. */
    fun fetchOvpn(server: Server, cb: (String?) -> Unit) {
        io.execute {
            var text: String? = null
            try {
                val dir = File(app.cacheDir, "ovpn").apply { mkdirs() }
                val f = File(dir, server.name.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".ovpn")
                if (f.exists() && System.currentTimeMillis() - f.lastModified() < BuildConfig.SERVERS_REFRESH_MS) {
                    text = f.readText()
                }
                if (text.isNullOrBlank() || !looksValid(text)) {
                    val fresh = httpGet(server.url)
                    if (looksValid(fresh)) {
                        f.writeText(fresh)
                        text = fresh
                    } else {
                        text = null
                    }
                }
            } catch (_: Exception) {
                text = null
            }
            main.post { cb(text) }
        }
    }

    private fun looksValid(ovpn: String) = ovpn.contains("remote ") && ovpn.length > 100

    private fun httpGet(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 12_000
            c.readTimeout = 20_000
            c.useCaches = false
            c.setRequestProperty("User-Agent", "IndiaVPNLite/${BuildConfig.VERSION_NAME}")
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
