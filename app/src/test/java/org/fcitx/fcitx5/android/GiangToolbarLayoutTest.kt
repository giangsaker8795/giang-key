/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — kiểm thử đơn vị thứ tự thanh công cụ theo ảnh mẫu.
 * Chỉ kiểm tra hợp đồng thứ tự/trạng thái hiển thị ở tầng logic thuần;
 * việc bấm nút thật được kiểm trên máy ảo qua GiangToolbarScreenshotTest.
 */
package org.fcitx.fcitx5.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GiangToolbarLayoutTest {

    @Test
    fun demoOrder_privateFirstThenUndoRedoCursorClipboardMore() {
        assertEquals(
            listOf("private", "undo", "redo", "cursor", "clipboard", "more"),
            GiangToolbarLayout.demoOrder
        )
    }

    @Test
    fun visibleButtons_hidePrivateOutsidePrivateMode() {
        assertEquals(
            listOf("undo", "redo", "cursor", "clipboard", "more"),
            GiangToolbarLayout.visibleButtons(privateMode = false)
        )
        assertEquals(
            GiangToolbarLayout.demoOrder,
            GiangToolbarLayout.visibleButtons(privateMode = true)
        )
    }

    @Test
    fun rightHandButton_isVoiceOutsidePasswordOtherwiseHideKeyboard() {
        assertEquals(
            GiangToolbarLayout.RightButton.Voice,
            GiangToolbarLayout.rightButton(voiceEnabled = true, isPassword = false, hasRecognizer = true)
        )
        assertEquals(
            GiangToolbarLayout.RightButton.HideKeyboard,
            GiangToolbarLayout.rightButton(voiceEnabled = true, isPassword = true, hasRecognizer = true)
        )
        assertEquals(
            GiangToolbarLayout.RightButton.HideKeyboard,
            GiangToolbarLayout.rightButton(voiceEnabled = false, isPassword = false, hasRecognizer = true)
        )
        assertEquals(
            GiangToolbarLayout.RightButton.HideKeyboard,
            GiangToolbarLayout.rightButton(voiceEnabled = true, isPassword = false, hasRecognizer = false)
        )
    }

    @Test
    fun toolbarExpandedByDefaultUnlessManuallyToggled() {
        assertTrue(GiangToolbarLayout.isExpanded(expandByDefault = true, manuallyToggled = false))
        assertFalse(GiangToolbarLayout.isExpanded(expandByDefault = true, manuallyToggled = true))
        assertFalse(GiangToolbarLayout.isExpanded(expandByDefault = false, manuallyToggled = false))
        assertTrue(GiangToolbarLayout.isExpanded(expandByDefault = false, manuallyToggled = true))
    }
}
