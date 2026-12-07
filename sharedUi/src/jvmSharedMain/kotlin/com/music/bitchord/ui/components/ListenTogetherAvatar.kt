package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.artworkAt

@Composable
fun ListenTogetherAvatar(url: String, size: Dp, modifier: Modifier = Modifier) {
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    val requestSize = when {
        pixels <= 128 -> 128
        pixels <= 256 -> 256
        else -> 512
    }
    val preferredUrl = remember(url, requestSize) { url.artworkAt(requestSize) ?: url }
    var useOriginal by remember(url, preferredUrl) { mutableStateOf(false) }
    AsyncImage(
        model = if (useOriginal) url else preferredUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.size(size).clip(CircleShape),
        onError = { if (preferredUrl != url) useOriginal = true },
    )
}
