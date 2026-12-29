package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DiscoveredChat
import com.example.data.model.MatchMode
import com.example.ui.SetupDraft
import com.example.ui.SetupFeedback
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RelayThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    draft: SetupDraft,
    feedback: SetupFeedback,
    isCurrentlyEnabled: Boolean,
    onUpdateDraft: ((SetupDraft) -> SetupDraft) -> Unit,
    onVerifyBot: () -> Unit,
    onDiscoverGroups: () -> Unit,
    onSelectChat: (DiscoveredChat) -> Unit,
    onDismissChatPicker: () -> Unit,
    onSave: (Boolean) -> Unit,
    onDiscard: () -> Unit,
    onSendTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val statusPalette = RelayThemeTokens.status
    var tokenVisible by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(!draft.botToken.isNotBlank()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Relay Setup",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Configure which number to watch and which Telegram group receives messages.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Collapsible Quick Setup Guide
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.shapes.medium
                    )
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { showGuide = !showGuide },
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Quick 3-Step Telegram Setup",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = if (showGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showGuide) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GuideStep(
                                number = "1",
                                text = "Message @BotFather on Telegram, run /newbot, and copy the Bot Token."
                            )
                            GuideStep(
                                number = "2",
                                text = "Add your new bot to your target Telegram group and send any message in that group."
                            )
                            GuideStep(
                                number = "3",
                                text = "Paste the token below, tap Verify Bot, then tap Find Group ID to pick your group."
                            )
                        }
                    }
                }
            }
        }

        // Section 1: Source Number Filter
        item {
            SettingsCard(
                title = "1. Source SMS Number",
                subtitle = "Messages arriving from this sender will be forwarded."
            ) {
                OutlinedTextField(
                    value = draft.sourceNumber,
                    onValueChange = { value -> onUpdateDraft { it.copy(sourceNumber = value) } },
                    label = { Text("Phone Number or Sender ID") },
                    placeholder = { Text("+1 555 123 4567 or BANK") },
                    leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("source_number_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = draft.sourceLabel,
                    onValueChange = { value -> onUpdateDraft { it.copy(sourceLabel = value) } },
                    label = { Text("Friendly Label (Optional)") },
                    placeholder = { Text("e.g. Bank Alerts, Work OTP") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("source_label_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Matching Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    MatchMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = MatchMode.entries.size
                            ),
                            selected = draft.matchMode == mode,
                            onClick = { onUpdateDraft { it.copy(matchMode = mode) } },
                            modifier = Modifier.testTag("match_mode_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = draft.matchMode.helperText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = draft.keywordFilter,
                    onValueChange = { value -> onUpdateDraft { it.copy(keywordFilter = value) } },
                    label = { Text("Only if message contains (Optional)") },
                    placeholder = { Text("Leave blank to forward every SMS") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("keyword_filter_input")
                )
            }
        }

        // Section 2: Telegram Group Destination
        item {
            SettingsCard(
                title = "2. Telegram Group Destination",
                subtitle = "Your Bot Token is encrypted with Android Keystore and never backed up."
            ) {
                OutlinedTextField(
                    value = draft.botToken,
                    onValueChange = { value -> onUpdateDraft { it.copy(botToken = value) } },
                    label = { Text("Telegram Bot Token") },
                    placeholder = { Text("123456789:ABCdef...") },
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { tokenVisible = !tokenVisible },
                            modifier = Modifier.testTag("toggle_token_visibility_button")
                        ) {
                            Icon(
                                imageVector = if (tokenVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_token_visibility)
                            )
                        }
                    },
                    visualTransformation = if (tokenVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bot_token_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onVerifyBot,
                        enabled = draft.botToken.isNotBlank() && !feedback.isVerifyingBot,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("verify_bot_button")
                    ) {
                        if (feedback.isVerifyingBot) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_verify_bot))
                    }

                    OutlinedButton(
                        onClick = onDiscoverGroups,
                        enabled = draft.botToken.isNotBlank() && !feedback.isDiscoveringChats,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("find_groups_button")
                    ) {
                        if (feedback.isDiscoveringChats) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_find_groups))
                    }
                }

                if (feedback.verifiedBot != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(statusPalette.successContainer)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = statusPalette.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Bot verified: ${feedback.verifiedBot.firstName}" +
                                if (feedback.verifiedBot.username.isNotBlank()) " (@${feedback.verifiedBot.username})" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusPalette.onSuccessContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (!feedback.botVerifyError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = feedback.botVerifyError,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusPalette.error
                    )
                }

                if (!feedback.discoverError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = feedback.discoverError,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusPalette.warning
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = draft.telegramChatId,
                    onValueChange = { value -> onUpdateDraft { it.copy(telegramChatId = value) } },
                    label = { Text("Group Chat ID") },
                    placeholder = { Text("-1001234567890") },
                    leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_id_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = draft.telegramThreadId,
                    onValueChange = { value -> onUpdateDraft { it.copy(telegramThreadId = value.filter(Char::isDigit)) } },
                    label = { Text("Topic / Thread ID (Optional)") },
                    placeholder = { Text("Only for forum supergroup topics") },
                    leadingIcon = { Icon(Icons.Rounded.Forum, contentDescription = null) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("thread_id_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Sent directly over HTTPS to api.telegram.org as safe plain text.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Section 3: Formatting & Alerts
        item {
            SettingsCard(
                title = "3. Message Format & Alerts",
                subtitle = "Choose what metadata is included in forwarded messages."
            ) {
                ToggleRow(
                    title = "Include Sender Number",
                    checked = draft.includeSender,
                    onCheckedChange = { v -> onUpdateDraft { it.copy(includeSender = v) } },
                    testTag = "toggle_include_sender"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    title = "Include Friendly Label",
                    checked = draft.includeLabel,
                    onCheckedChange = { v -> onUpdateDraft { it.copy(includeLabel = v) } },
                    testTag = "toggle_include_label"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    title = "Include Timestamp",
                    checked = draft.includeTimestamp,
                    onCheckedChange = { v -> onUpdateDraft { it.copy(includeTimestamp = v) } },
                    testTag = "toggle_include_timestamp"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    title = "Notify on Delivery Failure",
                    checked = draft.notifyOnFailure,
                    onCheckedChange = { v -> onUpdateDraft { it.copy(notifyOnFailure = v) } },
                    testTag = "toggle_notify_failure"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    title = "Notify on Each Forwarded SMS",
                    checked = draft.notifyOnSuccess,
                    onCheckedChange = { v -> onUpdateDraft { it.copy(notifyOnSuccess = v) } },
                    testTag = "toggle_notify_success"
                )
            }
        }

        // Save & Test Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val canEnable = draft.sourceNumber.isNotBlank() &&
                    draft.botToken.isNotBlank() &&
                    draft.telegramChatId.isNotBlank()

                Button(
                    onClick = { onSave(!isCurrentlyEnabled && canEnable) },
                    enabled = !feedback.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_settings_button")
                ) {
                    if (feedback.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (!isCurrentlyEnabled && canEnable) "Save & Enable Forwarding"
                        else stringResource(R.string.action_save_config)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSendTest,
                        enabled = draft.botToken.isNotBlank() &&
                            draft.telegramChatId.isNotBlank() &&
                            !feedback.isSendingTest,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_send_test_button")
                    ) {
                        if (feedback.isSendingTest) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Test")
                    }

                    if (draft.isDirty) {
                        OutlinedButton(
                            onClick = onDiscard,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("discard_changes_button")
                        ) {
                            Text("Discard Changes")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_app_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_open_settings))
                        }
                    }
                }
            }
        }

        // Reliability Note
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tip: For reliable background SMS forwarding when the screen is off, open App Settings above and set Battery usage to Unrestricted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }

    // Group Chat Discovery Picker Dialog
    if (feedback.showChatPicker) {
        AlertDialog(
            onDismissRequest = onDismissChatPicker,
            title = { Text("Select Telegram Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tap a chat below to fill in its Chat ID:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    feedback.discoveredChats.forEach { chat ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    MaterialTheme.shapes.small
                                )
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onSelectChat(chat) }
                                .testTag("discovered_chat_${chat.chatId}"),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = chat.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${chat.chatId}  •  ${chat.type}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissChatPicker) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.shapes.large
            ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun GuideStep(number: String, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
