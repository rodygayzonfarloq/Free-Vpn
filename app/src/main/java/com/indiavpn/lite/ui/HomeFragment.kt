package com.indiavpn.lite.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.core.widget.ImageViewCompat
import com.indiavpn.lite.R
import com.indiavpn.lite.data.AppSettings
import com.indiavpn.lite.data.Selection
import com.indiavpn.lite.data.ServerRepository
import com.indiavpn.lite.databinding.FragmentHomeBinding
import com.indiavpn.lite.util.Fmt
import com.indiavpn.lite.util.applyBottomInset
import com.indiavpn.lite.util.applyTopInset
import com.indiavpn.lite.vpn.VpnController

class HomeFragment : Fragment(), VpnController.Listener {

    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            updateTimer()
            handler.postDelayed(this, 1000)
        }
    }
    private val repoListener: () -> Unit = { if (_b != null) updateUi() }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentHomeBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        applyTopInset(b.heroIdle)
        applyTopInset(b.contentConnecting)
        applyTopInset(b.contentConnected)
        applyBottomInset(b.contentConnecting)
        applyBottomInset(b.contentConnected)
        b.ringConnecting.ringState = PowerRingView.State.CONNECTING

        val main = activity as MainActivity
        b.btnPower.setOnClickListener {
            if (VpnController.state == VpnController.State.DISCONNECTED) main.connectSelected()
            else VpnController.disconnect()
        }
        b.btnCancel.setOnClickListener { VpnController.disconnect() }
        b.btnDisconnect.setOnClickListener { VpnController.disconnect() }
        b.cardServer.setOnClickListener { main.showTab(R.id.nav_servers) }
        b.btnMenu.setOnClickListener { showMenu(it) }
        b.btnCopyIp.setOnClickListener {
            val ip = VpnController.server?.ip ?: return@setOnClickListener
            val cm = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("ip", ip))
            Toast.makeText(requireContext(), R.string.ip_copied, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onStart() {
        super.onStart()
        VpnController.addListener(this)
        ServerRepository.addListener(repoListener)
        updateUi()
    }

    override fun onStop() {
        VpnController.removeListener(this)
        ServerRepository.removeListener(repoListener)
        handler.removeCallbacks(ticker)
        super.onStop()
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    override fun onStateChanged() {
        if (_b != null) updateUi()
    }

    override fun onStats() {
        if (_b == null) return
        b.txtUp.text = Fmt.bytes(VpnController.bytesUp)
        b.txtDown.text = Fmt.bytes(VpnController.bytesDown)
    }

    private fun updateUi() {
        val ctx = requireContext()
        val state = VpnController.state
        b.stateIdle.visibility = if (state == VpnController.State.DISCONNECTED) View.VISIBLE else View.GONE
        b.stateConnecting.visibility = if (state == VpnController.State.CONNECTING) View.VISIBLE else View.GONE
        b.stateConnected.visibility = if (state == VpnController.State.CONNECTED) View.VISIBLE else View.GONE
        (activity as? MainActivity)?.setNavVisible(state == VpnController.State.DISCONNECTED)

        handler.removeCallbacks(ticker)
        when (state) {
            VpnController.State.DISCONNECTED -> {
                val sel = AppSettings(ctx).selection
                val label = Selection.label(ctx, sel)
                b.txtFlag.text = label.flag
                b.txtServerName.text = label.title
                b.txtServerSub.text = label.subtitle
                b.signalHome.level = Selection.candidates(sel).firstOrNull()?.signalLevel ?: 0
                b.txtStatus.setText(
                    when {
                        ServerRepository.servers.isNotEmpty() -> R.string.status_ready
                        ServerRepository.loading -> R.string.status_loading
                        else -> R.string.status_no_servers
                    }
                )
            }
            VpnController.State.CONNECTING -> {
                val step = VpnController.step
                val rows = listOf(
                    b.step1Icon to b.step1Text,
                    b.step2Icon to b.step2Text,
                    b.step3Icon to b.step3Text
                )
                rows.forEachIndexed { i, (icon, text) ->
                    val color = when {
                        i < step -> 0xFF2ECC71.toInt()
                        i == step -> 0xFFFFFFFF.toInt()
                        else -> 0x66FFFFFF
                    }
                    ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(color))
                    text.alpha = if (i <= step) 1f else 0.6f
                }
            }
            VpnController.State.CONNECTED -> {
                val s = VpnController.server
                b.txtConnFlag.text = s?.flag() ?: "🌐"
                b.txtConnName.text = s?.countryDisplay() ?: getString(R.string.status_connected)
                b.txtConnIp.text = s?.ip ?: ""
                b.txtUp.text = Fmt.bytes(VpnController.bytesUp)
                b.txtDown.text = Fmt.bytes(VpnController.bytesDown)
                updateTimer()
                handler.postDelayed(ticker, 1000)
            }
        }
    }

    private fun updateTimer() {
        if (_b == null) return
        b.txtTimer.text = Fmt.duration(System.currentTimeMillis() - VpnController.connectedAt)
    }

    private fun showMenu(anchor: View) {
        val ctx = requireContext()
        val popup = PopupMenu(ctx, anchor)
        popup.menu.add(0, 1, 0, R.string.menu_log)
        popup.menu.add(0, 2, 1, R.string.menu_faq)
        popup.menu.add(0, 3, 2, R.string.menu_about)
        popup.menu.add(0, 4, 3, R.string.menu_share)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> startActivity(Intent(ctx, LogActivity::class.java))
                2 -> startActivity(Intent(ctx, FaqActivity::class.java))
                3 -> startActivity(Intent(ctx, AboutActivity::class.java))
                4 -> {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, getString(R.string.share_text))
                    }
                    startActivity(Intent.createChooser(send, getString(R.string.share_chooser)))
                }
            }
            true
        }
        popup.show()
    }
}
