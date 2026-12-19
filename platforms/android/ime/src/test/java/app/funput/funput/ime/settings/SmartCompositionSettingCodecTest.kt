package app.funput.funput.ime.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartCompositionSettingCodecTest {
    @Test
    fun `missing keys fall back to defaults`() {
        val decoded = SmartCompositionSettingCodec.decode(null, null, null)

        assertFalse(decoded.spellCheckEnabled)
        assertTrue(decoded.smartRestoreEnabled)
        assertTrue(decoded.autoCapitalizeEnabled)
        assertTrue("typo correction is on for everyone, as on iOS", decoded.typoCorrectionEnabled)
        assertTrue("double space period is on by default", decoded.doubleSpacePeriodEnabled)
        assertTrue("deleted text undo is on by default", decoded.deletedTextUndoEnabled)
        assertTrue("punctuation cleanup is on by default", decoded.punctuationCleanupEnabled)
        assertTrue("smart quotes are on by default", decoded.smartQuotesEnabled)
        assertTrue("list continuation is on by default", decoded.listContinuationEnabled)
        assertTrue("smart pairs are on by default", decoded.smartPairsEnabled)
        assertTrue("smart numbers are on by default", decoded.smartNumbersEnabled)
        assertEquals(SmartCompositionPreferences.Default, decoded)
    }

    @Test
    fun `typo correction can be turned off`() {
        assertFalse(SmartCompositionSettingCodec.decode(null, null, null, typoCorrectionEnabled = false).typoCorrectionEnabled)
    }

    @Test
    fun `double space period can be turned off`() {
        assertFalse(
            SmartCompositionSettingCodec.decode(
                null, null, null, doubleSpacePeriodEnabled = false,
            ).doubleSpacePeriodEnabled,
        )
    }

    @Test
    fun `deleted text undo can be turned off`() {
        assertFalse(
            SmartCompositionSettingCodec.decode(
                null, null, null, deletedTextUndoEnabled = false,
            ).deletedTextUndoEnabled,
        )
    }

    @Test
    fun `punctuation cleanup can be turned off`() {
        assertFalse(
            SmartCompositionSettingCodec.decode(
                null, null, null, punctuationCleanupEnabled = false,
            ).punctuationCleanupEnabled,
        )
    }

    @Test
    fun `smart quotes can be turned off`() {
        assertFalse(
            SmartCompositionSettingCodec.decode(
                null, null, null, smartQuotesEnabled = false,
            ).smartQuotesEnabled,
        )
    }

    @Test
    fun `list continuation and smart pairs can be turned off`() {
        assertFalse(
            SmartCompositionSettingCodec.decode(
                null, null, null, listContinuationEnabled = false,
            ).listContinuationEnabled,
        )
        assertFalse(
            SmartCompositionSettingCodec.decode(
                null, null, null, smartPairsEnabled = false,
            ).smartPairsEnabled,
        )
        assertFalse(
            SmartCompositionSettingCodec.decode(
                null, null, null, smartNumbersEnabled = false,
            ).smartNumbersEnabled,
        )
    }

    @Test
    fun `flags round trip including a disabled auto-capitalize`() {
        val expected = SmartCompositionPreferences(
            spellCheckEnabled = true,
            smartRestoreEnabled = false,
            autoCapitalizeEnabled = false,
        )

        assertEquals(
            expected,
            SmartCompositionSettingCodec.decode(
                spellCheckEnabled = expected.spellCheckEnabled,
                smartRestoreEnabled = expected.smartRestoreEnabled,
                autoCapitalizeEnabled = expected.autoCapitalizeEnabled,
            ),
        )
    }
}
