package moe.susil.sonora.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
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
import kotlinx.coroutines.delay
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
private const val CURIOUS_NOTICE_MILLIS = 4_200L

private enum class UpdateCheckStatus { IDLE, CHECKING, UP_TO_DATE, ERROR }

@Composable
fun AboutScreen(
    contentPadding: PaddingValues,
    onOpenSupport: () -> Unit,
    onShowUpdateDialog: () -> Unit,
    onOpenDeveloper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val haptics = rememberHaptics()

    AboutPage(contentPadding, modifier) {
        AboutHero()

        SettingsGroup(topSpacing = 20.dp) {
            AboutUpdateRow(onShowUpdateDialog)
        }

        Column(
            modifier = Modifier.padding(horizontal = GROUP_INSET + 4.dp).padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(AccentRed),
                )
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.about_listening_heading),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.about_description),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FeatureChip(SfIcons.GraphicEq, stringResource(R.string.about_chip_lossless))
                FeatureChip(SfIcons.Notes, stringResource(R.string.about_chip_lyrics))
                FeatureChip(SfIcons.Groups, stringResource(R.string.about_chip_together))
                FeatureChip(SfIcons.AutoAwesome, stringResource(R.string.about_chip_automix))
            }
        }

        SettingsGroup(header = stringResource(R.string.about_developer_header)) {
            SettingsRow(
                title = stringResource(R.string.about_developer_name),
                subtitle = stringResource(R.string.about_developer_role),
                titleMaxLines = Int.MAX_VALUE,
                iconContent = { DeveloperAvatar(size = 40.dp) },
                onClick = {
                    haptics.play(Haptic.Tap)
                    onOpenDeveloper()
                },
            )
        }

        SettingsGroup(header = stringResource(R.string.about_support_and_credits)) {
            SettingsRow(
                icon = SfIcons.Heart,
                title = stringResource(R.string.support_us_title),
                titleMaxLines = Int.MAX_VALUE,
                onClick = {
                    haptics.play(Haptic.Tap)
                    onOpenSupport()
                },
            )
            RowDivider()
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = GROUP_INSET + 4.dp).padding(top = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HorizontalDivider(Modifier.weight(1f), thickness = 0.5.dp, color = colors.outline)
            MiniEqualizer(animate = !rememberMixtapeReduceMotion())
            HorizontalDivider(Modifier.weight(1f), thickness = 0.5.dp, color = colors.outline)
        }
        Text(
            text = stringResource(R.string.about_made_with_love),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = GROUP_INSET, vertical = 14.dp),
        )
    }
}

@Composable
private fun AboutHero() {
    val colors = MaterialTheme.colorScheme
    val reduceMotion = rememberMixtapeReduceMotion()
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier.size(150.dp).sonoraGlow(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_sonora_logo),
                contentDescription = null,
                modifier = Modifier.size(92.dp),
            )
        }
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.about_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = GROUP_INSET + 8.dp),
        )
        Surface(
            shape = CircleShape,
            color = colors.surfaceVariant,
            border = BorderStroke(0.5.dp, colors.outline),
            modifier = Modifier.padding(top = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniEqualizer(color = AccentRed, animate = !reduceMotion, bars = 3)
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                )
            }
        }
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, label: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colors.surfaceVariant,
        border = BorderStroke(0.5.dp, colors.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

@Composable
fun DeveloperProfileScreen(
    contentPadding: PaddingValues,
    onOpenMixtape: () -> Unit,
    modifier: Modifier = Modifier,
    isMixtapeOpen: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val haptics = rememberHaptics()
    var avatarTapCount by rememberSaveable { mutableIntStateOf(0) }
    var showCuriousNotice by remember { mutableStateOf(false) }

    LaunchedEffect(showCuriousNotice, isMixtapeOpen) {
        if (showCuriousNotice && !isMixtapeOpen) {
            delay(CURIOUS_NOTICE_MILLIS)
            showCuriousNotice = false
        }
    }

    AboutPage(contentPadding, modifier) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = GROUP_INSET + 4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .sonoraGlow(alpha = 0.14f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .border(
                                1.5.dp,
                                Brush.sweepGradient(
                                    listOf(AccentRed, colors.outline, colors.onSurfaceVariant, colors.outline, AccentRed),
                                ),
                                CircleShape,
                            )
                            .padding(4.dp),
                    ) {
                        DeveloperAvatar(
                            size = 76.dp,
                            contentDescription = stringResource(R.string.about_developer_avatar_cd),
                            modifier = Modifier.clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.about_open_secret_mixtape),
                                enabled = !isMixtapeOpen,
                            ) {
                                haptics.play(Haptic.Tap)
                                avatarTapCount = (avatarTapCount + 1).coerceAtMost(CURIOUS_AVATAR_TAPS)
                                showCuriousNotice = avatarTapCount == CURIOUS_AVATAR_TAPS
                                onOpenMixtape()
                            },
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.about_developer_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.about_developer_role),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.about_developer_bio),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            if (showCuriousNotice && !isMixtapeOpen) {
                Text(
                    text = stringResource(R.string.about_developer_curious_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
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
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(modifier),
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
