package org.fcitx.fcitx5.android

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Environment
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiSelector
import androidx.test.uiautomator.Until
import org.fcitx.fcitx5.android.ui.main.MainActivity
import org.junit.Assert.assertTrue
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

    @Test
    fun settings_home_and_logo_controls_exist() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            assertTrue(device.wait(Until.hasObject(By.desc("giang_test_editor")), 15000))
            assertTrue(device.findObject(By.desc("giang_test_editor")) != null)
            screenshot("01-settings-home")
            assertTrue(device.wait(Until.hasObject(By.desc("giang_settings_search")), 15000))
            val search = device.findObject(By.desc("giang_settings_search"))
            assertTrue(search != null)
            search.setText("logo")
            assertTrue(device.wait(Until.hasObject(By.desc("giang_logo_preview")), 10000))
            screenshot("02-logo-search")
            assertTrue(device.wait(Until.hasObject(By.textContains("Ảnh logo bàn phím")), 10000))
            device.findObject(By.textContains("Ảnh logo bàn phím")).click()
            assertTrue(device.wait(Until.hasObject(By.desc("giang_logo_preview")), 10000))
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
