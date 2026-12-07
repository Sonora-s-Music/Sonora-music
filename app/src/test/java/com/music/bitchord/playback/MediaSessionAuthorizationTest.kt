package com.music.bitchord.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSessionAuthorizationTest {

    @Test
    fun `own app and system media controllers are allowed`() {
        assertTrue(isControllerAllowed("moe.susil.sonora", "moe.susil.sonora", false, false, false))
        assertTrue(isControllerAllowed("com.android.systemui", "moe.susil.sonora", false, false, false))
        assertTrue(isControllerAllowed("com.google.android.projection.gearhead", "moe.susil.sonora", false, false, false))
    }

    @Test
    fun `automotive and trusted controllers keep working`() {
        assertTrue(isControllerAllowed("vendor.car", "moe.susil.sonora", false, true, false))
        assertTrue(isControllerAllowed("vendor.companion", "moe.susil.sonora", false, false, true))
        assertTrue(isControllerAllowed("vendor.trusted", "moe.susil.sonora", true, false, false))
    }

    @Test
    fun `an unknown third-party app is rejected`() {
        assertFalse(isControllerAllowed("com.example.malware", "moe.susil.sonora", false, false, false))
    }
}
