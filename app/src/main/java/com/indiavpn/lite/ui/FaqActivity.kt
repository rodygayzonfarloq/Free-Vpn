package com.indiavpn.lite.ui

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.ImageViewCompat
import android.content.res.ColorStateList
import com.indiavpn.lite.R
import com.indiavpn.lite.databinding.ActivityFaqBinding
import com.indiavpn.lite.util.applyBottomInset
import com.indiavpn.lite.util.contactSupport
import com.indiavpn.lite.util.dp
import com.indiavpn.lite.util.setupHeader

class FaqActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val b = ActivityFaqBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeader(b.header, R.string.faq_title)
        applyBottomInset(b.root)
        b.btnMoreHelp.setOnClickListener { contactSupport(this) }

        val qa = listOf(
            R.string.faq_q1 to R.string.faq_a1, R.string.faq_q2 to R.string.faq_a2,
            R.string.faq_q3 to R.string.faq_a3, R.string.faq_q4 to R.string.faq_a4,
            R.string.faq_q5 to R.string.faq_a5, R.string.faq_q6 to R.string.faq_a6,
            R.string.faq_q7 to R.string.faq_a7
        )
        for ((q, a) in qa) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card)
                setPadding(dp(16), dp(14), dp(16), dp(14))
                isClickable = true
                isFocusable = true
            }
            val head = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val question = TextView(this).apply {
                setText(q)
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(getColor(R.color.textPrimary))
            }
            head.addView(question, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val chevron = ImageView(this).apply {
                setImageResource(R.drawable.ic_chevron_right)
                rotation = 90f
                ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(getColor(R.color.gray)))
            }
            head.addView(chevron, LinearLayout.LayoutParams(dp(22), dp(22)))
            val answer = TextView(this).apply {
                setText(a)
                textSize = 14f
                visibility = View.GONE
                setTextColor(getColor(R.color.gray))
                setPadding(0, dp(10), 0, 0)
            }
            card.addView(head)
            card.addView(answer)
            card.setOnClickListener {
                val open = answer.visibility != View.VISIBLE
                answer.visibility = if (open) View.VISIBLE else View.GONE
                chevron.rotation = if (open) 270f else 90f
            }
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = dp(4)
            lp.bottomMargin = dp(4)
            b.faqList.addView(card, lp)
        }
    }
}
