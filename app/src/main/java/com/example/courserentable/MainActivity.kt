package com.example.courserentable

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val bgC = Color.parseColor("#0E1411")
    private val cardC = Color.parseColor("#18211C")
    private val ink = Color.parseColor("#ECF1ED")
    private val muted = Color.parseColor("#9CAAA1")
    private val green = Color.parseColor("#5FD68C")
    private val red = Color.parseColor("#FF8478")
    private val edits = LinkedHashMap<String, EditText>()
    private lateinit var status: TextView
    private lateinit var summary: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun label(t: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = t
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun params(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(top) }

    private fun button(t: String, fill: Int, textColor: Int) = Button(this).apply {
        text = t
        setAllCaps(false)
        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor)
        stateListAnimator = null
        background = shape(fill, 14)
        minHeight = dp(52)
    }

    private fun serviceOn(): Boolean {
        val s = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return s.contains(packageName + "/")
    }

    private fun refreshSummary() {
        summary.text = "Rentable à partir de " + edits["oh"]?.text +
            " €/h et " + edits["ok"]?.text + " €/km net"
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        actionBar?.hide()
        window.statusBarColor = bgC
        window.navigationBarColor = bgC
        val p = getSharedPreferences("s", MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(48), dp(20), dp(32))
        }
        root.addView(label("Course rentable", 30f, ink, true))
        root.addView(
            label("Verdict instantané sur chaque offre Uber et Bolt", 14f, muted, false)
                .apply { setPadding(0, dp(4), 0, dp(4)) }
        )

        status = label("", 15f, ink, true).apply {
            background = shape(cardC, 14)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        root.addView(status, params(16))

        val labels = linkedMapOf(
            "ckm" to "Coût du véhicule (€/km)",
            "com" to "Commission (%)",
            "oh" to "Objectif net (€/h)",
            "ok" to "Objectif net (€/km)"
        )
        val defaults = mapOf("ckm" to "0.20", "com" to "0", "oh" to "30", "ok" to "1")

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = shape(cardC, 16)
            setPadding(dp(16), dp(8), dp(16), dp(20))
        }
        card.addView(label("Tes réglages", 17f, ink, true).apply { setPadding(0, dp(8), 0, dp(2)) })
        for ((k, l) in labels) {
            card.addView(label(l, 13f, muted, false).apply { setPadding(0, dp(14), 0, dp(6)) })
            val e = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setText(p.getString(k, defaults[k]))
                setTextColor(ink)
                textSize = 18f
                background = shape(bgC, 10)
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            edits[k] = e
            card.addView(e)
        }
        root.addView(card, params(14))

        summary = label("", 14f, muted, false).apply { setPadding(dp(4), 0, dp(4), 0) }
        root.addView(summary, params(12))
        refreshSummary()

        val save = button("Enregistrer", green, bgC)
        save.setOnClickListener {
            val ed = p.edit()
            for ((k, e) in edits) ed.putString(k, e.text.toString().replace(',', '.'))
            ed.apply()
            refreshSummary()
            Toast.makeText(this, "Enregistré", Toast.LENGTH_SHORT).show()
        }
        root.addView(save, params(16))

        val open = button("Activer le service d’accessibilité", cardC, ink)
        open.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        root.addView(open, params(10))

        root.addView(
            label("La bulle s’affiche en haut de l’écran quand une offre apparaît dans Uber ou Bolt.", 12f, muted, false)
                .apply { setPadding(dp(4), 0, dp(4), 0) },
            params(18)
        )

        setContentView(ScrollView(this).apply {
            setBackgroundColor(bgC)
            isFillViewport = true
            addView(root)
        })
    }

    override fun onResume() {
        super.onResume()
        val on = serviceOn()
        status.text = if (on) "● Service actif : la bulle s’affiche sur les offres"
        else "● Service inactif : active-le pour voir la bulle"
        status.setTextColor(if (on) green else red)
    }
}
