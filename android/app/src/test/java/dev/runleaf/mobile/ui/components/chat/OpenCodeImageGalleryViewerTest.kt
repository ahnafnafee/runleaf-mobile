package dev.runleaf.mobile.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RunleafImageGalleryViewerTest {
    private val two = listOf(RunleafGalleryImage(id = "a"), RunleafGalleryImage(id = "b"))

    @Test
    fun pageKeyIsTheImageIdInRange() {
        assertEquals("a", openCodeGalleryPageKey(two, 0))
        assertEquals("b", openCodeGalleryPageKey(two, 1))
    }

    @Test
    fun pageKeyPastTheEndOfAShrunkListDoesNotThrow() {
        // The viewer was on page 1 of 2 when the list shrank to one image (#1149).
        val shrunk = two.take(1)
        assertEquals(1, openCodeGalleryPageKey(shrunk, 1))
    }

    @Test
    fun indexFallbackKeyNeverCollidesWithAnImageId() {
        val numericIds = listOf(RunleafGalleryImage(id = "1"))
        assertNotEquals(openCodeGalleryPageKey(numericIds, 0), openCodeGalleryPageKey(numericIds, 1))
    }

    @Test
    fun pageKeysStayUniqueWhenImageIdsRepeat() {
        // Crashlytics: `Key "call_0_…:image:0" was already used` from the viewer's pager.
        val repeated =
            listOf(
                RunleafGalleryImage(id = "call_0_x:image:0"),
                RunleafGalleryImage(id = "call_0_x:image:1"),
                RunleafGalleryImage(id = "call_0_x:image:0"),
                RunleafGalleryImage(id = "call_0_x:image:0"),
            )

        val keys = repeated.indices.map { openCodeGalleryPageKey(repeated, it) }

        assertEquals(keys.size, keys.toSet().size)
        assertEquals("call_0_x:image:0", keys[0])
        assertEquals(keys, repeated.indices.map { openCodeGalleryPageKey(repeated, it) })
    }
}
