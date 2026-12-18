package com.example.courserentable

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView

class ScanService : AccessibilityService() {
    private var bubble: TextView? = null
    private var last = ""
    private val wm get() = getSystemService(WINDOW_SERVICE) as WindowManager

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        val root = rootInActiveWindow ?: return
        val sb = StringBuilder()
        collect(root, sb)
        val text = sb.toString()
        if (text == last) return
        last = text
        val r = parse(text)
        if (r == null) hide() else show(r)
    }

    override fun onInterrupt() { hide() }

    override fun onDestroy() {
        hide()
        super.onDestroy()
    }

    private fun collect(n: AccessibilityNodeInfo?, sb: StringBuilder) {
        if (n == null) return
        n.text?.let { sb.append(it).append('\n') }
        for (i in 0 until n.childCount) collect(n.getChild(i), sb)
    }

    private fun num(s: String) = s.replace(',', '.').toDouble()

    // Retourne [prix, km course, min course, km approche, min approche]
    private fun parse(t: String): DoubleArray? {
        val price = Regex("(\\d+[.,]\\d{2})\\s*€|€\\s*(\\d+[.,]\\d{2})").find(t) ?: return null
        val pv = num(price.groupValues[1].ifEmpty { price.groupValues[2] })
        val legs = Regex("(\\d+)\\s*min[^\\d]{0,6}(\\d+(?:[.,]\\d+)?)\\s*km").findAll(t).toList()
        if (legs.size < 2) return null
        val a = legs[0]
        val c = legs[1]
        return doubleArrayOf(
            pv,
            num(c.groupValues[2]), num(c.groupValues[1]),
            num(a.groupValues[2]), num(a.groupValues[1])
        )
    }

    private fun show(r: DoubleArray) {
        val p = getSharedPreferences("s", MODE_PRIVATE)
        fun g(k: String, d: Double) = p.getString(k, null)?.toDoubleOrNull() ?: d
        val ckm = g("ckm", 0.2)
        val com = g("com", 0.0)
        val oh = g("oh", 15.0)
        val ok = g("ok", 0.8)
        val km = r[1] + r[3]
        val min = r[2] + r[4]
        val net = r[0] * (1 - com / 100) - km * ckm
        val nh = net / (min / 60)
        val nk = net / km
        val (label, color) = when {
            nh >= oh && nk >= ok -> "✓ RENTABLE" to Color.rgb(27, 127, 69)
            net > 0 && nh >= oh * 0.8 -> "≈ LIMITE" to Color.rgb(154, 106, 0)
            else -> "✗ PAS RENTABLE" to Color.rgb(191, 51, 40)
        }
        val v = bubble ?: TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(32, 20, 32, 20)
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            )
            lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            lp.y = 200
            wm.addView(this, lp)
            bubble = this
        }
        v.text = String.format("%s\n%.1f €/h · %.2f €/km", label, nh, nk)
        v.setBackgroundColor(color)
    }

    private fun hide() {
        bubble?.let {
            try { wm.removeView(it) } catch (_: Exception) {}
        }
        bubble = null
    }
}
