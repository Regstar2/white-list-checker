package com.whitelistchecker.ui.about

import io.github.regstar2.designsystem.RegstarButton
import io.github.regstar2.designsystem.RegstarButtonVariant
import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.heightIn
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.whitelistchecker.BuildConfig
import com.whitelistchecker.R
import com.whitelistchecker.ui.components.AppCard
import com.whitelistchecker.ui.components.ScreenScaffold
import com.whitelistchecker.ui.feedback.FeedbackDestination
import com.whitelistchecker.ui.feedback.openFeedbackForm
import com.whitelistchecker.ui.update.AppUpdateUiState
import com.whitelistchecker.ui.update.messageRes
import com.whitelistchecker.ui.update.openOfficialRelease

private const val BOOSTY_URL = "https://boosty.to/regstar/donate"
private const val GITHUB_URL = "https://github.com/Regstar2/white-list-checker"

@Composable
fun AboutScreen(
    updateUiState: AppUpdateUiState,
    onCheckForUpdates: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    ScreenScaffold(title = stringResource(R.string.about_title), onBack = onBack) {
        AppCard(title = null) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AppCard(title = null) {
            AboutDetail(R.string.about_version, BuildConfig.VERSION_NAME)
            AboutDetail(R.string.about_license, stringResource(R.string.about_license_mit))
            AboutLinkRow(
                title = stringResource(R.string.about_source_code),
                value = stringResource(R.string.about_github),
                onClick = { context.openAboutLink(GITHUB_URL) },
            )
            RegstarButton(
                text = stringResource(R.string.about_support),
                variant = RegstarButtonVariant.Support,
                leadingIcon = {
                    Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(20.dp))
                },
                onClick = { context.openAboutLink(BOOSTY_URL) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        AppCard(title = stringResource(R.string.feedback_section_title)) {
            RegstarButton(
                text = stringResource(R.string.feedback_report_bug),
                variant = RegstarButtonVariant.Secondary,
                onClick = {
                    openFeedbackForm(
                        context = context,
                        destination = FeedbackDestination.BUG_REPORT,
                        appVersion = BuildConfig.VERSION_NAME,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            RegstarButton(
                text = stringResource(R.string.feedback_request_feature),
                variant = RegstarButtonVariant.Secondary,
                onClick = {
                    openFeedbackForm(
                        context = context,
                        destination = FeedbackDestination.FEATURE_REQUEST,
                        appVersion = BuildConfig.VERSION_NAME,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.feedback_section_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AppCard(title = stringResource(R.string.update_section_title)) {
            when (updateUiState) {
                AppUpdateUiState.Idle -> {
                    Text(
                        text = stringResource(R.string.update_not_checked),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                AppUpdateUiState.Checking -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.update_checking),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                is AppUpdateUiState.UpToDate -> {
                    Text(
                        text = stringResource(
                            R.string.update_up_to_date,
                            updateUiState.installedVersion,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                is AppUpdateUiState.Available -> {
                    val releaseNotes = if (updateUiState.release.notes.isBlank()) {
                        stringResource(R.string.update_release_notes_empty)
                    } else {
                        updateUiState.release.notes
                    }
                    Text(
                        text = stringResource(
                            R.string.update_available_inline,
                            updateUiState.release.tagName,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = updateUiState.release.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.update_release_notes),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis,
                    )
                    RegstarButton(
                        text = stringResource(R.string.update_open_release),
                        variant = RegstarButtonVariant.Secondary,
                        onClick = {
                            openOfficialRelease(context, updateUiState.release.pageUrl)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is AppUpdateUiState.Error -> {
                    Text(
                        text = stringResource(updateUiState.error.messageRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            RegstarButton(
                text = stringResource(R.string.update_check_button),
                onClick = onCheckForUpdates,
                enabled = updateUiState != AppUpdateUiState.Checking,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.update_source_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun Context.openAboutLink(url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        if (this@openAboutLink !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.about_link_error, Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        Toast.makeText(this, R.string.about_link_error, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun AboutDetail(@androidx.annotation.StringRes label: Int, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AboutLinkRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
