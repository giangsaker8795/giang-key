/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — từ điển cá nhân cục bộ: chỉ lưu từ người dùng tự thêm, không gửi ra ngoài.
 */
package org.fcitx.fcitx5.android.data.giang

import android.content.Context

class GiangPersonalDictionary(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("giang_personal_dictionary", Context.MODE_PRIVATE)

    fun words(): Set<String> = prefs.all.keys.map { normalize(it) }.filter { it.isNotEmpty() }.toSet()

    fun contains(word: String): Boolean = prefs.contains(key(word))

    fun add(word: String) {
        val normalized = normalize(word)
        if (normalized.isEmpty()) return
        prefs.edit().putBoolean(key(normalized), true).apply()
    }

    fun remove(word: String) {
        prefs.edit().remove(key(word)).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun snapshot(): Map<String, Boolean> = prefs.all.mapValues { it.value == true }

    fun restore(values: Map<String, Boolean>) {
        val editor = prefs.edit().clear()
        values.keys.forEach { word ->
            val normalized = normalize(word)
            if (normalized.isNotEmpty()) editor.putBoolean(key(normalized), true)
        }
        editor.apply()
    }

    fun count(): Int = words().size

    companion object {
        fun normalize(word: String): String = word.trim().lowercase()
        private fun key(word: String): String = normalize(word)
    }
}
