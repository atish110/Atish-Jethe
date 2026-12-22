package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityLogEntry
import com.example.data.AdFormat
import com.example.data.LogSeverity
import com.example.data.PlacementStatus
import com.example.data.SdkConnectionState
import com.example.ui.UnityAdsUiState
import com.example.ui.components.BannerPreviewCard
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SoftCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.BannerTeal
import com.example.ui.theme.BannerTealSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.InterstitialBlue
import com.example.ui.theme.InterstitialBlueDark
import com.example.ui.theme.InterstitialBlueSoft
import com.example.ui.theme.RewardedRed
import com.example.ui.theme.RewardedRedDark
import com.example.ui.theme.RewardedRedSoft
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import com.unity3d.services.banners.BannerView

@Composable
fun DashboardScreen(
    uiState: UnityAdsUiState,
    activity: Activity?,
    onInitSdk: () -> Unit,
    onInterstitialClick: (Activity) -> Unit,
    onRewardedClick: (Activity) -> Unit,
    onSelectRewardedSlot: (Boolean) -> Unit,
    onBannerLoad: (Activity) -> Unit,
    onBannerShow: (Activity) -> Unit,
    onBannerRemove: () -> Unit,
    onStopAll: () -> Unit,
    onDismissMessage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogs: () -> Unit,
    bannerViewProvider: () -> BannerView?,
    modifier: Modifier = Modifier,
) {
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
            // SDK & Last Result Overview Card
            item {
                SdkOverviewCard(
                    uiState = uiState,
                    onInitSdk = onInitSdk,
                    onStopAll = onStopAll,
                )
            }

            // Config Setup Prompt or Restart Warning
            if (!uiState.isSdkConfigured || uiState.requiresRestartForNewSdkConfig) {
                item {
                    val isMissing = !uiState.isSdkConfigured
                    Surface(
                        color = if (isMissing) InterstitialBlueSoft else StatusAmberSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            (if (isMissing) InterstitialBlue else StatusAmber).copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenSettings)
                            .testTag("config_prompt_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (isMissing) Icons.Outlined.Settings else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (isMissing) InterstitialBlue else StatusAmber,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (isMissing) {
                                    "Enter your Unity Game ID and Ad Unit IDs in Settings to start testing."
                                } else {
                                    stringResource(R.string.warning_restart_required)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open settings",
                                tint = if (isMissing) InterstitialBlue else StatusAmber,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Inline Feedback Banner
            item {
                AnimatedVisibility(
                    visible = uiState.statusMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    uiState.statusMessage?.let { msg ->
                        InlineStatusBanner(
                            message = msg,
                            onDismiss = onDismissMessage,
                        )
                    }
                }
            }

            // 3 Placement Status Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlacementStatusMiniCard(
                        title = "Interstitial",
                        status = uiState.interstitialStatus,
                        accent = InterstitialBlue,
                        modifier = Modifier.weight(1f),
                    )
                    PlacementStatusMiniCard(
                        title = "Rewarded",
                        status = uiState.rewardedStatus,
                        accent = RewardedRed,
                        modifier = Modifier.weight(1f),
                    )
                    PlacementStatusMiniCard(
                        title = "Banner",
                        status = uiState.bannerStatus,
                        accent = BannerTeal,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // TWO LARGE PRIMARY ACTION BUTTONS: BLUE INTERSTITIAL & RED REWARDED
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BigAdActionButton(
                        title = if (uiState.interstitialStatus == PlacementStatus.READY) {
                            stringResource(R.string.btn_show_interstitial)
                        } else {
                            stringResource(R.string.btn_interstitial)
                        },
                        subtitle = when (uiState.interstitialStatus) {
                            PlacementStatus.LOADING -> "Loading ad…"
                            PlacementStatus.READY -> "Ready · Tap to show"
                            PlacementStatus.SHOWING -> "Displaying…"
                            PlacementStatus.COMPLETED -> "Done · Tap to reload"
                            PlacementStatus.ERROR -> "Failed · Tap to retry"
                            PlacementStatus.IDLE -> "Tap to load ad"
                        },
                        icon = if (uiState.interstitialStatus == PlacementStatus.READY) {
                            Icons.Rounded.Visibility
                        } else {
                            Icons.Outlined.PlayCircle
                        },
                        containerColor = InterstitialBlue,
                        pressedHintColor = InterstitialBlueDark,
                        isLoading = uiState.interstitialStatus == PlacementStatus.LOADING,
                        enabled = activity != null && uiState.interstitialStatus != PlacementStatus.SHOWING,
                        onClick = { activity?.let(onInterstitialClick) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("interstitial_action_button"),
                    )

                    BigAdActionButton(
                        title = if (uiState.rewardedStatus == PlacementStatus.READY) {
                            stringResource(R.string.btn_show_rewarded)
                        } else {
                            stringResource(R.string.btn_rewarded)
                        },
                        subtitle = when (uiState.rewardedStatus) {
                            PlacementStatus.LOADING -> "Loading ad…"
                            PlacementStatus.READY -> "Ready · Watch voluntarily"
                            PlacementStatus.SHOWING -> "Watching…"
                            PlacementStatus.COMPLETED -> "Rewarded · Reload"
                            PlacementStatus.ERROR -> "Failed · Tap to retry"
                            PlacementStatus.IDLE -> "Tap to load ad"
                        },
                        icon = if (uiState.rewardedStatus == PlacementStatus.READY) {
                            Icons.Rounded.CardGiftcard
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        containerColor = RewardedRed,
                        pressedHintColor = RewardedRedDark,
                        isLoading = uiState.rewardedStatus == PlacementStatus.LOADING,
                        enabled = activity != null && uiState.rewardedStatus != PlacementStatus.SHOWING,
                        onClick = { activity?.let(onRewardedClick) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rewarded_action_button"),
                    )
                }
            }

            // Active Placement Switcher for Rewarded IDs (BP_Rewarded_Android / Atish_Jethe)
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Configured Placements (App: atod · ${uiState.savedConfig.gameId})",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PlacementTogglePill(
                                label = uiState.savedConfig.rewardedAdUnitId.ifBlank { "BP_Rewarded_Android" },
                                selected = !uiState.savedConfig.useAltRewarded,
                                onClick = { onSelectRewardedSlot(false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rewarded_slot_primary_chip"),
                            )
                            PlacementTogglePill(
                                label = uiState.savedConfig.altRewardedAdUnitId.ifBlank { "Atish_Jethe" },
                                selected = uiState.savedConfig.useAltRewarded,
                                onClick = { onSelectRewardedSlot(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rewarded_slot_alt_chip"),
                            )
                        }
                        Text(
                            text = "Interstitial: ${uiState.savedConfig.placementIdFor(AdFormat.INTERSTITIAL)}  ·  Active Rewarded: ${uiState.savedConfig.activeRewardedId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkTertiary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // In-App Rewards Counter Card
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RewardedRedSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = RewardedRed,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_rewards_earned),
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary,
                            )
                            Text(
                                text = stringResource(R.string.label_rewards_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkTertiary,
                            )
                        }
                        Text(
                            text = uiState.rewardsEarned.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = RewardedRed,
                            modifier = Modifier.testTag("rewards_earned_count"),
                        )
                    }
                }
            }

            // Banner Ad Control Card
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BannerTealSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ViewAgenda,
                                        contentDescription = null,
                                        tint = BannerTeal,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.label_banner_section),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary,
                                    )
                                    Text(
                                        text = "Unit: ${uiState.savedConfig.placementIdFor(AdFormat.BANNER)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkTertiary,
                                    )
                                }
                            }
                            StatusBadgeMini(status = uiState.bannerStatus)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (uiState.bannerStatus == PlacementStatus.READY) {
                                Button(
                                    onClick = { activity?.let(onBannerShow) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BannerTeal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("show_banner_button"),
                                ) {
                                    Text(stringResource(R.string.btn_banner_show))
                                }
                            } else {
                                Button(
                                    onClick = { activity?.let(onBannerLoad) },
                                    enabled = activity != null && uiState.bannerStatus != PlacementStatus.LOADING,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BannerTeal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("load_banner_button"),
                                ) {
                                    if (uiState.bannerStatus == PlacementStatus.LOADING) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Loading…")
                                    } else {
                                        Text(stringResource(R.string.btn_banner_load))
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onBannerRemove,
                                enabled = uiState.isBannerVisible || uiState.bannerStatus == PlacementStatus.READY,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderStrong),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dismiss_banner_control_button"),
                            ) {
                                Text(stringResource(R.string.btn_banner_remove), color = InkSecondary)
                            }
                        }
                    }
                }
            }

            // Live Banner Preview Card
            item {
                AnimatedVisibility(
                    visible = uiState.isBannerVisible,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    BannerPreviewCard(
                        bannerViewProvider = bannerViewProvider,
                        bannerVersion = uiState.activeBannerVersion,
                        onRemoveBanner = onBannerRemove,
                    )
                }
            }

            // Recent Activity Card
            item {
                RecentLogsCard(
                    logs = uiState.logs.take(3),
                    onOpenLogs = onOpenLogs,
                )
            }

            // Safety & Compliance Notice
            item {
                SafetyNoticeCard()
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SdkOverviewCard(
    uiState: UnityAdsUiState,
    onInitSdk: () -> Unit,
    onStopAll: () -> Unit,
) {
    val (sdkColor, sdkBg) = when (uiState.sdkConnectionState) {
        SdkConnectionState.INITIALIZED -> StatusGreen to StatusGreenSoft
        SdkConnectionState.INITIALIZING -> StatusAmber to StatusAmberSoft
        SdkConnectionState.ERROR -> StatusRed to StatusRedSoft
        SdkConnectionState.NOT_INITIALIZED -> InkSecondary to SoftSurface
    }

    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.label_sdk_status),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkTertiary,
                    )
                    Text(
                        text = uiState.sdkConnectionState.label,
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary,
                    )
                }
                StatusPillBadge(
                    label = if (uiState.savedConfig.testMode) {
                        stringResource(R.string.label_test_mode_on)
                    } else {
                        stringResource(R.string.label_test_mode_off)
                    },
                    dotColor = if (uiState.savedConfig.testMode) StatusGreen else StatusAmber,
                    containerColor = if (uiState.savedConfig.testMode) StatusGreenSoft else StatusAmberSoft,
                    pulsing = uiState.sdkConnectionState == SdkConnectionState.INITIALIZING,
                )
            }

            HorizontalDivider(color = BorderLight)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_last_result),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkTertiary,
                    )
                    Text(
                        text = uiState.lastAdResult,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (uiState.isOnline) Icons.Outlined.CloudQueue else Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = if (uiState.isOnline) sdkColor else StatusRed,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (uiState.isOnline) "Online" else "Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.isOnline) InkSecondary else StatusRed,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onInitSdk,
                    enabled = uiState.sdkConnectionState != SdkConnectionState.INITIALIZING,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.sdkConnectionState == SdkConnectionState.INITIALIZED) sdkBg else InterstitialBlueSoft,
                        contentColor = if (uiState.sdkConnectionState == SdkConnectionState.INITIALIZED) sdkColor else InterstitialBlue,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("init_sdk_button"),
                ) {
                    if (uiState.sdkConnectionState == SdkConnectionState.INITIALIZING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = InterstitialBlue,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Initializing…")
                    } else {
                        Text(
                            text = if (uiState.sdkConnectionState == SdkConnectionState.INITIALIZED) {
                                "SDK v${uiState.sdkVersion} Connected"
                            } else {
                                stringResource(R.string.btn_init_sdk)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onStopAll,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkSecondary),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("stop_all_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_stop))
                }
            }
        }
    }
}

@Composable
private fun PlacementStatusMiniCard(
    title: String,
    status: PlacementStatus,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier = modifier, cornerRadiusDp = 16) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            StatusBadgeMini(status = status)
        }
    }
}

@Composable
private fun StatusBadgeMini(status: PlacementStatus) {
    val (color, bg) = when (status) {
        PlacementStatus.READY, PlacementStatus.COMPLETED -> StatusGreen to StatusGreenSoft
        PlacementStatus.LOADING, PlacementStatus.SHOWING -> InterstitialBlue to InterstitialBlueSoft
        PlacementStatus.ERROR -> StatusRed to StatusRedSoft
        PlacementStatus.IDLE -> InkTertiary to SoftSurface
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun BigAdActionButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    pressedHintColor: Color,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled && !isLoading,
        color = if (enabled) containerColor else pressedHintColor.copy(alpha = 0.5f),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 6.dp,
        modifier = modifier.height(128.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlacementTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = if (selected) RewardedRedSoft else SoftSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) RewardedRed else BorderLight,
        ),
        modifier = modifier.height(48.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) RewardedRedDark else InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecentLogsCard(
    logs: List<ActivityLogEntry>,
    onOpenLogs: () -> Unit,
) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = InterstitialBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.label_recent_logs),
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                    )
                }
                TextButton(
                    onClick = onOpenLogs,
                    modifier = Modifier.testTag("view_all_logs_button"),
                ) {
                    Text(
                        text = stringResource(R.string.btn_view_all),
                        color = InterstitialBlue,
                    )
                }
            }
            if (logs.isEmpty()) {
                Text(
                    text = "No events yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkTertiary,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    logs.forEach { entry ->
                        val dotColor = when (entry.severity) {
                            LogSeverity.SUCCESS -> StatusGreen
                            LogSeverity.WARNING -> StatusAmber
                            LogSeverity.ERROR -> StatusRed
                            LogSeverity.INFO -> InterstitialBlue
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SoftSurface)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = entry.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = dotColor,
                                    )
                                    Text(
                                        text = entry.formattedTime(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkTertiary,
                                    )
                                }
                                Text(
                                    text = entry.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
