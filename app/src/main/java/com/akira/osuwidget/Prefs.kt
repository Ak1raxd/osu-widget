package com.akira.osuwidget

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val appContext = context.applicationContext

    private val sp: SharedPreferences
        get() = appContext.getSharedPreferences("osu_prefs", Context.MODE_PRIVATE)

    private val cache: SharedPreferences
        get() = appContext.getSharedPreferences("osu_cache", Context.MODE_PRIVATE)

    var username: String?
        get() = sp.getString(KEY_USERNAME, null)
        set(value) {
            sp.edit().putString(KEY_USERNAME, value).apply()
        }

    var mode: String
        get() = sp.getString(KEY_MODE, "osu") ?: "osu"
        set(value) {
            sp.edit().putString(KEY_MODE, value).apply()
        }

    var apiBase: String
        get() {
            val saved = sp.getString(KEY_API_BASE, null)
            return if (!saved.isNullOrBlank()) saved else BuildConfig.API_BASE_URL
        }
        set(value) {
            sp.edit().putString(KEY_API_BASE, value.trim().trimEnd('/')).apply()
        }

    var language: String
        get() = sp.getString(KEY_LANGUAGE, "en") ?: "en"
        set(value) {
            sp.edit().putString(KEY_LANGUAGE, value).apply()
        }

    var appliedLanguage: String
        get() = sp.getString(KEY_APPLIED_LANGUAGE, "") ?: ""
        set(value) {
            sp.edit().putString(KEY_APPLIED_LANGUAGE, value).apply()
        }

    var theme: String
        get() = sp.getString(KEY_THEME, "dark") ?: "dark"
        set(value) {
            sp.edit().putString(KEY_THEME, value).apply()
        }

    var onboarded: Boolean
        get() = sp.getBoolean(KEY_ONBOARDED, false)
        set(value) {
            sp.edit().putBoolean(KEY_ONBOARDED, value).apply()
        }

    var avatarUrl: String?
        get() = sp.getString(KEY_AVATAR_URL, null)
        set(value) {
            sp.edit().putString(KEY_AVATAR_URL, value).apply()
        }

    fun statsFor(format: String): Set<String> {
        val raw = sp.getStringSet(statsKey(format), null) ?: defaultStats(format)
        return raw.toSet()
    }

    fun setStats(format: String, stats: Set<String>) {
        sp.edit().putStringSet(statsKey(format), stats.toSet()).apply()
    }

    fun presetFor(format: String): Int = sp.getInt(presetKey(format), 0)

    fun setPreset(format: String, index: Int) {
        sp.edit().putInt(presetKey(format), index).apply()
    }

    fun fontScaleFor(format: String): Float {
        val key = fontScaleKey(format)
        if (sp.contains(key)) return sp.getFloat(key, 1f)
        val legacy = sp.getString(legacyFontKey(format), null)
        return when (legacy) {
            "small" -> 0.85f
            "large" -> 1.2f
            else -> 1f
        }
    }

    fun setFontScale(format: String, value: Float) {
        val clamped = value.coerceIn(FontScale.MIN, FontScale.MAX)
        sp.edit().putFloat(fontScaleKey(format), clamped).apply()
    }

    fun saveStats(stats: Stats) {
        cache.edit().putString(KEY_STATS_JSON, stats.toJson().toString()).apply()
    }

    val cachedStats: Stats?
        get() {
            val raw = cache.getString(KEY_STATS_JSON, null) ?: return null
            return runCatching { Stats.fromJson(raw) }.getOrNull()
        }

    private fun statsKey(format: String): String =
        if (format == "small") KEY_STATS_SMALL else KEY_STATS_WIDE

    private fun presetKey(format: String): String =
        if (format == "small") KEY_PRESET_SMALL else KEY_PRESET_WIDE

    private fun fontScaleKey(format: String): String =
        if (format == "small") KEY_FONT_SCALE_SMALL else KEY_FONT_SCALE_WIDE

    private fun legacyFontKey(format: String): String =
        if (format == "small") KEY_FONT_SMALL else KEY_FONT_WIDE

    private fun defaultStats(format: String): Set<String> =
        if (format == "small") DEFAULT_STATS_SMALL else DEFAULT_STATS_WIDE

    companion object {
        private const val KEY_USERNAME = "username"
        private const val KEY_MODE = "mode"
        private const val KEY_API_BASE = "api_base"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_APPLIED_LANGUAGE = "applied_language"
        private const val KEY_THEME = "theme"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_AVATAR_URL = "avatar_url"
        private const val KEY_STATS_WIDE = "stats_wide"
        private const val KEY_STATS_SMALL = "stats_small"
        private const val KEY_PRESET_WIDE = "preset_wide"
        private const val KEY_PRESET_SMALL = "preset_small"
        private const val KEY_FONT_WIDE = "font_wide"
        private const val KEY_FONT_SMALL = "font_small"
        private const val KEY_FONT_SCALE_WIDE = "font_scale_wide"
        private const val KEY_FONT_SCALE_SMALL = "font_scale_small"
        private const val KEY_STATS_JSON = "stats_json"

        val DEFAULT_STATS_WIDE: Set<String> =
            setOf("avatar", "pp", "best_pp", "global_rank", "accuracy", "play_count", "country_rank")
        val DEFAULT_STATS_SMALL: Set<String> =
            setOf("pp", "best_pp", "global_rank", "accuracy")
    }
}
