package moe.susil.sonora.ui.replay

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.susil.sonora.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaylistShareSheet(data: PlaylistPosterData, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val urls = data.artUrls
    var artwork by remember(urls) { mutableStateOf<Map<String, Bitmap?>?>(null) }
    LaunchedEffect(urls, context) {
        artwork = urls.associateWith { url -> async { loadBitmap(context, url) } }
            .mapValues { (_, pending) -> pending.await() }
    }
    // The track total may arrive after the cover. Redraw text without reloading artwork.
    var poster by remember(data, artwork) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(data, artwork) { mutableStateOf(false) }
    var saved by remember(data) { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    LaunchedEffect(data, artwork, context) {
        val images = artwork ?: return@LaunchedEffect
        try {
            poster = withContext(Dispatchers.Default) { drawPlaylistPoster(context, data, images) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.playlist_share_image), style = MaterialTheme.typography.titleLarge)
            val count = playlistTrackLabel(context, data)
            Box(
                modifier = Modifier.widthIn(max = 288.dp).fillMaxWidth()
                    .aspectRatio(PLAYLIST_POSTER_RATIO)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                val preview = poster
                when {
                    preview != null -> Image(
                        bitmap = remember(preview) { preview.asImageBitmap() },
                        contentDescription = stringResource(R.string.playlist_share_preview, data.title, count),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    failed -> Text(stringResource(R.string.couldnt_draw_picture))
                    else -> CircularProgressIndicator()
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShareAction(
                    label = stringResource(if (saved) R.string.saved else R.string.save),
                    icon = Icons.Rounded.Download,
                    accent = false,
                    enabled = poster != null && !exporting && !saved,
                    modifier = Modifier.weight(1f),
                ) {
                    val image = poster ?: return@ShareAction
                    if (exporting) return@ShareAction
                    exporting = true
                    scope.launch {
                        try {
                            saved = saveToGallery(context, image, data.title, prefix = "sonora-playlist")
                            if (!saved) Toast.makeText(context, R.string.playlist_export_failed, Toast.LENGTH_SHORT).show()
                        } finally {
                            exporting = false
                        }
                    }
                }
                ShareAction(
                    label = stringResource(R.string.share),
                    icon = Icons.Rounded.IosShare,
                    accent = true,
                    enabled = poster != null && !exporting,
                    modifier = Modifier.weight(1f),
                ) {
                    val image = poster ?: return@ShareAction
                    if (exporting) return@ShareAction
                    exporting = true
                    scope.launch {
                        try {
                            val uri = cacheForSharing(context, image, fileName = "sonora-playlist.png")
                            if (uri == null) {
                                Toast.makeText(context, R.string.playlist_export_failed, Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            context.startActivity(Intent.createChooser(sendIntent(uri), data.title))
                            sheetState.hide()
                            onDismiss()
                        } finally {
                            exporting = false
                        }
                    }
                }
            }
        }
    }
}
