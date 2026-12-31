package app.funput.funput.ime.settings.layout

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import app.funput.funput.ime.settings.funputSettingsStore
import app.funput.funput.keyboard.layout.toolbar.ToolbarArrangement
import app.funput.funput.keyboard.layout.toolbar.ToolbarSlot
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Persists the ordered leading/trailing toolbar sides shared by Settings and the IME. */
data class ToolbarLayoutPreferences(
    val leading: List<ToolbarSlot>,
    val trailing: List<ToolbarSlot>,
    /** Keys Giảng hid in Settings (rc77); hidden keys stay off the bar. */
    val hidden: Set<ToolbarSlot> = emptySet(),
) {
    fun toArrangement(): ToolbarArrangement = ToolbarArrangement(leading, trailing)

    companion object {
        val Default = ToolbarLayoutPreferences(
            leading = ToolbarArrangement.Default.leading,
            trailing = ToolbarArrangement.Default.trailing,
        )
    }
}

/** Reads and writes [ToolbarLayoutPreferences] in the shared Funput settings DataStore. */
class ToolbarLayoutSettings(context: Context) {
    private val dataStore = context.applicationContext.funputSettingsStore

    val preferences: Flow<ToolbarLayoutPreferences> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { values -> ToolbarLayoutSettingCodec.decode(values[LeadingKey], values[TrailingKey], values[HiddenKey]) }
        .distinctUntilChanged()

    suspend fun setPreferences(value: ToolbarLayoutPreferences) {
        dataStore.edit { write(it, value) }
    }

    /** Read-modify-write inside one DataStore transaction so rapid edits do not clobber each other. */
    suspend fun updatePreferences(transform: (ToolbarLayoutPreferences) -> ToolbarLayoutPreferences) {
        dataStore.edit { values ->
            val current = ToolbarLayoutSettingCodec.decode(values[LeadingKey], values[TrailingKey], values[HiddenKey])
            write(values, transform(current))
        }
    }

    private fun write(values: MutablePreferences, value: ToolbarLayoutPreferences) {
        values[LeadingKey] = ToolbarLayoutSettingCodec.encode(value.leading)
        values[TrailingKey] = ToolbarLayoutSettingCodec.encode(value.trailing)
        values[HiddenKey] = ToolbarLayoutSettingCodec.encode(value.hidden.toList())
    }

    private companion object {
        // v2 stores both sides left-to-right; older RTL trailing keys are ignored.
        val LeadingKey = stringPreferencesKey("toolbar_layout_leading_v2")
        val TrailingKey = stringPreferencesKey("toolbar_layout_trailing_v2")
        val HiddenKey = stringPreferencesKey("toolbar_layout_hidden_v1")
    }
}

internal object ToolbarLayoutSettingCodec {
    fun decode(leading: String?, trailing: String?, hidden: String? = null): ToolbarLayoutPreferences {
        val parsedLeading = parse(leading) ?: return ToolbarLayoutPreferences.Default
        val parsedTrailing = parse(trailing) ?: return ToolbarLayoutPreferences.Default
        val hiddenSlots = parse(hidden).orEmpty().toSet()
        val arrangement = ToolbarArrangement(parsedLeading, parsedTrailing)
            .normalize(ToolbarSlot.entries.toSet() - hiddenSlots)
        return ToolbarLayoutPreferences(arrangement.leading, arrangement.trailing, hiddenSlots)
    }

    fun encode(slots: List<ToolbarSlot>): String = slots.joinToString(",") { it.name }

    private fun parse(raw: String?): List<ToolbarSlot>? {
        if (raw == null) return null
        if (raw.isEmpty()) return emptyList()
        return raw.split(',').mapNotNull { name ->
            if (name == LegacySystemSlot) return@mapNotNull null
            ToolbarSlot.entries.firstOrNull { it.name == name } ?: return null
        }
    }

    private const val LegacySystemSlot = "SYSTEM_INPUT_METHOD"
}
