package com.music.bitchord.playback

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow

internal data class MissingDownloadChoice(
    val song: Song,
    val stream: () -> Unit,
    val pause: () -> Unit,
) {
    companion object {
        val pending = MutableStateFlow<MissingDownloadChoice?>(null)

        fun resolve(choice: MissingDownloadChoice, action: () -> Unit) {
            if (pending.compareAndSet(choice, null)) action()
        }
    }
}
