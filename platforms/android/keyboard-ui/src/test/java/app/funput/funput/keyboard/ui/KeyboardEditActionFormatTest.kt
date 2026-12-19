package app.funput.funput.keyboard.ui

import app.funput.funput.keyboard.ui.edit.KeyboardEditAction
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardEditActionFormatTest {
    @Test
    fun spanActionsNeedRichText() {
        listOf(
            KeyboardEditAction.BOLD, KeyboardEditAction.ITALIC,
            KeyboardEditAction.UNDERLINE, KeyboardEditAction.STRIKETHROUGH,
            KeyboardEditAction.SIZE_UP, KeyboardEditAction.COLOR_RED,
            KeyboardEditAction.ALIGN_CENTER, KeyboardEditAction.CLEAR_FORMAT,
        ).forEach { assertTrue(it.name, it.needsRichText) }
    }

    @Test
    fun plainTextToolsWorkEverywhere() {
        listOf(
            KeyboardEditAction.BULLET_LIST, KeyboardEditAction.QUOTE,
            KeyboardEditAction.UPPERCASE, KeyboardEditAction.LEFT,
            KeyboardEditAction.COPY,
        ).forEach { assertFalse(it.name, it.needsRichText) }
    }
}
