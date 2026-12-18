package app.funput.funput

import app.funput.funput.ui.settings.data.ConfigBackup
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Manual config export/import must restore settings, shortcuts and themes without Google, and
 * must never carry clipboard history or learned words in either direction.
 */
class ConfigBackupTest {
    private fun tempDir(): File = Files.createTempDirectory("giang-key-test").toFile()

    private fun write(file: File, text: String) {
        file.parentFile?.mkdirs()
        file.writeText(text)
    }

    private fun seedPhone(filesDir: File, sharedPrefsDir: File) {
        write(File(filesDir, "datastore/funput_settings.preferences_pb"), "settings-v1")
        write(File(filesDir, "Shortcuts/shortcuts.json"), """{"bt":"bánh mì"}""")
        write(File(filesDir, "keyboard-themes/custom/theme.json"), "{}")
        write(File(filesDir, "key-sounds/custom.mp3"), "sound")
        write(File(sharedPrefsDir, "funput_kaomoji_recents.xml"), "<map/>")
        // Private data that must stay on this phone.
        write(File(filesDir, "clipboard/history.json"), "secret clipboard")
        write(File(filesDir, "personal-dictionary/words.json"), "learned")
    }

    private fun exportZip(filesDir: File, sharedPrefsDir: File): ByteArray {
        val out = ByteArrayOutputStream()
        ConfigBackup.export(filesDir, sharedPrefsDir, out, "0.12.0-debug16", "2026-12-18 12:30")
        return out.toByteArray()
    }

    private fun entryNames(zip: ByteArray): List<String> {
        val names = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(zip)).use { input ->
            var entry = input.nextEntry
            while (entry != null) {
                names += entry.name
                entry = input.nextEntry
            }
        }
        return names
    }

    @Test
    fun `export contains the whitelist and no clipboard or learned words`() {
        val filesDir = tempDir()
        val sharedPrefsDir = tempDir()
        seedPhone(filesDir, sharedPrefsDir)

        val names = entryNames(exportZip(filesDir, sharedPrefsDir))

        assertTrue(names.contains(ConfigBackup.ManifestEntry))
        assertTrue(names.contains("files/datastore/funput_settings.preferences_pb"))
        assertTrue(names.contains("files/Shortcuts/shortcuts.json"))
        assertTrue(names.contains("files/keyboard-themes/custom/theme.json"))
        assertTrue(names.contains("files/key-sounds/custom.mp3"))
        assertTrue(names.contains("shared_prefs/funput_kaomoji_recents.xml"))
        assertFalse(names.any { it.contains("clipboard") })
        assertFalse(names.any { it.contains("personal-dictionary") })
    }

    @Test
    fun `import restores onto a fresh phone and keeps its private data`() {
        val oldFiles = tempDir()
        val oldPrefs = tempDir()
        seedPhone(oldFiles, oldPrefs)
        val zip = exportZip(oldFiles, oldPrefs)

        val newFiles = tempDir()
        val newPrefs = tempDir()
        write(File(newFiles, "clipboard/history.json"), "new phone clipboard")

        val outcome = ConfigBackup.import(newFiles, newPrefs, tempDir(), ByteArrayInputStream(zip))

        assertTrue(outcome.fileCount >= 5)
        assertEquals(
            "settings-v1",
            File(newFiles, "datastore/funput_settings.preferences_pb").readText(),
        )
        assertEquals("""{"bt":"bánh mì"}""", File(newFiles, "Shortcuts/shortcuts.json").readText())
        assertEquals("new phone clipboard", File(newFiles, "clipboard/history.json").readText())
    }

    @Test
    fun `manifest is readable before importing and foreign zips have none`() {
        val filesDir = tempDir()
        val sharedPrefsDir = tempDir()
        seedPhone(filesDir, sharedPrefsDir)

        val manifest = ConfigBackup.readManifest(ByteArrayInputStream(exportZip(filesDir, sharedPrefsDir)))
        assertNotNull(manifest)
        assertEquals("2026-12-18 12:30", manifest?.exportedAt)
        assertEquals("0.12.0-debug16", manifest?.appVersion)

        val foreign = ByteArrayOutputStream()
        ZipOutputStream(foreign).use { zip ->
            zip.putNextEntry(ZipEntry("hello.txt"))
            zip.write("hi".toByteArray())
            zip.closeEntry()
        }
        assertNull(ConfigBackup.readManifest(ByteArrayInputStream(foreign.toByteArray())))
    }

    @Test
    fun `import refuses clipboard entries and path traversal without touching current data`() {
        for (evilName in listOf("files/clipboard/history.json", "files/Shortcuts/../../evil.txt")) {
            val filesDir = tempDir()
            val sharedPrefsDir = tempDir()
            seedPhone(filesDir, sharedPrefsDir)

            val evil = ByteArrayOutputStream()
            ZipOutputStream(evil).use { zip ->
                zip.putNextEntry(ZipEntry(ConfigBackup.ManifestEntry))
                zip.write(
                    """{"format":"giang-key-config","version":1,"exportedAt":"x","appVersion":"y"}"""
                        .toByteArray(),
                )
                zip.closeEntry()
                zip.putNextEntry(ZipEntry(evilName))
                zip.write("pwned".toByteArray())
                zip.closeEntry()
            }

            assertThrows(IOException::class.java) {
                ConfigBackup.import(filesDir, sharedPrefsDir, tempDir(), ByteArrayInputStream(evil.toByteArray()))
            }
            assertEquals(
                "settings-v1",
                File(filesDir, "datastore/funput_settings.preferences_pb").readText(),
            )
            assertEquals("secret clipboard", File(filesDir, "clipboard/history.json").readText())
        }
    }

    @Test
    fun `importing an export with no shortcuts clears shortcuts on the target`() {
        val oldFiles = tempDir()
        val oldPrefs = tempDir()
        write(File(oldFiles, "datastore/funput_settings.preferences_pb"), "settings-v1")
        val zip = exportZip(oldFiles, oldPrefs)

        val newFiles = tempDir()
        val newPrefs = tempDir()
        write(File(newFiles, "Shortcuts/shortcuts.json"), """{"cu":"cũ"}""")

        ConfigBackup.import(newFiles, newPrefs, tempDir(), ByteArrayInputStream(zip))

        assertFalse(File(newFiles, "Shortcuts/shortcuts.json").exists())
    }
}
