package app.funput.funput

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Giang Key daily-use safety net: changing phone must keep settings, shortcuts
 * and custom themes, while clipboard/personal-learning data never leaves the
 * device. These rules are a whitelist, so a new storage location is excluded
 * until it is deliberately added here and to both XML files.
 */
class BackupRulesTest {
    private val expectedIncludes = setOf(
        "file" to "datastore/funput_settings.preferences_pb",
        "file" to "Shortcuts/",
        "file" to "keyboard-themes/",
        "file" to "key-sounds/",
        "sharedpref" to "androidx.emoji2.emojipicker.preferences.xml",
        "sharedpref" to "funput_kaomoji_recents.xml",
    )

    @Test
    fun `legacy auto backup keeps only the daily-use whitelist`() {
        val rules = readRules("backup_rules.xml")
        assertEquals(expectedIncludes, includesIn(rules))
        assertNoPrivateData(rules)
    }

    @Test
    fun `cloud backup and device transfer use the same whitelist`() {
        val rules = readRules("data_extraction_rules.xml")
        val cloud = section(rules, "cloud-backup")
        val transfer = section(rules, "device-transfer")
        assertEquals(expectedIncludes, includesIn(cloud))
        assertEquals(expectedIncludes, includesIn(transfer))
        assertNoPrivateData(rules)
    }

    private fun readRules(name: String): String {
        val candidates = listOf(
            File("src/main/res/xml/$name"),
            File("app/src/main/res/xml/$name"),
            File("platforms/android/app/src/main/res/xml/$name"),
        )
        val file = candidates.firstOrNull(File::isFile)
        assertTrue("Missing backup rules $name in ${candidates.map(File::path)}", file != null)
        return file!!.readText()
    }

    private fun section(rules: String, tag: String): String {
        val match = Regex("<$tag>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL).find(rules)
        assertTrue("Missing <$tag> section", match != null)
        return match!!.groupValues[1]
    }

    private fun includesIn(rules: String): Set<Pair<String, String>> =
        Regex("""<include\s+domain="([^"]+)"\s+path="([^"]+)"\s*/>""")
            .findAll(rules)
            .map { it.groupValues[1] to it.groupValues[2] }
            .toSet()

    private fun assertNoPrivateData(rules: String) {
        // Comments may name the private stores; only actual include paths matter.
        val paths = includesIn(rules).map { it.second }
        listOf("Clipboard", "PersonalSuggestions", "Lexicon", "glyph_support").forEach { privatePath ->
            assertFalse(
                "Private/device-specific data must not be backed up: $privatePath",
                paths.any { it.contains(privatePath) },
            )
        }
    }
}
