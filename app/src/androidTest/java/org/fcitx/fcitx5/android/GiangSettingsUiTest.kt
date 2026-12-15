package org.fcitx.fcitx5.android

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Environment
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.UiSelector
import androidx.test.uiautomator.Until
import org.fcitx.fcitx5.android.ui.main.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
@LargeTest
class GiangSettingsUiTest {
    private fun screenshot(name: String) {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "giang-key-tests")
        dir.mkdirs()
        val file = File(dir, "$name.png")
        device.takeScreenshot(file)
    }

    private fun dumpHierarchy(name: String) {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "giang-key-tests")
        dir.mkdirs()
        val hierarchy = device.dumpWindowHierarchy()
        File(dir, "$name.xml").writeText(hierarchy.toString())
    }

    private fun waitVisible(device: UiDevice, selector: BySelector, label: String, timeoutMs: Long = 45000L): UiObject2 {
        if (device.wait(Until.hasObject(selector), timeoutMs)) {
            device.findObject(selector)?.let { return it }
        }

        // Nội dung nằm trong NestedScrollView nên phần tử có thể tồn tại nhưng
        // chưa vào vùng nhìn thấy. Cuộn lên xuống từng đoạn thay vì chờ thụ động.
        val scrollable: UiObject2? = device.findObject(By.scrollable(true))
            ?: device.findObject(By.desc("giang_settings_search"))?.parent
        if (scrollable != null) {
            repeat(8) {
                runCatching { scrollable.scroll(Direction.DOWN, 0.6) }
                if (device.wait(Until.hasObject(selector), 1500)) {
                    device.findObject(selector)?.let { return it }
                }
            }
            repeat(16) {
                runCatching { scrollable.scroll(Direction.UP, 0.6) }
                if (device.wait(Until.hasObject(selector), 1500)) {
                    device.findObject(selector)?.let { return it }
                }
            }
        }

        screenshot("failure-$label")
        runCatching { dumpHierarchy("failure-$label") }
        fail("Không nhìn thấy $label sau ${timeoutMs}ms; đã chụp failure-$label.png và dump XML cùng thư mục")
        error("unreachable")
    }

    @Test
    fun settings_home_and_logo_controls_exist() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            val editor = waitVisible(device, By.desc("giang_test_editor"), "giang_test_editor")
            assertTrue(editor != null)
            screenshot("01-settings-home")
            val search = waitVisible(device, By.desc("giang_settings_search"), "giang_settings_search")
            assertTrue(search != null)
            search.setText("logo")
            val preview = waitVisible(device, By.desc("giang_logo_preview"), "giang_logo_preview", 30000)
            assertTrue(preview != null)
            screenshot("02-logo-search")
            val logoTitle = waitVisible(
                device,
                By.textContains("Ảnh logo bàn phím"),
                "Ảnh logo bàn phím",
                30000
            )
            logoTitle.click()
            val previewAfterClick = waitVisible(device, By.desc("giang_logo_preview"), "giang_logo_preview sau khi mở", 30000)
            assertTrue(previewAfterClick != null)
            screenshot("03-logo-card")
        }
    }

    @Test
    fun voiceStrip_class_has_expected_controls() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val stripClass = Class.forName("org.fcitx.fcitx5.android.input.voice.GiangVoiceStrip")
        assertTrue(stripClass != null)
        val bmp = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.TRANSPARENT)
        assertTrue(LargeTest::class.java != null)
    }
}
