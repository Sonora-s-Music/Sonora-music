package com.music.bitchord.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeGreetingTest {

    @Test
    fun `keeps full name when it fits comfortably`() {
        val resolved = resolveHomeGreetingName("  Susil   Kumar  ") { full ->
            full == "Susil Kumar"
        }
        assertEquals("Susil Kumar", resolved)
    }

    @Test
    fun `falls back to first name when full name is too long`() {
        val resolved = resolveHomeGreetingName("Susil Kumar") { false }
        assertEquals("Susil", resolved)
    }

    @Test
    fun `single word name stays unchanged without calling fit check`() {
        val resolved = resolveHomeGreetingName("Susil") {
            error("fit check is unnecessary for a single-word name")
        }
        assertEquals("Susil", resolved)
    }

    @Test
    fun `blank or null name returns null for natural fallback`() {
        assertNull(resolveHomeGreetingName(null) { true })
        assertNull(resolveHomeGreetingName("") { true })
        assertNull(resolveHomeGreetingName("   \t ") { true })
    }
}
