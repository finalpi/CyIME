package com.kingzcheung.xime.rime

import com.kingzcheung.xime.security.InstallIntegrity
import com.kingzcheung.xime.ui.keyboard.ForkT9Assist
import com.kingzcheung.xime.ui.keyboard.ForkT9Perf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForkT9OptimizationsTest {

    @Test
    fun t9StrokeFilterExcludesLeftRailAndRightActionColumn() {
        val w = 1000f
        val h = 600f
        // Center digit grid (keys 1-9) should accept stroke gestures.
        assertFalse(ForkT9Assist.shouldRejectStrokeOrigin(500f, 250f, w, h, isT9 = true))
        assertFalse(ForkT9Assist.shouldRejectStrokeOrigin(250f, 100f, w, h, isT9 = true))
        assertFalse(ForkT9Assist.shouldRejectStrokeOrigin(790f, 400f, w, h, isT9 = true))

        // Left pinyin/symbol rail rejected on T9.
        assertTrue(ForkT9Assist.shouldRejectStrokeOrigin(100f, 250f, w, h, isT9 = true))
        assertTrue(ForkT9Assist.shouldRejectStrokeOrigin(219f, 120f, w, h, isT9 = true))

        // Full right action column (delete / reset / 0-next / enter) rejected on T9.
        assertTrue(ForkT9Assist.shouldRejectStrokeOrigin(800f, 100f, w, h, isT9 = true))
        assertTrue(ForkT9Assist.shouldRejectStrokeOrigin(920f, 260f, w, h, isT9 = true))

        // Bottom row rejected on both T9 and non-T9.
        assertTrue(ForkT9Assist.shouldRejectStrokeOrigin(500f, 470f, w, h, isT9 = true))
        assertTrue(ForkT9Assist.shouldRejectStrokeOrigin(500f, 470f, w, h, isT9 = false))

        // Non-T9 preserves upstream behavior on left side and upper-right.
        assertFalse(ForkT9Assist.shouldRejectStrokeOrigin(100f, 250f, w, h, isT9 = false))
        assertFalse(ForkT9Assist.shouldRejectStrokeOrigin(900f, 100f, w, h, isT9 = false))
        assertTrue(ForkT9Assist.shouldRejectStrokeOrigin(900f, 350f, w, h, isT9 = false))
    }

    @Test
    fun railItemKeyDistinguishesCandidatesAndSymbols() {
        assertEquals("py:0:ni", ForkT9Perf.railItemKey(showCandidates = true, index = 0, item = "ni"))
        assertEquals("sym:0:，", ForkT9Perf.railItemKey(showCandidates = false, index = 0, item = "，"))
    }

    @Test
    fun wakeupBridgeNotifiesAndUnregistersCleanly() {
        var calls = 0
        val listener: () -> Unit = { calls += 1 }
        ForkT9Wakeup.register(listener)
        try {
            ForkT9Wakeup.notifyReady()
            assertEquals(1, calls)
        } finally {
            ForkT9Wakeup.unregister(listener)
        }
        ForkT9Wakeup.notifyReady()
        assertEquals(1, calls)
    }

    @Test
    fun installIntegrityTrustsForkSigningCertificate() {
        val forkCert = "d59136161c626b9c96fa52a66b9f0145e6b5e53fb325987ba8147eeebec032bb"
        assertEquals(InstallIntegrity.Result.OFFICIAL, InstallIntegrity.classify(listOf(forkCert), listOf(forkCert)))
        assertEquals(InstallIntegrity.Result.FOREIGN, InstallIntegrity.classify(listOf("f".repeat(64)), emptyList()))
    }
}
