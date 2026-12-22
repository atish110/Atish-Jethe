package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.data.SdkConnectionState
import com.example.ui.UnityAdsUiState
import com.example.ui.UnityAdsViewModel
import com.example.ui.components.StatusPillBadge
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.RevenueScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardWhite
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.InterstitialBlue
import com.example.ui.theme.InterstitialBlueSoft
import com.example.ui.theme.LightBackground
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.UnityAdsControlPanelTheme

class MainActivity : ComponentActivity() {
    private val viewModel: UnityAdsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UnityAdsControlPanelTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                UnityAdsControlPanelApp(
                    uiState = uiState,
                    viewModel = viewModel,
                )
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            viewModel.stopAllAds()
        }
        super.onDestroy()
    }
}

@Composable
private fun UnityAdsControlPanelApp(
    uiState: UnityAdsUiState,
    viewModel: UnityAdsViewModel,
) {
    val context = LocalContext.current
    val activity = context.findActivity()

    if (uiState.currentTab != AppTab.DASHBOARD) {
        BackHandler {
            viewModel.selectTab(AppTab.DASHBOARD)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground),
    ) {
        val useNavRail = maxWidth >= 600.dp

        val navItems = listOf(
            NavItemData(
                tab = AppTab.DASHBOARD,
                label = stringResource(R.string.nav_dashboard),
                selectedIcon = Icons.Filled.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard,
                testTag = "nav_tab_dashboard",
            ),
            NavItemData(
                tab = AppTab.REVENUE,
                label = stringResource(R.string.nav_revenue),
                selectedIcon = Icons.Filled.Analytics,
                unselectedIcon = Icons.Outlined.Analytics,
                testTag = "nav_tab_revenue",
            ),
            NavItemData(
                tab = AppTab.LOGS,
                label = stringResource(R.string.nav_logs),
                selectedIcon = Icons.Filled.Terminal,
                unselectedIcon = Icons.Outlined.Terminal,
                testTag = "nav_tab_logs",
            ),
            NavItemData(
                tab = AppTab.SETTINGS,
                label = stringResource(R.string.nav_settings),
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_tab_settings",
            ),
        )

        if (useNavRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = CardWhite,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    navItems.forEach { item ->
                        val selected = uiState.currentTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                )
                            },
                            label = { Text(item.label, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = InterstitialBlue,
                                selectedTextColor = InterstitialBlue,
                                indicatorColor = InterstitialBlueSoft,
                                unselectedIconColor = InkSecondary,
                                unselectedTextColor = InkSecondary,
                            ),
                            modifier = Modifier.testTag(item.testTag),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    AppHeaderBar(uiState = uiState)
                    TabContentArea(
                        uiState = uiState,
                        activity = activity,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = LightBackground,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Surface(color = CardWhite) {
                        Box(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                            AppHeaderBar(uiState = uiState)
                        }
                    }
                },
                bottomBar = {
                    Surface(
                        color = CardWhite,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, BorderLight),
                    ) {
                        NavigationBar(
                            containerColor = CardWhite,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            navItems.forEach { item ->
                                val selected = uiState.currentTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = InterstitialBlue,
                                        selectedTextColor = InterstitialBlue,
                                        indicatorColor = InterstitialBlueSoft,
                                        unselectedIconColor = InkSecondary,
                                        unselectedTextColor = InkSecondary,
                                    ),
                                    modifier = Modifier.testTag(item.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                TabContentArea(
                    uiState = uiState,
                    activity = activity,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun AppHeaderBar(uiState: UnityAdsUiState) {
    val (pillLabel, dotColor, bgColor, pulsing) = when (uiState.sdkConnectionState) {
        SdkConnectionState.INITIALIZED -> Quad("READY", StatusGreen, StatusGreenSoft, false)
        SdkConnectionState.INITIALIZING -> Quad("INIT", StatusAmber, StatusAmberSoft, true)
        SdkConnectionState.ERROR -> Quad("ERROR", StatusRed, StatusRedSoft, false)
        SdkConnectionState.NOT_INITIALIZED -> Quad("IDLE", InkSecondary, SoftSurface, false)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardWhite),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    color = CardWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(40.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_art_1797924742275),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.dashboard_header_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.dashboard_header_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            StatusPillBadge(
                label = pillLabel,
                dotColor = dotColor,
                containerColor = bgColor,
                pulsing = pulsing,
            )
        }
        HorizontalDivider(color = BorderLight)
    }
}

@Composable
private fun TabContentArea(
    uiState: UnityAdsUiState,
    activity: Activity?,
    viewModel: UnityAdsViewModel,
    modifier: Modifier = Modifier,
) {
    Crossfade(
        targetState = uiState.currentTab,
        label = "tabTransition",
        modifier = modifier,
    ) { tab ->
        when (tab) {
            AppTab.DASHBOARD -> DashboardScreen(
                uiState = uiState,
                activity = activity,
                onInitSdk = viewModel::initializeSdkOnly,
                onInterstitialClick = viewModel::onInterstitialButtonClick,
                onRewardedClick = viewModel::onRewardedButtonClick,
                onSelectRewardedSlot = viewModel::selectRewardedSlot,
                onBannerLoad = { act -> viewModel.loadAd(act, com.example.data.AdFormat.BANNER) },
                onBannerShow = { act -> viewModel.showAd(act, com.example.data.AdFormat.BANNER) },
                onBannerRemove = viewModel::dismissBanner,
                onStopAll = viewModel::stopAllAds,
                onDismissMessage = viewModel::dismissStatusMessage,
                onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                onOpenLogs = { viewModel.selectTab(AppTab.LOGS) },
                bannerViewProvider = { viewModel.getActiveBannerView() },
            )
            AppTab.REVENUE -> RevenueScreen(
                uiState = uiState,
                onSelectRange = viewModel::selectRevenueRange,
                onRefresh = viewModel::refreshRevenue,
                onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
            )
            AppTab.LOGS -> LogsScreen(
                uiState = uiState,
                activity = activity,
                onTestFormat = viewModel::loadAd,
                onSelectFilter = viewModel::setLogFilter,
                onClearLogs = viewModel::clearLogs,
                onBuildExport = viewModel::buildSanitizedLogExport,
                onLogsCopied = viewModel::notifyLogsCopied,
                onDismissMessage = viewModel::dismissStatusMessage,
            )
            AppTab.SETTINGS -> SettingsScreen(
                uiState = uiState,
                onGameIdChange = viewModel::updateDraftGameId,
                onInterstitialIdChange = viewModel::updateDraftInterstitialId,
                onRewardedIdChange = viewModel::updateDraftRewardedId,
                onAltRewardedIdChange = viewModel::updateDraftAltRewardedId,
                onBannerIdChange = viewModel::updateDraftBannerId,
                onTestModeChange = viewModel::updateDraftTestMode,
                onOrgCoreIdChange = viewModel::updateDraftOrgCoreId,
                onApiKeyChange = viewModel::updateDraftApiKey,
                onToggleMask = viewModel::toggleSecretMask,
                onSave = viewModel::saveSettings,
                onReset = viewModel::resetSettings,
                onDismissMessage = viewModel::dismissStatusMessage,
            )
        }
    }
}

private data class NavItemData(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
