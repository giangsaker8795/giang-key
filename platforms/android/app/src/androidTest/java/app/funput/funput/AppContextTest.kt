package app.funput.funput

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppContextTest {
    @Test
    fun applicationIdIsStable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Giang Key ships under its own applicationId, beside the original Funput.
        assertEquals("vn.giang.key", context.packageName)
    }
}
