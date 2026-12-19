package app.funput.funput.ime

import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.View
import android.view.WindowInsetsController

/**
 * Paints the system navigation area under the keyboard with the theme's bottom
 * background colour, so gesture/button navigation reads as part of the keyboard
 * instead of a separate black strip.
 */
internal fun InputMethodService.applyImeNavigationBarColor(color: Int) {
    val window = window?.window ?: return
    @Suppress("DEPRECATION")
    window.navigationBarColor = color
    window.decorView.setBackgroundColor(color)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isNavigationBarContrastEnforced = false
    }
    val lightNavigationBar = isLightNavigationBarColor(color)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        window.insetsController?.setSystemBarsAppearance(
            if (lightNavigationBar) {
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            } else {
                0
            },
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
        )
    } else {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (lightNavigationBar) {
            window.decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        } else {
            window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
        }
    }
}

/** Perceived luminance threshold for dark navigation icons on a light bar. */
internal fun isLightNavigationBarColor(color: Int): Boolean {
    val red = color shr 16 and 0xFF
    val green = color shr 8 and 0xFF
    val blue = color and 0xFF
    return (0.2126 * red + 0.7152 * green + 0.0722 * blue) > 160.0
}
