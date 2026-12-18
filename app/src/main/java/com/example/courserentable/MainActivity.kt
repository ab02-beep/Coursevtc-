package com.example.courserentable

import android.app.Activity
import android.content.Intent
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
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = getSharedPreferences("s", MODE_PRIVATE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }
        val labels = linkedMapOf(
            "ckm" to "Coût véhicule (€/km)",
            "com" to "Commission (%)",
            "oh" to "Objectif net (€/h)",
            "ok" to "Objectif net (€/km)"
        )
        val defaults = mapOf("ckm" to "0.20", "com" to "0", "oh" to "15", "ok" to "0.8")
        val edits = HashMap<String, EditText>()

        root.addView(TextView(this).apply { text = "Course rentable"; textSize = 24f })
        for ((k, l) in labels) {
            root.addView(TextView(this).apply { text = l })
            val e = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setText(p.getString(k, defaults[k]))
            }
            edits[k] = e
            root.addView(e)
        }
        root.addView(Button(this).apply {
            text = "Enregistrer"
            setOnClickListener {
                val ed = p.edit()
                for ((k, e) in edits) ed.putString(k, e.text.toString().replace(',', '.'))
                ed.apply()
                Toast.makeText(this@MainActivity, "Enregistré", Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(Button(this).apply {
            text = "Activer le service d’accessibilité"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
