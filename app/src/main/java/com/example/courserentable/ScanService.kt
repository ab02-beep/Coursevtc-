package com.example.courserentable

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import java.util.Locale

class ScanService : AccessibilityService() {
    private var bubble: TextView? = null
    private var last = ""
    private var lastKey = ""
    private var lastKeyTime = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val autoHide = Runnable { hide() }
    private val wm get() = getSystemService(WINDOW_SERVICE) as WindowManager

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        val root = rootInActiveWindow ?: return
        val sb = StringBuilder()
        collect(root, sb)
        val text = sb.toString()
        if (text == last) return
        last = text
        val swap = Store.setting(this, "swap", 0.0) > 0.5
        val r = parse(text, swap)
        if (r == null) {
            hide()
            if (text.contains("€") && text.contains("km")) Store.saveLastText(this, text)
            return
        }
        Store.saveLastText(this, text)
        show(r)
    }

    override fun onInterrupt() {
        hide()
    }

    override fun onDestroy() {
        hide()
        super.onDestroy()
    }

    private fun collect(n: AccessibilityNodeInfo?, sb: StringBuilder) {
        if (n == null) return
        val t = n.text ?: n.contentDescription
        if (t != null) sb.append(t).append('\n')
        for (i in 0 until n.childCount) collect(n.getChild(i), sb)
    }

    private fun num(s: String) = s.replace(',', '.').toDouble()

    // Retourne [prix, km course, min course, km approche, min approche]
    private fun parse(t: String, swap: Boolean): DoubleArray? {
        val price = Regex("(\\d+(?:[.,]\\d{1,2})?)\\s*€|€\\s*(\\d+(?:[.,]\\d{1,2})?)").find(t) ?: return null
        val pv = num(price.groupValues[1].ifEmpty { price.groupValues[2] })

        // Chaque étape : [minutes, km]
        var legs = Regex("(\\d+)\\s*min[^\\d]{0,8}(\\d+(?:[.,]\\d+)?)\\s*km").findAll(t)
            .map { doubleArrayOf(num(it.groupValues[1]), num(it.groupValues[2])) }.toList()
        if (legs.size < 2) {
            legs = Regex("(\\d+(?:[.,]\\d+)?)\\s*km[^\\d]{0,8}(\\d+)\\s*min").findAll(t)
                .map { doubleArrayOf(num(it.groupValues[2]), num(it.groupValues[1])) }.toList()
        }
        if (legs.isEmpty()) return null

        val a: DoubleArray
        val c: DoubleArray
        if (legs.size == 1) {
            a = doubleArrayOf(0.0, 0.0)
            c = legs[0]
        } else if (swap) {
            a = legs[1]
            c = legs[0]
        } else {
            a = legs[0]
            c = legs[1]
        }
        return doubleArrayOf(pv, c[1], c[0], a[1], a[0])
    }

    private fun show(r: DoubleArray) {
        val ckm = Store.setting(this, "ckm", 0.2)
        val com = Store.setting(this, "com", 0.0)
        val oh = Store.setting(this, "oh", 30.0)
        val ok = Store.setting(this, "ok", 1.0)
        val km = r[1] + r[3]
        val min = r[2] + r[4]
        if (r[0] <= 0 || km <= 0 || min <= 0) return
        val net = r[0] * (1 - com / 100) - km * ckm
        val nh = net / (min / 60)
        val nk = net / km
        val verdict = when {
            nh >= oh && nk >= ok -> 2
            net > 0 && nh >= oh * 0.8 -> 1
            else -> 0
        }

        val key = String.format(Locale.US, "%.2f|%.1f|%.0f|%.1f|%.0f", r[0], r[1], r[2], r[3], r[4])
        val now = System.currentTimeMillis()
        if (key != lastKey || now - lastKeyTime > 60000) {
            Store.add(this, Offer(now, r[0], km, min, net, nh, nk, verdict, false))
        }
        lastKey = key
        lastKeyTime = now

        val label = when (verdict) {
            2 -> "✓ RENTABLE"
            1 -> "≈ LIMITE"
            else -> "✗ PAS RENTABLE"
        }
        val color = when (verdict) {
            2 -> Color.rgb(27, 127, 69)
            1 -> Color.rgb(154, 106, 0)
            else -> Color.rgb(191, 51, 40)
        }
        val txt = String.format(
            "%s\nGain net %.2f € (prix %.2f €)\n%.1f €/h · %.2f €/km\n%.1f km · %d min",
            label, net, r[0], nh, nk, km, min.toInt()
        )

        val view = bubble ?: TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(40, 24, 40, 24)
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            )
            lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            lp.y = 160
            wm.addView(this, lp)
            bubble = this
        }
        view.text = txt
        view.background = GradientDrawable().apply {
            setColor(color)
            cornerRadius = 40f
        }
        handler.removeCallbacks(autoHide)
        handler.postDelayed(autoHide, 20000)
    }

    private fun hide() {
        handler.removeCallbacks(autoHide)
        bubble?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {
            }
        }
        bubble = null
    }
}
