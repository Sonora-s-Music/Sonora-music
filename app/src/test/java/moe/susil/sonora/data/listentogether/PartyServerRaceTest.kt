package moe.susil.sonora.data.listentogether

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyServerRaceTest {
    @Test
    fun `returns first healthy probe and cancels slower checks`() = runTest {
        var slowCancelled = false
        val winner = firstHealthyPartyServer(mapOf(
            "cold" to suspend {
                try {
                    awaitCancellation()
                } finally {
                    slowCancelled = true
                }
            },
            "offline" to suspend { ProbeResult(false) },
            "warm" to suspend { delay(10); ProbeResult(true, 10) },
        ))

        assertEquals("warm" to ProbeResult(true, 10), winner)
        assertTrue(slowCancelled)
    }

    @Test
    fun `returns no winner when every server is offline`() = runTest {
        assertNull(firstHealthyPartyServer(mapOf("offline" to suspend { ProbeResult(false) })))
    }
}
