package app.funput.funput.ui.settings.smart

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.funput.funput.R
import app.funput.funput.ui.kit.icons.FunputIcons
import app.funput.funput.ui.settings.SettingsScreenState

/**
 * The switches of the smart page, declared once as data. The page, the summary under its hub row
 * and the settings search all read this list, so a new switch shows up in all three at once.
 */
internal enum class SmartInputToggle(
    @param:StringRes val title: Int,
    @param:StringRes val summary: Int?,
    @param:DrawableRes val icon: Int,
    private val read: (SettingsScreenState) -> Boolean,
    private val write: (SettingsScreenState) -> (Boolean) -> Unit,
    /** Extra words the settings search finds this switch by; never shown. */
    val keywords: List<String>,
) {
    SMART_RESTORE(
        R.string.settings_smart_restore_title, null, FunputIcons.Restore,
        { it.smartComposition.smartRestoreEnabled }, { it.onSmartRestoreChanged },
        listOf("english", "tieng anh", "restore"),
    ),
    SPELL_CHECK(
        R.string.settings_spell_check_title, null, FunputIcons.SpellCheck,
        { it.smartComposition.spellCheckEnabled }, { it.onSpellCheckChanged },
        listOf("spell", "chinh ta"),
    ),
    AUTO_CAPITALIZE(
        R.string.settings_auto_capitalize_title, R.string.settings_auto_capitalize_summary, FunputIcons.Capitalize,
        { it.smartComposition.autoCapitalizeEnabled }, { it.onAutoCapitalizeChanged },
        listOf("capitalize", "chu hoa"),
    ),
    TYPO_CORRECTION(
        R.string.settings_typo_correction_title, R.string.settings_typo_correction_summary, FunputIcons.TypoCorrection,
        { it.smartComposition.typoCorrectionEnabled }, { it.onTypoCorrectionChanged },
        listOf("typo", "go nham", "sua loi", "autocorrect"),
    ),
    DOUBLE_SPACE_PERIOD(
        R.string.settings_double_space_period_title, R.string.settings_double_space_period_summary,
        FunputIcons.Capitalize, { it.smartComposition.doubleSpacePeriodEnabled },
        { it.onDoubleSpacePeriodChanged },
        listOf("double space", "period", "dau cham", "2 lan cach", "hai lan cach"),
    ),
    DELETED_TEXT_UNDO(
        R.string.settings_deleted_text_undo_title, R.string.settings_deleted_text_undo_summary,
        FunputIcons.Restore, { it.smartComposition.deletedTextUndoEnabled },
        { it.onDeletedTextUndoChanged },
        listOf("undo delete", "restore deleted", "hoan tac xoa", "khoi phuc xoa", "xoa nham"),
    ),
    PUNCTUATION_CLEANUP(
        R.string.settings_punctuation_cleanup_title, R.string.settings_punctuation_cleanup_summary,
        FunputIcons.Clear, { it.smartComposition.punctuationCleanupEnabled },
        { it.onPunctuationCleanupChanged },
        listOf("don dau cau", "dau cau", "punctuation", "smart punctuation", "khoang trang"),
    ),
    SMART_QUOTES(
        R.string.settings_smart_quotes_title, R.string.settings_smart_quotes_summary,
        FunputIcons.ToneMarks, { it.smartComposition.smartQuotesEnabled },
        { it.onSmartQuotesChanged },
        listOf(
            "ngoac cong", "smart quotes", "dau ba cham", "ngoac kep", "dau nhay",
            "ellipsis", "en dash", "gach ngang", "don vi", "met vuong", "do c",
            "ky hieu", "smart symbols", "kich thuoc", "gio giac",
        ),
    ),
    SMART_PAIRS(
        R.string.settings_smart_pairs_title, R.string.settings_smart_pairs_summary,
        FunputIcons.Check, { it.smartComposition.smartPairsEnabled },
        { it.onSmartPairsChanged },
        listOf(
            "cap ngoac", "dong ngoac", "smart pairs", "auto close", "ngoac vuong",
            "ngoac nhon", "boc chu", "wrap",
        ),
    ),
    SMART_NUMBERS(
        R.string.settings_smart_numbers_title, R.string.settings_smart_numbers_summary,
        FunputIcons.Capitalize, { it.smartComposition.smartNumbersEnabled },
        { it.onSmartNumbersChanged },
        listOf(
            "tien", "gia", "so tien", "nghin", "trieu", "ty", "50k", "1tr5",
            "phan tach nghin", "thousand", "money", "chu hoa kep", "double capital",
        ),
    ),
    LIST_CONTINUATION(
        R.string.settings_list_continuation_title, R.string.settings_list_continuation_summary,
        FunputIcons.Clipboard, { it.smartComposition.listContinuationEnabled },
        { it.onListContinuationChanged },
        listOf(
            "danh sach", "list", "bullet", "gach dau dong", "so thu tu",
            "checkbox", "o chon", "trich dan",
        ),
    ),
    SUGGESTIONS(
        R.string.settings_personal_suggestions_title, R.string.settings_personal_suggestions_description,
        FunputIcons.Suggestions, { it.personalSuggestionsEnabled }, { it.onPersonalSuggestionsChanged },
        listOf("suggestion", "learned"),
    ),
    SMART_GESTURES(
        R.string.settings_smart_gestures_title, R.string.settings_smart_gestures_summary, FunputIcons.Gestures,
        { it.smartGesturesEnabled }, { it.onSmartGesturesChanged },
        listOf("gesture", "con tro", "cursor", "space"),
    ),
    RETURN_TO_LETTERS(
        R.string.settings_letter_return_title, R.string.settings_letter_return_summary, FunputIcons.ReturnToLetters,
        { it.returnsToLettersEnabled }, { it.onReturnsToLettersChanged },
        listOf("punctuation", "dau cau"),
    ),
    ;

    /** Whether this switch is on in [state]. */
    fun isOn(state: SettingsScreenState): Boolean = read(state)

    /** Sends [enabled] to whatever [state] saves this switch through. */
    fun set(state: SettingsScreenState, enabled: Boolean) = write(state)(enabled)

    companion object {
        /** The suggestion bar's switches, which share a card with the way into its words. */
        val suggestionBar: List<SmartInputToggle> = listOf(SUGGESTIONS, TYPO_CORRECTION)

        /** Everything else, which acts while typing. */
        val typing: List<SmartInputToggle> = entries - suggestionBar.toSet()
    }
}
