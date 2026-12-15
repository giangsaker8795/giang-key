/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — hợp đồng thứ tự thanh công cụ theo ảnh mẫu demo.
 * ButtonsBarUi và IdleUi dùng danh sách này để thứ tự nút không lệch
 * giữa hàng chức năng và nút phải; unit test GiangToolbarLayoutTest gác hợp đồng này.
 */
package org.fcitx.fcitx5.android.data.giang

object GiangToolbarLayout {

    /** Thứ tự trái→phải trong hàng chức năng khi ở chế độ riêng tư. */
    val demoOrder: List<String> = listOf("private", "undo", "redo", "cursor", "clipboard", "more")

    fun visibleButtons(privateMode: Boolean): List<String> =
        if (privateMode) demoOrder else demoOrder.filterNot { it == "private" }

    enum class RightButton { Voice, HideKeyboard }

    /**
     * Nút ở cuối phải: micro khi giọng nói bật, có recognizer hệ thống và
     * ô hiện tại không phải mật khẩu; ngược lại là nút ẩn bàn phím.
     * Khớp điều kiện trong KawaiiBarComponent.onStartInput.
     */
    fun rightButton(voiceEnabled: Boolean, isPassword: Boolean, hasRecognizer: Boolean): RightButton =
        if (voiceEnabled && hasRecognizer && !isPassword) RightButton.Voice else RightButton.HideKeyboard

    /**
     * Hàng công cụ mở theo mặc định khi chưa bấm nút logo; bấm nút logo thì đảo trạng thái.
     * Khớp ma trận expandToolbarByDefault/manuallyToggled trong KawaiiBarComponent.
     */
    fun isExpanded(expandByDefault: Boolean, manuallyToggled: Boolean): Boolean =
        expandByDefault != manuallyToggled
}
