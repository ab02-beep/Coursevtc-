package com.example.courserentable

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val bgC = Color.parseColor("#0E1411")
    private val cardC = Color.parseColor("#18211C")
    private val ink = Color.parseColor("#ECF1ED")
    private val muted = Color.parseColor("#9CAAA1")
    private val green = Color.parseColor("#5FD68C")
    private val amber = Color.parseColor("#F0BE4A")
    private val red = Color.parseColor("#FF8478")
    private val edits = LinkedHashMap<String, EditText>()
    private lateinit var status: TextView
    private lateinit var summary: TextView
    private lateinit var bilanText: TextView
    private lateinit var histList: LinearLayout
    private lateinit var diagText: TextView
    private lateinit var swapBox: CheckBox
    private var current = mutableListOf<Offer>()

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

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = shape(cardC, 16)
        setPadding(dp(16), dp(12), dp(16), dp(16))
    }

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

    private fun buildBilan(all: List<Offer>) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        val today = all.filter { it.time >= start }
        val good = today.count { it.verdict == 2 }
        val acc = today.filter { it.accepted }
        val net = acc.sumOf { it.net }
        val km = acc.sumOf { it.km }
        val hours = acc.sumOf { it.min } / 60.0
        val pct = if (today.isEmpty()) 0 else good * 100 / today.size
        val real = if (hours > 0) net / hours else 0.0
        bilanText.text = String.format(
            "Offres vues : %d (rentables : %d, soit %d %%)\nCourses acceptées : %d\nGain net : %.2f €\nDistance : %.1f km · Durée : %.1f h\nNet réel : %.1f €/h",
            today.size, good, pct, acc.size, net, km, hours, real
        )
    }

    private fun refresh() {
        current = Store.load(this)
        buildBilan(current)
        histList.removeAllViews()
        if (current.isEmpty()) {
            histList.addView(label("Aucune offre pour l’instant.", 14f, muted, false))
        }
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        for (x in current.takeLast(15).reversed()) {
            val mark = when (x.verdict) {
                2 -> "✓"
                1 -> "≈"
                else -> "✗"
            }
            val col = when (x.verdict) {
                2 -> green
                1 -> amber
                else -> red
            }
            val cb = CheckBox(this)
            cb.text = String.format(
                "%s  %s  %.2f €  ·  %.1f €/h  ·  %.2f €/km",
                fmt.format(Date(x.time)), mark, x.price, x.perHour, x.perKm
            )
            cb.setTextColor(col)
            cb.textSize = 14f
            cb.buttonTintList = ColorStateList.valueOf(green)
            cb.isChecked = x.accepted
            cb.setOnCheckedChangeListener { _, checked ->
                x.accepted = checked
                Store.save(this, current)
                buildBilan(current)
            }
            histList.addView(cb)
        }
        diagText.text = Store.lastText(this)
            .ifEmpty { "Rien lu pour l’instant. Ouvre une offre dans Uber ou Bolt." }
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

        val open = button("Activer le service d’accessibilité", cardC, ink)
        open.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        root.addView(open, params(10))

        // Bilan du jour
        val bilanCard = card()
        bilanCard.addView(label("Bilan du jour", 17f, ink, true))
        bilanText = label("", 14f, ink, false).apply { setPadding(0, dp(8), 0, 0) }
        bilanCard.addView(bilanText)
        root.addView(bilanCard, params(14))

        // Réglages
        val labels = linkedMapOf(
            "ckm" to "Coût du véhicule (€/km)",
            "com" to "Commission (%)",
            "oh" to "Objectif net (€/h)",
            "ok" to "Objectif net (€/km)"
        )
        val defaults = mapOf("ckm" to "0.20", "com" to "0", "oh" to "30", "ok" to "1")
        val setCard = card()
        setCard.addView(label("Tes réglages", 17f, ink, true))
        for ((k, l) in labels) {
            setCard.addView(label(l, 13f, muted, false).apply { setPadding(0, dp(14), 0, dp(6)) })
            val e = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setText(p.getString(k, defaults[k]))
                setTextColor(ink)
                textSize = 18f
                background = shape(bgC, 10)
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            edits[k] = e
            setCard.addView(e)
        }
        swapBox = CheckBox(this)
        swapBox.text = "Inverser approche et course (si les chiffres sont à l’envers)"
        swapBox.setTextColor(ink)
        swapBox.textSize = 14f
        swapBox.buttonTintList = ColorStateList.valueOf(green)
        swapBox.isChecked = (p.getString("swap", "0") ?: "0") == "1"
        setCard.addView(swapBox, params(14))
        root.addView(setCard, params(14))

        summary = label("", 14f, muted, false).apply { setPadding(dp(4), 0, dp(4), 0) }
        root.addView(summary, params(12))
        refreshSummary()

        val save = button("Enregistrer", green, bgC)
        save.setOnClickListener {
            val ed = p.edit()
            for ((k, e) in edits) ed.putString(k, e.text.toString().replace(',', '.'))
            ed.putString("swap", if (swapBox.isChecked) "1" else "0")
            ed.apply()
            refreshSummary()
            Toast.makeText(this, "Enregistré", Toast.LENGTH_SHORT).show()
        }
        root.addView(save, params(14))

        // Historique
        val histCard = card()
        histCard.addView(label("Dernières offres", 17f, ink, true))
        histCard.addView(
            label("Coche celles que tu as acceptées pour le bilan.", 13f, muted, false)
                .apply { setPadding(0, dp(4), 0, dp(8)) }
        )
        histList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        histCard.addView(histList)
        val clear = button("Vider l’historique", bgC, red)
        clear.setOnClickListener {
            Store.clear(this)
            refresh()
        }
        histCard.addView(clear, params(12))
        root.addView(histCard, params(20))

        // Diagnostic
        val diagCard = card()
        diagCard.addView(label("Dernière offre lue", 17f, ink, true))
        diagCard.addView(
            label("Si la bulle se trompe, copie ce texte et envoie-le à Claude.", 13f, muted, false)
                .apply { setPadding(0, dp(4), 0, dp(8)) }
        )
        diagText = label("", 12f, ink, false)
        diagText.setTextIsSelectable(true)
        diagCard.addView(diagText)
        val copy = button("Copier le texte", bgC, ink)
        copy.setOnClickListener {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("offre", Store.lastText(this)))
            Toast.makeText(this, "Copié", Toast.LENGTH_SHORT).show()
        }
        diagCard.addView(copy, params(12))
        root.addView(diagCard, params(14))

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
        refresh()
    }
}
