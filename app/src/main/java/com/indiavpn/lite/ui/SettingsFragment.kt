package com.indiavpn.lite.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationManagerCompat
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.Fragment
import com.indiavpn.lite.BuildConfig
import com.indiavpn.lite.IndiaVpnApp
import com.indiavpn.lite.R
import com.indiavpn.lite.data.AppSettings
import com.indiavpn.lite.databinding.FragmentSettingsBinding
import com.indiavpn.lite.databinding.ItemSettingBinding
import com.indiavpn.lite.util.applyTopInset
import com.indiavpn.lite.util.contactSupport
import com.indiavpn.lite.util.dp
import java.util.Locale

class SettingsFragment : Fragment() {

    private var _b: FragmentSettingsBinding? = null
    private val b get() = _b!!
    private lateinit var settings: AppSettings
    private lateinit var rowNotif: ItemSettingBinding
    private lateinit var rowTheme: ItemSettingBinding
    private lateinit var rowLang: ItemSettingBinding

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentSettingsBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext()
        settings = AppSettings(ctx)
        applyTopInset(b.headerSettings)
        b.txtVersion.text = getString(R.string.version_fmt, BuildConfig.VERSION_NAME)

        row(R.drawable.ic_protocol, R.string.vpn_protocol, value = getString(R.string.openvpn), chevron = false) {
            AlertDialog.Builder(ctx).setTitle(R.string.vpn_protocol)
                .setMessage(R.string.protocol_info).setPositiveButton(R.string.ok, null).show()
        }

        val auto = row(R.drawable.ic_bolt, R.string.auto_connect, toggle = true) { }
        auto.toggle.isChecked = settings.autoConnect
        auto.toggle.setOnCheckedChangeListener { _, on -> settings.autoConnect = on }
        auto.root.setOnClickListener { auto.toggle.toggle() }

        rowNotif = row(R.drawable.ic_notifications, R.string.notification, toggle = true) { openNotificationSettings() }
        rowNotif.toggle.setOnClickListener {
            rowNotif.toggle.isChecked = notificationsOn() // real state is changed in system settings
            openNotificationSettings()
        }

        rowTheme = row(R.drawable.ic_theme_light, R.string.app_theme, value = "") { chooseTheme() }
        rowLang = row(R.drawable.ic_globe, R.string.language, value = "") { chooseLanguage() }

        row(R.drawable.ic_lock, R.string.privacy_policy) { openText(R.string.privacy_policy, R.string.privacy_body) }
        row(R.drawable.ic_doc, R.string.terms) { openText(R.string.terms, R.string.terms_body) }
        row(R.drawable.ic_info, R.string.about_us) { startActivity(Intent(ctx, AboutActivity::class.java)) }
        row(R.drawable.ic_help, R.string.contact_support, divider = false) { contactSupport(ctx) }
    }

    override fun onResume() {
        super.onResume()
        if (_b == null) return
        rowNotif.toggle.isChecked = notificationsOn()
        rowTheme.value.text = when (settings.themeMode) {
            "light" -> getString(R.string.theme_light)
            "dark" -> getString(R.string.theme_dark)
            else -> getString(R.string.theme_system)
        }
        rowLang.value.text = if (currentLang() == "hi") getString(R.string.lang_hindi) else getString(R.string.lang_english)
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    private fun row(
        icon: Int, title: Int, value: String? = null, toggle: Boolean = false,
        chevron: Boolean = true, divider: Boolean = true, onClick: () -> Unit
    ): ItemSettingBinding {
        val r = ItemSettingBinding.inflate(layoutInflater, b.rows, false)
        r.icon.setImageResource(icon)
        r.title.setText(title)
        if (value != null) r.value.text = value else r.value.visibility = View.GONE
        r.toggle.visibility = if (toggle) View.VISIBLE else View.GONE
        r.chevron.visibility = if (toggle || !chevron) View.GONE else View.VISIBLE
        r.root.setOnClickListener { onClick() }
        b.rows.addView(r.root)
        if (divider) {
            val d = View(requireContext())
            d.setBackgroundColor(requireContext().getColor(R.color.divider))
            val lp = ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1)
            lp.marginStart = requireContext().dp(62)
            b.rows.addView(d, lp)
        }
        return r
    }

    private fun notificationsOn() = NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()

    private fun openNotificationSettings() {
        val ctx = requireContext()
        val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
        try {
            startActivity(i)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
        }
    }

    private fun chooseTheme() {
        val modes = arrayOf("system", "light", "dark")
        val names = arrayOf(getString(R.string.theme_system), getString(R.string.theme_light), getString(R.string.theme_dark))
        AlertDialog.Builder(requireContext()).setTitle(R.string.app_theme)
            .setSingleChoiceItems(names, modes.indexOf(settings.themeMode).coerceAtLeast(0)) { d, which ->
                d.dismiss()
                settings.themeMode = modes[which]
                IndiaVpnApp.applyTheme(modes[which])
            }.show()
    }

    private fun currentLang(): String {
        val app = AppCompatDelegate.getApplicationLocales()
        val tag = if (!app.isEmpty) app[0]?.language else Locale.getDefault().language
        return if (tag == "hi") "hi" else "en"
    }

    private fun chooseLanguage() {
        val tags = arrayOf("en", "hi")
        val names = arrayOf(getString(R.string.lang_english), getString(R.string.lang_hindi))
        AlertDialog.Builder(requireContext()).setTitle(R.string.language)
            .setSingleChoiceItems(names, tags.indexOf(currentLang())) { d, which ->
                d.dismiss()
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags[which]))
            }.show()
    }

    private fun openText(title: Int, body: Int) {
        startActivity(
            Intent(requireContext(), TextPageActivity::class.java)
                .putExtra("title", title).putExtra("body", body)
        )
    }
}
