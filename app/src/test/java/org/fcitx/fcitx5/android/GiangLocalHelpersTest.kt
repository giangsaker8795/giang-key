/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — kiểm thử đơn vị sửa lỗi, từ điển cá nhân, clipboard, ngữ cảnh và lệnh giọng nói.
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.data.giang.GiangContextProfile
import org.fcitx.fcitx5.android.data.giang.GiangCorrectionRules
import org.fcitx.fcitx5.android.data.giang.GiangLocalDiagnostics
import org.fcitx.fcitx5.android.data.giang.GiangPersonalDictionary
import org.fcitx.fcitx5.android.data.giang.GiangVoiceCommands
import org.junit.Assert
import org.junit.Test

class GiangLocalHelpersTest {

    @Test
    fun correction_fixesCommonTelexTypos() {
        Assert.assertEquals("được", GiangCorrectionRules.correctedWord("duocj"))
        Assert.assertEquals("tiếng", GiangCorrectionRules.correctedWord("tiengs"))
        Assert.assertEquals("hello", GiangCorrectionRules.correctedWord("helo"))
    }

    @Test
    fun correction_neverTouchesPersonalDomainEmailOrCode() {
        val personal = setOf("helo")
        Assert.assertNull(GiangCorrectionRules.correctedWord("helo", personal))
        Assert.assertNull(GiangCorrectionRules.correctedWord("giang.pro.vn", emptySet()))
        Assert.assertNull(GiangCorrectionRules.correctedWord("a@b.com", emptySet()))
        Assert.assertNull(GiangCorrectionRules.correctedWord("abc123", emptySet()))
        Assert.assertNull(GiangCorrectionRules.correctedWord("12345", emptySet()))
    }

    @Test
    fun correction_spanAndApply() {
        val text = "tôi duocj "
        val found = GiangCorrectionRules.correctedSpan(text)!!
        Assert.assertEquals("duocj", found.first.text)
        Assert.assertEquals("tôi được ", GiangCorrectionRules.applyCorrection(text, found.first, found.second))
    }

    @Test
    fun personalDictionary_normalizes() {
        Assert.assertEquals("giang", GiangPersonalDictionary.normalize("  Giang "))
        Assert.assertEquals("đã", GiangPersonalDictionary.normalize("ĐÃ"))
    }

    @Test
    fun voiceCommands_replacePunctuationAndBreaks() {
        Assert.assertEquals("xin chào, bạn khỏe không?", GiangVoiceCommands.applyPunctuationCommands("xin chào dấu phẩy bạn khỏe không dấu hỏi"))
        Assert.assertEquals("dòng một\ndòng hai", GiangVoiceCommands.applyPunctuationCommands("dòng một xuống dòng dòng hai"))
        Assert.assertTrue(GiangVoiceCommands.isClearCommand("Xóa đoạn vừa nghe"))
        Assert.assertTrue(GiangVoiceCommands.isStopCommand("dừng lại"))
    }

    @Test
    fun contextProfile_sensitiveFieldsDisableLearning() {
        val sensitive = GiangContextProfile.classify(
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD, 0
        )
        Assert.assertEquals(GiangContextProfile.Profile.Sensitive, sensitive)
        Assert.assertFalse(GiangContextProfile.allowsLearning(sensitive))
        val chat = GiangContextProfile.classify(android.text.InputType.TYPE_CLASS_TEXT, 0)
        Assert.assertEquals(GiangContextProfile.Profile.Chat, chat)
        Assert.assertTrue(GiangContextProfile.allowsLearning(chat))
        Assert.assertTrue(GiangContextProfile.allowsNextWord(chat))
    }

    @Test
    fun diagnostics_formatBytes() {
        Assert.assertEquals("512 B", GiangLocalDiagnostics.formatBytes(512))
        Assert.assertEquals("2.5 KB", GiangLocalDiagnostics.formatBytes(2560))
        Assert.assertEquals("1.0 MB", GiangLocalDiagnostics.formatBytes(1024L * 1024L))
    }
}
