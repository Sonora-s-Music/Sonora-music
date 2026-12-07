package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.BuildConfig
import com.music.bitchord.R
import com.music.bitchord.data.AppUpdateChecker
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.AccentRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val LICENSE_URL = "https://github.com/susil0311/Sonora-music/blob/main/LICENSE"
private const val TELEGRAM_URL = "https://t.me/mikey3op"
private const val INSTAGRAM_URL = "https://www.instagram.com/susil.archive_"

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
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val reduceMotion = rememberMixtapeReduceMotion()

    val availableUpdate = AppUpdateChecker.available.collectAsStateWithLifecycle().value
    val downloadState = AppUpdateChecker.download.collectAsStateWithLifecycle().value
    var updateStatus by remember { mutableStateOf(UpdateCheckStatus.IDLE) }
    var librariesExpanded by rememberSaveable { mutableStateOf(false) }

    AboutPage(contentPadding, modifier) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceVariant.copy(alpha = 0.56f),
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.55f)),
        ) {
            Column {
                SonoraAboutHero(reduceMotion = reduceMotion)
                HorizontalDivider(color = colors.outline.copy(alpha = 0.35f))
                AboutUpdateRow(
                    updateStatus = updateStatus,
                    availableUpdate = availableUpdate,
                    downloadState = downloadState,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        if (availableUpdate != null) {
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
                    },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AboutSectionHeader(stringResource(R.string.about_section_title))
            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 23.sp,
                ),
                color = colors.onSurface.copy(alpha = 0.80f),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AboutSectionHeader(stringResource(R.string.about_person_behind_sonora))
            AboutGroup(
                color = AccentRed.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, AccentRed.copy(alpha = 0.22f)),
            ) {
                AboutActionRow(
                    title = stringResource(R.string.about_developer_name),
                    subtitle = stringResource(R.string.about_developer_role),
                    leadingSize = 54.dp,
                    leadingContent = {
                        DeveloperAvatar(
                            size = 54.dp,
                            decorative = true,
                            showAccentBorder = true,
                        )
                    },
                    onClick = {
                        haptics.play(Haptic.Tap)
                        onOpenDeveloper()
                    },
                )
            }
        }

        AboutSupportCard(
            reduceMotion = reduceMotion,
            onClick = {
                haptics.play(Haptic.Tap)
                onOpenSupport()
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AboutSectionHeader(stringResource(R.string.about_section_legal))
            AboutGroup {
                AboutActionRow(
                    icon = SfIcons.Info,
                    title = stringResource(R.string.about_license_title),
                    subtitle = stringResource(R.string.about_license_subtitle),
                    onClick = {
                        haptics.play(Haptic.Tap)
                        runCatching { uriHandler.openUri(LICENSE_URL) }
                    },
                )
            }
            AboutExpandableDependenciesCard(
                expanded = librariesExpanded,
                reduceMotion = reduceMotion,
                onToggle = {
                    haptics.play(Haptic.Tap)
                    librariesExpanded = !librariesExpanded
                },
            )
        }

        Text(
            text = stringResource(R.string.about_made_with_love),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun AboutUpdateRow(
    updateStatus: UpdateCheckStatus,
    availableUpdate: AppUpdateChecker.UpdateInfo?,
    downloadState: AppUpdateChecker.DownloadState,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val downloading = downloadState as? AppUpdateChecker.DownloadState.Downloading
    val failedDownload = downloadState as? AppUpdateChecker.DownloadState.Failed
    val readyDownload = downloadState as? AppUpdateChecker.DownloadState.Ready

    val subtitle = when {
        updateStatus == UpdateCheckStatus.CHECKING ->
            stringResource(R.string.about_in_app_update_checking)
        downloading != null -> {
            val pct = (downloading.fraction * 100).toInt().coerceIn(0, 100)
            if (pct > 0) {
                stringResource(R.string.about_in_app_update_downloading_progress, pct)
            } else {
                stringResource(R.string.about_in_app_update_downloading)
            }
        }
        readyDownload != null && availableUpdate != null ->
            stringResource(R.string.about_in_app_update_ready, availableUpdate.version)
        failedDownload != null -> failedDownload.message
        availableUpdate != null ->
            stringResource(R.string.about_in_app_update_available, availableUpdate.version)
        updateStatus == UpdateCheckStatus.ERROR ->
            stringResource(R.string.about_in_app_update_error)
        updateStatus == UpdateCheckStatus.UP_TO_DATE ->
            stringResource(R.string.about_in_app_update_latest, BuildConfig.VERSION_NAME)
        else -> stringResource(R.string.about_in_app_update_subtitle)
    }

    val isError = failedDownload != null || (availableUpdate == null && updateStatus == UpdateCheckStatus.ERROR)

    Column {
        AboutActionRow(
            icon = when {
                isError -> Icons.Rounded.ErrorOutline
                readyDownload != null && availableUpdate != null -> Icons.Rounded.DownloadDone
                availableUpdate == null && updateStatus == UpdateCheckStatus.UP_TO_DATE -> Icons.Rounded.CheckCircle
                else -> Icons.Rounded.SystemUpdate
            },
            iconTint = when {
                isError -> colors.error
                availableUpdate != null -> AccentRed
                else -> colors.onSurface
            },
            title = stringResource(R.string.about_in_app_update),
            subtitle = subtitle,
            subtitleColor = if (isError) colors.error else colors.onSurfaceVariant,
            enabled = updateStatus != UpdateCheckStatus.CHECKING,
            trailingContent = {
                when {
                    updateStatus == UpdateCheckStatus.CHECKING -> {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    downloading != null -> {
                        if (downloading.fraction > 0f) {
                            CircularProgressIndicator(
                                progress = { downloading.fraction },
                                strokeWidth = 2.dp,
                                color = AccentRed,
                                trackColor = AccentRed.copy(alpha = 0.2f),
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = AccentRed,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (availableUpdate != null) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AccentRed),
                                )
                            }
                            Icon(
                                imageVector = SfIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            },
            onClick = onClick,
        )
        if (downloading != null) {
            if (downloading.fraction > 0f) {
                LinearProgressIndicator(
                    progress = { downloading.fraction },
                    color = AccentRed,
                    trackColor = AccentRed.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 10.dp),
                )
            } else {
                LinearProgressIndicator(
                    color = AccentRed,
                    trackColor = AccentRed.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun AboutExpandableDependenciesCard(
    expanded: Boolean,
    reduceMotion: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "librariesChevronRotation",
    )

    AboutGroup {
        AboutActionRow(
            icon = SfIcons.Apps,
            title = stringResource(R.string.about_libraries_title),
            subtitle = stringResource(R.string.about_libraries_collapsed_subtitle),
            trailingContent = {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            },
            modifier = Modifier.semantics {
                stateDescription = if (expanded) "Expanded" else "Collapsed"
            },
            onClick = onToggle,
        )
        AnimatedVisibility(
            visible = expanded,
            enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
            exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
        ) {
            Column {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = colors.outline.copy(alpha = 0.45f),
                )
                Text(
                    text = stringResource(R.string.about_libraries_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = colors.onSurface.copy(alpha = 0.80f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
    }
}

@Composable
private fun SonoraAboutHero(reduceMotion: Boolean) {
    val logoReveal = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            logoReveal.snapTo(1f)
        } else {
            logoReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color(0xFF1D1119), Color(0xFF4E1025)))),
    ) {
        val stacked = maxWidth < 300.dp * LocalDensity.current.fontScale
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(
                x = size.width * if (stacked) 0.5f else 0.78f,
                y = size.height * if (stacked) 0.34f else 0.5f,
            )
            val radius = minOf(size.width, size.height) * 0.52f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AccentRed.copy(alpha = 0.46f), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
            for (ring in 1..4) {
                drawCircle(
                    color = Color(0xFFFF9EB1).copy(alpha = 0.11f),
                    radius = radius * (0.43f + ring * 0.19f),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
        val logoModifier = Modifier.graphicsLayer {
            val p = logoReveal.value
            alpha = p
            val s = 0.94f + 0.06f * p
            scaleX = s
            scaleY = s
        }
        if (stacked) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SonoraHeroMark(logoModifier.size(110.dp))
                SonoraHeroTitle(Alignment.CenterHorizontally, TextAlign.Center)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 192.dp)
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SonoraHeroTitle(Alignment.Start, TextAlign.Start, Modifier.weight(1.25f))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    SonoraHeroMark(
                        logoModifier
                            .widthIn(max = 148.dp)
                            .aspectRatio(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SonoraHeroMark(modifier: Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_sonora_logo),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun SonoraHeroTitle(
    alignment: Alignment.Horizontal,
    textAlign: TextAlign,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = textAlign,
        )
        Text(
            text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFFFFE4EC),
            textAlign = textAlign,
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                .padding(horizontal = 11.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun AboutSupportCard(
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.975f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 900f),
        label = "supportCardScale",
    )

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = shape,
        color = colors.surfaceVariant.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, Color(0xFFE88136).copy(alpha = 0.24f)),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFFE88136).copy(alpha = 0.14f), Color.Transparent)))
                .heightIn(min = 108.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.support_developer_sticker),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.weight(0.76f, fill = false).widthIn(max = 120.dp).aspectRatio(1.5f),
            )
            Column(Modifier.weight(1.24f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.about_feed_developer),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.about_feed_developer_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = SfIcons.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private const val CURIOUS_AVATAR_TAPS = 3
private const val CURIOUS_NOTICE_MILLIS = 4_200L
private const val HEART_BURST_ANTICIPATION_MILLIS = 170L
private const val HEART_BURST_DURATION_MILLIS = 760

private data class HeartBurstParticle(
    val emoji: String,
    val targetX: Float,
    val targetY: Float,
    val startRotation: Float,
    val endRotation: Float,
    val delayFraction: Float,
)

private val DeveloperHeartParticles = listOf(
    HeartBurstParticle("\u2764\uFE0F", targetX = -46f, targetY = -74f, startRotation = -14f, endRotation = -24f, delayFraction = 0.0f),
    HeartBurstParticle("\uD83D\uDC96", targetX = 44f, targetY = -82f, startRotation = 12f, endRotation = 22f, delayFraction = 0.06f),
    HeartBurstParticle("\uD83D\uDC8C", targetX = 0f, targetY = -96f, startRotation = -6f, endRotation = 6f, delayFraction = 0.03f),
    HeartBurstParticle("\uD83D\uDC97", targetX = -68f, targetY = -36f, startRotation = -18f, endRotation = -28f, delayFraction = 0.10f),
    HeartBurstParticle("\u2764\uFE0F", targetX = 66f, targetY = -42f, startRotation = 16f, endRotation = 28f, delayFraction = 0.08f),
)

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
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberMixtapeReduceMotion()
    var avatarTapCount by rememberSaveable { mutableIntStateOf(0) }
    var showCuriousNotice by remember { mutableStateOf(false) }
    var heartBurstTrigger by remember { mutableIntStateOf(0) }
    var heartBurstActive by remember { mutableStateOf(false) }
    var openingMixtape by remember { mutableStateOf(false) }
    val heartBurstProgress = remember { Animatable(0f) }

    LaunchedEffect(heartBurstTrigger) {
        if (heartBurstTrigger == 0) return@LaunchedEffect
        heartBurstActive = true
        try {
            heartBurstProgress.snapTo(0f)
            heartBurstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = HEART_BURST_DURATION_MILLIS,
                    easing = FastOutSlowInEasing,
                ),
            )
        } finally {
            heartBurstActive = false
        }
    }

    LaunchedEffect(showCuriousNotice, isMixtapeOpen) {
        if (!showCuriousNotice || isMixtapeOpen) return@LaunchedEffect
        delay(CURIOUS_NOTICE_MILLIS)
        showCuriousNotice = false
    }

    AboutPage(contentPadding, modifier) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceVariant.copy(alpha = 0.52f),
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.55f)),
            contentColor = colors.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to AccentRed.copy(alpha = 0.20f),
                            0.55f to AccentRed.copy(alpha = 0.05f),
                            1f to Color.Transparent,
                        ),
                    )
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.drawBehind {
                            val glowRadius = size.maxDimension * 0.78f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        AccentRed.copy(alpha = 0.16f),
                                        Color.Transparent,
                                    ),
                                    center = center,
                                    radius = glowRadius,
                                ),
                                radius = glowRadius,
                                center = center,
                            )
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        DeveloperAvatar(
                            size = 104.dp,
                            showAccentBorder = true,
                            modifier = Modifier
                                .graphicsLayer {
                                    if (!heartBurstActive || reduceMotion) return@graphicsLayer
                                    val p = heartBurstProgress.value
                                    val squish = if (p < 0.22f) 1f - 0.06f * (p / 0.22f) else 0.94f + 0.06f * ((p - 0.22f) / 0.28f).coerceIn(0f, 1f)
                                    scaleX = squish
                                    scaleY = squish
                                }
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = stringResource(R.string.about_open_secret_mixtape),
                                    onClick = {
                                        if (openingMixtape) return@clickable
                                        haptics.play(Haptic.Tap)
                                        avatarTapCount += 1
                                        if (avatarTapCount >= CURIOUS_AVATAR_TAPS) {
                                            showCuriousNotice = true
                                        }
                                        if (reduceMotion) {
                                            onOpenMixtape()
                                        } else {
                                            openingMixtape = true
                                            heartBurstTrigger += 1
                                            scope.launch {
                                                try {
                                                    delay(HEART_BURST_ANTICIPATION_MILLIS)
                                                    onOpenMixtape()
                                                } finally {
                                                    openingMixtape = false
                                                }
                                            }
                                        }
                                    },
                                ),
                        )
                        if (heartBurstActive && !reduceMotion) {
                            DeveloperHeartParticles.forEach { particle ->
                                Text(
                                    text = particle.emoji,
                                    fontSize = 18.sp,
                                    modifier = Modifier
                                        .zIndex(1f)
                                        .graphicsLayer {
                                            val raw = heartBurstProgress.value
                                            val local = ((raw - particle.delayFraction) / (1f - particle.delayFraction))
                                                .coerceIn(0f, 1f)
                                            val fadeIn = (local / 0.18f).coerceIn(0f, 1f)
                                            val fadeOut = 1f - ((local - 0.52f) / 0.48f).coerceIn(0f, 1f)
                                            alpha = fadeIn * fadeOut
                                            val pop = if (local < 0.25f) {
                                                0.5f + 0.62f * (local / 0.25f)
                                            } else {
                                                1.12f - 0.27f * ((local - 0.25f) / 0.75f)
                                            }
                                            scaleX = pop
                                            scaleY = pop
                                            translationX = particle.targetX.dp.toPx() * local
                                            translationY = particle.targetY.dp.toPx() * local
                                            rotationZ = particle.startRotation + (particle.endRotation - particle.startRotation) * local
                                        },
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = showCuriousNotice && !isMixtapeOpen,
                        enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
                        exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, AccentRed.copy(alpha = 0.28f)),
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.about_developer_curious_notice),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurface.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.about_developer_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.about_developer_role),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.about_developer_bio),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 23.sp,
                    ),
                    color = colors.onSurface.copy(alpha = 0.80f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DeveloperSocialButton(
                        title = stringResource(R.string.about_developer_telegram),
                        reduceMotion = reduceMotion,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.play(Haptic.Tap)
                            runCatching { uriHandler.openUri(TELEGRAM_URL) }
                        },
                        icon = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null) },
                    )
                    DeveloperSocialButton(
                        title = stringResource(R.string.about_instagram),
                        reduceMotion = reduceMotion,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.play(Haptic.Tap)
                            runCatching { uriHandler.openUri(INSTAGRAM_URL) }
                        },
                        icon = { Icon(painterResource(R.drawable.ic_instagram), contentDescription = null) },
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.about_developer_footer_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.about_developer_footer_copyright),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DeveloperSocialButton(
    title: String,
    reduceMotion: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.97f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 900f),
        label = "developerSocialScale",
    )

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(18.dp),
        color = colors.surface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.60f)),
        contentColor = colors.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { icon() }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DeveloperAvatar(
    size: Dp,
    decorative: Boolean = false,
    showAccentBorder: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(R.drawable.developer_avatar),
        contentDescription = if (decorative) null else stringResource(R.string.about_developer_avatar_cd),
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (showAccentBorder) {
                    Modifier.border(1.5.dp, AccentRed.copy(alpha = 0.65f), CircleShape)
                } else {
                    Modifier
                },
            )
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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun AboutGroup(
    color: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.50f)),
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = color,
        border = border,
    ) {
        Column { content() }
    }
}

@Composable
private fun AboutSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun AboutActionRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    leadingContent: (@Composable () -> Unit)? = null,
    leadingSize: Dp = 42.dp,
    trailingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick == null) Modifier else Modifier.clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            )
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(leadingSize),
            contentAlignment = Alignment.Center,
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(23.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = subtitleColor,
            )
        }
        if (trailingContent != null) {
            trailingContent()
        } else if (onClick != null) {
            Icon(
                imageVector = SfIcons.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
