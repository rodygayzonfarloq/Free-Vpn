package com.indiavpn.lite.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.indiavpn.lite.R
import com.indiavpn.lite.data.ConnectionLog
import com.indiavpn.lite.data.LogEntry
import com.indiavpn.lite.data.Server
import com.indiavpn.lite.databinding.ActivityLogBinding
import com.indiavpn.lite.databinding.ItemLogBinding
import com.indiavpn.lite.util.Fmt
import com.indiavpn.lite.util.applyBottomInset
import com.indiavpn.lite.util.setupHeader
import java.util.Locale

class LogActivity : AppCompatActivity() {
    private lateinit var b: ActivityLogBinding
    private lateinit var log: ConnectionLog
    private val adapter = Adapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLogBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeader(b.header, R.string.log_title)
        applyBottomInset(b.root)
        log = ConnectionLog(this)
        b.list.layoutManager = LinearLayoutManager(this)
        b.list.adapter = adapter
        b.btnClear.setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage(R.string.log_clear_confirm)
                .setPositiveButton(R.string.delete) { _, _ ->
                    log.clear()
                    reload()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
        reload()
    }

    private fun reload() {
        val items = log.all()
        adapter.items = items
        adapter.notifyDataSetChanged()
        b.txtEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        b.btnClear.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
    }

    private class Adapter : RecyclerView.Adapter<Holder>() {
        var items: List<LogEntry> = emptyList()
        override fun getItemCount() = items.size
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(ItemLogBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(h: Holder, position: Int) {
            val e = items[position]
            val ctx = h.b.root.context
            h.b.imgState.setImageResource(if (e.connected) R.drawable.ic_check_circle else R.drawable.ic_close)
            ImageViewCompat.setImageTintList(
                h.b.imgState,
                ColorStateList.valueOf(ctx.getColor(if (e.connected) R.color.statusOnline else R.color.statusOffline))
            )
            h.b.txtState.setText(if (e.connected) R.string.log_connected else R.string.log_disconnected)
            val country = if (e.code.length == 2) Locale("", e.code).getDisplayCountry() else e.serverName
            h.b.txtServer.text = Server.flagFor(e.code) + " " + country
            h.b.txtBytes.text = if (!e.connected && e.bytes > 0) Fmt.bytes(e.bytes) else ""
            h.b.txtTime.text = DateUtils.formatDateTime(
                ctx, e.time,
                DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH
            )
        }
    }

    private class Holder(val b: ItemLogBinding) : RecyclerView.ViewHolder(b.root)
}
