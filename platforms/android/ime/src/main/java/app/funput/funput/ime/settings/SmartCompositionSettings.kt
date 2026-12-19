package app.funput.funput.ime.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import app.funput.funput.ime.settings.extraonsets.ExtraOnsetsSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Persists smart composition preferences shared by the settings app and IME. */
class SmartCompositionSettings(context: Context) {
    private val dataStore = context.applicationContext.funputSettingsStore

    val preferences: Flow<SmartCompositionPreferences> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { values ->
            SmartCompositionSettingCodec.decode(
                spellCheckEnabled = values[SpellCheckEnabledKey],
                smartRestoreEnabled = values[SmartRestoreEnabledKey],
                autoCapitalizeEnabled = values[AutoCapitalizeEnabledKey],
                extraOnsets = values[ExtraOnsetsSettings.SelectionKey],
                typoCorrectionEnabled = values[TypoCorrectionEnabledKey],
                doubleSpacePeriodEnabled = values[DoubleSpacePeriodEnabledKey],
                deletedTextUndoEnabled = values[DeletedTextUndoEnabledKey],
                punctuationCleanupEnabled = values[PunctuationCleanupEnabledKey],
                smartQuotesEnabled = values[SmartQuotesEnabledKey],
                listContinuationEnabled = values[ListContinuationEnabledKey],
                smartPairsEnabled = values[SmartPairsEnabledKey],
                smartNumbersEnabled = values[SmartNumbersEnabledKey],
            )
        }
        .distinctUntilChanged()

    suspend fun setSpellCheckEnabled(enabled: Boolean) {
        dataStore.edit { it[SpellCheckEnabledKey] = enabled }
    }

    suspend fun setSmartRestoreEnabled(enabled: Boolean) {
        dataStore.edit { it[SmartRestoreEnabledKey] = enabled }
    }

    suspend fun setAutoCapitalizeEnabled(enabled: Boolean) {
        dataStore.edit { it[AutoCapitalizeEnabledKey] = enabled }
    }

    suspend fun setTypoCorrectionEnabled(enabled: Boolean) {
        dataStore.edit { it[TypoCorrectionEnabledKey] = enabled }
    }

    suspend fun setDoubleSpacePeriodEnabled(enabled: Boolean) {
        dataStore.edit { it[DoubleSpacePeriodEnabledKey] = enabled }
    }

    suspend fun setDeletedTextUndoEnabled(enabled: Boolean) {
        dataStore.edit { it[DeletedTextUndoEnabledKey] = enabled }
    }

    suspend fun setPunctuationCleanupEnabled(enabled: Boolean) {
        dataStore.edit { it[PunctuationCleanupEnabledKey] = enabled }
    }

    suspend fun setSmartQuotesEnabled(enabled: Boolean) {
        dataStore.edit { it[SmartQuotesEnabledKey] = enabled }
    }

    suspend fun setListContinuationEnabled(enabled: Boolean) {
        dataStore.edit { it[ListContinuationEnabledKey] = enabled }
    }

    suspend fun setSmartPairsEnabled(enabled: Boolean) {
        dataStore.edit { it[SmartPairsEnabledKey] = enabled }
    }

    suspend fun setSmartNumbersEnabled(enabled: Boolean) {
        dataStore.edit { it[SmartNumbersEnabledKey] = enabled }
    }

    private companion object {
        val SpellCheckEnabledKey = booleanPreferencesKey("spell_check_enabled")
        val SmartRestoreEnabledKey = booleanPreferencesKey("smart_restore_enabled")
        val AutoCapitalizeEnabledKey = booleanPreferencesKey("auto_capitalize_enabled")
        val TypoCorrectionEnabledKey = booleanPreferencesKey("typo_correction_enabled")
        val DoubleSpacePeriodEnabledKey = booleanPreferencesKey("double_space_period_enabled")
        val DeletedTextUndoEnabledKey = booleanPreferencesKey("deleted_text_undo_enabled")
        val PunctuationCleanupEnabledKey = booleanPreferencesKey("punctuation_cleanup_enabled")
        val SmartQuotesEnabledKey = booleanPreferencesKey("smart_quotes_enabled")
        val ListContinuationEnabledKey = booleanPreferencesKey("list_continuation_enabled")
        val SmartPairsEnabledKey = booleanPreferencesKey("smart_pairs_enabled")
        val SmartNumbersEnabledKey = booleanPreferencesKey("smart_numbers_enabled")
    }
}
