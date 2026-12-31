package com.personal.blocker

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/**
 * The blocklist, the on/off switch and today's block counts, kept in
 * SharedPreferences on this phone. The app and the service share it.
 */
object Store {
    private lateinit var prefs: SharedPreferences

    private val _sites = MutableStateFlow<List<String>>(emptyList())
    val sites: StateFlow<List<String>> = _sites

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled

    @Synchronized
    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences("blocker", Context.MODE_PRIVATE)
        _sites.value = prefs.getString("sites", "")!!.split('\n').filter { it.isNotBlank() }
        _enabled.value = prefs.getBoolean("enabled", true)
    }

    fun setEnabled(on: Boolean) {
        _enabled.value = on
        prefs.edit().putBoolean("enabled", on).apply()
    }

    /** Adds [domain] at [index] (default: the end). Returns false if it is already listed. */
    @Synchronized
    fun add(domain: String, index: Int = _sites.value.size): Boolean {
        val list = _sites.value
        if (domain in list) return false
        val next = list.toMutableList().apply { add(index.coerceIn(0, size), domain) }
        save(next)
        return true
    }

    @Synchronized
    fun remove(domain: String): Int {
        val i = _sites.value.indexOf(domain)
        if (i >= 0) save(_sites.value - domain)
        return i
    }

    private fun save(list: List<String>) {
        _sites.value = list
        prefs.edit().putString("sites", list.joinToString("\n")).apply()
    }

    /** Records one block of [site] today and returns today's count for it. */
    @Synchronized
    fun recordBlock(site: String): Int {
        val today = LocalDate.now().toString()
        val e = prefs.edit()
        if (prefs.getString("count_day", null) != today) {
            prefs.all.keys.filter { it.startsWith("count:") }.forEach { e.remove(it) }
            e.putString("count_day", today)
        }
        val key = "count:$site"
        val n = (if (prefs.getString("count_day", null) == today) prefs.getInt(key, 0) else 0) + 1
        e.putInt(key, n).apply()
        return n
    }

    fun countToday(site: String): Int =
        if (prefs.getString("count_day", null) == LocalDate.now().toString()) prefs.getInt("count:$site", 0) else 0
}
