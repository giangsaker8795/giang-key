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
    }
}
