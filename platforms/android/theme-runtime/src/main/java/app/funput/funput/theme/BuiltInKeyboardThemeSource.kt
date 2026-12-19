package app.funput.funput.theme

/** Themes shipped with the application and always available offline. */
object BuiltInKeyboardThemeSource : InstalledThemeSource {
    private const val FunputAuthor = "Funput"

    override fun loadThemes(): List<KeyboardThemeDescriptor> = listOf(
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.GraphiteAi,
            version = 1,
            name = "Graphite Glass Pro",
            author = "Giang.Pro.VN",
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.GraphiteAi,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.MidnightAurora,
            version = 1,
            name = "Midnight Aurora",
            author = "Giang.Pro.VN",
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.MidnightAurora,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.CarbonNeon,
            version = 1,
            name = "Carbon Neon",
            author = "Giang.Pro.VN",
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.CarbonNeon,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.LiquidGlass,
            version = 1,
            name = "Liquid Glass",
            author = FunputAuthor,
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.LiquidGlass,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.Dark,
            version = 2,
            name = "Ink",
            author = FunputAuthor,
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.Ink,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.Light,
            version = 2,
            name = "Paper",
            author = FunputAuthor,
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.Paper,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.GlassDark,
            version = 1,
            name = "Glass Dark",
            author = FunputAuthor,
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.GlassDark,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.GlassLight,
            version = 1,
            name = "Glass Light",
            author = FunputAuthor,
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.GlassLight,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.Slate,
            version = 1,
            name = "Slate",
            author = FunputAuthor,
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.Slate,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.Blossom,
            version = 1,
            name = "Blossom",
            author = FunputAuthor,
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.Blossom,
        ),
        KeyboardThemeDescriptor(
            id = KeyboardThemeId.Orchid,
            version = 1,
            name = "Orchid",
            author = FunputAuthor,
            origin = KeyboardThemeOrigin.BUILT_IN,
            theme = KeyboardThemes.Orchid,
        ),
    )
}
