package app.funput.funput.ui.settings.dictionary.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import app.funput.funput.R
import app.funput.funput.ime.suggestions.dictionary.DictionaryEditOutcome
import app.funput.funput.ime.suggestions.dictionary.DictionaryFilter
import app.funput.funput.ime.suggestions.dictionary.DictionaryLimits
import app.funput.funput.ime.suggestions.dictionary.DictionarySort
import app.funput.funput.ime.suggestions.dictionary.DictionaryWord
import java.util.Locale

/**
 * What the page draws, read once by the screen and handed to the lazy list rather than read
 * inside its items, as on the shortcuts page.
 *
 * While a wipe waits for the keyboard, the learned and added words are as good as gone, so
 * they are not shown: listing them would invite edits to words about to disappear.
 */
@Immutable
internal data class DictionaryScreenPage(
    val filter: DictionaryFilter,
    val sort: DictionarySort,
    val search: String,
    val hasLoaded: Boolean,
    val loadFailed: Boolean,
    val words: List<DictionaryWord>,
    val highestUses: Int,
    private val counts: Map<DictionaryFilter, Int>,
) {
    fun count(filter: DictionaryFilter): Int = counts[filter] ?: 0

    /** The words the dictionary offers: learned and added, not the blocked ones. */
    val total: Int get() = count(DictionaryFilter.LEARNED) + count(DictionaryFilter.ADDED)

    val isSearching: Boolean get() = search.isNotEmpty()
}

internal fun PersonalDictionaryScreenModel.screenPage(resetPending: Boolean): DictionaryScreenPage {
    fun hidden(filter: DictionaryFilter) = resetPending && filter != DictionaryFilter.BLOCKED
    return DictionaryScreenPage(
        filter = filter,
        sort = sort,
        search = search,
        hasLoaded = hasLoaded,
        loadFailed = loadFailed,
        words = if (hidden(filter)) emptyList() else page.words,
        highestUses = highestUses,
        counts = DictionaryFilter.entries.associateWith { if (hidden(it)) 0 else page.count(it) },
    )
}

/**
 * Words being typed or pasted into the add sheet. New lines, commas and semicolons separate
 * entries, so a list of names can be added in one pass. Spaces stay inside an entry and make
 * that entry invalid rather than silently turning a phrase into separate dictionary words.
 * Valid entries can still be saved when another entry needs fixing.
 */
@Immutable
internal data class DictionaryWordDraft(val text: String = "") {
    val entries: List<String> = text.split(EntrySeparators).map(String::trim).filter(String::isNotEmpty)
    val words: List<String> = entries.distinctBy { it.lowercase(Locale.ROOT) }
    val duplicateCount: Int get() = entries.size - words.size
    val invalidWords: List<String> = words.filter { word ->
        word.any(Char::isWhitespace) ||
            word.codePointCount(0, word.length) > DictionaryLimits.MAX_WORD_LENGTH
    }
    val validWords: List<String> = words - invalidWords.toSet()
    val isEmpty: Boolean get() = entries.isEmpty()

    @get:StringRes
    val problem: Int?
        get() = when {
            entries.size > MaxBatchWords -> R.string.dictionary_add_too_many
            validWords.isEmpty() && invalidWords.any { it.any(Char::isWhitespace) } ->
                R.string.dictionary_add_spaced
            validWords.isEmpty() && invalidWords.isNotEmpty() -> R.string.dictionary_add_too_long
            else -> null
        }

    val canSave: Boolean get() = validWords.isNotEmpty() && entries.size <= MaxBatchWords

    /** The spellings the bar will offer: the store keeps words lowercase. */
    val suggestionPreview: String
        get() = validWords.take(PreviewWords).joinToString(", ") { it.lowercase(Locale.ROOT) } +
            if (validWords.size > PreviewWords) ", …" else ""

    companion object {
        const val MaxBatchWords = 100
        private const val PreviewWords = 5
        private val EntrySeparators = Regex("[,;\\r\\n]+")
    }
}

/** The outcome of adding a pasted list, including the entries left in the sheet to fix or retry. */
@Immutable
internal data class DictionaryBatchAddResult(
    val applied: Int = 0,
    val unchanged: Int = 0,
    val invalid: Int = 0,
    val limitReached: Int = 0,
    val failed: Int = 0,
    val remainingWords: List<String> = emptyList(),
)

/** Why a save did not close the add sheet, or null when it should close. */
@StringRes
internal fun DictionaryEditOutcome.addMessage(): Int? = when (this) {
    DictionaryEditOutcome.APPLIED -> null
    DictionaryEditOutcome.UNCHANGED -> R.string.dictionary_add_unchanged
    DictionaryEditOutcome.LIMIT_REACHED -> R.string.dictionary_add_limit
    DictionaryEditOutcome.INVALID -> R.string.dictionary_add_invalid
}
