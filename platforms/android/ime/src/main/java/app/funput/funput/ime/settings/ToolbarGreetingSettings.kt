package app.funput.funput.ime.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import app.funput.funput.keyboard.model.ToolbarGreetingConfig
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Persists the idle toolbar greeting shared by Settings and the keyboard. */
class ToolbarGreetingSettings(context: Context) {
    private val dataStore = context.applicationContext.funputSettingsStore

    val config: Flow<ToolbarGreetingConfig> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            ToolbarGreetingConfig(
                enabled = preferences[EnabledKey] ?: ToolbarGreetingConfig.Default.enabled,
                template = preferences[TemplateKey] ?: ToolbarGreetingConfig.DefaultTemplate,
                nightTemplate = preferences[NightTemplateKey]
                    ?: ToolbarGreetingConfig.DefaultNightTemplate,
                name = preferences[NameKey] ?: ToolbarGreetingConfig.DefaultName,
                emoji = preferences[EmojiKey] ?: ToolbarGreetingConfig.DefaultEmoji,
            ).sanitized()
        }
        .distinctUntilChanged()

    suspend fun setConfig(config: ToolbarGreetingConfig) {
        val clean = config.sanitized()
        dataStore.edit { preferences ->
            preferences[EnabledKey] = clean.enabled
            preferences[TemplateKey] = clean.template
            preferences[NightTemplateKey] = clean.nightTemplate
            preferences[NameKey] = clean.name
            preferences[EmojiKey] = clean.emoji
        }
    }

    suspend fun reset() = setConfig(ToolbarGreetingConfig.Default)

    companion object {
        val Default = ToolbarGreetingConfig.Default
        private val EnabledKey = booleanPreferencesKey("toolbar_greeting_enabled")
        private val TemplateKey = stringPreferencesKey("toolbar_greeting_template")
        private val NightTemplateKey = stringPreferencesKey("toolbar_greeting_night_template")
        private val NameKey = stringPreferencesKey("toolbar_greeting_name")
        private val EmojiKey = stringPreferencesKey("toolbar_greeting_emoji")
    }
}
