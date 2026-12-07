package com.music.bitchord.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.BuildConfig
import com.music.bitchord.R
import com.music.bitchord.data.AppUpdateChecker
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.AccentRed
import kotlinx.coroutines.launch

private const val LICENSE_URL = "https://github.com/susil0311/Sonora-music/blob/main/LICENSE"
private const val TELEGRAM_URL = "https://t.me/mikey3op"
private const val INSTAGRAM_URL = "https://www.instagram.com/susil.archive_"

private enum class UpdateCheckStatus { IDLE, CHECKING, UP_TO_DATE }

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
    val availableUpdate = AppUpdateChecker.available.collectAsStateWithLifecycle().value
    var updateStatus by remember { mutableStateOf(UpdateCheckStatus.IDLE) }
    val updateSubtitle = when {
        updateStatus == UpdateCheckStatus.CHECKING ->
            stringResource(R.string.about_in_app_update_checking)
        availableUpdate != null ->
            stringResource(R.string.about_in_app_update_available, availableUpdate.version)
        updateStatus == UpdateCheckStatus.UP_TO_DATE ->
            stringResource(R.string.about_in_app_update_latest, BuildConfig.VERSION_NAME)
        else -> stringResource(R.string.about_in_app_update_subtitle)
    }

    AboutPage(contentPadding, modifier) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceVariant.copy(alpha = 0.6f),
        ) {
            Column {
                SonoraAboutHero()
                AboutActionRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = stringResource(R.string.about_in_app_update),
                    subtitle = updateSubtitle,
                    enabled = updateStatus != UpdateCheckStatus.CHECKING,
                    onClick = {
                        if (availableUpdate != null) {
                            onShowUpdateDialog()
                        } else if (updateStatus != UpdateCheckStatus.CHECKING) {
                            updateStatus = UpdateCheckStatus.CHECKING
                            scope.launch {
                                AppUpdateChecker.check()
                                if (AppUpdateChecker.available.value != null) {
                                    updateStatus = UpdateCheckStatus.IDLE
                                    onShowUpdateDialog()
                                } else {
                                    updateStatus = UpdateCheckStatus.UP_TO_DATE
                                }
                            }
                        }
                    },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AboutSectionHeader(stringResource(R.string.about_section_title))
            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AboutSectionHeader(stringResource(R.string.about_person_behind_sonora))
            AboutGroup(color = AccentRed.copy(alpha = 0.09f)) {
                AboutActionRow(
                    title = stringResource(R.string.about_developer_name),
                    subtitle = stringResource(R.string.about_developer_role),
                    leadingSize = 54.dp,
                    leadingContent = { DeveloperAvatar(54.dp, decorative = true) },
                    onClick = onOpenDeveloper,
                )
            }
        }

        AboutSupportCard(onOpenSupport)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AboutSectionHeader(stringResource(R.string.about_section_legal))
            AboutGroup {
                AboutActionRow(
                    icon = SfIcons.Info,
                    title = stringResource(R.string.about_license_title),
                    subtitle = stringResource(R.string.about_license_subtitle),
                    onClick = { runCatching { uriHandler.openUri(LICENSE_URL) } },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                    color = colors.outlineVariant.copy(alpha = 0.5f),
                )
                AboutActionRow(
                    icon = SfIcons.Apps,
                    title = stringResource(R.string.about_libraries_title),
                    subtitle = stringResource(R.string.about_libraries_subtitle),
                )
            }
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
private fun SonoraAboutHero() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color(0xFF1D1119), Color(0xFF4E1025)))),
    ) {
        val stacked = maxWidth < 300.dp * LocalDensity.current.fontScale
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(
                x = size.width * if (stacked) 0.5f else 0.79f,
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
        if (stacked) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SonoraHeroMark(Modifier.size(110.dp))
                SonoraHeroTitle(Alignment.CenterHorizontally, TextAlign.Center)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp).padding(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SonoraHeroTitle(Alignment.Start, TextAlign.Start, Modifier.weight(1.25f))
                SonoraHeroMark(Modifier.weight(1f, fill = false).widthIn(max = 158.dp).aspectRatio(1f))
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
                .padding(horizontal = 11.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun AboutSupportCard(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceVariant.copy(alpha = 0.5f))
            .background(Brush.horizontalGradient(listOf(Color(0xFFE88136).copy(alpha = 0.13f), Color.Transparent)))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 108.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.support_developer_sticker),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.weight(0.78f, fill = false).widthIn(max = 128.dp).aspectRatio(1.5f),
        )
        Column(Modifier.weight(1.22f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
        Icon(SfIcons.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun DeveloperProfileScreen(
    contentPadding: PaddingValues,
    onOpenMixtape: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current

    AboutPage(contentPadding, modifier) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceVariant.copy(alpha = 0.55f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(AccentRed.copy(alpha = 0.16f), Color.Transparent),
                        ),
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                DeveloperAvatar(
                    size = 104.dp,
                    modifier = Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.about_open_secret_mixtape),
                        onClick = onOpenMixtape,
                    ),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.about_developer_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.about_developer_role),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    text = stringResource(R.string.about_developer_bio),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DeveloperSocialButton(
                        title = stringResource(R.string.about_developer_telegram),
                        modifier = Modifier.weight(1f),
                        onClick = { runCatching { uriHandler.openUri(TELEGRAM_URL) } },
                        icon = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null) },
                    )
                    DeveloperSocialButton(
                        title = stringResource(R.string.about_instagram),
                        modifier = Modifier.weight(1f),
                        onClick = { runCatching { uriHandler.openUri(INSTAGRAM_URL) } },
                        icon = { Icon(painterResource(R.drawable.ic_instagram), contentDescription = null) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DeveloperSocialButton(
    title: String,
    modifier: Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        contentColor = colors.onSurface,
    ) {
        Column(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { icon() }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DeveloperAvatar(size: Dp, decorative: Boolean = false, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.developer_avatar),
        contentDescription = if (decorative) null else stringResource(R.string.about_developer_avatar_cd),
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(CircleShape).then(modifier),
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
    color: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = color,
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
    icon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    leadingSize: Dp = 42.dp,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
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
                Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(23.dp))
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
                color = colors.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = SfIcons.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
