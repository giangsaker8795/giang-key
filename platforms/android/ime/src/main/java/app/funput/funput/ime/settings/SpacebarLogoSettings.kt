package app.funput.funput.ime.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import app.funput.funput.keyboard.model.SpacebarLogo
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Persists the spacebar logo choice shared by the settings app and keyboard. */
class SpacebarLogoSettings(context: Context) {
    private val dataStore = context.applicationContext.funputSettingsStore

    val logo: Flow<SpacebarLogo> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> SpacebarLogoSettingCodec.decode(preferences[SpacebarLogoKey]) }
        .distinctUntilChanged()

    suspend fun setLogo(logo: SpacebarLogo) {
        dataStore.edit { preferences ->
            preferences[SpacebarLogoKey] = SpacebarLogoSettingCodec.encode(logo)
        }
    }

    companion object {
        val DefaultLogo = SpacebarLogo.Default

        private val SpacebarLogoKey = stringPreferencesKey("spacebar_logo")
    }
}

internal object SpacebarLogoSettingCodec {
    fun encode(logo: SpacebarLogo): String = logo.name

    fun decode(value: String?): SpacebarLogo =
        SpacebarLogo.entries.firstOrNull { it.name == value }
            ?: SpacebarLogoSettings.DefaultLogo
}
