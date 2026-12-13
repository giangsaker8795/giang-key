/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — unit test cho quy tắc vuốt phím cách và xóa.
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.data.giang.GiangSwipeRules
import org.fcitx.fcitx5.android.data.giang.GiangSwipeRules.SwipeAction
import org.fcitx.fcitx5.android.data.giang.GiangSwipeRules.SwipeMetrics
import org.junit.Assert
import org.junit.Test

class GiangSwipeRulesTest {

    @Test
    fun spaceSwipe_belowThreshold_returnsNone() {
        val metrics = SwipeMetrics(0f, 0f, 5f, 0f, System.currentTimeMillis())
        Assert.assertEquals(SwipeAction.None::class.java,
            GiangSwipeRules.resolveSpaceSwipe(metrics, 2.0f, true).javaClass)
    }

    @Test
    fun spaceSwipe_aboveThreshold_returnsMoveCursor() {
        // 100px / 2.0 = 50dp; 50dp / 24dp = 2 ký tự.
        val metrics = SwipeMetrics(0f, 0f, 100f, 0f, System.currentTimeMillis())
        val action = GiangSwipeRules.resolveSpaceSwipe(metrics, 2.0f, true)
        Assert.assertEquals(SwipeAction.MoveCursor(2), action)
    }

    @Test
    fun spaceSwipe_nonHorizontal_returnsNone() {
        val metrics = SwipeMetrics(0f, 0f, 0f, 100f, System.currentTimeMillis())
        Assert.assertEquals(SwipeAction.None::class.java,
            GiangSwipeRules.resolveSpaceSwipe(metrics, 2.0f, false).javaClass)
    }

    @Test
    fun cursorSteps_uses24DpPerCharacter() {
        Assert.assertEquals(0, GiangSwipeRules.cursorSteps(23f))
        Assert.assertEquals(1, GiangSwipeRules.cursorSteps(24f))
        Assert.assertEquals(2, GiangSwipeRules.cursorSteps(49f))
        Assert.assertEquals(-2, GiangSwipeRules.cursorSteps(-49f))
    }

    @Test
    fun backspaceSwipe_belowThreshold_returnsNone() {
        val metrics = SwipeMetrics(0f, 0f, 10f, 0f, System.currentTimeMillis())
        Assert.assertEquals(SwipeAction.None::class.java,
            GiangSwipeRules.resolveBackspaceSwipe(metrics, 2.0f, true).javaClass)
    }

    @Test
    fun backspaceSwipe_shortSwipe_returnsDeleteWord() {
        // 120px / 2.0 = 60dp, trong khoảng 36dp..<96dp.
        val metrics = SwipeMetrics(0f, 0f, 120f, 0f, System.currentTimeMillis())
        Assert.assertEquals(SwipeAction.DeleteWord::class.java,
            GiangSwipeRules.resolveBackspaceSwipe(metrics, 2.0f, true).javaClass)
    }

    @Test
    fun backspaceSwipe_longSwipe_returnsDeleteLine() {
        // 240px / 2.0 = 120dp, từ 96dp trở lên.
        val metrics = SwipeMetrics(0f, 0f, 240f, 0f, System.currentTimeMillis())
        Assert.assertEquals(SwipeAction.DeleteLine::class.java,
            GiangSwipeRules.resolveBackspaceSwipe(metrics, 2.0f, true).javaClass)
    }

    @Test
    fun backspaceSwipe_nonHorizontal_returnsNone() {
        val metrics = SwipeMetrics(0f, 0f, 0f, 240f, System.currentTimeMillis())
        Assert.assertEquals(SwipeAction.None::class.java,
            GiangSwipeRules.resolveBackspaceSwipe(metrics, 2.0f, false).javaClass)
    }

    @Test
    fun hapticAtThreshold_trueAt20Dp() {
        val metrics = SwipeMetrics(0f, 0f, 40f, 0f, System.currentTimeMillis())
        Assert.assertTrue(GiangSwipeRules.shouldHapticAtDeleteThreshold(metrics, 2.0f))
    }

    @Test
    fun hapticAtThreshold_falseBelow20Dp() {
        val metrics = SwipeMetrics(0f, 0f, 30f, 0f, System.currentTimeMillis())
        Assert.assertFalse(GiangSwipeRules.shouldHapticAtDeleteThreshold(metrics, 2.0f))
    }
}
