package org.fcitx.fcitx5.android.input.voice

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Xin quyền ghi âm qua một Activity trong suốt của chính ứng dụng.
 * InputMethodService không phải Activity nên không tự gọi requestPermissions được;
 * mọi callback đều quay lại qua activity này rồi đóng luôn, không mở màn hình nào.
 */
class GiangMicPermissionActivity : Activity() {
    companion object {
        const val EXTRA_GRANTED = "giang_mic_granted"
        var pendingCallback: ((Boolean) -> Unit)? = null

        fun request(from: android.content.Context, callback: (Boolean) -> Unit) {
            pendingCallback = callback
            val intent = Intent(from, GiangMicPermissionActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            from.startActivity(intent)
        }

        fun deliver(granted: Boolean) {
            val callback = pendingCallback
            pendingCallback = null
            callback?.invoke(granted)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            deliver(true)
            finish()
            return
        }
        ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.RECORD_AUDIO), 4101)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = requestCode == 4101 && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        deliver(granted)
        finish()
    }
}
