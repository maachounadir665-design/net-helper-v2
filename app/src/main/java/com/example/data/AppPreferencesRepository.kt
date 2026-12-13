package com.example.data

import android.content.Context
import com.example.domain.SsidConverter.ConversionFormat
import java.util.Locale

data class UserPreferences(
  val isDarkTheme: Boolean = true,
  val languageCode: String = defaultLanguageCode(),
  val conversionFormat: ConversionFormat = ConversionFormat.FH_TO_WLAN,
  val isRadarExpanded: Boolean = true,
) {
  companion object {
    fun defaultLanguageCode(locale: Locale = Locale.getDefault()): String {
      return when (locale.language.lowercase(Locale.ROOT)) {
        "ar" -> "ar"
        "fr" -> "fr"
        else -> "en"
      }
    }
  }
}

interface UserPreferencesStore {
  fun load(): UserPreferences
  fun setDarkTheme(isDark: Boolean)
  fun setLanguageCode(code: String)
  fun setConversionFormat(format: ConversionFormat)
  fun setRadarExpanded(expanded: Boolean)
}

class InMemoryPreferencesStore(
  initial: UserPreferences = UserPreferences(),
) : UserPreferencesStore {
  private var current = initial

  override fun load(): UserPreferences = current

  override fun setDarkTheme(isDark: Boolean) {
    current = current.copy(isDarkTheme = isDark)
  }

  override fun setLanguageCode(code: String) {
    current = current.copy(languageCode = code)
  }

  override fun setConversionFormat(format: ConversionFormat) {
    current = current.copy(conversionFormat = format)
  }

  override fun setRadarExpanded(expanded: Boolean) {
    current = current.copy(isRadarExpanded = expanded)
  }
}

class SharedPreferencesUserStore(context: Context) : UserPreferencesStore {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  override fun load(): UserPreferences {
    val defaultLang = UserPreferences.defaultLanguageCode()
    val savedLang = prefs.getString(KEY_LANGUAGE_CODE, defaultLang)
      ?.takeIf { it == "en" || it == "fr" || it == "ar" }
      ?: defaultLang
    val savedFormat = prefs.getString(KEY_CONVERSION_FORMAT, ConversionFormat.FH_TO_WLAN.name)
      ?.let { raw -> ConversionFormat.entries.firstOrNull { it.name == raw } }
      ?: ConversionFormat.FH_TO_WLAN
    return UserPreferences(
      isDarkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
      languageCode = savedLang,
      conversionFormat = savedFormat,
      isRadarExpanded = prefs.getBoolean(KEY_RADAR_EXPANDED, true),
    )
  }

  override fun setDarkTheme(isDark: Boolean) {
    prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
  }

  override fun setLanguageCode(code: String) {
    prefs.edit().putString(KEY_LANGUAGE_CODE, code).apply()
  }

  override fun setConversionFormat(format: ConversionFormat) {
    prefs.edit().putString(KEY_CONVERSION_FORMAT, format.name).apply()
  }

  override fun setRadarExpanded(expanded: Boolean) {
    prefs.edit().putBoolean(KEY_RADAR_EXPANDED, expanded).apply()
  }

  private companion object {
    const val PREFS_NAME = "net_helper_prefs"
    const val KEY_DARK_THEME = "is_dark_theme"
    const val KEY_LANGUAGE_CODE = "selected_language_code"
    const val KEY_CONVERSION_FORMAT = "last_conversion_format"
    const val KEY_RADAR_EXPANDED = "is_radar_expanded"
  }
}
