/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — kiểm thử máy ảo thanh công cụ theo ảnh mẫu demo.
 * Mở ô thử gõ, chờ hàng chức năng hiện rồi chụp ảnh để đối chiếu trực quan:
 * hoàn tác, làm lại, chỉnh sửa con trỏ, bộ nhớ tạm, thêm; nút phải là
 * micro hoặc ẩn bàn phím tùy chế độ. Bước này chạy như artifact tùy chọn
 * trong CI (không chặn phát hành); hợp đồng thứ tự nút do unit test gác.
 */
package org.fcitx.fcitx5.android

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
import androidx.test.uiautomator.Until
import org.fcitx.fcitx5.android.ui.main.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
@LargeTest
class GiangToolbarScreenshotTest {

    private fun screenshot(name: String) {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "giang-key-tests"
        )
        dir.mkdirs()
        device.takeScreenshot(File(dir, "$name.png"))
    }

    private fun findByDesc(device: UiDevice, vararg descs: String): UiObject2? {
        for (desc in descs) {
            device.findObject(By.desc(desc))?.let { return it }
        }
        return null
    }

    private fun dumpHierarchy(name: String) {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "giang-key-tests"
        )
        dir.mkdirs()
        val hierarchy = device.dumpWindowHierarchy()
        File(dir, "$name.xml").writeText(hierarchy.toString())
    }

    private fun waitVisible(device: UiDevice, selector: BySelector, label: String, timeoutMs: Long = 45000L): UiObject2 {
        if (device.wait(Until.hasObject(selector), timeoutMs)) {
            device.findObject(selector)?.let { return it }
        }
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
        screenshot("failure-toolbar-$label")
        runCatching { dumpHierarchy("failure-toolbar-$label") }
        fail("Không nhìn thấy $label; đã chụp failure-toolbar-$label.png và dump XML cùng thư mục")
        error("unreachable")
    }

    private fun waitAnyDesc(device: UiDevice, label: String, vararg descs: String): UiObject2 {
        for (desc in descs) {
            if (device.wait(Until.hasObject(By.desc(desc)), 2000)) {
                device.findObject(By.desc(desc))?.let { return it }
            }
        }
        val first = waitVisible(device, By.desc(descs.first()), label, 45000)
        return first
    }

    @Test
    fun toolbarButtons_existAndScreenshot() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            val editor = waitVisible(device, By.desc("giang_test_editor"), "giang_test_editor")
            assertTrue(editor != null)
            editor.click()
            // Chờ một nút bất biến của hàng chức năng hiện (tiếng Việt trước, tiếng Anh sau).
            val undo = waitAnyDesc(device, "nút hoàn tác", "Hoàn tác", "Undo")
            assertTrue("Undo button should be visible on toolbar", undo != null)
            assertTrue(findByDesc(device, "Làm lại", "Redo") != null)
            assertTrue(findByDesc(device, "Chỉnh sửa văn bản", "Text Editing") != null)
            assertTrue(findByDesc(device, "Bộ nhớ tạm", "Clipboard") != null)
            assertTrue(findByDesc(device, "Khu vực trạng thái", "Status area") != null)
            Thread.sleep(500)
            screenshot("04-toolbar-demo")
        }
    }
}
