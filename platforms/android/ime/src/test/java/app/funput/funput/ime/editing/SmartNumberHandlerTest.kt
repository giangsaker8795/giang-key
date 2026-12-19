package app.funput.funput.ime.editing

import app.funput.funput.ime.editing.gestures.GestureDocument
import app.funput.funput.ime.editing.gestures.handler
import app.funput.funput.keyboard.model.KeyAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Vietnamese money shorthand, thousand separators and double-capital repair. */
class SmartNumberHandlerTest {
    @Test
    fun moneyShorthandConvertsOnTheConfirmingSpace() {
        val cases = listOf(
            "giá 50k" to "giá 50.000 ",
            "giá 1,5k" to "giá 1.500 ",
            "giá 500nghìn" to "giá 500.000 ",
            "giá 1tr" to "giá 1.000.000 ",
            "giá 1tr5" to "giá 1.500.000 ",
            "giá 1tr25" to "giá 1.250.000 ",
            "giá 2tỷ" to "giá 2.000.000.000 ",
            "giá 1ty5" to "giá 1.500.000.000 ",
        )
        for ((before, after) in cases) {
            val document = GestureDocument(before)
            handler(document).onKeyAction(KeyAction.Space)
            assertEquals(after, document.text)
        }
    }

    @Test
    fun plainIntegersGainThousandSeparators() {
        val cases = listOf(
            "tổng 10000" to "tổng 10.000 ",
            "tổng 1000000" to "tổng 1.000.000 ",
            "tổng 123456789" to "tổng 123.456.789 ",
        )
        for ((before, after) in cases) {
            val document = GestureDocument(before)
            handler(document).onKeyAction(KeyAction.Space)
            assertEquals(after, document.text)
        }
    }

    @Test
    fun doubleCapitalLosesTheAccidentalSecondCapital() {
        val cases = listOf(
            "HEllo" to "Hello ",
            "ĐƯờng" to "Đường ",
            "nói VIệt" to "nói Việt ",
        )
        for ((before, after) in cases) {
            val document = GestureDocument(before)
            handler(document).onKeyAction(KeyAction.Space)
            assertEquals(after, document.text)
        }
    }

    @Test
    fun phonesYearsCodesAndAcronymsStayExactlyAsTyped() {
        for (before in listOf(
            "số 0901234567", "năm 2026", "mã AB50k", "mã 50k2", "giá 1,2345k",
            "UBND", "iPhone", "McDonald", "a 50k/bạn", "mail a50k@x.vn",
        )) {
            val document = GestureDocument(before)
            handler(document).onKeyAction(KeyAction.Space)
            assertEquals("$before ", document.text)
        }
        assertNull(SmartNumberRule.confirms("giá 0k"))
        assertNull(SmartNumberRule.confirms("giá 01tr"))
    }

    @Test
    fun turningTheSettingOffKeepsTextExactlyAsTyped() {
        val document = GestureDocument("giá 50k")
        handler(document).also { it.smartNumbersEnabled = false }
            .onKeyAction(KeyAction.Space)
        assertEquals("giá 50k ", document.text)
    }

    @Test
    fun markdownMarksWrapASelection() {
        for ((mark, wrapped) in listOf(
            "*" to "*bạn*", "_" to "_bạn_", "~" to "~bạn~", "`" to "`bạn`",
        )) {
            val document = GestureDocument("xin chào bạn")
            document.select(9, 12)
            handler(document).onKeyAction(KeyAction.Input("punctuation-mark", mark))
            assertEquals("xin chào $wrapped", document.text)
        }
    }
}
