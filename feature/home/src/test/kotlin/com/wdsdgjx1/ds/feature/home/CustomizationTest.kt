package com.wdsdgjx1.ds.feature.home

import androidx.compose.ui.graphics.Color
import com.wdsdgjx1.ds.core.common.SettingsKeys
import com.wdsdgjx1.ds.core.designsystem.HexColors
import com.wdsdgjx1.ds.core.designsystem.ThemePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationTest {

    @Test
    fun normalizeHex_acceptsShortAndLong_upperCases_andRejectsGarbage() {
        assertEquals("#FF00AA", HexColors.normalize(" #ff00aa "))
        assertEquals("#FF00AA", HexColors.normalize("ff00aa"))
        assertEquals("#80FF00AA", HexColors.normalize("#80ff00aa"))
        assertNull(HexColors.normalize(""))
        assertNull(HexColors.normalize("#12345"))
        assertNull(HexColors.normalize("#GGGGGG"))
        assertNull(HexColors.normalize("#1234567"))
    }

    @Test
    fun parseHex_givesArgbColor() {
        assertEquals(Color(0xFF3B6EF5), HexColors.parse("3b6ef5"))
        assertEquals(Color(0x803B6EF5), HexColors.parse("#803b6ef5"))
        assertNull(HexColors.parse("not-a-color"))
    }

    @Test
    fun withCustomPrimary_overridesPrimaryOnly_andFallsBackOnBlankOrInvalid() {
        val base = ThemePresets.default
        val custom = ThemePresets.withCustomPrimary(base, "#E03131")
        assertEquals(Color(0xFFE03131), custom.lightPrimary)
        assertEquals(base.lightSecondary, custom.lightSecondary)
        assertEquals(base.lightBackground, custom.lightBackground)
        assertEquals(base.darkBackground, custom.darkBackground)
        assertTrue(custom.darkPrimary != base.darkPrimary)

        assertEquals(base, ThemePresets.withCustomPrimary(base, ""))
        assertEquals(base, ThemePresets.withCustomPrimary(base, "#zzz"))
    }

    @Test
    fun palette_choices_areValidHex() {
        assertTrue(ThemePresets.customPrimaryChoices.isNotEmpty())
        ThemePresets.customPrimaryChoices.forEach { (hex, _) ->
            assertNotNull(hex, HexColors.normalize(hex))
        }
    }

    @Test
    fun albumPicker_pickIndex_handlesNegativeSeedAndEmptyAlbum() {
        assertEquals(-1, AlbumBackground.pickIndex(0, 7))
        assertTrue(AlbumBackground.pickIndex(5, -1) in 0..4)
        assertTrue(AlbumBackground.pickIndex(5, Int.MIN_VALUE) in 0..4)
        assertEquals(1, AlbumBackground.pickIndex(3, Int.MAX_VALUE))   // Int.MAX_VALUE % 3 == 1
    }

    @Test
    fun settingsKeys_includesCustomPrimary() {
        assertTrue(SettingsKeys.ALL.contains(SettingsKeys.CUSTOM_PRIMARY))
        assertEquals("custom_primary", SettingsKeys.CUSTOM_PRIMARY)
    }
}
