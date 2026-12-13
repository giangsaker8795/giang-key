/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — logic vuốt phím cách/xóa thuần, không phụ thuộc View để dễ unit test.
 * Ngưỡng theo dp để nhất quán trên mọi mật độ màn hình:
 * - Phím cách: vuốt ngang từ 8dp trở lên mới tính là di chuyển con trỏ;
 *   mỗi 24dp tính một ký tự, chiều dọc chiếm ưu thế thì không kích hoạt.
 * - Phím xóa: dưới 36dp không xóa nhầm; 36dp đến <96dp xóa một từ; từ 96dp xóa cả dòng trước con trỏ.
 */
package org.fcitx.fcitx5.android.data.giang

data class SwipeMetrics(
    val startX: Float,
    val startY: Float,
    val currentX: Float,
    val currentY: Float,
    val startTime: Long
) {
    fun deltaX() = currentX - startX
    fun deltaY() = currentY - startY
    fun distance() = Math.hypot(deltaX().toDouble(), deltaY().toDouble()).toFloat()
    fun distanceDp(density: Float): Float =
        if (density > 0f && distance().isFinite()) distance() / density else 0f
    fun duration() = System.currentTimeMillis() - startTime
}

sealed class SwipeAction {
    data class MoveCursor(val steps: Int) : SwipeAction()
    data class DeleteWord : SwipeAction()
    data class DeleteLine : SwipeAction()
    data object None : SwipeAction()
}

object GiangSwipeRules {
    const val SPACE_SWIPE_THRESHOLD_DP = 8f
    const val SPACE_DP_PER_CHAR = 24f
    const val BACKSPACE_WORD_THRESHOLD_DP = 36f
    const val BACKSPACE_LINE_THRESHOLD_DP = 96f
    const val HAPTIC_THRESHOLD_DP = 20f

    /** Số ký tự di chuyển từ khoảng vuốt ngang; dấu phụ thuộc hướng vuốt. */
    fun cursorSteps(deltaXDp: Float): Int {
        if (!deltaXDp.isFinite() || deltaXDp.absoluteValue < SPACE_SWIPE_THRESHOLD_DP) return 0
        return (deltaXDp / SPACE_DP_PER_CHAR).toInt().coerceIn(-50, 50)
    }

    fun resolveSpaceSwipe(
        metrics: SwipeMetrics,
        density: Float,
        isHorizontal: Boolean
    ): SwipeAction {
        if (!isHorizontal || density <= 0f) return SwipeAction.None
        if (metrics.distanceDp(density) < SPACE_SWIPE_THRESHOLD_DP) return SwipeAction.None
        val steps = cursorSteps(metrics.deltaX() / density)
        return if (steps == 0) SwipeAction.None else SwipeAction.MoveCursor(steps)
    }

    fun resolveBackspaceSwipe(
        metrics: SwipeMetrics,
        density: Float,
        isHorizontal: Boolean
    ): SwipeAction {
        if (!isHorizontal || density <= 0f) return SwipeAction.None
        return when (val d = metrics.distanceDp(density)) {
            else -> when {
                !d.isFinite() || d < BACKSPACE_WORD_THRESHOLD_DP -> SwipeAction.None
                d < BACKSPACE_LINE_THRESHOLD_DP -> SwipeAction.DeleteWord
                else -> SwipeAction.DeleteLine
            }
        }
    }

    fun shouldHapticAtDeleteThreshold(metrics: SwipeMetrics, density: Float): Boolean =
        density > 0f && metrics.distanceDp(density) >= HAPTIC_THRESHOLD_DP
}

private fun Float.absoluteValue(): Float = if (this < 0f) -this else this
