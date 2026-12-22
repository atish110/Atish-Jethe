package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityLogEntry
import com.example.data.AdFormat
import com.example.data.LogFilter
import com.example.data.LogSeverity
import com.example.ui.UnityAdsUiState
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.SoftCard
import com.example.ui.theme.BannerTeal
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardWhite
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.InterstitialBlue
import com.example.ui.theme.InterstitialBlueSoft
import com.example.ui.theme.RewardedRed
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft

@Composable
fun LogsScreen(
    uiState: UnityAdsUiState,
    activity: Activity?,
    onTestFormat: (Activity, AdFormat) -> Unit,
    onSelectFilter: (LogFilter) -> Unit,
    onClearLogs: () -> Unit,
    onBuildExport: () -> String,
    onLogsCopied: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val visibleLogs = uiState.filteredLogs

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.logs_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary,
                    )
                    Text(
                        text = "${visibleLogs.size} events · credentials masked",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkTertiary,
                    )
                }
                Row {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(onBuildExport()))
                            onLogsCopied()
                        },
                        enabled = uiState.logs.isNotEmpty(),
                        modifier = Modifier.testTag("copy_logs_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_logs),
                            tint = if (uiState.logs.isNotEmpty()) InterstitialBlue else InkTertiary,
                        )
                    }
                    IconButton(
                        onClick = onClearLogs,
                        enabled = uiState.logs.isNotEmpty(),
                        modifier = Modifier.testTag("clear_logs_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_clear_logs),
                            tint = if (uiState.logs.isNotEmpty()) StatusRed else InkTertiary,
                        )
                    }
                }
            }

            // Quick test buttons per ad format
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { activity?.let { onTestFormat(it, AdFormat.INTERSTITIAL) } },
                    enabled = activity != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = InterstitialBlue),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("logs_test_interstitial_button"),
                ) {
                    Text(stringResource(R.string.btn_test_interstitial))
                }
                Button(
                    onClick = { activity?.let { onTestFormat(it, AdFormat.REWARDED) } },
                    enabled = activity != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RewardedRed),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("logs_test_rewarded_button"),
                ) {
                    Text(stringResource(R.string.btn_test_rewarded))
                }
                Button(
                    onClick = { activity?.let { onTestFormat(it, AdFormat.BANNER) } },
                    enabled = activity != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BannerTeal),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("logs_test_banner_button"),
                ) {
                    Text(stringResource(R.string.btn_test_banner))
                }
            }

            uiState.statusMessage?.let { msg ->
                InlineStatusBanner(message = msg, onDismiss = onDismissMessage)
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val filters = listOf(
                    LogFilter.ALL to stringResource(R.string.filter_all),
                    LogFilter.SDK to stringResource(R.string.filter_sdk),
                    LogFilter.ADS to stringResource(R.string.filter_ads),
                    LogFilter.REVENUE to stringResource(R.string.filter_revenue),
                    LogFilter.ERRORS to stringResource(R.string.filter_errors),
                )
                filters.forEach { (filter, label) ->
                    val selected = uiState.logFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InterstitialBlueSoft,
                            selectedLabelColor = InterstitialBlue,
                            containerColor = CardWhite,
                            labelColor = InkSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderLight,
                            selectedBorderColor = InterstitialBlue.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier.testTag("log_filter_${filter.name.lowercase()}"),
                    )
                }
            }

            if (visibleLogs.isEmpty()) {
                SoftCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(InterstitialBlueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Terminal,
                                contentDescription = null,
                                tint = InterstitialBlue,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.logs_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.logs_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkTertiary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("activity_logs_list"),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = visibleLogs, key = { it.id }) { entry ->
                        LogEventCard(entry = entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun LogEventCard(entry: ActivityLogEntry) {
    val (accent, badgeBg) = when (entry.severity) {
        LogSeverity.SUCCESS -> StatusGreen to StatusGreenSoft
        LogSeverity.WARNING -> StatusAmber to StatusAmberSoft
        LogSeverity.ERROR -> StatusRed to StatusRedSoft
        LogSeverity.INFO -> InterstitialBlue to InterstitialBlueSoft
    }

    SoftCard(cornerRadiusDp = 14, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = entry.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = entry.formattedTime(),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                    )
                }
                Text(
                    text = entry.message,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
                        color = InkPrimary,
                    ),
                )
            }
        }
    }
}
