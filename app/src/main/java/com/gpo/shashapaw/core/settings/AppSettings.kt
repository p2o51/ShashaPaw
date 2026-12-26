package com.gpo.shashapaw.core.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Observable app settings (SharedPreferences-backed).
 * Feature packages register their own keys via [register] without editing this file.
 */
object AppSettings {
    private lateinit var prefs: SharedPreferences

    class Key<T>(val name: String, val default: T) {
        internal val flow = MutableStateFlow(default)
        val state: StateFlow<T> get() = flow.asStateFlow()
        val value: T get() = flow.value
    }

    private val keys = mutableListOf<Key<*>>()
    private fun <T> key(name: String, default: T): Key<T> = Key(name, default).also { keys += it }

    fun <T> register(name: String, default: T): Key<T> = Key(name, default).also {
        keys += it
        if (::prefs.isInitialized) load(it)
    }

    /** 0 = 跟随系统, 1 = 浅色, 2 = 深色 */
    val themeMode = key("theme_mode", 0)
    val dynamicColor = key("dynamic_color", true)
    /** Default warm coral/indigo-neutral fallback seed when dynamic color is off. */
    val seedColor = key("seed_color", 0xFF4F6DF5.toInt())
    val coverColor = key("cover_color", true)

    fun init(context: Context) {
        prefs = context.getSharedPreferences("shashapaw_settings", Context.MODE_PRIVATE)
        keys.forEach { load(it) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> load(k: Key<T>) {
        val v: Any? = when (val d = k.default) {
            is Boolean -> prefs.getBoolean(k.name, d)
            is Int -> prefs.getInt(k.name, d)
            is Long -> prefs.getLong(k.name, d)
            is Float -> prefs.getFloat(k.name, d)
            is String -> prefs.getString(k.name, d)
            else -> d
        }
        k.flow.value = v as T
    }

    fun <T> set(k: Key<T>, value: T) {
        k.flow.value = value
        if (!::prefs.isInitialized) return
        prefs.edit().apply {
            when (value) {
                is Boolean -> putBoolean(k.name, value)
                is Int -> putInt(k.name, value)
                is Long -> putLong(k.name, value)
                is Float -> putFloat(k.name, value)
                is String -> putString(k.name, value)
            }
        }.apply()
    }
}
