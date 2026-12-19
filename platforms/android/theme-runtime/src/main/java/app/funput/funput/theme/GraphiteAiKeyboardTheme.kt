package app.funput.funput.theme

/**
 * Graphite AI preset chosen by Giang 2026-12-19: graphite blue-grey ground, glass
 * rounded keys with a faint cyan edge, brighter hologram special keys. Visual tokens
 * only; rows, weights and touch targets are unchanged.
 */
internal val GraphiteAiKeyboardTheme = KeyboardTheme(
    backgroundStartColor = 0xFF232B33.toInt(),
    backgroundEndColor = 0xFF141A20.toInt(),
    keyColor = 0x2EFFFFFF,
    specialKeyColor = 0x4038BDF8,
    keyBorderColor = 0x5938BDF8,
    keyShadowColor = 0x66000000,
    pressedKeyColor = 0x6638BDF8,
    pressedKeyBorderColor = 0xCC7DD3FC.toInt(),
    activatedKeyColor = 0x4D38BDF8,
    activatedKeyBorderColor = 0x997DD3FC.toInt(),
    labelColor = 0xFFF2F7FA.toInt(),
    secondaryLabelColor = 0xFF9FB3C0.toInt(),
    accentColor = 0xFF38BDF8.toInt(),
    keyCornerRadiusDp = 10f,
    keyBorderWidthDp = 1f,
    keyShadowOffsetDp = 1f,
    pressedKeyShadowOffsetDp = 0f,
    specialLabelColor = 0xFFE0F2FE.toInt(),
    accentKeyColor = 0xFF38BDF8.toInt(),
    accentLabelColor = 0xFF082F49.toInt(),
    popupSurfaceColor = 0xFF26313B.toInt(),
    suggestionHighlightColor = 0xFF7DD3FC.toInt(),
    pressedKeyScale = 1.04f,
    suggestionDividerColor = 0x3338BDF8,
    popupShadowColor = 0x66000000,
    keySurfaceStyle = KeyboardKeySurfaceStyle.LIQUID_GLASS,
)
