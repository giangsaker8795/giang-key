/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — kiểm thử đơn vị bảng gợi ý và thói quen học trên máy (logic thuần, không cần Android).
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.data.giang.GiangNextWordLearner
import org.fcitx.fcitx5.android.data.giang.GiangNextWords
import org.fcitx.fcitx5.android.input.candidates.nextword.GiangNextWordComponent
import org.junit.Assert
import org.junit.Test

class GiangNextWordTest {

    @Test
    fun dangSpace_suggestsCommonNextWords() {
        val result = GiangNextWords.suggestions("đang", limit = 3)
        Assert.assertTrue(result.size >= 3)
        Assert.assertTrue(result.contains("làm") || result.contains("đi") || result.contains("ăn"))
    }

    @Test
    fun suggestions_respectFrequencyOrder() {
        val all = GiangNextWords.suggestions("đang", limit = 50)
        val firstThree = all.take(3)
        Assert.assertEquals(all.take(3), GiangNextWords.suggestions("đang", limit = 3))
        Assert.assertEquals(3, firstThree.size)
    }

    @Test
    fun tableHasAtLeast3000Pairs() {
        Assert.assertTrue(GiangNextWords.pairCount() >= 3000)
    }

    @Test
    fun previousWordOnlyAfterSpace() {
        Assert.assertEquals("đang", GiangNextWordComponent.previousWordFromBeforeCursor("tôi đang "))
        Assert.assertEquals("", GiangNextWordComponent.previousWordFromBeforeCursor("tôi đang"))
        Assert.assertEquals("", GiangNextWordComponent.previousWordFromBeforeCursor("tôi  "))
        Assert.assertEquals("", GiangNextWordComponent.previousWordFromBeforeCursor(""))
        Assert.assertEquals("", GiangNextWordComponent.previousWordFromBeforeCursor(null))
    }

    @Test
    fun wordStartBeforeCursor_skipsTrailingSpaces() {
        Assert.assertEquals(4, GiangNextWordComponent.wordStartBeforeCursor("tôi đang"))
        Assert.assertEquals(4, GiangNextWordComponent.wordStartBeforeCursor("tôi đang "))
    }

    @Test
    fun learnerNormalize_isCaseInsensitiveAndTrimmed() {
        Assert.assertEquals("đang", GiangNextWordLearner.normalize("  ĐANG "))
        Assert.assertEquals("làm", GiangNextWordLearner.normalize("Làm"))
    }
}
