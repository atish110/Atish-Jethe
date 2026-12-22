package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.UnityAdsUiState
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.SoftCard
import com.example.ui.theme.BannerTeal
import com.example.ui.theme.BorderLight
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.InterstitialBlue
import com.example.ui.theme.RewardedRed
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed

@Composable
fun SettingsScreen(
    uiState: UnityAdsUiState,
    onGameIdChange: (String) -> Unit,
    onInterstitialIdChange: (String) -> Unit,
    onRewardedIdChange: (String) -> Unit,
    onAltRewardedIdChange: (String) -> Unit,
    onBannerIdChange: (String) -> Unit,
    onTestModeChange: (Boolean) -> Unit,
    onOrgCoreIdChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onToggleMask: () -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = InterstitialBlue,
        unfocusedBorderColor = BorderStrong,
        errorBorderColor = StatusRed,
        focusedLabelColor = InterstitialBlue,
        unfocusedLabelColor = InkSecondary,
        focusedContainerColor = SoftSurface,
        unfocusedContainerColor = SoftSurface,
        errorContainerColor = SoftSurface,
        cursorColor = InterstitialBlue,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary,
    )

    val maskTransformation = if (uiState.maskSecrets) {
        PasswordVisualTransformation()
    } else {
        VisualTransformation.None
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary,
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }
            }

            item {
                AnimatedVisibility(
                    visible = uiState.statusMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    uiState.statusMessage?.let { msg ->
                        InlineStatusBanner(message = msg, onDismiss = onDismissMessage)
                    }
                }
            }

            // SDK & Placement IDs Card
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_ad_ids_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                            )
                            IconButton(
                                onClick = onToggleMask,
                                modifier = Modifier.testTag("settings_toggle_mask_button"),
                            ) {
                                Icon(
                                    imageVector = if (uiState.maskSecrets) {
                                        Icons.Outlined.Visibility
                                    } else {
                                        Icons.Outlined.VisibilityOff
                                    },
                                    contentDescription = stringResource(R.string.cd_toggle_mask),
                                    tint = InkSecondary,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.draftConfig.gameId,
                            onValueChange = onGameIdChange,
                            label = { Text(stringResource(R.string.field_game_id)) },
                            placeholder = { Text("e.g. 5712345", color = InkTertiary) },
                            leadingIcon = {
                                Icon(Icons.Outlined.SportsEsports, null, tint = InterstitialBlue)
                            },
                            isError = uiState.validationErrors.gameIdError != null,
                            supportingText = uiState.validationErrors.gameIdError?.let { err ->
                                { Text(err, color = StatusRed) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_game_id_input"),
                        )

                        OutlinedTextField(
                            value = uiState.draftConfig.interstitialAdUnitId,
                            onValueChange = onInterstitialIdChange,
                            label = { Text(stringResource(R.string.field_interstitial_id)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Key, null, tint = InterstitialBlue)
                            },
                            isError = uiState.validationErrors.interstitialError != null,
                            supportingText = uiState.validationErrors.interstitialError?.let { err ->
                                { Text(err, color = StatusRed) }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_interstitial_id_input"),
                        )

                        OutlinedTextField(
                            value = uiState.draftConfig.rewardedAdUnitId,
                            onValueChange = onRewardedIdChange,
                            label = { Text(stringResource(R.string.field_rewarded_id)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.CardGiftcard, null, tint = RewardedRed)
                            },
                            isError = uiState.validationErrors.rewardedError != null,
                            supportingText = uiState.validationErrors.rewardedError?.let { err ->
                                { Text(err, color = StatusRed) }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_rewarded_id_input"),
                        )

                        OutlinedTextField(
                            value = uiState.draftConfig.altRewardedAdUnitId,
                            onValueChange = onAltRewardedIdChange,
                            label = { Text("Secondary Rewarded Ad Unit ID") },
                            placeholder = { Text("e.g. Atish_Jethe", color = InkTertiary) },
                            leadingIcon = {
                                Icon(Icons.Rounded.CardGiftcard, null, tint = RewardedRed)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_alt_rewarded_id_input"),
                        )

                        OutlinedTextField(
                            value = uiState.draftConfig.bannerAdUnitId,
                            onValueChange = onBannerIdChange,
                            label = { Text(stringResource(R.string.field_banner_id)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.ViewAgenda, null, tint = BannerTeal)
                            },
                            isError = uiState.validationErrors.bannerError != null,
                            supportingText = uiState.validationErrors.bannerError?.let { err ->
                                { Text(err, color = StatusRed) }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_banner_id_input"),
                        )

                        HorizontalDivider(color = BorderLight)

                        // Test Mode Switch (ON by default)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.toggle_test_mode),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.toggle_test_mode_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                )
                            }
                            Switch(
                                checked = uiState.draftConfig.testMode,
                                onCheckedChange = onTestModeChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = StatusGreen,
                                ),
                                modifier = Modifier.testTag("settings_test_mode_switch"),
                            )
                        }

                        AnimatedVisibility(visible = !uiState.draftConfig.testMode) {
                            Surface(
                                color = StatusAmberSoft,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = StatusAmber,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.warning_live_mode),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional Unity Monetization Reporting API Card
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Analytics,
                                contentDescription = null,
                                tint = InterstitialBlue,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_reporting_section),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.settings_reporting_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkTertiary,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.draftConfig.organizationCoreId,
                            onValueChange = onOrgCoreIdChange,
                            label = { Text(stringResource(R.string.field_org_core_id)) },
                            placeholder = { Text("From Unity Cloud → Organization Settings", color = InkTertiary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_org_core_id_input"),
                        )

                        OutlinedTextField(
                            value = uiState.draftConfig.monetizationApiKey,
                            onValueChange = onApiKeyChange,
                            label = { Text(stringResource(R.string.field_stats_api_key)) },
                            placeholder = { Text("From Operate → Ads Data Export / API Access", color = InkTertiary) },
                            visualTransformation = maskTransformation,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_api_key_input"),
                        )
                    }
                }
            }

            // Save & Reset Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onSave,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = InterstitialBlue),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("settings_save_button"),
                    ) {
                        Icon(Icons.Outlined.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_save_settings),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    OutlinedButton(
                        onClick = onReset,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = InkSecondary),
                        modifier = Modifier
                            .weight(0.75f)
                            .height(52.dp)
                            .testTag("settings_reset_button"),
                    ) {
                        Icon(Icons.Outlined.RestartAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_reset_settings))
                    }
                }
            }

            // Security & Runtime Info Card
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Security, null, tint = StatusGreen, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.settings_security_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary,
                            )
                        }
                        SecurityInfoRow("Unity Ads SDK", "v${uiState.sdkVersion}", InterstitialBlue)
                        SecurityInfoRow("Encryption at Rest", "Android Keystore AES-256-GCM", StatusGreen)
                        SecurityInfoRow("Reporting API Auth", "Authorization Header (masked)", InkSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SecurityInfoRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkTertiary)
        Text(value, style = MaterialTheme.typography.labelSmall, color = valueColor)
    }
}
