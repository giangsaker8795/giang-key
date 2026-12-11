/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — định dạng dữ liệu gõ tắt riêng cho UniKey engine (macro).
 *
 * UniKey đọc file theo PkgConfig path "unikey/macro" dưới FCITX_CONFIG_HOME
 * (<extData>/config), nên file đúng là <extData>/config/unikey/macro.
 * Định dạng UTF-8: dòng tiêu đề giữ nguyên sau đó mỗi dòng là "key:value".
 */
package org.fcitx.fcitx5.android.data.giang

import java.io.File
import java.io.FileOutputStream

object MacroTable {
    const val HEADER = "DO NOT DELETE THIS LINE*** version=1 ***"
    const val RELATIVE_PATH = "unikey/macro"
    const val MAX_KEY_BYTES = 15
    const val MAX_ITEMS = 1024

    fun file(extDataDir: File): File = File(File(extDataDir, "config"), RELATIVE_PATH)

    fun load(file: File): List<Pair<String, String>> {
        if (!file.exists()) return emptyList()
        val lines = file.readLines()
        val body = if (lines.firstOrNull()?.startsWith("DO NOT DELETE THIS LINE") == true) {
            lines.drop(1)
        } else {
            lines
        }
        return body.mapNotNull { line ->
            val separator = line.indexOf(':')
            if (separator <= 0) null else line.substring(0, separator) to line.substring(separator + 1)
        }
    }

    fun isValidKey(key: String): Boolean =
        key == key.trim() &&
            key.isNotEmpty() &&
            !key.contains(':') &&
            !key.contains('\n') &&
            !key.contains('\r') &&
            key.toByteArray(Charsets.UTF_8).size <= MAX_KEY_BYTES

    fun sanitize(entries: List<Pair<String, String>>): List<Pair<String, String>> =
        entries
            .map { it.first.trim() to it.second }
            .filter { (key, replacement) ->
                key.isNotEmpty() &&
                    replacement.isNotEmpty() &&
                    !key.contains(':') &&
                    !key.contains('\n') &&
                    !key.contains('\r') &&
                    key.toByteArray(Charsets.UTF_8).size <= MAX_KEY_BYTES
            }
            .distinctBy { it.first.lowercase() }
            .take(MAX_ITEMS)
            .sortedBy { it.first }

    /** Luôn ghi header, kể cả khi đã xoá toàn bộ mục để engine nạp lại bảng rỗng. */
    fun save(file: File, entries: List<Pair<String, String>>) {
        file.parentFile?.mkdirs()
        val unique = sanitize(entries)
        val content = buildString {
            append(HEADER).append('\n')
            unique.forEach { (key, replacement) -> append(key).append(':').append(replacement).append('\n') }
        }
        val temp = File(file.parentFile, file.name + ".tmp")
        FileOutputStream(temp).use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
            out.fd.sync()
        }
        if (!temp.renameTo(file)) {
            temp.delete()
            error("Không ghi được bảng gõ tắt UniKey")
        }
    }
}
