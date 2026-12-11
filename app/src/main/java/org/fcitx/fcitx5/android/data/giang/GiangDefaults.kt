/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — thiết lập mặc định lần đầu chạy, không sửa engine Fcitx5/UniKey.
 *
 * Profile phải nằm trong FCITX_CONFIG_HOME = <extData>/config, tức cùng thư
 * mục mà native startupFcitx nhận làm extData. Không ghi đè profile/config
 * mà người dùng đã có.
 */
package org.fcitx.fcitx5.android.data.giang

import java.io.File
import java.io.FileOutputStream

object GiangDefaults {

    fun ensureProfile(extDataDir: File) {
        val configDir = File(extDataDir, "config").apply { mkdirs() }
        val profile = File(configDir, "profile")
        if (!profile.exists()) {
            writeAtomically(
                profile,
                """
                [Groups/0]
                Name=Giang Key
                Default Layout=us
                DefaultIM=unikey

                [Groups/0/Items/0]
                Name=keyboard-us
                Layout=

                [Groups/0/Items/1]
                Name=unikey
                Layout=

                [GroupOrder]
                0=Giang Key
                """.trimIndent() + "\n"
            )
        }

        val globalConfig = File(configDir, "config")
        if (!globalConfig.exists()) {
            writeAtomically(
                globalConfig,
                """
                [Behavior]
                ActiveByDefault=True
                """.trimIndent() + "\n"
            )
        }
    }

    private fun writeAtomically(target: File, content: String) {
        val temp = File(target.parentFile, target.name + ".tmp")
        FileOutputStream(temp).use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
            out.fd.sync()
        }
        if (!temp.renameTo(target)) {
            temp.delete()
            error("Không ghi được file cấu hình mặc định: ${target.name}")
        }
    }
}
