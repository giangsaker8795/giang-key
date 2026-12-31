package app.funput.funput.ime.speech.tinyasr

import org.junit.Assert.assertEquals
import org.junit.Test

class TinyAsrTranscriptTest {
    @Test
    fun partialReplacesAndCommitAppends() {
        val transcript = TinyAsrTranscript()
        assertEquals("Xin chào", transcript.apply("P\tXin chào"))
        assertEquals("Xin chào các bạn", transcript.apply("P\tXin chào các bạn"))
        assertEquals("Xin chào các bạn.", transcript.apply("C\tXin chào các bạn."))
        assertEquals("Xin chào các bạn. Hôm nay", transcript.apply("P\tHôm nay"))
        assertEquals("Xin chào các bạn. Hôm nay trời đẹp.", transcript.apply("C\tHôm nay trời đẹp."))
    }

    @Test
    fun replaceResetsEverything() {
        val transcript = TinyAsrTranscript()
        transcript.apply("C\tCâu một.")
        transcript.apply("P\tCâu hai")
        assertEquals("Câu một. Câu hai hoàn chỉnh.", transcript.apply("R\tCâu một. Câu hai hoàn chỉnh."))
    }

    @Test
    fun malformedLinesAreIgnored() {
        val transcript = TinyAsrTranscript()
        assertEquals("", transcript.apply(""))
        assertEquals("", transcript.apply("garbage\nX\tnope"))
        assertEquals("Được rồi", transcript.apply("P\tĐược rồi"))
    }
}
