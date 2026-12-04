package com.indiavpn.lite.ui

import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.ImageViewCompat
import android.content.res.ColorStateList
import com.indiavpn.lite.BuildConfig
import com.indiavpn.lite.R
import com.indiavpn.lite.databinding.ActivityAboutBinding
import com.indiavpn.lite.util.applyBottomInset
import com.indiavpn.lite.util.dp
import com.indiavpn.lite.util.setupHeader

class AboutActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val b = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeader(b.header, R.string.about_us)
        applyBottomInset(b.root)
        b.txtAboutVersion.text = getString(R.string.version_fmt, BuildConfig.VERSION_NAME)

        listOf(R.string.about_1, R.string.about_2, R.string.about_3, R.string.about_4).forEach { res ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(7), 0, dp(7))
            }
            val icon = ImageView(this).apply {
                setImageResource(R.drawable.ic_check_circle)
                ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(getColor(R.color.statusOnline)))
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(24), dp(24)))
            val tv = TextView(this).apply {
                setText(res)
                textSize = 15f
                setTextColor(getColor(R.color.textPrimary))
            }
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.marginStart = dp(12)
            row.addView(tv, lp)
            b.aboutChecks.addView(row)
        }
    }
}
