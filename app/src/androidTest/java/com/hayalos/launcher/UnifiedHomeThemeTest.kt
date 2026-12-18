package com.hayalos.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UnifiedHomeThemeTest {
    @Test fun nineSkinsShareCatalogGeometry() {
        assertEquals(9, Themes.size)
        assertEquals(9, Themes.map { it.id }.toSet().size)
        assertEquals(9, Themes.map { homePalette(it) }.toSet().size)
        assertEquals(1, Themes.count { it.light })
        for (theme in Themes) {
            assertEquals(10, homePalette(theme).size)
            assertEquals(Themes.first().corner, theme.corner)
            assertEquals(Themes.first().tile, theme.tile)
            assertEquals(Themes.first().dockStyle, theme.dockStyle)
            assertEquals(theme.id, tvThemeBackground(theme.id).id)
        }
        assertEquals(1, unifiedThemeIndex(9))
        assertEquals(8, unifiedThemeIndex(10))
        assertEquals(0, unifiedThemeIndex(11))
    }
    @Test fun shelfOrderPersistsAndResetsWithoutDuplicates() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sections = UnifiedHomeSections(context, "test_shelf_order")
        try {
            sections.reset()
            val original = sections.shelfOrder()
            sections.moveShelf("channels", -1)
            val reordered = UnifiedHomeSections(context, "test_shelf_order").shelfOrder()
            assertEquals(original.indexOf("channels") - 1, reordered.indexOf("channels"))
            assertEquals(original.toSet(), reordered.toSet())
            assertEquals(original.size, reordered.size)
            sections.reset()
            assertEquals(original, sections.shelfOrder())
        } finally { sections.reset() }
    }
    @Test fun visibilityPersistsIndependentlyAndCanBeRestored() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dark = UnifiedHomeSections(context, "test_unified_dark")
        val light = UnifiedHomeSections(context, "test_unified_light")
        try {
            dark.reset(); light.reset()
            assertTrue(dark.visible("poster"))
            dark.set("poster", false)
            assertFalse(UnifiedHomeSections(context, "test_unified_dark").visible("poster"))
            assertTrue(light.visible("poster"))
            assertFalse(dark.visible("radio"))
            dark.set("radio", true)
            assertTrue(dark.visible("radio"))
            dark.reset()
            assertTrue(dark.visible("poster"))
            assertFalse(dark.visible("radio"))
        } finally { dark.reset(); light.reset() }
    }
}
