package app.funput.funput.theme

/**
 * Midnight Aurora preset (Giang, 2026-12-19, demo B): deep midnight violet ground,
 * aurora violet accent and violet-washed special keys, glass rounded plates. Toolbar,
 * panels and the mẫu B mic all read accent/label/surface from here, so they stay
 * in sync automatically.
 */
internal val MidnightAuroraKeyboardTheme = KeyboardTheme(
    backgroundStartColor = 0xFF141038.toInt(),
    backgroundEndColor = 0xFF070B24.toInt(),
    keyColor = 0x24FFFFFF,
    specialKeyColor = 0x388B5CF6,
    keyBorderColor = 0x40A78BFA,
    keyShadowColor = 0x66000000,
    pressedKeyColor = 0x4D8B5CF6,
    pressedKeyBorderColor = 0xCCC4B5FD.toInt(),
    activatedKeyColor = 0x388B5CF6,
    activatedKeyBorderColor = 0x99C4B5FD.toInt(),
    labelColor = 0xFFF0FDF9.toInt(),
    secondaryLabelColor = 0xFFC4B5FD.toInt(),
    accentColor = 0xFFA78BFA.toInt(),
    keyCornerRadiusDp = 12f,
    keyBorderWidthDp = 1f,
    keyShadowOffsetDp = 1f,
    pressedKeyShadowOffsetDp = 0f,
    specialLabelColor = 0xFFEDE9FE.toInt(),
    accentKeyColor = 0xFFA78BFA.toInt(),
    accentLabelColor = 0xFF1E1040.toInt(),
    popupSurfaceColor = 0xFF1B1745.toInt(),
    suggestionHighlightColor = 0xFFC4B5FD.toInt(),
    pressedKeyScale = 1.04f,
    suggestionDividerColor = 0x33A78BFA,
    popupShadowColor = 0x66000000,
    keySurfaceStyle = KeyboardKeySurfaceStyle.LIQUID_GLASS,
)
