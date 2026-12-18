package com.example.courserentable

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Offer(
    val time: Long,
    val price: Double,
    val km: Double,
    val min: Double,
    val net: Double,
    val perHour: Double,
    val perKm: Double,
    val verdict: Int,
    var accepted: Boolean
)

object Store {
    private fun prefs(c: Context) = c.getSharedPreferences("s", Context.MODE_PRIVATE)

    fun setting(c: Context, k: String, d: Double): Double =
        prefs(c).getString(k, null)?.toDoubleOrNull() ?: d

    fun saveLastText(c: Context, t: String) {
        prefs(c).edit().putString("lastText", t.take(1500)).apply()
    }

    fun lastText(c: Context): String = prefs(c).getString("lastText", "") ?: ""

    fun load(c: Context): MutableList<Offer> {
        val out = mutableListOf<Offer>()
        try {
            val a = JSONArray(prefs(c).getString("history", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                out.add(
                    Offer(
                        o.getLong("t"), o.getDouble("p"), o.getDouble("k"), o.getDouble("m"),
                        o.getDouble("n"), o.getDouble("h"), o.getDouble("q"),
                        o.getInt("v"), o.getBoolean("a")
                    )
                )
            }
        } catch (e: Exception) {
        }
        return out
    }

    fun save(c: Context, list: List<Offer>) {
        val a = JSONArray()
        for (x in list.takeLast(300)) {
            val o = JSONObject()
            o.put("t", x.time)
            o.put("p", x.price)
            o.put("k", x.km)
            o.put("m", x.min)
            o.put("n", x.net)
            o.put("h", x.perHour)
            o.put("q", x.perKm)
            o.put("v", x.verdict)
            o.put("a", x.accepted)
            a.put(o)
        }
        prefs(c).edit().putString("history", a.toString()).apply()
    }

    fun add(c: Context, o: Offer) {
        val l = load(c)
        l.add(o)
        save(c, l)
    }

    fun clear(c: Context) {
        prefs(c).edit().remove("history").apply()
    }
}
