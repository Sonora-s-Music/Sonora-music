package moe.susil.sonora.playback

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OutputReconfigurationTest {
    @Test
    fun refreshDoesNotReplacePendingRebuildDuringCrossfade() = runTest {
        var transitioning = true
        val applied = mutableListOf<Boolean>()
        val reconfiguration = OutputReconfiguration(this, { transitioning }) { applied.add(it) }

        reconfiguration.request(rebuild = true)
        advanceTimeBy(100)
        runCurrent()
        reconfiguration.request()
        reconfiguration.request(rebuild = true)
        assertEquals(emptyList<Boolean>(), applied)

        transitioning = false
        advanceUntilIdle()
        assertEquals(listOf(true), applied)

        reconfiguration.request()
        reconfiguration.request()
        advanceUntilIdle()
        assertEquals(listOf(true, false), applied)
    }
}
