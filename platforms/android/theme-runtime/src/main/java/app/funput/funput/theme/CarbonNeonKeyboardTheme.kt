package app.funput.funput.theme

/**
 * Carbon Neon preset (Giang, 2026-12-19, demo C): near-black carbon ground, neon
 * mint accent, sharper glass plates. Toolbar, panels and the mẫu B mic all read
 * accent/label/surface from here, so they stay in sync automatically.
 */
internal val CarbonNeonKeyboardTheme = KeyboardTheme(
    backgroundStartColor = 0xFF1A1C20.toInt(),
    backgroundEndColor = 0xFF0A0A0B.toInt(),
    keyColor = 0x24FFFFFF,
    specialKeyColor = 0x3334F5A5,
    keyBorderColor = 0x4D34F5A5,
    keyShadowColor = 0x66000000,
    pressedKeyColor = 0x5934F5A5,
    pressedKeyBorderColor = 0xCC7CFFC4.toInt(),
    activatedKeyColor = 0x4034F5A5,
    activatedKeyBorderColor = 0x997CFFC4.toInt(),
    labelColor = 0xFFF4FFF8.toInt(),
    secondaryLabelColor = 0xFF9CA3AF.toInt(),
    accentColor = 0xFF34F5A5.toInt(),
    keyCornerRadiusDp = 8f,
    keyBorderWidthDp = 1f,
    keyShadowOffsetDp = 1f,
    pressedKeyShadowOffsetDp = 0f,
    specialLabelColor = 0xFFD1FAE5.toInt(),
    accentKeyColor = 0xFF34F5A5.toInt(),
    accentLabelColor = 0xFF052E1B.toInt(),
    popupSurfaceColor = 0xFF1C1E22.toInt(),
    suggestionHighlightColor = 0xFF7CFFC4.toInt(),
    pressedKeyScale = 1.04f,
    suggestionDividerColor = 0x3334F5A5,
    popupShadowColor = 0x66000000,
    keySurfaceStyle = KeyboardKeySurfaceStyle.LIQUID_GLASS,
)
