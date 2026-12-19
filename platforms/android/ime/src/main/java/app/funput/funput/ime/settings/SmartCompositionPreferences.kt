package app.funput.funput.ime.settings

import app.funput.funput.ime.settings.extraonsets.ExtraOnsetLetters

/** Durable composition preferences shared by Settings, the document and local text fields. */
data class SmartCompositionPreferences(
    /** Only accept diacritics that can form a valid Vietnamese syllable. */
    val spellCheckEnabled: Boolean,
    /** Restore English words, including eager restore while typing. */
    val smartRestoreEnabled: Boolean,
    /** Raise Android's visible Shift key when the document starts a sentence. */
    val autoCapitalizeEnabled: Boolean,
    /** Extra initial consonants; absent settings preserve standard Vietnamese spelling. */
    val extraOnsets: ExtraOnsetLetters = ExtraOnsetLetters.All,
    /** Repair a key slipped onto its neighbour when the word ends. On for everyone, as on iOS. */
    val typoCorrectionEnabled: Boolean = true,
    /** Turn a second space after a word into a full stop and a space. */
    val doubleSpacePeriodEnabled: Boolean = true,
    /** Offer one-tap restore after a word swipe or selection delete. */
    val deletedTextUndoEnabled: Boolean = true,
    /** Remove stray spaces before punctuation and add the missing one after it. */
    val punctuationCleanupEnabled: Boolean = true,
    /** Curl straight quotes and turn "..." and a standalone "--" into … and –. */
    val smartQuotesEnabled: Boolean = true,
    /** Continue a bullet, numbered, checkbox or quote list on Enter. */
    val listContinuationEnabled: Boolean = true,
    /** Auto-close brackets, skip over a closing bracket, wrap a selection. */
    val smartPairsEnabled: Boolean = true,
    /** Vietnamese money shorthand, thousand separators and double-capital repair. */
    val smartNumbersEnabled: Boolean = true,
) {
    /** Defaults for absent Preferences DataStore keys. */
    companion object {
        /** Giang Key enables extra onsets z/f/w/j by default. */
        val Default = SmartCompositionPreferences(
            spellCheckEnabled = false,
            smartRestoreEnabled = true,
            autoCapitalizeEnabled = true,
        )
    }
}
