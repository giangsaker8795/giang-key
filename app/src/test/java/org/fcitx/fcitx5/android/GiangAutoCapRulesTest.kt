/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — kiểm chứng luật viết hoa tự động và double-space.
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.data.giang.GiangAutoCapRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GiangAutoCapRulesTest {

    @Test
    fun capitalizesAtStartAndAfterNewline() {
        assertTrue(GiangAutoCapRules.shouldCapitalize(""))
        assertTrue(GiangAutoCapRules.shouldCapitalize(null))
        assertTrue(GiangAutoCapRules.shouldCapitalize("   "))
        assertTrue(GiangAutoCapRules.shouldCapitalize("\n"))
        assertTrue(GiangAutoCapRules.shouldCapitalize("dòng một\n"))
        assertTrue(GiangAutoCapRules.shouldCapitalize("dòng một\n   "))
    }

    @Test
    fun capitalizesAfterSentencePunctuationWithSpace() {
        assertTrue(GiangAutoCapRules.shouldCapitalize("Bánh mì giòn. "))
        assertTrue(GiangAutoCapRules.shouldCapitalize("Ngon không? "))
        assertTrue(GiangAutoCapRules.shouldCapitalize("Thật tuyệt! "))
        assertTrue(GiangAutoCapRules.shouldCapitalize("Kết. \n"))
    }

    @Test
    fun doesNotCapitalizeDomainsDecimalsOrEllipsis() {
        assertFalse(GiangAutoCapRules.shouldCapitalize("giang.pro.vn"))
        assertFalse(GiangAutoCapRules.shouldCapitalize("giang."))
        assertFalse(GiangAutoCapRules.shouldCapitalize("vào giang.pro"))
        assertFalse(GiangAutoCapRules.shouldCapitalize("giá 3."))
        assertFalse(GiangAutoCapRules.shouldCapitalize("chờ... "))
        assertFalse(GiangAutoCapRules.shouldCapitalize("đang gõ"))
        assertFalse(GiangAutoCapRules.shouldCapitalize("mail a@b"))
        assertFalse(GiangAutoCapRules.shouldCapitalize("mở https://"))
    }

    @Test
    fun domainLeadingLowercaseOnlyAtLineStart() {
        assertTrueInt(GiangAutoCapRules.domainLeadingLowercaseCount("Giang."), 1)
        assertTrueInt(GiangAutoCapRules.domainLeadingLowercaseCount("\nGiang."), 1)
        assertTrueInt(GiangAutoCapRules.domainLeadingLowercaseCount("giang."), 0)
        assertTrueInt(GiangAutoCapRules.domainLeadingLowercaseCount("Vào Giang."), 0)
        assertTrueInt(GiangAutoCapRules.domainLeadingLowercaseCount("Bánh mì."), 0)
    }

    private fun assertTrueInt(actual: Int, expected: Int) =
        org.junit.Assert.assertEquals(expected, actual)

    @Test
    fun secondSpaceOnlyAfterLetterAndSingleSpace() {
        assertTrue(GiangAutoCapRules.shouldConvertSecondSpace("bánh "))
        assertTrue(GiangAutoCapRules.shouldConvertSecondSpace("Bánh mì "))
        assertFalse(GiangAutoCapRules.shouldConvertSecondSpace(""))
        assertFalse(GiangAutoCapRules.shouldConvertSecondSpace(" "))
        assertFalse(GiangAutoCapRules.shouldConvertSecondSpace("bánh"))
        assertFalse(GiangAutoCapRules.shouldConvertSecondSpace("bánh  "))
        assertFalse(GiangAutoCapRules.shouldConvertSecondSpace("2026 "))
        assertFalse(GiangAutoCapRules.shouldConvertSecondSpace("kết. "))
        assertFalse(GiangAutoCapRules.shouldConvertSecondSpace("a@b "))
    }
}
