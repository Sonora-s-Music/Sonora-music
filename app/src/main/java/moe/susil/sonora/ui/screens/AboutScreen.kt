package moe.susil.sonora.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import moe.susil.sonora.BuildConfig
import moe.susil.sonora.R
import moe.susil.sonora.data.AppUpdateChecker
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.icons.SfIcons
import moe.susil.sonora.ui.theme.AccentRed

private const val LICENSE_URL = "https://github.com/susil0311/Sonora-music/blob/main/LICENSE"
private const val TELEGRAM_URL = "https://t.me/mikey3op"
private const val INSTAGRAM_URL = "https://www.instagram.com/susil.archive_"
private const val CURIOUS_AVATAR_TAPS = 3

private enum class UpdateCheckStatus { IDLE, CHECKING, UP_TO_DATE, ERROR }

@Composable
fun AboutScreen(
    contentPadding: PaddingValues,
    onOpenSupport: () -> Unit,
    onShowUpdateDialog: () -> Unit,
    onOpenMixtape: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val haptics = rememberHaptics()
    var showDeveloper by rememberSaveable { mutableStateOf(false) }

    AboutPage(contentPadding, modifier) {
        AboutHero()

        SettingsGroup(topSpacing = 14.dp) {
            AboutUpdateRow(onShowUpdateDialog)
        }

        SettingsGroup(header = stringResource(R.string.about_developer_header)) {
            SettingsRow(
                title = stringResource(R.string.about_developer_name),
                subtitle = stringResource(R.string.about_developer_role),
                titleMaxLines = Int.MAX_VALUE,
                iconContent = { DeveloperAvatar(size = 40.dp) },
                onClick = {
                    haptics.play(Haptic.Tap)
                    showDeveloper = true
                },
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = GROUP_INSET).padding(top = 8.dp),
            shape = GroupShape,
            color = colors.surfaceVariant,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            SettingsRow(
                iconContent = {
                    Image(
                        painter = painterResource(R.drawable.support_developer_sticker),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        contentScale = ContentScale.Fit,
                    )
                },
                title = stringResource(R.string.about_feed_developer),
                subtitle = stringResource(R.string.about_feed_developer_subtitle),
                titleMaxLines = Int.MAX_VALUE,
                modifier = Modifier.background(
                    Brush.horizontalGradient(listOf(AccentRed.copy(alpha = 0.10f), colors.surfaceVariant)),
                ),
                onClick = {
                    haptics.play(Haptic.Tap)
                    onOpenSupport()
                },
            )
        }

        SettingsGroup(header = stringResource(R.string.about_credits_header)) {
            SettingsRow(
                icon = SfIcons.Info,
                title = stringResource(R.string.about_license_title),
                subtitle = stringResource(R.string.about_license_subtitle),
                titleMaxLines = Int.MAX_VALUE,
                onClick = {
                    haptics.play(Haptic.Tap)
                    runCatching { uriHandler.openUri(LICENSE_URL) }
                },
            )
            RowDivider()
            AboutLibraries()
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = GROUP_INSET, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            MiniEqualizer(animate = false, bars = 3)
            Text(
                text = stringResource(R.string.about_made_with_love),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }

    if (showDeveloper) {
        DeveloperProfileSheet(
            onDismiss = { showDeveloper = false },
            onRevealMixtape = {
                showDeveloper = false
                onOpenMixtape()
            },
        )
    }
}

@Composable
private fun AboutHero() {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = GROUP_INSET),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().background(
                Brush.verticalGradient(listOf(AccentRed.copy(alpha = 0.10f), colors.surface)),
            ).padding(16.dp),
        ) {
            val stacked = maxWidth < 272.dp || LocalDensity.current.fontScale > 1.3f
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (stacked) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AboutLogo()
                        AboutIdentity(centered = true)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AboutLogo()
                        AboutIdentity(modifier = Modifier.weight(1f))
                    }
                }

                HorizontalDivider(color = colors.outlineVariant)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        6.dp,
                        if (stacked) Alignment.CenterHorizontally else Alignment.Start,
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FeatureChip(SfIcons.GraphicEq, stringResource(R.string.about_chip_lossless))
                    FeatureChip(SfIcons.Notes, stringResource(R.string.about_chip_lyrics))
                    FeatureChip(SfIcons.Groups, stringResource(R.string.about_chip_together))
                    FeatureChip(SfIcons.AutoAwesome, stringResource(R.string.about_chip_automix))
                }
            }
        }
    }
}

@Composable
private fun AboutLogo() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.size(88.dp).clip(CircleShape)
            .background(colors.surfaceVariant).sonoraGlow(alpha = 0.28f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            for (ring in 0..3) {
                drawCircle(
                    color = colors.onSurfaceVariant.copy(alpha = 0.15f),
                    radius = size.minDimension * (0.28f + ring * 0.062f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
        Image(
            painter = painterResource(R.drawable.ic_sonora_logo),
            contentDescription = null,
            modifier = Modifier.size(62.dp),
        )
    }
}

@Composable
private fun AboutIdentity(modifier: Modifier = Modifier, centered: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val reduceMotion = rememberMixtapeReduceMotion()
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            textAlign = textAlign,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.about_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = textAlign,
        )
        Row(
            modifier = Modifier.padding(top = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            MiniEqualizer(color = AccentRed, animate = !reduceMotion, bars = 3)
            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, label: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
        }
    }
}

@Composable
private fun AboutUpdateRow(onShowUpdateDialog: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val availableUpdate by AppUpdateChecker.available.collectAsStateWithLifecycle()
    val downloadState by AppUpdateChecker.download.collectAsStateWithLifecycle()
    var updateStatus by remember { mutableStateOf(UpdateCheckStatus.IDLE) }

    val update = availableUpdate
    val downloading = downloadState as? AppUpdateChecker.DownloadState.Downloading
    val failure = downloadState as? AppUpdateChecker.DownloadState.Failed
    val isReady = downloadState is AppUpdateChecker.DownloadState.Ready && update != null
    val isChecking = updateStatus == UpdateCheckStatus.CHECKING
    val isError = failure != null || (update == null && updateStatus == UpdateCheckStatus.ERROR)
    val isUpToDate = update == null && updateStatus == UpdateCheckStatus.UP_TO_DATE
    val progress = downloading?.fraction?.coerceIn(0f, 1f)
    val percent = progress?.let { (it * 100).toInt() } ?: 0

    val subtitle = when {
        isChecking -> stringResource(R.string.about_in_app_update_checking)
        downloading != null && percent > 0 ->
            stringResource(R.string.about_in_app_update_downloading_progress, percent)
        downloading != null -> stringResource(R.string.about_in_app_update_downloading)
        isReady -> stringResource(R.string.about_in_app_update_ready, update.version)
        failure != null -> failure.message
        update != null -> stringResource(R.string.about_in_app_update_available, update.version)
        isError -> stringResource(R.string.about_in_app_update_error)
        isUpToDate -> stringResource(R.string.about_in_app_update_latest, BuildConfig.VERSION_NAME)
        else -> stringResource(R.string.about_in_app_update_subtitle)
    }

    SettingsRow(
        icon = when {
            isError -> Icons.Rounded.ErrorOutline
            isReady -> Icons.Rounded.DownloadDone
            isUpToDate -> Icons.Rounded.CheckCircle
            else -> Icons.Rounded.SystemUpdate
        },
        title = stringResource(R.string.about_in_app_update),
        subtitleContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) colors.error else colors.onSurfaceVariant,
                modifier = if (downloading == null) {
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                } else {
                    Modifier
                },
            )
        },
        titleMaxLines = Int.MAX_VALUE,
        onClick = if (isChecking) {
            null
        } else {
            {
                haptics.play(Haptic.Tap)
                if (update != null) {
                    onShowUpdateDialog()
                } else if (updateStatus != UpdateCheckStatus.CHECKING) {
                    updateStatus = UpdateCheckStatus.CHECKING
                    scope.launch {
                        val result = AppUpdateChecker.check()
                        updateStatus = when {
                            AppUpdateChecker.available.value != null -> {
                                onShowUpdateDialog()
                                UpdateCheckStatus.IDLE
                            }
                            result.isFailure -> UpdateCheckStatus.ERROR
                            else -> UpdateCheckStatus.UP_TO_DATE
                        }
                    }
                }
            }
        },
        trailing = if (isChecking || downloading != null) {
            {
                if (progress != null && progress > 0f) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
        } else {
            null
        },
    )
}

@Composable
private fun AboutLibraries() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val reduceMotion = rememberMixtapeReduceMotion()
    val haptics = rememberHaptics()
    val expansionState = stringResource(
        if (expanded) R.string.about_libraries_expanded else R.string.about_libraries_collapsed,
    )
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(220),
        label = "creditsChevron",
    )

    SettingsRow(
        icon = SfIcons.Apps,
        title = stringResource(R.string.about_libraries_title),
        subtitle = stringResource(R.string.about_libraries_collapsed_subtitle),
        titleMaxLines = Int.MAX_VALUE,
        modifier = Modifier.semantics { stateDescription = expansionState },
        onClick = {
            haptics.play(Haptic.Tap)
            expanded = !expanded
        },
        trailing = {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation },
            )
        },
    )
    AnimatedVisibility(
        visible = expanded,
        enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
        exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
    ) {
        Text(
            text = stringResource(R.string.about_libraries_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeveloperProfileSheet(
    onDismiss: () -> Unit,
    onRevealMixtape: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val haptics = rememberHaptics()
    val reduceMotion = rememberMixtapeReduceMotion()
    var avatarTapCount by rememberSaveable { mutableIntStateOf(0) }
    val avatarScale = remember { Animatable(1f) }
    val progress = avatarTapCount / CURIOUS_AVATAR_TAPS.toFloat()
    val ringSweep by animateFloatAsState(
        targetValue = progress * 360f,
        animationSpec = if (reduceMotion) snap() else tween(230),
        label = "avatarRing",
    )
    LaunchedEffect(avatarTapCount, reduceMotion) {
        if (reduceMotion) {
            avatarScale.snapTo(1f)
        } else if (avatarTapCount in 1 until CURIOUS_AVATAR_TAPS) {
            avatarScale.snapTo(0.92f)
            avatarScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 450f))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetCornerShape,
        containerColor = colors.surface,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(106.dp)
                    .sonoraGlow(alpha = 0.16f + progress * 0.22f),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(92.dp)) {
                    val stroke = Stroke(2.dp.toPx())
                    drawCircle(colors.outlineVariant, style = stroke)
                    drawArc(AccentRed, -90f, ringSweep, useCenter = false, style = stroke)
                }
                Box(
                    modifier = Modifier.size(82.dp).clip(CircleShape).clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.about_avatar_action),
                    ) {
                        if (avatarTapCount < CURIOUS_AVATAR_TAPS) {
                            avatarTapCount++
                            val revealed = avatarTapCount == CURIOUS_AVATAR_TAPS
                            haptics.play(if (revealed) Haptic.Expand else Haptic.Tick)
                            if (revealed) onRevealMixtape()
                        }
                    },
                ) {
                    DeveloperAvatar(
                        size = 82.dp,
                        contentDescription = stringResource(R.string.about_developer_avatar_cd),
                        modifier = Modifier.graphicsLayer {
                            scaleX = avatarScale.value
                            scaleY = avatarScale.value
                        },
                    )
                }
            }
            if (avatarTapCount > 0) {
                Text(
                    text = stringResource(
                        if (avatarTapCount == 1) R.string.about_avatar_hint_first
                        else R.string.about_avatar_hint_second,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Text(
                text = stringResource(R.string.about_developer_name),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.about_developer_role),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = stringResource(R.string.about_developer_bio),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 14.dp),
            )

            FlowRow(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.play(Haptic.Tap)
                        runCatching { uriHandler.openUri(TELEGRAM_URL) }
                    },
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, colors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.about_developer_telegram))
                }
                OutlinedButton(
                    onClick = {
                        haptics.play(Haptic.Tap)
                        runCatching { uriHandler.openUri(INSTAGRAM_URL) }
                    },
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, colors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_instagram), null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.about_instagram))
                }
            }
        }
    }
}

@Composable
private fun DeveloperAvatar(
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(R.drawable.developer_avatar),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
private fun AboutPage(
    contentPadding: PaddingValues,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(top = 12.dp, bottom = 12.dp),
        ) {
            content()
        }
    }
}
