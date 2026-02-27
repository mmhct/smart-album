// app/src/test/java/com/example/pa/TransitionTypeTest.kt
package com.example.pa.memory

import com.example.pa.ui.memory.TransitionType
import org.junit.Assert.*
import org.junit.Test

class TransitionTypeTest {

    @Test
    fun testFADETransitionType() {
        assertEquals("fade", TransitionType.FADE.ffmpegFilterName)
    }

    @Test
    fun testSLIDE_LEFTTransitionType() {
        assertEquals("slideleft", TransitionType.SLIDE_LEFT.ffmpegFilterName)
    }

    @Test
    fun testSLIDE_RIGHTTransitionType() {
        assertEquals("slideright", TransitionType.SLIDE_RIGHT.ffmpegFilterName)
    }

    @Test
    fun testSLIDE_UPTransitionType() {
        assertEquals("slideup", TransitionType.SLIDE_UP.ffmpegFilterName)
    }

    @Test
    fun testSLIDE_DOWNTransitionType() {
        assertEquals("slidedown", TransitionType.SLIDE_DOWN.ffmpegFilterName)
    }

    @Test
    fun testWIPE_LEFTTransitionType() {
        assertEquals("wipeleft", TransitionType.WIPE_LEFT.ffmpegFilterName)
    }

    @Test
    fun testWIPE_RIGHTTransitionType() {
        assertEquals("wiperight", TransitionType.WIPE_RIGHT.ffmpegFilterName)
    }

    @Test
    fun testDistanceTransitionType() {
        assertEquals("distance", TransitionType.Distance.ffmpegFilterName)
    }

    @Test
    fun testDISSOLVETransitionType() {
        assertEquals("dissolve", TransitionType.DISSOLVE.ffmpegFilterName)
    }

    @Test
    fun testPIXELIZETTransitionType() {
        assertEquals("pixelize", TransitionType.PIXELIZE.ffmpegFilterName)
    }

    // 确保所有枚举值都被覆盖
    @Test
    fun testAllTransitionTypesMappedCorrectly() {
        for (type in TransitionType.values()) {
            assertNotNull(type.ffmpegFilterName)
            assertFalse(type.ffmpegFilterName.isEmpty())
        }
    }
}
