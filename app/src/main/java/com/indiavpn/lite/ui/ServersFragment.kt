package com.indiavpn.lite.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.indiavpn.lite.R
import com.indiavpn.lite.data.AppSettings
import com.indiavpn.lite.data.CountryGroup
import com.indiavpn.lite.data.Selection
import com.indiavpn.lite.data.Server
import com.indiavpn.lite.data.ServerRepository
import com.indiavpn.lite.databinding.FragmentServersBinding
import com.indiavpn.lite.databinding.ItemCountryBinding
import com.indiavpn.lite.databinding.ItemFastestBinding
import com.indiavpn.lite.util.applyTopInset

class ServersFragment : Fragment() {

    private sealed class Row {
        object Fastest : Row()
        data class Country(val group: CountryGroup) : Row()
        data class Single(val server: Server) : Row()
    }

    private var _b: FragmentServersBinding? = null
    private val b get() = _b!!
    private var filter = 0 // 0 all, 1 india, 2 fastest
    private val adapter = Adapter()
    private val repoListener: () -> Unit = { if (_b != null) render() }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentServersBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        applyTopInset(b.headerServers)
        b.list.layoutManager = LinearLayoutManager(requireContext())
        b.list.adapter = adapter
        val chips = listOf(b.chipAll, b.chipIndia, b.chipFastest)
        chips.forEachIndexed { i, chip ->
            chip.setOnClickListener {
                filter = i
                render()
            }
        }
        b.swipe.setOnRefreshListener { reload() }
        b.btnRefresh.setOnClickListener {
            b.swipe.isRefreshing = true
            reload()
        }
    }

    override fun onStart() {
        super.onStart()
        ServerRepository.addListener(repoListener)
        render()
    }

    override fun onStop() {
        ServerRepository.removeListener(repoListener)
        super.onStop()
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    private fun reload() {
        ServerRepository.refresh(force = true) {
            if (_b != null) b.swipe.isRefreshing = false
        }
    }

    private fun render() {
        listOf(b.chipAll, b.chipIndia, b.chipFastest).forEachIndexed { i, c -> c.isSelected = i == filter }
        val all = ServerRepository.servers
        val rows = ArrayList<Row>()
        when (filter) {
            1 -> all.filter { it.isIndia }.sortedByDescending { it.score }.forEach { rows.add(Row.Single(it)) }
            2 -> {
                rows.add(Row.Fastest)
                ServerRepository.ranked().take(20).forEach { rows.add(Row.Single(it)) }
            }
            else -> {
                if (all.isNotEmpty()) rows.add(Row.Fastest)
                CountryGroup.group(all).forEach { rows.add(Row.Country(it)) }
            }
        }
        adapter.submit(rows, AppSettings(requireContext()).selection)
        if (!ServerRepository.loading) b.swipe.isRefreshing = false

        val label = ServerRepository.updatedLabel
        b.txtUpdated.text = if (label.isBlank()) "" else getString(R.string.servers_updated) + ": " + label
        b.txtEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        b.txtEmpty.setText(if (ServerRepository.lastError && all.isEmpty()) R.string.servers_error else R.string.servers_empty)
    }

    private fun choose(selection: String) {
        AppSettings(requireContext()).selection = selection
        (activity as MainActivity).connectSelected()
    }

    private fun onCountry(g: CountryGroup) {
        if (g.servers.size == 1) {
            choose(Selection.countryKey(g.code.ifEmpty { g.country }))
            return
        }
        val items = ArrayList<String>()
        items.add(getString(R.string.best_server))
        g.servers.forEach {
            items.add(it.ip + " · " + getString(R.string.speed_mbps, it.speedMbps.toInt()) + " · " + getString(R.string.ping_ms, it.pingMs))
        }
        AlertDialog.Builder(requireContext())
            .setTitle(g.displayName())
            .setItems(items.toTypedArray()) { _, which ->
                if (which == 0) choose(Selection.countryKey(g.code.ifEmpty { g.country }))
                else choose(g.servers[which - 1].name)
            }
            .show()
    }

    private inner class Adapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private var rows: List<Row> = emptyList()
        private var selection = ""

        fun submit(r: List<Row>, sel: String) {
            rows = r
            selection = sel
            notifyDataSetChanged()
        }

        override fun getItemViewType(position: Int) = if (rows[position] is Row.Fastest) 0 else 1
        override fun getItemCount() = rows.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inf = LayoutInflater.from(parent.context)
            return if (viewType == 0) FastestHolder(ItemFastestBinding.inflate(inf, parent, false))
            else CountryHolder(ItemCountryBinding.inflate(inf, parent, false))
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val ctx = holder.itemView.context
            when (val row = rows[position]) {
                is Row.Fastest -> {
                    val h = holder as FastestHolder
                    h.b.imgSelected.visibility = if (selection == Selection.AUTO) View.VISIBLE else View.INVISIBLE
                    h.b.root.setOnClickListener { choose(Selection.AUTO) }
                }
                is Row.Country -> {
                    val g = row.group
                    val h = holder as CountryHolder
                    val key = Selection.countryKey(g.code.ifEmpty { g.country })
                    h.b.txtFlag.text = g.flag()
                    h.b.txtName.text = g.displayName()
                    val count = if (g.servers.size == 1) ctx.getString(R.string.server_one)
                    else ctx.getString(R.string.servers_count, g.servers.size)
                    h.b.txtSub.text = if (g.best.isIndia) ctx.getString(R.string.best_performance) + " · " + count
                    else count + " · " + ctx.getString(R.string.ping_ms, g.bestPing)
                    h.b.signal.level = g.best.signalLevel
                    h.b.imgSelected.visibility = if (selection == key) View.VISIBLE else View.GONE
                    h.b.root.setOnClickListener { onCountry(g) }
                }
                is Row.Single -> {
                    val s = row.server
                    val h = holder as CountryHolder
                    h.b.txtFlag.text = s.flag()
                    h.b.txtName.text = s.countryDisplay()
                    h.b.txtSub.text = s.ip + " · " + ctx.getString(R.string.speed_mbps, s.speedMbps.toInt()) +
                        " · " + ctx.getString(R.string.ping_ms, s.pingMs)
                    h.b.signal.level = s.signalLevel
                    h.b.imgSelected.visibility = if (selection == s.name) View.VISIBLE else View.GONE
                    h.b.root.setOnClickListener { choose(s.name) }
                }
            }
        }
    }

    private class FastestHolder(val b: ItemFastestBinding) : RecyclerView.ViewHolder(b.root)
    private class CountryHolder(val b: ItemCountryBinding) : RecyclerView.ViewHolder(b.root)
}
