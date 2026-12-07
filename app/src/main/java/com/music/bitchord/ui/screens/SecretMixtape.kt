package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.innertube.StreamResolver
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.icons.SfIcons

internal data class SecretMixtapeTrack(
    val title: String,
    val videoId: String,
    val url: String,
    val note: String,
)

internal val SecretMixtapeTracks: List<SecretMixtapeTrack> = listOf(
    SecretMixtapeTrack(
        title = "Munbe Vaa",
        videoId = "_Z6wxp-WPjw",
        url = "https://music.youtube.com/watch?v=_Z6wxp-WPjw",
        note = "He has a soft spot. I have receipts. \uD83E\uDD2D",
    ),
    SecretMixtapeTrack(
        title = "Naan Un",
        videoId = "lkMHudxfO0M",
        url = "https://music.youtube.com/watch?v=lkMHudxfO0M",
        note = "He picked this one himself. I\u2019m choosing to read into it. \uD83D\uDE09",
    ),
)

internal data class SecretMixtapeState(
    val isOpen: Boolean = false,
    val activeTrackIndex: Int = 0,
    val nextTrackIndex: Int = 0,
) {
    val activeTrack: SecretMixtapeTrack
        get() = SecretMixtapeTracks[activeTrackIndex.mod(SecretMixtapeTracks.size)]
}

internal val SecretMixtapeStateSaver: Saver<SecretMixtapeState, Any> = listSaver(
    save = { listOf(it.isOpen, it.activeTrackIndex, it.nextTrackIndex) },
    restore = {
        SecretMixtapeState(
            isOpen = it[0] as Boolean,
            activeTrackIndex = it[1] as Int,
            nextTrackIndex = it[2] as Int,
        )
    },
)

internal fun openSecretMixtape(state: SecretMixtapeState): SecretMixtapeState {
    if (state.isOpen) return state
    val chosen = state.nextTrackIndex.mod(SecretMixtapeTracks.size)
    return SecretMixtapeState(
        isOpen = true,
        activeTrackIndex = chosen,
        nextTrackIndex = (chosen + 1).mod(SecretMixtapeTracks.size),
    )
}

internal fun closeSecretMixtape(state: SecretMixtapeState): SecretMixtapeState =
    state.copy(isOpen = false)

/**
 * Resolves the exact track metadata and verifies that a stream is playable
 * before touching Sonora's active playback queue.
 */
internal suspend fun resolveExactMixtapeSong(
    videoId: String,
    fetchSong: suspend (String) -> Song? = { id ->
        YtMusicRepository.trackLinks(id).getOrNull()
    },
    verifyStream: suspend (String) -> Boolean = { id ->
        runCatching { StreamResolver.resolve(id).isNotBlank() }.getOrDefault(false)
    },
): Song? {
    val song = fetchSong(videoId)?.takeIf { it.videoId == videoId } ?: return null
    return if (verifyStream(song.videoId)) song else null
}

@Composable
internal fun SecretMixtapeSheet(
    track: SecretMixtapeTrack,
    isLoading: Boolean,
    errorMessage: String?,
    onPlayFavourite: () -> Unit,
    onKeepSecret: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.secret_mixtape_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.secret_mixtape_intro),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            color = colors.onSurfaceVariant,
        )

        Spacer(Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SfIcons.MusicNote,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = track.note,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = errorMessage != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            errorMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = onPlayFavourite,
            enabled = !isLoading,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = colors.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = stringResource(R.string.secret_mixtape_play),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onKeepSecret,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = stringResource(R.string.secret_mixtape_keep),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
        }
    }
}
