package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.DashboardUiState
import com.example.ui.components.LogEntryCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.HeroAccent
import com.example.ui.theme.HeroBackdrop
import com.example.ui.theme.HeroOnDark
import com.example.ui.theme.HeroSubtext
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RelayThemeTokens

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    smsPermissionGranted: Boolean,
    needsNotificationPrompt: Boolean,
    isSendingTest: Boolean,
    retryingLogIds: Set<Long>,
    onToggleForwarding: (Boolean) -> Unit,
    onRequestSmsPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestMessage: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenLogs: () -> Unit,
    onRetryLog: (Long) -> Unit,
    onDeleteLog: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = state.settings
    val statusPalette = RelayThemeTokens.status

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Branded Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "SMS to Telegram Group Relay",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (settings.isForwardingEnabled && settings.isConfigured && smsPermissionGranted) {
                        statusPalette.successContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = if (settings.isForwardingEnabled && settings.isConfigured && smsPermissionGranted) {
                                statusPalette.success
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Hero Relay Control Card with Signal Wave Artwork
        item {
            val isFullyActive = settings.isForwardingEnabled && settings.isConfigured && smsPermissionGranted
            val heroTitle = when {
                !settings.isConfigured -> stringResource(R.string.status_incomplete)
                !smsPermissionGranted -> "SMS Access Needed"
                settings.isForwardingEnabled -> stringResource(R.string.status_active)
                else -> stringResource(R.string.status_paused)
            }
            val heroSubtitle = when {
                !settings.isConfigured -> "Add your source phone number, bot token, and Telegram group ID."
                !smsPermissionGranted -> "Grant Receive SMS permission to listen for incoming messages."
                settings.isForwardingEnabled -> "Listening for SMS matching ${settings.sourceNumber} and forwarding in real time."
                else -> "Tap the switch to resume forwarding matched messages."
            }
            val indicatorColor = when {
                isFullyActive -> Color(0xFF34D399)
                !settings.isConfigured || !smsPermissionGranted -> Color(0xFFFBBF24)
                else -> HeroSubtext
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(HeroBackdrop)
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_relay_hero_1798529072291)
                } else null

                AsyncImage(
                    model = R.drawable.img_relay_hero_1798529072291,
                    contentDescription = stringResource(R.string.cd_relay_hero),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                // Dark scrim on the left so foreground typography stays crisp and legible
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    HeroBackdrop.copy(alpha = 0.90f),
                                    HeroBackdrop.copy(alpha = 0.65f),
                                    HeroBackdrop.copy(alpha = 0.35f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(indicatorColor)
                            )
                            Text(
                                text = if (isFullyActive) "LIVE" else if (settings.isConfigured) "STANDBY" else "NEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = HeroOnDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Switch(
                            checked = settings.isForwardingEnabled && settings.isConfigured,
                            onCheckedChange = onToggleForwarding,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF00BFA5),
                                uncheckedThumbColor = HeroOnDark,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.22f),
                                uncheckedBorderColor = Color.White.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.testTag("forwarding_toggle_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = heroTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = HeroOnDark
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = heroSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = HeroSubtext
                    )
                }
            }
        }

        // Token Decryption Warning Banner (rare case: Keystore invalidated)
        if (settings.tokenDecryptionFailed) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = statusPalette.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = statusPalette.error
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Re-enter Bot Token",
                                style = MaterialTheme.typography.titleSmall,
                                color = statusPalette.error
                            )
                            Text(
                                text = "Device security keys changed. Please paste and save your Telegram Bot Token again.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Runtime SMS Permission Card
        if (!smsPermissionGranted) {
            item {
                PermissionCard(
                    icon = Icons.Outlined.Sms,
                    title = stringResource(R.string.permission_sms_title),
                    description = stringResource(R.string.permission_sms_desc),
                    actionLabel = stringResource(R.string.permission_grant_action),
                    onClick = onRequestSmsPermission,
                    accent = statusPalette.warning,
                    container = statusPalette.warningContainer,
                    testTag = "grant_sms_permission_button"
                )
            }
        } else if (needsNotificationPrompt) {
            item {
                PermissionCard(
                    icon = Icons.Outlined.NotificationsActive,
                    title = stringResource(R.string.permission_notif_title),
                    description = stringResource(R.string.permission_notif_desc),
                    actionLabel = stringResource(R.string.permission_enable_action),
                    onClick = onRequestNotificationPermission,
                    accent = MaterialTheme.colorScheme.primary,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    testTag = "grant_notification_permission_button"
                )
            }
        }

        // Quick Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    label = "Delivered",
                    value = state.sentCount.toString(),
                    accentColor = statusPalette.success,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Failed",
                    value = state.failedCount.toString(),
                    accentColor = if (state.failedCount > 0) statusPalette.error else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Total SMS",
                    value = state.totalCount.toString(),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active Route Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = MaterialTheme.shapes.large
                    ),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Active Route",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (settings.isConfigured) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = statusPalette.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = settings.matchMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusPalette.success
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Visual Source -> Telegram Destination Flow
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.background)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneAndroid,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "SOURCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = settings.sourceNumber.ifBlank { "Not set" },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (settings.sourceLabel.isNotBlank()) {
                                Text(
                                    text = settings.sourceLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "TELEGRAM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = settings.telegramChatId.ifBlank { "Not set" },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (settings.botToken.isNotBlank()) settings.maskedToken() else "Bot token missing",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenSetup,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_setup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_edit_setup))
                        }
                        Button(
                            onClick = onSendTestMessage,
                            enabled = settings.isTelegramReady && !isSendingTest,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_send_test_button")
                        ) {
                            if (isSendingTest) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Ping")
                        }
                    }
                }
            }
        }

        // Recent Activity Preview
        item {
            SectionHeader(
                title = "Recent Activity",
                actionLabel = if (state.recentLogs.isNotEmpty()) stringResource(R.string.action_see_all) else null,
                onActionClick = onOpenLogs,
                actionTestTag = "see_all_logs_button"
            )
        }

        if (state.recentLogs.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            MaterialTheme.shapes.medium
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sms,
                            contentDescription = null,
                            tint = HeroAccent,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Waiting for incoming SMS",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Send a Test Ping or wait for a matching text message to see delivery logs here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.recentLogs, key = { it.id }) { log ->
                LogEntryCard(
                    log = log,
                    isRetrying = retryingLogIds.contains(log.id),
                    onRetry = { onRetryLog(log.id) },
                    onDelete = { onDeleteLog(log.id) },
                    compact = true
                )
            }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onClick: () -> Unit,
    accent: Color,
    container: Color,
    testTag: String
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = container.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.4f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.testTag(testTag)
            ) {
                Text(actionLabel, color = Color.White)
            }
        }
    }
}
