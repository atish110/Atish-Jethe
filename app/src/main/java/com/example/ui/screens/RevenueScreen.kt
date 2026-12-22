package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyRevenuePoint
import com.example.data.RevenueRange
import com.example.data.RevenueReport
import com.example.data.RevenueUiState
import com.example.ui.UnityAdsUiState
import com.example.ui.components.SoftCard
import com.example.ui.theme.BannerTeal
import com.example.ui.theme.BannerTealSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardWhite
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.InterstitialBlue
import com.example.ui.theme.InterstitialBlueSoft
import com.example.ui.theme.RewardedRed
import com.example.ui.theme.RewardedRedSoft
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RevenueScreen(
    uiState: UnityAdsUiState,
    onSelectRange: (RevenueRange) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.revenue_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary,
                        )
                        Text(
                            text = stringResource(R.string.revenue_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkTertiary,
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        enabled = uiState.savedConfig.isReportingConfigured && uiState.revenueState !is RevenueUiState.Loading,
                        modifier = Modifier.testTag("refresh_revenue_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.revenue_btn_refresh),
                            tint = if (uiState.savedConfig.isReportingConfigured) InterstitialBlue else InkTertiary,
                        )
                    }
                }
            }

            // Date range chips
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RevenueRange.entries.forEach { range ->
                        val selected = uiState.revenueRange == range
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectRange(range) },
                            label = { Text(range.label) },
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
                            modifier = Modifier.testTag("revenue_range_${range.days}"),
                        )
                    }
                }
            }

            when (val rev = uiState.revenueState) {
                RevenueUiState.NotConfigured -> {
                    item {
                        EmptyReportingCard(onOpenSettings = onOpenSettings)
                    }
                }

                RevenueUiState.Loading -> {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = InterstitialBlue)
                                Text(
                                    text = "Fetching official Unity Monetization stats…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary,
                                )
                            }
                        }
                    }
                }

                is RevenueUiState.Error -> {
                    item {
                        Surface(
                            color = StatusRedSoft,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = StatusRed,
                                    )
                                    Text(
                                        text = "Could Not Load Revenue Stats",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StatusRed,
                                    )
                                }
                                Text(
                                    text = rev.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkPrimary,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onRefresh,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = InterstitialBlue),
                                    ) {
                                        Text("Retry")
                                    }
                                    Button(
                                        onClick = onOpenSettings,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CardWhite,
                                            contentColor = InkPrimary,
                                        ),
                                    ) {
                                        Text("Check Settings")
                                    }
                                }
                            }
                        }
                    }
                }

                is RevenueUiState.Loaded -> {
                    item {
                        RevenueMetricsGrid(report = rev.report)
                    }
                    item {
                        RevenueChartCard(points = rev.report.dailyPoints)
                    }
                    item {
                        val timeText = SimpleDateFormat("MMM d, HH:mm:ss", Locale.US)
                            .format(Date(rev.report.fetchedAtMs))
                        Text(
                            text = "Updated $timeText · Real data from Unity Operate Stats API. Test ads are excluded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkTertiary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RevenueMetricsGrid(report: RevenueReport) {
    val currency = NumberFormat.getCurrencyInstance(Locale.US)
    val integer = NumberFormat.getIntegerInstance(Locale.US)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RevenueMetricTile(
                label = stringResource(R.string.metric_impressions),
                value = integer.format(report.totalImpressions),
                icon = Icons.Outlined.Visibility,
                tint = InterstitialBlue,
                bgTint = InterstitialBlueSoft,
                modifier = Modifier.weight(1f),
            )
            RevenueMetricTile(
                label = stringResource(R.string.metric_revenue),
                value = currency.format(report.totalRevenueUsd),
                icon = Icons.Outlined.AttachMoney,
                tint = StatusGreen,
                bgTint = StatusGreenSoft,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RevenueMetricTile(
                label = stringResource(R.string.metric_ecpm),
                value = currency.format(report.ecpmUsd),
                icon = Icons.Outlined.TrendingUp,
                tint = BannerTeal,
                bgTint = BannerTealSoft,
                modifier = Modifier.weight(1f),
            )
            RevenueMetricTile(
                label = stringResource(R.string.metric_rewarded_completions),
                value = integer.format(report.rewardedCompletions),
                icon = Icons.Outlined.CardGiftcard,
                tint = RewardedRed,
                bgTint = RewardedRedSoft,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RevenueMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    bgTint: Color,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RevenueChartCard(points: List<DailyRevenuePoint>) {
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
                    text = stringResource(R.string.chart_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                )
                val maxVal = points.maxOfOrNull { it.revenueUsd } ?: 0.0
                Text(
                    text = "Peak: $${String.format(Locale.US, "%.2f", maxVal)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkTertiary,
                )
            }

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SoftSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.chart_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkTertiary,
                    )
                }
            } else {
                val maxRev = (points.maxOfOrNull { it.revenueUsd } ?: 1.0).coerceAtLeast(0.01)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                ) {
                    val gridLines = 4
                    for (i in 0..gridLines) {
                        val y = size.height * (i.toFloat() / gridLines)
                        drawLine(
                            color = BorderLight,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 2f,
                        )
                    }

                    val count = points.size
                    val slotWidth = size.width / count.toFloat()
                    val barWidth = (slotWidth * 0.62f).coerceIn(6f, 48f)

                    points.forEachIndexed { index, pt ->
                        val ratio = (pt.revenueUsd / maxRev).toFloat().coerceIn(0f, 1f)
                        val barHeight = (size.height * ratio).coerceAtLeast(if (pt.revenueUsd > 0) 6f else 2f)
                        val left = index * slotWidth + (slotWidth - barWidth) / 2f
                        val top = size.height - barHeight
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(InterstitialBlue, InterstitialBlue.copy(alpha = 0.6f)),
                                startY = top,
                                endY = size.height,
                            ),
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(8f, 8f),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = points.first().dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                    )
                    if (points.size > 2) {
                        Text(
                            text = points[points.size / 2].dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkTertiary,
                        )
                    }
                    Text(
                        text = points.last().dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyReportingCard(onOpenSettings: () -> Unit) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(InterstitialBlueSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Analytics,
                    contentDescription = null,
                    tint = InterstitialBlue,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.revenue_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.revenue_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = InterstitialBlue),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("revenue_open_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.revenue_btn_open_settings))
            }
        }
    }
}
