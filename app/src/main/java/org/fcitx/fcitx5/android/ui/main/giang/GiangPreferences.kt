/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 */
package org.fcitx.fcitx5.android.ui.main.giang

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat
import org.fcitx.fcitx5.android.data.theme.ThemeManager

/** Chỉ lưu ngôn ngữ giao diện; tuyệt đối không lưu nội dung thử gõ. */
object GiangPreferences {
    const val FILE_NAME = "giang_ui_preferences"
    const val LANGUAGE_KEY = "language_tag"

    enum class Appearance(val nightMode: Int) {
        System(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
        Light(AppCompatDelegate.MODE_NIGHT_NO),
        Dark(AppCompatDelegate.MODE_NIGHT_YES)
    }

    fun appearance(): Appearance = when {
        ThemeManager.prefs.followSystemDayNightTheme.getValue() -> Appearance.System
        ThemeManager.prefs.normalModeTheme.getValue().isDark -> Appearance.Dark
        else -> Appearance.Light
    }

    fun isDark(configuration: Configuration): Boolean = when (appearance()) {
        Appearance.System -> configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        Appearance.Light -> false
        Appearance.Dark -> true
    }

    fun setAppearance(appearance: Appearance) {
        val prefs = ThemeManager.prefs
        if (appearance == Appearance.System) {
            prefs.followSystemDayNightTheme.setValue(true)
        } else {
            val theme = if (appearance == Appearance.Dark) prefs.darkModeTheme else prefs.lightModeTheme
            ThemeManager.setNormalModeTheme(theme.getValue())
            prefs.followSystemDayNightTheme.setValue(false)
        }
        applySavedAppearance()
    }

    fun applySavedAppearance() {
        // System phải để Android tự quyết định; chỉ Light/Dark mới ép chế độ đêm của AppCompat.
        val mode = when (appearance()) {
            Appearance.System -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            Appearance.Light -> AppCompatDelegate.MODE_NIGHT_NO
            Appearance.Dark -> AppCompatDelegate.MODE_NIGHT_YES
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun language(context: Context): String {
        val saved = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .getString(LANGUAGE_KEY, null)
        if (saved == "vi" || saved == "en") return saved
        return if (AppCompatDelegate.getApplicationLocales()[0]?.language == "en") "en" else "vi"
    }

    fun setLanguage(context: Context, languageTag: String) {
        require(languageTag == "vi" || languageTag == "en")
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE).edit {
            putString(LANGUAGE_KEY, languageTag)
        }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
    }

    /** Gọi sau ThemeManager.init; tốt nhất trước super.onCreate của MainActivity. */
    fun applySavedUi(context: Context) {
        val locales = LocaleListCompat.forLanguageTags(language(context))
        if (AppCompatDelegate.getApplicationLocales() != locales) {
            AppCompatDelegate.setApplicationLocales(locales)
        }
        applySavedAppearance()
    }
}
