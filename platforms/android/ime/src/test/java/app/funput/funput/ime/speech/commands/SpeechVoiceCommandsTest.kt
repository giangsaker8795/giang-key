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
    fun arrowsAndNewSymbolsBecomeCharacters() {
        assertEquals("a \u2192 b \u2190 c \u2191 d \u2193 e",
            text("a mũi tên phải b mũi tên trái c mũi tên lên d mũi tên xuống e"))
        assertEquals("2 * 3 ~ 4 ^ 5 | 6",
            text("2 dấu sao 3 dấu ngã 4 dấu mũ 5 sổ dọc 6"))
        assertEquals("anh đi \u2014 rồi về", text("anh đi gạch ngang dài rồi về"))
        // The long dash wins over the plain hyphen phrase inside it.
        assertEquals("a-b", text("a gạch ngang b"))
    }

    @Test
    fun degreesJoinTheirNumberAndBracketVariantsConvert() {
        assertEquals("nóng 30\u00B0C lạnh 86\u00B0F",
            text("nóng 30 độ c lạnh 86 độ f"))
        assertEquals("[ghi chú] \u201Cngon\u201D (ok)",
            text("ngoặc vuông mở ghi chú ngoặc vuông đóng ngoặc kép mở ngon ngoặc kép đóng ngoặc mở ok ngoặc đóng"))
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

    @Test
    fun spokenUnitsAndComparisonsBecomeSymbols() {
        assertEquals("diện tích 5 m\u00B2 thể tích 2 m\u00B3",
            text("diện tích 5 mét vuông thể tích 2 mét khối"))
        assertEquals("5 cm\u00B2", text("5 xăng ti mét vuông"))
        assertEquals("5 \u2264 6 \u2265 4 sai số \u00B1 1 \u2248 7",
            text("5 nhỏ hơn hoặc bằng 6 lớn hơn hoặc bằng 4 sai số cộng trừ 1 xấp xỉ 7"))
    }

    @Test
    fun spokenAngleDegreesJoinTheirNumberButTheNounStays() {
        assertEquals("góc 90\u00B0", text("góc 90 độ"))
        assertEquals("mức độ ổn", text("mức độ ổn"))
    }
}
