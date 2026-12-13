package org.fcitx.fcitx5.android.data.giang

import android.content.Context
import org.json.JSONObject

object GiangLocalBackup {
    fun exportJson(context: Context): String {
        val root = org.json.JSONObject()
        root.put("format", "giang-key-local-json-v1")
        val personal = org.json.JSONObject()
        GiangPersonalDictionary(context).snapshot().keys.sorted().forEach { personal.put(it, true) }
        root.put("personalWords", personal)
        val learned = org.json.JSONObject()
        GiangNextWordLearner(context).snapshot().forEach { (k, v) -> if (v > 0) learned.put(k, v) }
        root.put("nextWordCounts", learned)
        return root.toString(2)
    }

    fun importJson(context: Context, text: String): Boolean {
        return try {
            val root = JSONObject(text)
            if (root.optString("format") != "giang-key-local-json-v1") return false
            val personal = root.optJSONObject("personalWords") ?: JSONObject()
            val personalMap = mutableMapOf<String, Boolean>()
            personal.keys().forEach { personalMap[it] = true }
            GiangPersonalDictionary(context).restore(personalMap)
            val learned = root.optJSONObject("nextWordCounts") ?: JSONObject()
            val learnedMap = mutableMapOf<String, Int>()
            learned.keys().forEach { learnedMap[it] = learned.optInt(it, 0) }
            GiangNextWordLearner(context).restore(learnedMap)
            true
        } catch (_: Exception) {
            false
        }
    }
}
