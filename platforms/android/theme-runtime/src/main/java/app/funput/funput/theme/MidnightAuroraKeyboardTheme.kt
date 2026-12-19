package app.funput.funput.theme

/**
 * Midnight Aurora preset (Giang, 2026-12-19, demo B): deep midnight violet ground,
 * aurora teal accent, violet-washed special keys, glass rounded plates. Toolbar,
 * panels and the mẫu B mic all read accent/label/surface from here, so they stay
 * in sync automatically.
 */
internal val MidnightAuroraKeyboardTheme = KeyboardTheme(
    backgroundStartColor = 0xFF141038.toInt(),
    backgroundEndColor = 0xFF070B24.toInt(),
    keyColor = 0x2EFFFFFF,
    specialKeyColor = 0x408B5CF6,
    keyBorderColor = 0x592DD4BF,
    keyShadowColor = 0x66000000,
    pressedKeyColor = 0x662DD4BF,
    pressedKeyBorderColor = 0xCC5EEAD4.toInt(),
    activatedKeyColor = 0x4D2DD4BF,
    activatedKeyBorderColor = 0x995EEAD4.toInt(),
    labelColor = 0xFFF0FDF9.toInt(),
    secondaryLabelColor = 0xFFA5B4FC.toInt(),
    accentColor = 0xFF2DD4BF.toInt(),
    keyCornerRadiusDp = 12f,
    keyBorderWidthDp = 1f,
    keyShadowOffsetDp = 1f,
    pressedKeyShadowOffsetDp = 0f,
    specialLabelColor = 0xFFEDE9FE.toInt(),
    accentKeyColor = 0xFF2DD4BF.toInt(),
    accentLabelColor = 0xFF04211C.toInt(),
    popupSurfaceColor = 0xFF1B1745.toInt(),
    suggestionHighlightColor = 0xFF5EEAD4.toInt(),
    pressedKeyScale = 1.04f,
    suggestionDividerColor = 0x332DD4BF,
    popupShadowColor = 0x66000000,
    keySurfaceStyle = KeyboardKeySurfaceStyle.LIQUID_GLASS,
)
