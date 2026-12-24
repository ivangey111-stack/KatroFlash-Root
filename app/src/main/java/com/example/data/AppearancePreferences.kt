package com.example.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val key: String) {
    AMOLED_MONO("amoled_mono"),
    PURE_WHITE("pure_white"),
    CUSTOM_ACCENT("custom_accent"),
    ;

    companion object {
        fun fromKey(value: String?): ThemeMode = entries.firstOrNull { it.key == value } ?: AMOLED_MONO
    }
}

enum class GeometryStyle(val key: String) {
    CLASSIC_M3("classic_m3"),
    EXPRESSIVE_M3("expressive_m3"),
    ;

    companion object {
        fun fromKey(value: String?): GeometryStyle = entries.firstOrNull { it.key == value } ?: CLASSIC_M3
    }
}

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.AMOLED_MONO,
    val geometryStyle: GeometryStyle = GeometryStyle.CLASSIC_M3,
    val dynamicColorsEnabled: Boolean = false,
    val customAccentArgb: Int = 0xFFFFFFFF.toInt(),
)

class AppearancePreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppearanceSettings> = _settings.asStateFlow()

    private fun readSettings(): AppearanceSettings = AppearanceSettings(
        themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.AMOLED_MONO.key)),
        geometryStyle = GeometryStyle.fromKey(prefs.getString(KEY_GEOMETRY_STYLE, GeometryStyle.CLASSIC_M3.key)),
        dynamicColorsEnabled = prefs.getBoolean(KEY_DYNAMIC_COLORS, false),
        customAccentArgb = prefs.getInt(KEY_CUSTOM_ACCENT, 0xFFFFFFFF.toInt()),
    )

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit {
            putString(KEY_THEME_MODE, mode.key)
            if (mode != ThemeMode.CUSTOM_ACCENT) {
                // Keep dynamic colors separate toggle; turning on Pure White/Amoled works seamlessly
            }
        }
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setGeometryStyle(style: GeometryStyle) {
        prefs.edit { putString(KEY_GEOMETRY_STYLE, style.key) }
        _settings.value = _settings.value.copy(geometryStyle = style)
    }

    fun setDynamicColorsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DYNAMIC_COLORS, enabled) }
        _settings.value = _settings.value.copy(dynamicColorsEnabled = enabled)
    }

    fun setCustomAccentArgb(argb: Int) {
        prefs.edit {
            putInt(KEY_CUSTOM_ACCENT, argb)
            putString(KEY_THEME_MODE, ThemeMode.CUSTOM_ACCENT.key)
            putBoolean(KEY_DYNAMIC_COLORS, false)
        }
        _settings.value = _settings.value.copy(
            customAccentArgb = argb,
            themeMode = ThemeMode.CUSTOM_ACCENT,
            dynamicColorsEnabled = false,
        )
    }

    fun getLastInstalledPackage(): String = prefs.getString(KEY_LAST_INSTALLED_PKG, "") ?: ""

    fun setLastInstalledPackage(packageName: String) {
        prefs.edit { putString(KEY_LAST_INSTALLED_PKG, packageName) }
    }

    companion object {
        private const val PREFS_NAME = "katroflash_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_GEOMETRY_STYLE = "geometry_style"
        private const val KEY_DYNAMIC_COLORS = "dynamic_colors_enabled"
        private const val KEY_CUSTOM_ACCENT = "custom_accent_argb"
        private const val KEY_LAST_INSTALLED_PKG = "last_installed_package"
    }
}
