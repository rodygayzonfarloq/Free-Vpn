package com.indiavpn.lite.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.indiavpn.lite.R
import com.indiavpn.lite.data.AppSettings
import com.indiavpn.lite.data.Selection
import com.indiavpn.lite.data.ServerRepository
import com.indiavpn.lite.databinding.ActivityMainBinding
import com.indiavpn.lite.vpn.VpnController

class MainActivity : AppCompatActivity(), VpnController.Listener {

    private lateinit var binding: ActivityMainBinding
    private val handler = Handler(Looper.getMainLooper())
    private var autoConnectPending = false

    /** While the app is open: every 10 minutes check whether the server list is older than 3 hours. */
    private val refreshTask = object : Runnable {
        override fun run() {
            ServerRepository.refresh(force = false)
            handler.postDelayed(this, 10 * 60 * 1000L)
        }
    }

    private val repoListener: () -> Unit = { tryAutoConnect() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        VpnController.attach(this)

        binding.bottomNav.setOnItemSelectedListener { item ->
            val f: Fragment = when (item.itemId) {
                R.id.nav_servers -> ServersFragment()
                R.id.nav_settings -> SettingsFragment()
                else -> HomeFragment()
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.container, f)
                .commit()
            true
        }
        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_home
            autoConnectPending = AppSettings(this).autoConnect
            handler.post { VpnController.ensureNotificationPermission() }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    binding.bottomNav.selectedItemId != R.id.nav_home && binding.bottomNav.visibility == View.VISIBLE ->
                        binding.bottomNav.selectedItemId = R.id.nav_home
                    // Keep the tunnel alive: send the app to the background instead of closing it.
                    VpnController.state != VpnController.State.DISCONNECTED -> moveTaskToBack(true)
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })
    }

    override fun onStart() {
        super.onStart()
        VpnController.addListener(this)
        ServerRepository.addListener(repoListener)
        handler.removeCallbacks(refreshTask)
        handler.post(refreshTask)
        tryAutoConnect()
    }

    override fun onStop() {
        VpnController.removeListener(this)
        ServerRepository.removeListener(repoListener)
        handler.removeCallbacks(refreshTask)
        super.onStop()
    }

    override fun onDestroy() {
        VpnController.detach()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        VpnController.onWindowFocus(hasFocus)
    }

    // ---------------------------------------------------------------- called by the fragments

    fun showTab(itemId: Int) {
        binding.bottomNav.visibility = View.VISIBLE
        binding.bottomNav.selectedItemId = itemId
    }

    fun setNavVisible(visible: Boolean) {
        binding.bottomNav.visibility = if (visible) View.VISIBLE else View.GONE
    }

    /** Connects to whatever is selected (fastest by default). Switches to Home to show the progress. */
    fun connectSelected() {
        if (ServerRepository.servers.isEmpty()) {
            Toast.makeText(this, R.string.err_no_server, Toast.LENGTH_LONG).show()
            ServerRepository.refresh(force = true)
            return
        }
        showTab(R.id.nav_home)
        val start = { VpnController.connect(Selection.candidates(AppSettings(this).selection)) }
        if (VpnController.state == VpnController.State.DISCONNECTED) {
            start()
        } else {
            VpnController.disconnect()
            handler.postDelayed({ start() }, 900)
        }
    }

    private fun tryAutoConnect() {
        if (!autoConnectPending || ServerRepository.servers.isEmpty()) return
        autoConnectPending = false
        if (VpnController.state == VpnController.State.DISCONNECTED) connectSelected()
    }

    // ---------------------------------------------------------------- VpnController.Listener

    override fun onStateChanged() {}

    override fun onMessage(resId: Int) {
        Toast.makeText(this, resId, Toast.LENGTH_LONG).show()
    }
}
