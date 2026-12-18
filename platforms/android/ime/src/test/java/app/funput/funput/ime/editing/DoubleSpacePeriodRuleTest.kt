package app.funput.funput.ime.editing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleSpacePeriodRuleTest {
    @Test
    fun `second space after a word becomes a full stop`() {
        assertTrue(DoubleSpacePeriodRule.shouldConvert("xin chào "))
        assertTrue(DoubleSpacePeriodRule.shouldConvert("hôm nay ổn "))
        assertTrue(DoubleSpacePeriodRule.shouldConvert("giảm 50 "))
        assertTrue(DoubleSpacePeriodRule.shouldConvert("giá 3.5 "))
    }

    @Test
    fun `punctuation and extra spaces are left alone`() {
        assertFalse(DoubleSpacePeriodRule.shouldConvert("xin chào. "))
        assertFalse(DoubleSpacePeriodRule.shouldConvert("xin chào, "))
        assertFalse(DoubleSpacePeriodRule.shouldConvert("xin chào  "))
        assertFalse(DoubleSpacePeriodRule.shouldConvert("xin chào\n "))
        assertFalse(DoubleSpacePeriodRule.shouldConvert(" "))
        assertFalse(DoubleSpacePeriodRule.shouldConvert(""))
        assertFalse(DoubleSpacePeriodRule.shouldConvert(null))
    }

    @Test
    fun `emails urls domains and versions are left alone`() {
        assertFalse(DoubleSpacePeriodRule.shouldConvert("ten_giang@gmail.com "))
        assertFalse(DoubleSpacePeriodRule.shouldConvert("giang.pro.vn "))
        assertFalse(DoubleSpacePeriodRule.shouldConvert("https://giang.pro.vn "))
        assertFalse(DoubleSpacePeriodRule.shouldConvert("bản v0.15.0 "))
        assertFalse(DoubleSpacePeriodRule.shouldConvert("file GiangKey.apk "))
    }
}
