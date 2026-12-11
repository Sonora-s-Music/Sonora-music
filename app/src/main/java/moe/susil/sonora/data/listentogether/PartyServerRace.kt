package moe.susil.sonora.data.listentogether

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Races health checks only. A create request must go to a single room server. */
internal suspend fun firstHealthyPartyServer(
    probes: Map<String, suspend () -> ProbeResult>,
): Pair<String, ProbeResult>? = coroutineScope {
    val results = Channel<Pair<String, ProbeResult>>(probes.size)
    val jobs = probes.map { (server, probe) ->
        launch { results.send(server to probe()) }
    }
    try {
        repeat(probes.size) {
            val result = results.receive()
            if (result.second.isOnline) return@coroutineScope result
        }
        null
    } finally {
        jobs.forEach { it.cancel() }
    }
}
