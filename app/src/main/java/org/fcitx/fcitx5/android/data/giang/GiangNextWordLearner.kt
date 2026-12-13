/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — lưu trữ thói quen gợi ý trên máy.
 * Chỉ lưu số lần người dùng tự chọn cặp từ ngay trong SharedPreferences của app.
 * Không gửi dữ liệu này ra ngoài và có nút xóa riêng trong thiết lập.
 */
package org.fcitx.fcitx5.android.data.giang

import android.content.Context

class GiangNextWordLearner(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("giang_next_word_learned", Context.MODE_PRIVATE)

    fun count(previous: String, next: String): Int =
        prefs.getInt(key(previous, next), 0)

    fun learn(previous: String, next: String) {
        val normalizedPrev = normalize(previous)
        val normalizedNext = normalize(next)
        if (normalizedPrev.isEmpty() || normalizedNext.isEmpty()) return
        val k = key(normalizedPrev, normalizedNext)
        prefs.edit().putInt(k, (prefs.getInt(k, 0) + 1).coerceAtMost(MAX_COUNT)).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun snapshot(): Map<String, Int> =
        prefs.all.mapValues { (_, value) -> (value as? Int) ?: ((value as? Number)?.toInt() ?: 0) }

    fun restore(values: Map<String, Int>) {
        val editor = prefs.edit().clear()
        values.forEach { (rawKey, count) ->
            val parts = rawKey.split('\u0001')
            if (parts.size == 2) {
                val prev = normalize(parts[0]); val next = normalize(parts[1])
                if (prev.isNotEmpty() && next.isNotEmpty()) {
                    editor.putInt(key(prev, next), count.coerceIn(0, MAX_COUNT))
                }
            }
        }
        editor.apply()
    }

    companion object {
        private const val MAX_COUNT = 99

        private fun key(previous: String, next: String): String =
            "${normalize(previous)}\u0001${normalize(next)}"

        fun normalize(word: String): String = word.trim().lowercase()
    }
}
