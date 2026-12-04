package com.indiavpn.lite.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.indiavpn.lite.R
import com.indiavpn.lite.databinding.ViewHeaderBinding

/** Opens the user's email app with the support address filled in. */
fun contactSupport(context: Context) {
    val email = context.getString(R.string.contact_email)
    val subject = Uri.encode(context.getString(R.string.app_name) + " support")
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email?subject=$subject"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.no_mail_app, Toast.LENGTH_LONG).show()
    }
}

/** Blue header used by About / Log / FAQ / text pages. */
fun AppCompatActivity.setupHeader(header: ViewHeaderBinding, titleRes: Int) {
    header.txtTitle.setText(titleRes)
    header.btnBack.setOnClickListener { finish() }
    applyTopInset(header.root)
}

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
