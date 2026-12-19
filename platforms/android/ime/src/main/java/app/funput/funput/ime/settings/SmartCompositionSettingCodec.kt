package app.funput.funput.ime.settings

import app.funput.funput.ime.settings.extraonsets.ExtraOnsetLetters

internal object SmartCompositionSettingCodec {
    fun decode(
        spellCheckEnabled: Boolean?,
        smartRestoreEnabled: Boolean?,
        autoCapitalizeEnabled: Boolean?,
        extraOnsets: String? = null,
        typoCorrectionEnabled: Boolean? = null,
        doubleSpacePeriodEnabled: Boolean? = null,
        deletedTextUndoEnabled: Boolean? = null,
        punctuationCleanupEnabled: Boolean? = null,
        smartQuotesEnabled: Boolean? = null,
        listContinuationEnabled: Boolean? = null,
        smartPairsEnabled: Boolean? = null,
        smartNumbersEnabled: Boolean? = null,
    ) = SmartCompositionPreferences(
        spellCheckEnabled = spellCheckEnabled ?: SmartCompositionPreferences.Default.spellCheckEnabled,
        smartRestoreEnabled = smartRestoreEnabled ?: SmartCompositionPreferences.Default.smartRestoreEnabled,
        autoCapitalizeEnabled = autoCapitalizeEnabled
            ?: SmartCompositionPreferences.Default.autoCapitalizeEnabled,
        // Giang Key default: absent key means z/f/w/j onsets on; a stored empty
        // string is the user's explicit off and stays off.
        extraOnsets = if (extraOnsets == null) ExtraOnsetLetters.All
        else ExtraOnsetLetters.parse(extraOnsets),
        typoCorrectionEnabled = typoCorrectionEnabled ?: SmartCompositionPreferences.Default.typoCorrectionEnabled,
        doubleSpacePeriodEnabled = doubleSpacePeriodEnabled
            ?: SmartCompositionPreferences.Default.doubleSpacePeriodEnabled,
        deletedTextUndoEnabled = deletedTextUndoEnabled
            ?: SmartCompositionPreferences.Default.deletedTextUndoEnabled,
        punctuationCleanupEnabled = punctuationCleanupEnabled
            ?: SmartCompositionPreferences.Default.punctuationCleanupEnabled,
        smartQuotesEnabled = smartQuotesEnabled
            ?: SmartCompositionPreferences.Default.smartQuotesEnabled,
        listContinuationEnabled = listContinuationEnabled
            ?: SmartCompositionPreferences.Default.listContinuationEnabled,
        smartPairsEnabled = smartPairsEnabled
            ?: SmartCompositionPreferences.Default.smartPairsEnabled,
        smartNumbersEnabled = smartNumbersEnabled
            ?: SmartCompositionPreferences.Default.smartNumbersEnabled,
    )
}
