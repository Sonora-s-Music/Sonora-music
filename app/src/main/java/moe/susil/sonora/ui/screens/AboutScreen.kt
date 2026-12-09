package moe.susil.sonora.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.susil.sonora.BuildConfig
import moe.susil.sonora.R
import moe.susil.sonora.data.AppUpdateChecker
import moe.susil.sonora.data.model.Song
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.icons.SfIcons
import moe.susil.sonora.ui.theme.AccentRed

private const val GITHUB_URL = "https://github.com/susil0311/Sonora-music"
private const val ISSUES_URL = "https://github.com/susil0311/Sonora-music/issues"
private const val LICENSE_URL = "https://github.com/susil0311/Sonora-music/blob/main/LICENSE"
private const val TELEGRAM_URL = "https://t.me/mikey3op"
private const val INSTAGRAM_URL = "https://www.instagram.com/susil.archive_"
private const val AVATAR_HINT_TIMEOUT_MS = 4_500L
private const val MIXTAPE_REVEAL_DELAY_MS = 650L
private const val AVATAR_TAP_TARGET = 3

private enum class UpdateCheckStatus { IDLE, CHECKING, UP_TO_DATE, ERROR }

@Composable
fun AboutScreen(
    contentPadding: PaddingValues,
    onOpenSupport: () -> Unit,
    onShowUpdateDialog: () -> Unit,
    onPlayMixtape: suspend (List<Song>) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val haptics = rememberHaptics()
    var showDeveloper by rememberSaveable { mutableStateOf(false) }
    var showMixtape by rememberSaveable { mutableStateOf(false) }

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
                trailing = {
                    Icon(
                        imageVector = SfIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                },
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
                    Brush.horizontalGradient(listOf(AccentRed.copy(alpha = 0.06f), colors.surfaceVariant)),
                ),
                trailing = {
                    Icon(
                        imageVector = SfIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = {
                    haptics.play(Haptic.Tap)
                    onOpenSupport()
                },
            )
        }

        SettingsGroup(
            header = stringResource(R.string.about_links_header),
            headerTopSpacing = 20.dp,
        ) {
            SettingsRow(
                icon = Icons.Rounded.Code,
                title = stringResource(R.string.about_source_code),
                subtitle = stringResource(R.string.about_source_code_subtitle),
                titleMaxLines = Int.MAX_VALUE,
                onClick = {
                    haptics.play(Haptic.Tap)
                    runCatching { uriHandler.openUri(GITHUB_URL) }
                },
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.BugReport,
                title = stringResource(R.string.about_report_issue),
                subtitle = stringResource(R.string.about_report_issue_subtitle),
                titleMaxLines = Int.MAX_VALUE,
                onClick = {
                    haptics.play(Haptic.Tap)
                    runCatching { uriHandler.openUri(ISSUES_URL) }
                },
            )
        }

        SettingsGroup(
            header = stringResource(R.string.about_credits_header),
            headerTopSpacing = 20.dp,
        ) {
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
            onDismiss = {
                showMixtape = false
                showDeveloper = false
            },
            mixtapeOpen = showMixtape,
            onRevealMixtape = { showMixtape = true },
        )
        if (showMixtape) {
            var playedMixtape by remember { mutableStateOf(false) }
            SecretMixtapeSheet(
                onDismiss = {
                    showMixtape = false
                    if (playedMixtape) showDeveloper = false
                },
                onPlayMixtape = { songs ->
                    onPlayMixtape(songs).also { started -> if (started) playedMixtape = true }
                },
            )
        }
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
            ).padding(horizontal = 16.dp, vertical = 13.dp),
        ) {
            val stacked = maxWidth < 272.dp || LocalDensity.current.fontScale > 1.3f
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    FeatureChip(Icons.Rounded.Palette, stringResource(R.string.sonora_canvas_title))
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
    val context = LocalContext.current
    val haptics = rememberHaptics()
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
            modifier = Modifier
                .padding(top = 3.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.about_version_copy_action),
                ) {
                    haptics.play(Haptic.Tap)
                    val summary = buildString {
                        append("Sonora ")
                        append(BuildConfig.VERSION_NAME)
                        append(" (")
                        append(BuildConfig.VERSION_CODE)
                        append(") · Android ")
                        append(Build.VERSION.RELEASE)
                        append(" (SDK ")
                        append(Build.VERSION.SDK_INT)
                        append(") · ")
                        append(Build.MANUFACTURER)
                        append(' ')
                        append(Build.MODEL)
                    }
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Sonora version", summary))
                    Toast.makeText(context, R.string.about_version_copied, Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            MiniEqualizer(color = AccentRed, animate = !reduceMotion, bars = 3)
            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = colors.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, label: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colors.surfaceVariant.copy(alpha = 0.52f),
        border = BorderStroke(0.5.dp, colors.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(13.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.about_credits_audio_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.about_credits_audio_list),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.about_credits_metadata_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.about_credits_metadata_list),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeveloperProfileSheet(
    onDismiss: () -> Unit,
    mixtapeOpen: Boolean,
    onRevealMixtape: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val haptics = rememberHaptics()
    val reduceMotion = rememberMixtapeReduceMotion()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accessibility = LocalAccessibilityManager.current
    var avatarTapCount by remember { mutableIntStateOf(0) }
    var activeToast by remember { mutableStateOf<Toast?>(null) }
    val tapScale = remember { Animatable(1f) }
    val pulseProgress = remember { Animatable(1f) }
    val idleTransition = rememberInfiniteTransition(label = "idleAvatarGlow")
    val idleGlow by if (avatarTapCount == 0 && !reduceMotion) {
        idleTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "idleRingPulse",
        )
    } else {
        remember { mutableStateOf(0.55f) }
    }

    DisposableEffect(Unit) {
        onDispose { activeToast?.cancel() }
    }

    val segment1 by animateFloatAsState(
        targetValue = if (avatarTapCount >= 1) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "seg1",
    )
    val segment2 by animateFloatAsState(
        targetValue = if (avatarTapCount >= 2) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "seg2",
    )
    val segment3 by animateFloatAsState(
        targetValue = if (avatarTapCount >= 3) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "seg3",
    )

    LaunchedEffect(avatarTapCount) {
        if (avatarTapCount > 0 && !reduceMotion) {
            launch {
                pulseProgress.snapTo(0f)
                pulseProgress.animateTo(1f, tween(460))
            }
            tapScale.snapTo(0.92f)
            tapScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    LaunchedEffect(avatarTapCount, mixtapeOpen) {
        when {
            mixtapeOpen -> avatarTapCount = 0
            avatarTapCount in 1 until AVATAR_TAP_TARGET -> {
                delay(accessibility?.calculateRecommendedTimeoutMillis(
                    originalTimeoutMillis = AVATAR_HINT_TIMEOUT_MS,
                    containsText = true,
                    containsControls = true,
                ) ?: AVATAR_HINT_TIMEOUT_MS)
                avatarTapCount = 0
            }
            avatarTapCount >= AVATAR_TAP_TARGET -> {
                delay(MIXTAPE_REVEAL_DELAY_MS)
                if (sheetState.targetValue == SheetValue.Expanded) onRevealMixtape()
            }
        }
    }

    AboutProfileModal(onDismiss = onDismiss, sheetState = sheetState) {
        val colors = MaterialTheme.colorScheme
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF28131A), colors.surface, colors.surface),
                    ),
                )
                .padding(horizontal = 24.dp)
                .padding(top = 4.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = this.center
                    val ringRadius = (size.minDimension - 14.dp.toPx()) / 2f
                    val arcWidth = 3.dp.toPx()
                    val segments = listOf(segment1, segment2, segment3)
                    val gapDeg = 18f
                    val sweepSpan = (360f - gapDeg * 3f) / 3f

                    if (avatarTapCount == 0) {
                        drawCircle(
                            color = Color(0xFFFF6E87).copy(alpha = idleGlow * 0.22f),
                            radius = ringRadius + 4.dp.toPx(),
                            center = center,
                            style = Stroke(width = 6.dp.toPx()),
                        )
                    }

                    if (avatarTapCount > 0 && pulseProgress.value < 1f && !reduceMotion) {
                        val rippleRadius = ringRadius + 10.dp.toPx() * pulseProgress.value
                        drawCircle(
                            color = Color(0xFFFF7A90).copy(alpha = 0.42f * (1f - pulseProgress.value)),
                            radius = rippleRadius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }

                    segments.forEachIndexed { idx, fill ->
                        val startDeg = -90f + idx * (sweepSpan + gapDeg) + gapDeg / 2f
                        drawArc(
                            color = if (avatarTapCount == 0) {
                                Color(0xFF9C4D60).copy(alpha = idleGlow)
                            } else {
                                Color(0xFF4E333C)
                            },
                            startAngle = startDeg,
                            sweepAngle = sweepSpan,
                            useCenter = false,
                            style = Stroke(width = arcWidth, cap = StrokeCap.Round),
                            topLeft = androidx.compose.ui.geometry.Offset(center.x - ringRadius, center.y - ringRadius),
                            size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
                        )
                        if (fill > 0f) {
                            drawArc(
                                color = if (avatarTapCount >= AVATAR_TAP_TARGET) Color(0xFFFF98AA) else Color(0xFFFF5C77),
                                startAngle = startDeg,
                                sweepAngle = sweepSpan * fill,
                                useCenter = false,
                                style = Stroke(width = arcWidth, cap = StrokeCap.Round),
                                topLeft = androidx.compose.ui.geometry.Offset(center.x - ringRadius, center.y - ringRadius),
                                size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .graphicsLayer {
                            scaleX = tapScale.value
                            scaleY = tapScale.value
                        }
                        .clip(CircleShape)
                        .clickable(
                            enabled = avatarTapCount < AVATAR_TAP_TARGET && !mixtapeOpen,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.about_avatar_action),
                        ) {
                            if (avatarTapCount < AVATAR_TAP_TARGET && !mixtapeOpen) {
                                avatarTapCount++
                                haptics.play(
                                    when (avatarTapCount) {
                                        1 -> Haptic.Tap
                                        2 -> Haptic.Select
                                        else -> Haptic.Slam
                                    },
                                )
                                val toastMsgRes = when (avatarTapCount) {
                                    1 -> R.string.about_avatar_hint_first
                                    2 -> R.string.about_avatar_hint_second
                                    else -> R.string.about_avatar_hint_third
                                }
                                activeToast?.cancel()
                                activeToast = Toast.makeText(context, toastMsgRes, Toast.LENGTH_SHORT)
                                activeToast?.show()
                            }
                        },
                ) {
                    DeveloperAvatar(
                        size = 86.dp,
                        contentDescription = stringResource(R.string.about_developer_avatar_cd),
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = avatarTapCount < AVATAR_TAP_TARGET && !mixtapeOpen,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn() + scaleIn(),
                    exit = if (reduceMotion) ExitTransition.None else fadeOut() + scaleOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 10.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(26.dp),
                        shape = CircleShape,
                        color = Color(0xFF331822),
                        border = BorderStroke(1.5.dp, Color(0xFFFF8DA1)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (avatarTapCount == 0) SfIcons.MusicNote else SfIcons.Lock,
                                contentDescription = null,
                                tint = Color(0xFFFFC5D0),
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = avatarTapCount,
                label = "avatarHintState",
            ) { taps ->
                val hintText = when (taps) {
                    1 -> stringResource(R.string.about_avatar_hint_first)
                    2 -> stringResource(R.string.about_avatar_hint_second)
                    3 -> stringResource(R.string.about_avatar_hint_third)
                    else -> stringResource(R.string.about_avatar_subtitle)
                }
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (taps > 0) Color(0xFFFFB7C4) else Color(0xFFEADCE0),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = 4.dp, bottom = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }

            Text(
                text = stringResource(R.string.about_developer_name),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
            )
            Surface(
                modifier = Modifier.padding(top = 6.dp),
                shape = CircleShape,
                color = Color(0xFF28181E),
                border = BorderStroke(1.dp, Color(0xFF563743)),
            ) {
                Text(
                    text = stringResource(R.string.about_developer_role),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFFFB7C4),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            Text(
                text = stringResource(R.string.about_developer_bio),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = Color(0xFFEDE2E6),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 14.dp),
            )

            FlowRow(
                modifier = Modifier.padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.play(Haptic.Tap)
                        runCatching { uriHandler.openUri(TELEGRAM_URL) }
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFF6B5860)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF1F171A),
                        contentColor = Color.White,
                    ),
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
                    border = BorderStroke(1.dp, Color(0xFF6B5860)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF1F171A),
                        contentColor = Color.White,
                    ),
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
