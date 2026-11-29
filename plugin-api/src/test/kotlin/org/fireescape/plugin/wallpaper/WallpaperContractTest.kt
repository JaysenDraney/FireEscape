package org.fireescape.plugin.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M1.4 L1: provider response parsing rules. */
class WallpaperContractTest {

    private fun media(id: String, kind: String, duration: Int = 0) =
        WallpaperMedia(id, kind, "Title $id", "FireEscape", duration)

    private fun expectRejection(fragment: String, items: List<WallpaperMedia>) {
        try {
            WallpaperContract.validateMedia(items)
            fail("expected rejection: $fragment")
        } catch (e: IllegalArgumentException) {
            assertTrue("message '${e.message}' should mention '$fragment'", e.message!!.contains(fragment))
        }
    }

    @Test
    fun validStillAndVideoPass() {
        val items = listOf(media("s", "still"), media("v", "video", 2))
        assertEquals(items, WallpaperContract.validateMedia(items))
    }

    @Test
    fun unknownKindIsRejected() {
        expectRejection("still or video", listOf(media("x", "script")))
    }

    @Test
    fun duplicateIdsAreRejected() {
        expectRejection("duplicate media id", listOf(media("a", "still"), media("a", "still")))
    }

    @Test
    fun blankIdIsRejected() {
        expectRejection("id is blank", listOf(media(" ", "still")))
    }

    @Test
    fun videoWithoutDurationIsRejected() {
        expectRejection("duration must be positive", listOf(media("v", "video", 0)))
    }

    @Test
    fun emptyListIsStructurallyValid() {
        assertEquals(emptyList<WallpaperMedia>(), WallpaperContract.validateMedia(emptyList()))
    }
}
