package com.indiavpn.lite.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.indiavpn.lite.R
import com.indiavpn.lite.databinding.ActivityTextPageBinding
import com.indiavpn.lite.util.applyBottomInset
import com.indiavpn.lite.util.setupHeader

/** Shows an offline text page (Privacy Policy / Terms). Extras: "title" and "body" string resource ids. */
class TextPageActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val b = ActivityTextPageBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupHeader(b.header, intent.getIntExtra("title", R.string.privacy_policy))
        applyBottomInset(b.root)
        b.txtBody.setText(intent.getIntExtra("body", R.string.privacy_body))
    }
}
