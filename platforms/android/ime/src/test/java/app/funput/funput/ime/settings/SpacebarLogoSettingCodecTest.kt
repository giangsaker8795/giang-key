package app.funput.funput.ime.settings

import app.funput.funput.keyboard.model.SpacebarLogo
import org.junit.Assert.assertEquals
import org.junit.Test

class SpacebarLogoSettingCodecTest {
    @Test
    fun everyLogoRoundTrips() {
        SpacebarLogo.entries.forEach { logo ->
            assertEquals(logo, SpacebarLogoSettingCodec.decode(SpacebarLogoSettingCodec.encode(logo)))
        }
    }

    @Test
    fun absentValueDefaultsToTheGMark() {
        assertEquals(SpacebarLogo.G, SpacebarLogoSettingCodec.decode(null))
        assertEquals(SpacebarLogo.G, SpacebarLogoSettings.DefaultLogo)
    }

    @Test
    fun customTextRoundTripsSanitized() {
        assertEquals(
            "Giang Pro VN",
            SpacebarLogoSettingCodec.decodeCustomText(
                SpacebarLogoSettingCodec.encodeCustomText("  Giang\nPro   VN  "),
            ),
        )
        assertEquals("", SpacebarLogoSettingCodec.decodeCustomText(null))
    }

    @Test
    fun unknownValueDefaultsToTheGMark() {
        assertEquals(SpacebarLogo.G, SpacebarLogoSettingCodec.decode("giang-pro-vn"))
        assertEquals(SpacebarLogo.G, SpacebarLogoSettingCodec.decode(""))
    }
}
