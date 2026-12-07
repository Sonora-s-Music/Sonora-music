package com.music.bitchord.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.music.bitchord.BuildConfig
import com.music.bitchord.R
import com.music.bitchord.ui.icons.SfIcons

private const val SONORA_REPO_URL = "https://github.com/susil0311/Sonora-music"
private const val DEVELOPER_PROFILE_URL = "https://github.com/susil0311"

/**
 * Settings -> About: displays Sonora branding, build version, Susil Kumar developer credit
 * with cropped avatar, project link, and third-party open-source credits/license.
 */
@Composable
fun AboutScreen(contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(bottom = 24.dp),
    ) {
        SettingsPageTitle(stringResource(R.string.settings_about))

        SettingsGroup(topSpacing = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ROW_INSET, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_sonora_logo),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.about_version, version),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.about_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SettingsGroup(header = stringResource(R.string.about_developer_header)) {
            SettingsRow(
                iconContent = {
                    Image(
                        painter = painterResource(R.drawable.developer_avatar),
                        contentDescription = stringResource(R.string.about_developer_avatar_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape),
                    )
                },
                title = stringResource(R.string.about_developer_name),
                subtitle = stringResource(R.string.about_developer_role),
                onClick = { uriHandler.openUri(DEVELOPER_PROFILE_URL) },
            )
        }

        SettingsGroup(header = stringResource(R.string.about_links_header)) {
            SettingsRow(
                icon = SfIcons.Language,
                title = stringResource(R.string.about_source_code),
                subtitle = stringResource(R.string.about_source_code_subtitle),
                onClick = { uriHandler.openUri(SONORA_REPO_URL) },
            )
        }

        SettingsGroup(header = stringResource(R.string.about_credits_header)) {
            SettingsRow(
                icon = SfIcons.Info,
                title = stringResource(R.string.about_license_title),
                subtitle = stringResource(R.string.about_license_subtitle),
            )
            RowDivider()
            SettingsRow(
                icon = SfIcons.Apps,
                title = stringResource(R.string.about_libraries_title),
                subtitle = stringResource(R.string.about_libraries_subtitle),
            )
        }
    }
}
