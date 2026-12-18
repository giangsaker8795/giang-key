package app.funput.funput.ui.settings.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Manual configuration export/import: one zip the user keeps wherever he likes, so restoring
 * Giang Key on a new phone does not depend on Google backup.
 *
 * The whitelist is exactly the Auto Backup whitelist in backup_rules.xml: settings, shortcuts,
 * custom themes/assets, custom key sound and emoji/kaomoji recents. Clipboard history, learned
 * words and the personal dictionary live outside these paths and are never exported; an import
 * that contains anything outside the whitelist is refused whole, before any file is touched.
 */
internal object ConfigBackup {
    const val ManifestEntry = "giang-key-backup.json"
    const val Format = "giang-key-config"
    const val FormatVersion = 1

    private const val MaxEntries = 2_000
    private const val MaxEntryBytes = 32L * 1024 * 1024
    private const val MaxTotalBytes = 64L * 1024 * 1024
    private const val MaxNameLength = 512
    private const val BufferSize = 64 * 1024

    /** Relative to filesDir; directories are always written, even when empty. */
    private val fileDirs = listOf("Shortcuts", "keyboard-themes", "key-sounds")
    private const val SettingsRelative = "datastore/funput_settings.preferences_pb"
    private val sharedPrefFiles = listOf(
        "androidx.emoji2.emojipicker.preferences.xml",
        "funput_kaomoji_recents.xml",
    )

    data class Manifest(val exportedAt: String, val appVersion: String)

    data class Outcome(val fileCount: Int, val manifest: Manifest? = null)

    /** Suggested file name, dated so several exports stay tellable apart. */
    fun suggestedFileName(dateStamp: String): String = "giang-key-cau-hinh-$dateStamp.zip"

    fun export(
        filesDir: File,
        sharedPrefsDir: File,
        out: OutputStream,
        appVersion: String,
        exportedAt: String,
    ): Outcome {
        var count = 0
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(ManifestEntry))
            val manifestJson =
                """{"format":"$Format","version":$FormatVersion,"exportedAt":"$exportedAt","appVersion":"$appVersion"}"""
            zip.write(manifestJson.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            val settings = File(filesDir, SettingsRelative)
            if (settings.isFile) {
                zip.writeFile("files/$SettingsRelative", settings)
                count += 1
            }
            for (dirName in fileDirs) {
                val dir = File(filesDir, dirName)
                zip.putNextEntry(ZipEntry("files/$dirName/"))
                zip.closeEntry()
                if (!dir.isDirectory) continue
                val root = dir.canonicalFile
                dir.walkTopDown()
                    .filter { it.isFile && it.canonicalFile.path.startsWith(root.path + File.separator) }
                    .sortedBy { it.path }
                    .forEach { file ->
                        val relative = file.relativeTo(dir).path.replace(File.separatorChar, '/')
                        zip.writeFile("files/$dirName/$relative", file)
                        count += 1
                    }
            }
            for (name in sharedPrefFiles) {
                val file = File(sharedPrefsDir, name)
                if (file.isFile) {
                    zip.writeFile("shared_prefs/$name", file)
                    count += 1
                }
            }
        }
        return Outcome(count, Manifest(exportedAt, appVersion))
    }

    /** Reads only the manifest, so the UI can say what a picked file is before overwriting. */
    fun readManifest(input: InputStream): Manifest? {
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            var seen = 0
            while (entry != null && seen < MaxEntries) {
                if (entry.name == ManifestEntry) {
                    val text = zip.readBytesLimited(MaxEntryBytes).decodeToString()
                    return parseManifest(text)
                }
                seen += 1
                entry = zip.nextEntry
            }
        }
        return null
    }

    /**
     * Imports [input] after validating every entry into a staging folder; current data is only
     * swapped once the whole archive is known good, and a failed swap rolls back.
     */
    fun import(filesDir: File, sharedPrefsDir: File, stagingParent: File, input: InputStream): Outcome {
        val staging = File(stagingParent, "config-import-${System.nanoTime()}")
        val rollback = File(stagingParent, "config-rollback-${System.nanoTime()}")
        try {
            val (count, manifest) = extractValidated(input, staging)
            swapIn(filesDir, sharedPrefsDir, staging, rollback)
            return Outcome(count, manifest)
        } finally {
            staging.deleteRecursively()
            rollback.deleteRecursively()
        }
    }

    private fun extractValidated(input: InputStream, staging: File): Pair<Int, Manifest> {
        var manifest: Manifest? = null
        var count = 0
        var total = 0L
        var entries = 0
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries += 1
                if (entries > MaxEntries) throw IOException("too many entries")
                val name = entry.name
                if (name == ManifestEntry) {
                    manifest = parseManifest(zip.readBytesLimited(MaxEntryBytes).decodeToString())
                        ?: throw IOException("bad manifest")
                } else {
                    val target = stagingTarget(staging, name)
                        ?: throw IOException("entry outside whitelist: $name")
                    if (entry.isDirectory) {
                        target.mkdirs()
                    } else {
                        target.parentFile?.mkdirs()
                        val written = target.outputStream().use { zip.copyLimited(it, MaxEntryBytes) }
                        total += written
                        if (total > MaxTotalBytes) throw IOException("archive too large")
                        count += 1
                    }
                }
                entry = zip.nextEntry
            }
        }
        val found = manifest ?: throw IOException("not a Giang Key config file")
        if (count == 0) throw IOException("config file has no data")
        return count to found
    }

    /** The staging file for a whitelist entry, or null for anything else (clipboard included). */
    private fun stagingTarget(staging: File, name: String): File? {
        if (name.length > MaxNameLength || name.startsWith("/") || name.contains('\\') ||
            name.contains(':') || name.split('/').any { it == ".." || it == "." }
        ) {
            return null
        }
        val allowed = name == "files/$SettingsRelative" ||
            fileDirs.any { name == "files/$it/" || name.startsWith("files/$it/") } ||
            sharedPrefFiles.any { name == "shared_prefs/$it" }
        if (!allowed) return null
        val target = File(staging, name)
        val stagingPath = staging.canonicalPath + File.separator
        return target.takeIf { it.canonicalPath.startsWith(stagingPath) }
    }

    private fun swapIn(filesDir: File, sharedPrefsDir: File, staging: File, rollback: File) {
        // Each unit present in the archive replaces the current one whole; absent units stay.
        val units = mutableListOf<Pair<File, File>>()
        val stagedSettings = File(staging, "files/$SettingsRelative")
        if (stagedSettings.isFile) units += stagedSettings to File(filesDir, SettingsRelative)
        for (dirName in fileDirs) {
            val staged = File(staging, "files/$dirName")
            if (staged.isDirectory) units += staged to File(filesDir, dirName)
        }
        for (name in sharedPrefFiles) {
            val staged = File(staging, "shared_prefs/$name")
            if (staged.isFile) units += staged to File(sharedPrefsDir, name)
        }

        val swapped = mutableListOf<Pair<File, File?>>()
        try {
            for ((staged, target) in units) {
                val backup = File(rollback, target.path.removePrefix("/"))
                val hadCurrent = target.exists()
                if (hadCurrent) {
                    backup.parentFile?.mkdirs()
                    move(target, backup)
                }
                swapped += target to backup.takeIf { hadCurrent }
                target.parentFile?.mkdirs()
                move(staged, target)
            }
        } catch (failure: IOException) {
            for ((target, backup) in swapped.asReversed()) {
                target.deleteRecursively()
                if (backup != null && backup.exists()) {
                    target.parentFile?.mkdirs()
                    runCatching { move(backup, target) }
                }
            }
            throw failure
        }
    }

    private fun move(from: File, to: File) {
        if (from.renameTo(to)) return
        if (from.isDirectory) {
            if (!from.copyRecursively(to, overwrite = false)) throw IOException("copy failed: $from")
            from.deleteRecursively()
        } else {
            from.inputStream().use { input -> to.outputStream().use { input.copyTo(it) } }
            from.delete()
        }
    }

    private fun parseManifest(text: String): Manifest? {
        if (!text.contains("\"format\":\"$Format\"")) return null
        val version = Regex(""""version"\s*:\s*(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull()
        if (version != FormatVersion) return null
        val exportedAt = Regex(""""exportedAt"\s*:\s*"([^"]*)"""").find(text)?.groupValues?.get(1).orEmpty()
        val appVersion = Regex(""""appVersion"\s*:\s*"([^"]*)"""").find(text)?.groupValues?.get(1).orEmpty()
        return Manifest(exportedAt, appVersion)
    }

    private fun ZipOutputStream.writeFile(entryName: String, file: File) {
        putNextEntry(ZipEntry(entryName))
        file.inputStream().use { it.copyTo(this, BufferSize) }
        closeEntry()
    }

    private fun InputStream.readBytesLimited(limit: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        copyLimited(out, limit)
        return out.toByteArray()
    }

    private fun InputStream.copyLimited(out: OutputStream, limit: Long): Long {
        val buffer = ByteArray(BufferSize)
        var total = 0L
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw IOException("entry too large")
            out.write(buffer, 0, read)
        }
        return total
    }
}
