package com.indiavpn.lite.util

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Pads [root] by the system bars' insets, ADDED ON TOP of whatever padding it
 * already has -- captured once, before any insets are applied -- so a layout
 * that sets its own android:padding for visual spacing (e.g. a form with
 * 32dp all around) keeps that spacing instead of having it overwritten down
 * to just the inset amount.
 *
 * Android 15 (API 35) started forcing edge-to-edge for apps targeting it, but
 * still allowed opting back out via R.attr#windowOptOutEdgeToEdgeEnforcement.
 * Android 16 (API 36) removes that opt-out entirely -- every app targeting 36
 * draws edge-to-edge with no way back, so every screen needs to consume the
 * system bar insets itself or its content can end up hidden behind them.
 */
fun applyEdgeToEdgeInsets(root: View) {
    val initialLeft = root.paddingLeft
    val initialTop = root.paddingTop
    val initialRight = root.paddingRight
    val initialBottom = root.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        view.setPadding(
            initialLeft + bars.left,
            initialTop + bars.top,
            initialRight + bars.right,
            initialBottom + bars.bottom
        )
        insets
    }
}

/** Adds the status-bar height on top of the view's own top padding (for blue headers drawn under the status bar). */
fun applyTopInset(view: View) {
    val initialTop = view.paddingTop
    ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        v.setPadding(v.paddingLeft, initialTop + bars.top, v.paddingRight, v.paddingBottom)
        insets
    }
    ViewCompat.requestApplyInsets(view)
}

/** Adds the navigation-bar height below the view's own bottom padding. */
fun applyBottomInset(view: View) {
    val initialBottom = view.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, initialBottom + bars.bottom)
        insets
    }
    ViewCompat.requestApplyInsets(view)
}
