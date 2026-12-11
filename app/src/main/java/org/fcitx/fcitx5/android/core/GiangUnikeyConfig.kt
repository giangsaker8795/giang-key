/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — thao tác cấu hình UniKey qua RawConfig gốc của Fcitx5.
 */
package org.fcitx.fcitx5.android.core

suspend fun FcitxAPI.readUnikeyInputMethod(): String? {
    val cfg = getAddonConfig("unikey").findByName("cfg") ?: return null
    return cfg.findByName("InputMethod")?.value
}

suspend fun FcitxAPI.updateUnikey(inputMethod: String? = null, macro: Boolean? = null) {
    require(inputMethod == null || inputMethod in setOf("Telex", "VNI", "VIQR"))
    val cfg = getAddonConfig("unikey").findByName("cfg")
        ?: error("Không tải được cấu hình UniKey")
    inputMethod?.let { cfg.getOrCreate("InputMethod").value = it }
    cfg.getOrCreate("OutputCharset").value = "Unicode"
    macro?.let { cfg.getOrCreate("Macro").value = if (it) "True" else "False" }
    setAddonConfig("unikey", cfg)
}

suspend fun FcitxAPI.reloadUniKeyMacro() = setAddonSubConfig("unikey", "macro")
