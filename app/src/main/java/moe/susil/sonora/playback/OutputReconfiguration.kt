package moe.susil.sonora.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Coalesces output changes on the player's application thread. */
internal class OutputReconfiguration(
    private val scope: CoroutineScope,
    private val isTransitioning: () -> Boolean,
    private val apply: (rebuild: Boolean) -> Unit,
) {
    private var job: Job? = null
    private var rebuildPending = false

    fun request(rebuild: Boolean = false) {
        // A route refresh must preserve an exclusive-sink change already queued.
        rebuildPending = rebuildPending || rebuild
        if (job?.isActive == true) return
        job = scope.launch {
            // A single device event can arrive through both Android and the USB driver.
            delay(50)
            while (isTransitioning()) delay(50)
            val rebuildRequested = rebuildPending
            rebuildPending = false
            job = null
            apply(rebuildRequested)
        }
    }
}
