package app.funput.funput.ui.shortcuts.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.funput.funput.R
import app.funput.funput.shortcuts.model.DynamicShortcutText
import app.funput.funput.shortcuts.model.ShortcutTriggerError
import app.funput.funput.shortcuts.model.TextShortcut
import app.funput.funput.ui.kit.controls.FunputButton
import app.funput.funput.ui.kit.controls.FunputButtonStyle
import app.funput.funput.ui.kit.controls.FunputTextField
import app.funput.funput.ui.kit.rows.ToggleRow
import app.funput.funput.ui.kit.theme.FunputUi
import app.funput.funput.ui.shortcuts.ShortcutsScreenModel

/**
 * The editor's content: Cancel / title / Save across the top, the trigger and its expansion, a
 * reminder that the keyboard picks changes up when reopened, and Delete for an existing entry.
 */
@Composable
internal fun ShortcutEditorForm(
    model: ShortcutsScreenModel,
    draft: TextShortcut,
    editing: Boolean,
    onDraftChange: (TextShortcut) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = FunputUi.colors
    val duplicate = model.isDuplicate(draft)
    val triggerError = draft.triggerError
    val caseVariant = if (!duplicate && triggerError == null) model.caseVariant(draft) else null
    Column(
        verticalArrangement = Arrangement.spacedBy(FunputUi.spacing.large),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
    ) {
        Box(Modifier.fillMaxWidth()) {
            FunputButton(
                text = stringResource(R.string.shortcuts_cancel),
                onClick = onCancel,
                style = FunputButtonStyle.PLAIN,
                enabled = !model.isSaving,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            BasicText(
                text = stringResource(if (editing) R.string.shortcuts_edit else R.string.shortcuts_add_title),
                style = FunputUi.typography.headline.copy(color = colors.label),
                modifier = Modifier.align(Alignment.Center).semantics { heading() },
            )
            FunputButton(
                text = stringResource(R.string.shortcuts_save),
                onClick = onSave,
                style = FunputButtonStyle.PLAIN,
                enabled = model.canWrite && draft.canSave && !duplicate,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
        FunputTextField(
            value = draft.trigger,
            onValueChange = { onDraftChange(draft.copy(trigger = it)) },
            label = stringResource(R.string.shortcuts_trigger),
            placeholder = stringResource(R.string.shortcuts_trigger_example),
            error = when {
                duplicate -> stringResource(R.string.shortcuts_duplicate)
                triggerError != null && draft.trigger.isNotEmpty() ->
                    stringResource(triggerError.label)
                else -> null
            },
            enabled = !model.isSaving,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
            ),
            modifier = Modifier.testTag("shortcuts-editor-trigger"),
        )
        caseVariant?.let { variant ->
            BasicText(
                text = stringResource(R.string.shortcuts_case_variant, variant.trigger),
                style = FunputUi.typography.caption.copy(color = colors.secondaryLabel),
            )
        }
        FunputTextField(
            value = draft.expansion,
            onValueChange = { onDraftChange(draft.copy(expansion = it)) },
            label = stringResource(R.string.shortcuts_expansion),
            placeholder = stringResource(R.string.shortcuts_expansion_example),
            singleLine = false,
            minLines = 5,
            maxLines = 12,
            enabled = !model.isSaving,
            modifier = Modifier.testTag("shortcuts-editor-expansion"),
        )
        ToggleRow(
            title = stringResource(R.string.shortcuts_pinned),
            summary = if (draft.pinned || model.canPin(draft)) {
                stringResource(R.string.shortcuts_pinned_summary)
            } else {
                stringResource(R.string.shortcuts_pinned_full)
            },
            checked = draft.pinned,
            onCheckedChange = { onDraftChange(draft.copy(pinned = it)) },
            enabled = !model.isSaving && (draft.pinned || model.canPin(draft)),
        )
        BasicText(
            text = stringResource(R.string.shortcuts_dynamic_hint),
            style = FunputUi.typography.caption.copy(color = colors.secondaryLabel),
        )
        if (draft.canSave && !duplicate) {
            BasicText(
                text = stringResource(
                    R.string.shortcuts_preview,
                    draft.trigger,
                    DynamicShortcutText.expandWithCursor(draft.expansion).let { expanded ->
                        val offset = expanded.cursorOffset
                        val shown = if (offset == null) expanded.text else {
                            expanded.text.substring(0, offset) + "|" + expanded.text.substring(offset)
                        }
                        shown.replace('\n', ' ')
                    },
                ),
                style = FunputUi.typography.caption.copy(color = colors.secondaryLabel),
                maxLines = 2,
            )
        }
        BasicText(
            text = stringResource(R.string.shortcuts_reopen_hint),
            style = FunputUi.typography.caption.copy(color = colors.secondaryLabel),
        )
        if (editing) {
            FunputButton(
                text = stringResource(R.string.shortcuts_duplicate_entry),
                onClick = onDuplicate,
                style = FunputButtonStyle.SECONDARY,
                enabled = model.canWrite,
                modifier = Modifier.fillMaxWidth(),
            )
            FunputButton(
                text = stringResource(R.string.shortcuts_delete_entry),
                onClick = onDelete,
                style = FunputButtonStyle.DESTRUCTIVE,
                enabled = model.canWrite,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The sentence shown under the trigger field for each reason it can never fire. */
private val ShortcutTriggerError.label: Int
    get() = when (this) {
        ShortcutTriggerError.EMPTY -> R.string.shortcuts_trigger_empty
        ShortcutTriggerError.WHITESPACE -> R.string.shortcuts_trigger_whitespace
        ShortcutTriggerError.NO_WORD -> R.string.shortcuts_trigger_no_word
        ShortcutTriggerError.INNER_SYMBOL -> R.string.shortcuts_trigger_inner_symbol
        ShortcutTriggerError.LONG_PREFIX -> R.string.shortcuts_trigger_long_prefix
        ShortcutTriggerError.LONG_SUFFIX -> R.string.shortcuts_trigger_long_suffix
        ShortcutTriggerError.SILENT_SUFFIX -> R.string.shortcuts_trigger_silent_suffix
    }
