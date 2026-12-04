package com.indiavpn.lite.vpn

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import ai.bongotech.bongovpn.BongoVpn
import com.indiavpn.lite.R
import com.indiavpn.lite.data.AppSettings
import com.indiavpn.lite.data.ConnectionLog
import com.indiavpn.lite.data.LogEntry
import com.indiavpn.lite.data.Server
import com.indiavpn.lite.data.ServerRepository
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Single place that talks to the OpenVPN engine (BongoVPN / ics-openvpn).
 * UI screens only observe [state] through [Listener] and call [connect] / [disconnect].
 *
 * Connecting: download the server's .ovpn -> hand it to the engine -> ask for VPN permission if needed ->
 * start. If a server does not answer within [CONNECT_TIMEOUT_MS] the next candidate of the list is tried.
 */
object VpnController {

    enum class State { DISCONNECTED, CONNECTING, CONNECTED }

    interface Listener {
        fun onStateChanged()
        fun onStats() {}
        fun onMessage(resId: Int) {}
    }

    private const val CONNECT_TIMEOUT_MS = 35_000L
    private const val PERMISSION_TIMEOUT_MS = 60_000L

    var state: State = State.DISCONNECTED
        private set

    /** Server of the running / current attempt. */
    var server: Server? = null
        private set

    /** 0 = finding server, 1 = establishing tunnel, 2 = almost there. */
    var step: Int = 0
        private set

    var connectedAt: Long = 0L
        private set
    var bytesDown: Long = 0L
        private set
    var bytesUp: Long = 0L
        private set

    private val main = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<Listener>()
    private var bongo: BongoVpn? = null
    private var appCtx: Context? = null
    private var queue = ArrayDeque<Server>()
    private var generation = 0
    private var statusCount = 0
    private var windowFocused = true
    private var sawFocusLost = false

    // ---------------------------------------------------------------- lifecycle

    fun addListener(l: Listener) {
        listeners.add(l)
    }

    fun removeListener(l: Listener) {
        listeners.remove(l)
    }

    /** Called from MainActivity.onCreate (the engine needs an Activity for the permission dialogs). */
    fun attach(activity: AppCompatActivity) {
        appCtx = activity.applicationContext
        val b = BongoVpn(activity)
        b.setVpnListener(object : BongoVpn.VpnListener {
            override fun onVpnConnected() {
                main.post { handleConnected() }
            }

            override fun onVpnStopped() {
                main.post { handleStopped() }
            }

            override fun onStatusUpdate(status: String) {
                main.post { handleStatus() }
            }

            override fun onError(errorMessage: String) {
                main.post { handleError() }
            }

            override fun onSpeedUpdate(
                downloadBytes: Long, uploadBytes: Long, downloadSpeed: Long, uploadSpeed: Long
            ) {
                main.post {
                    bytesDown = downloadBytes
                    bytesUp = uploadBytes
                    listeners.forEach { it.onStats() }
                }
            }
        })
        bongo = b

        // The app process / activity may have been recreated while the tunnel kept running.
        try {
            if (state == State.DISCONNECTED && b.isConnected()) {
                val s = AppSettings(activity).lastConnected
                server = ServerRepository.byName(s) ?: server
                connectedAt = System.currentTimeMillis()
                state = State.CONNECTED
                notifyState()
            }
        } catch (_: Throwable) {
        }
    }

    /** Called from MainActivity.onDestroy. Never releases the engine while a tunnel is up or starting. */
    fun detach() {
        if (state == State.DISCONNECTED) {
            try {
                bongo?.release()
            } catch (_: Throwable) {
            }
            bongo = null
        }
    }

    fun onWindowFocus(hasFocus: Boolean) {
        windowFocused = hasFocus
    }

    fun ensureNotificationPermission() {
        try {
            val b = bongo ?: return
            if (!b.hasNotificationPermission()) b.requestNotificationPermission()
        } catch (_: Throwable) {
        }
    }

    // ---------------------------------------------------------------- public actions

    /** Tries [candidates] in order until one connects. Does nothing if already busy. */
    fun connect(candidates: List<Server>) {
        if (state != State.DISCONNECTED) return
        if (candidates.isEmpty()) {
            message(R.string.err_no_server)
            return
        }
        queue = ArrayDeque(candidates)
        generation++
        statusCount = 0
        tryNext()
    }

    /** User pressed Disconnect / Cancel. */
    fun disconnect() {
        generation++
        val wasConnected = state == State.CONNECTED
        if (wasConnected) logSession(connected = false)
        stopEngine()
        state = State.DISCONNECTED
        notifyState()
    }

    // ---------------------------------------------------------------- connect flow

    private fun tryNext() {
        val s = queue.removeFirstOrNull()
        if (s == null) {
            fail(R.string.err_failed)
            return
        }
        server = s
        step = 0
        statusCount = 0
        state = State.CONNECTING
        notifyState()
        val gen = generation
        ServerRepository.fetchOvpn(s) { ovpn ->
            if (gen != generation || state != State.CONNECTING) return@fetchOvpn
            if (ovpn == null) {
                attemptFailed(R.string.err_download)
                return@fetchOvpn
            }
            step = 1
            notifyState()
            startTunnel(ovpn, gen)
        }
    }

    private fun startTunnel(ovpn: String, gen: Int) {
        val b = bongo
        if (b == null) {
            fail(R.string.err_failed)
            return
        }
        try {
            // VPN Gate profiles need no real credentials; "vpn"/"vpn" is the convention.
            b.attachFromString(ovpn, "vpn", "vpn")
            if (b.hasVpnPermission()) {
                launch(gen)
            } else {
                sawFocusLost = false
                b.requestVpnPermission()
                waitForPermission(gen, System.currentTimeMillis() + PERMISSION_TIMEOUT_MS)
            }
        } catch (_: Throwable) {
            attemptFailed(R.string.err_failed)
        }
    }

    /** The engine reports no result for the system "Allow VPN" dialog, so poll for it. */
    private fun waitForPermission(gen: Int, deadline: Long) {
        main.postDelayed({
            if (gen != generation || state != State.CONNECTING) return@postDelayed
            val granted = try {
                bongo?.hasVpnPermission() == true
            } catch (_: Throwable) {
                false
            }
            if (!windowFocused) sawFocusLost = true
            when {
                granted -> launch(gen)
                sawFocusLost && windowFocused -> fail(R.string.err_permission) // dialog came and went: denied
                System.currentTimeMillis() > deadline -> fail(R.string.err_permission)
                else -> waitForPermission(gen, deadline)
            }
        }, 400)
    }

    private fun launch(gen: Int) {
        try {
            bongo?.startVpn()
        } catch (_: Throwable) {
            attemptFailed(R.string.err_failed)
            return
        }
        main.postDelayed({
            if (gen == generation && state == State.CONNECTING) attemptFailed(R.string.err_failed)
        }, CONNECT_TIMEOUT_MS)
    }

    private fun attemptFailed(msgRes: Int) {
        generation++
        stopEngine()
        if (queue.isNotEmpty()) {
            message(R.string.trying_next)
            val g = generation
            main.postDelayed({
                if (g == generation && state == State.CONNECTING) tryNext()
            }, 1500)
        } else {
            fail(msgRes)
        }
    }

    private fun fail(msgRes: Int) {
        generation++
        stopEngine()
        state = State.DISCONNECTED
        notifyState()
        message(msgRes)
    }

    private fun stopEngine() {
        try {
            bongo?.stopVpn()
        } catch (_: Throwable) {
        }
    }

    // ---------------------------------------------------------------- engine events (main thread)

    private fun handleConnected() {
        if (state != State.CONNECTING) return
        generation++ // cancels the connect timeout
        connectedAt = System.currentTimeMillis()
        bytesDown = 0
        bytesUp = 0
        state = State.CONNECTED
        server?.let { sv -> appCtx?.let { AppSettings(it).lastConnected = sv.name } }
        logSession(connected = true)
        notifyState()
    }

    private fun handleStopped() {
        // A stop while CONNECTING belongs to an aborted attempt and is expected.
        if (state != State.CONNECTED) return
        generation++
        logSession(connected = false)
        state = State.DISCONNECTED
        notifyState()
    }

    private fun handleStatus() {
        if (state != State.CONNECTING) return
        statusCount++
        if (statusCount >= 2 && step < 2) {
            step = 2
            notifyState()
        }
    }

    private fun handleError() {
        if (state == State.CONNECTING) attemptFailed(R.string.err_failed)
    }

    // ---------------------------------------------------------------- helpers

    private fun logSession(connected: Boolean) {
        val c = appCtx ?: return
        val s = server
        ConnectionLog(c).add(
            LogEntry(
                time = System.currentTimeMillis(),
                connected = connected,
                serverName = s?.name ?: "",
                code = s?.code ?: "",
                bytes = if (connected) 0L else bytesDown + bytesUp
            )
        )
    }

    private fun notifyState() = listeners.forEach { it.onStateChanged() }

    private fun message(resId: Int) = listeners.forEach { it.onMessage(resId) }
}
