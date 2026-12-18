package app.funput.funput.ime.speech.commands

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechVoiceCommandsTest {
    private fun text(raw: String): String =
        (SpeechVoiceCommands.apply(raw) as SpeechVoiceCommands.Result.Text).text

    @Test
    fun punctuationAndNewlinePhrasesBecomeCharacters() {
        assertEquals("Xin chào.\nDòng hai, ổn không?", text("Xin chào dấu chấm xuống dòng Dòng hai dấu phẩy ổn không dấu hỏi"))
        assertEquals("thật không!", text("thật không dấu chấm than"))
        assertEquals("a; b: c...", text("a chấm phẩy b hai chấm c ba chấm"))
    }

    @Test
    fun deletePhrasesAreCommands() {
        assertEquals(
            SpeechVoiceCommands.Result.Command(SpeechVoiceCommands.Action.DELETE_WORD),
            SpeechVoiceCommands.apply("Xoá từ."),
        )
        assertEquals(
            SpeechVoiceCommands.Result.Command(SpeechVoiceCommands.Action.DELETE_CHARACTER),
            SpeechVoiceCommands.apply("xóa ký tự"),
        )
    }

    @Test
    fun ordinarySpeechIsUntouched() {
        assertEquals("hôm nay trời đẹp", text("hôm nay trời đẹp"))
        assertEquals("xoá từ này đi", text("xoá từ này đi"))
        // A phrase glued to another word is speech, not a command.
        assertEquals("dấu chấmx", text("dấu chấmx"))
    }

    @Test
    fun longestPhraseWinsAndBracketsAndDashConvert() {
        // "dấu chấm hỏi" must not degrade into ". hỏi" via the shorter "dấu chấm".
        assertEquals("ổn không?", text("ổn không dấu chấm hỏi"))
        assertEquals("(ghi chú) a-b a/b", text("mở ngoặc ghi chú đóng ngoặc a gạch ngang b a gạch chéo b"))
    }

    @Test
    fun paragraphAndSymbolPhrasesBecomeCharacters() {
        assertEquals("đoạn 1.\n\nĐoạn 2", text("đoạn 1 dấu chấm xuống đoạn đoạn 2"))
        assertEquals("giảm 50% còn 2 + 2 = 4", text("giảm 50 dấu phần trăm còn 2 dấu cộng 2 dấu bằng 4"))
        assertEquals("ten_giang@gmail #banhmi", text("ten gạch dưới giang a còng gmail dấu thăng banhmi"))
        assertEquals("[ghi chú] \u201Cngon\u201D <ok>", text("mở ngoặc vuông ghi chú đóng ngoặc vuông mở ngoặc kép ngon đóng ngoặc kép mở ngoặc nhọn ok đóng ngoặc nhọn"))
        assertEquals("2 \u00D7 3 \u00F7 2", text("2 dấu nhân 3 dấu chia 2"))
    }

    @Test
    fun sentenceStartsAreCapitalizedAfterSpokenPunctuation() {
        assertEquals("xin chào. Hôm nay ổn không? Rất ổn! Tiếp theo",
            text("xin chào dấu chấm hôm nay ổn không dấu hỏi rất ổn dấu than tiếp theo"))
        // A decimal point is not a sentence end.
        assertEquals("nặng 3.5 kg", text("nặng 3.5 kg"))
    }

    @Test
    fun deleteSentencePhrasesAreCommands() {
        assertEquals(
            SpeechVoiceCommands.Result.Command(SpeechVoiceCommands.Action.DELETE_SENTENCE),
            SpeechVoiceCommands.apply("Xoá câu cuối."),
        )
        assertEquals("xoá câu này đi", text("xoá câu này đi"))
    }

    @Test
    fun standaloneNewlineAndDeleteVariantsAreCommands() {
        assertEquals("\n", text("xuống dòng"))
        assertEquals("\n", text("XUỐNG DÒNG"))
        assertEquals("\n\n", text("xuống đoạn"))
        assertEquals("Xin chào.", text("Xin chào DẤU CHẤM"))
        assertEquals(
            SpeechVoiceCommands.Result.Command(SpeechVoiceCommands.Action.DELETE_WORD),
            SpeechVoiceCommands.apply("xoá từ cuối"),
        )
        assertEquals(
            SpeechVoiceCommands.Result.Command(SpeechVoiceCommands.Action.DELETE_CHARACTER),
            SpeechVoiceCommands.apply("Xoá chữ!"),
        )
    }
}
