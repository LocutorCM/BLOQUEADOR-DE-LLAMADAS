package com.ecaudio.callshield

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ShieldStore {
    private const val PREF = "ec_call_shield"
    private fun prefs(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    private fun readSet(c: Context, key: String): MutableSet<String> =
        prefs(c).getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
    private fun writeSet(c: Context, key: String, values: Set<String>) {
        prefs(c).edit().putStringSet(key, values.toSet()).apply()
    }
    fun normalize(raw: String): String = raw.filter { it.isDigit() }.takeLast(15)
    fun addSeed(c: Context, raw: String) {
        val n = normalize(raw)
        if (n.isNotBlank()) {
            val s = readSet(c, "seeds"); s.add(n); writeSet(c, "seeds", s)
            observeManualBlock(c, n)
        }
    }
    fun seeds(c: Context) = readSet(c, "seeds")
    fun removeSeed(c: Context, raw: String) {
        val n = normalize(raw)
        if (n.isBlank()) return
        val seeds = readSet(c, "seeds")
        seeds.remove(n)
        writeSet(c, "seeds", seeds)
        val learned = readSet(c, "learned")
        learned.remove(n)
        writeSet(c, "learned", learned)
        val observed = readSet(c, "observed")
        observed.remove(n)
        writeSet(c, "observed", observed)
        val blocked = readSet(c, "blocked")
        blocked.remove(n)
        writeSet(c, "blocked", blocked)
    }
    fun clearSeeds(c: Context) {
        prefs(c).edit()
            .remove("seeds")
            .remove("learned")
            .remove("observed")
            .remove("blocked")
            .remove("allowed")
            .apply()
    }
    fun addBlocked(c: Context, raw: String) {
        val n = normalize(raw)
        if (n.isNotBlank()) { val s = readSet(c, "blocked"); s.add(n); writeSet(c, "blocked", s) }
    }
    fun blocked(c: Context) = readSet(c, "blocked")
    fun removeBlocked(c: Context, raw: String) {
        val s = readSet(c, "blocked"); s.remove(normalize(raw)); writeSet(c, "blocked", s)
    }
    fun addAllowed(c: Context, raw: String) {
        val n = normalize(raw)
        if (n.isNotBlank()) { val s = readSet(c, "allowed"); s.add(n); writeSet(c, "allowed", s) }
    }
    fun allowed(c: Context) = readSet(c, "allowed")
    fun removeAllowed(c: Context, raw: String) {
        val s = readSet(c, "allowed")
        s.remove(normalize(raw))
        writeSet(c, "allowed", s)
    }
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", true)
    fun protectBajaCalifornia(c: Context) = prefs(c).getBoolean("protect_baja_california", true)
    fun setProtectBajaCalifornia(c: Context, value: Boolean) {
        prefs(c).edit().putBoolean("protect_baja_california", value).apply()
    }
    fun protectGovernment(c: Context) = prefs(c).getBoolean("protect_government", true)
    fun setProtectGovernment(c: Context, value: Boolean) {
        prefs(c).edit().putBoolean("protect_government", value).apply()
    }

    // Ladas asignadas a localidades de Baja California. 653 se omite porque
    // también cubre localidades de Sonora. La lada no demuestra la ubicación física
    // actual del usuario debido a la portabilidad numérica.
    private val bajaCaliforniaLadas = setOf("616", "646", "658", "661", "663", "664", "665", "686")

    // Conmutadores oficiales publicados por el Gobierno de Baja California y C5.
    // La lista puede ampliarse desde la lista blanca de la aplicación.
    private val officialGovernmentNumbers = setOf(
        "6865581000", "6646242000", "6461723000", "6651037500",
        "6616149700", "6161652464",
        "6865598000", "6865598090", "6646078900", "6646078912",
        "6461723500", "6461723514", "6656549800", "6656549832",
        "6616144900", "6616144906", "6865235400", "6865235404",
        "6161661000"
    )

    private fun nationalNumber(raw: String): String {
        val digits = normalize(raw)
        return when {
            digits.length == 13 && digits.startsWith("521") -> digits.drop(3)
            digits.length == 12 && digits.startsWith("52") -> digits.drop(2)
            else -> digits
        }
    }

    private fun isBajaCaliforniaNumber(raw: String): Boolean {
        val national = nationalNumber(raw)
        return national.length == 10 && national.take(3) in bajaCaliforniaLadas
    }

    private fun isOfficialGovernmentNumber(raw: String): Boolean {
        val national = nationalNumber(raw)
        return national in officialGovernmentNumbers
    }
    fun setEnabled(c: Context, v: Boolean) { prefs(c).edit().putBoolean("enabled", v).apply() }
    fun learning(c: Context) = prefs(c).getBoolean("learning", true)
    fun setLearning(c: Context, v: Boolean) { prefs(c).edit().putBoolean("learning", v).apply() }
    fun autoSimilar(c: Context) = prefs(c).getBoolean("similar", true)
    fun setAutoSimilar(c: Context, v: Boolean) { prefs(c).edit().putBoolean("similar", v).apply() }
    fun history(c: Context): JSONArray = try { JSONArray(prefs(c).getString("history", "[]")) } catch (_: Exception) { JSONArray() }
    fun log(c: Context, number: String, reason: String, blocked: Boolean) {
        val old = history(c); val next = JSONArray()
        next.put(JSONObject().put("number", number).put("reason", reason)
            .put("blocked", blocked).put("time", System.currentTimeMillis()))
        for (i in 0 until minOf(old.length(), 99)) next.put(old.getJSONObject(i))
        prefs(c).edit().putString("history", next.toString()).apply()
    }
    fun learned(c: Context): MutableSet<String> = readSet(c, "learned")
    fun addLearned(c: Context, n: String) {
        val s = learned(c); s.add(n); writeSet(c, "learned", s)
    }
    fun clearHistory(c: Context) { prefs(c).edit().putString("history", "[]").apply() }

    // Hamming distance for equal-length normalized numbers.
    fun distance(a: String, b: String): Int {
        if (a.length != b.length || a.isEmpty()) return Int.MAX_VALUE
        return a.indices.count { a[it] != b[it] }
    }
    fun matchReason(c: Context, number: String): String? {
        if (number.isBlank()) return null
        // Las excepciones protegidas se evalúan antes de cualquier regla de bloqueo.
        if (number in allowed(c)) return null
        if (protectBajaCalifornia(c) && isBajaCaliforniaNumber(number)) return null
        if (protectGovernment(c) && isOfficialGovernmentNumber(number)) return null
        if (number in blocked(c)) return "Número bloqueado manualmente"
        if (number in seeds(c)) return "Patrón que agregaste"
        if (autoSimilar(c)) {
            val candidates = seeds(c) + learned(c)
            if (candidates.any { distance(number, it) in 1..2 })
                return "Número similar (1–2 dígitos diferentes)"
        }
        return null
    }

    // Learn a family only after 3 distinct manually added numbers share a 6-digit
    // prefix or suffix. This is a conservative heuristic, not AI/spam verification.
    fun observeManualBlock(c: Context, number: String) {
        if (!learning(c) || number.length < 8) return
        val observed = readSet(c, "observed"); observed.add(number); writeSet(c, "observed", observed)
        val group = observed.filter { it.length == number.length &&
            (it.take(6) == number.take(6) || it.takeLast(6) == number.takeLast(6)) }
        if (group.distinct().size >= 3) group.forEach { addLearned(c, it) }
    }
}
