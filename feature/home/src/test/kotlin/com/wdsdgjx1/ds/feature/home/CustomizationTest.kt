package com.wdsdgjx1.ds.feature.home

import androidx.compose.ui.graphics.Color
import com.wdsdgjx1.ds.core.common.SettingsKeys
import com.wdsdgjx1.ds.core.designsystem.ColorPalette
import com.wdsdgjx1.ds.core.designsystem.HexColors
import com.wdsdgjx1.ds.core.designsystem.ThemePresets
import org.junit.Assert.assertEquals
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
    fun colorPalette_isSquareGridOfValidColors() {
        assertTrue(ColorPalette.colors.size >= 64)
        assertEquals(0, ColorPalette.colors.size % ColorPalette.COLUMNS)
        ColorPalette.colors.forEach { hex -> assertEquals(hex, HexColors.normalize(hex)) }
        assertEquals(ColorPalette.colors.size, ColorPalette.colors.distinct().size)
    }

    @Test
    fun albumPicker_pickIndex_handlesNegativeSeedAndEmptyAlbum() {
        assertEquals(-1, AlbumBackground.pickIndex(0, 7))
        assertTrue(AlbumBackground.pickIndex(5, -1) in 0..4)
        assertTrue(AlbumBackground.pickIndex(5, Int.MIN_VALUE) in 0..4)
        assertEquals(1, AlbumBackground.pickIndex(3, Int.MAX_VALUE))
    }

    @Test
    fun customRandomPhotos_encodeDecodeRoundTrip_andBlankHandling() {
        val list = listOf("content://media/picker/0/com.a/1", " content://media/picker/0/com.a/2 ", "content://media/picker/0/com.a/1")
        val text = AlbumBackground.joinPhotoUris(list)
        assertEquals("content://media/picker/0/com.a/1\ncontent://media/picker/0/com.a/2", text)
        assertEquals(listOf("content://media/picker/0/com.a/1", "content://media/picker/0/com.a/2"), AlbumBackground.parsePhotoUris(text))
        assertEquals(emptyList<String>(), AlbumBackground.parsePhotoUris(""))
        assertEquals(emptyList<String>(), AlbumBackground.parsePhotoUris("  \n \r\n "))
        assertEquals(emptyList<String>(), AlbumBackground.parsePhotoUris(AlbumBackground.joinPhotoUris(emptyList())))
    }

    @Test
    fun customRandomPhotos_cappedAndPickFromList() {
        val many = (1..(AlbumBackground.MAX_CUSTOM_PHOTOS + 10)).map { "content://media/picker/0/com.a/$it" }
        assertEquals(AlbumBackground.MAX_CUSTOM_PHOTOS, AlbumBackground.parsePhotoUris(AlbumBackground.joinPhotoUris(many)).size)
        val list = listOf("a", "b", "c")
        assertNull(AlbumBackground.pickFromList(emptyList(), 0))
        assertEquals("b", AlbumBackground.pickFromList(list, 1))
        assertTrue(AlbumBackground.pickFromList(list, Int.MIN_VALUE) in list)
    }

    @Test
    fun settingsKeys_includesNewKeys() {
        assertTrue(SettingsKeys.ALL.contains(SettingsKeys.CUSTOM_PRIMARY))
        assertTrue(SettingsKeys.ALL.contains(SettingsKeys.RANDOM_PHOTOS))
        assertTrue(SettingsKeys.ALL.contains(SettingsKeys.OVERLAY_ENABLED))
        assertEquals("custom_primary", SettingsKeys.CUSTOM_PRIMARY)
        assertEquals("random_photos", SettingsKeys.RANDOM_PHOTOS)
        assertEquals("overlay_enabled", SettingsKeys.OVERLAY_ENABLED)
    }
}
