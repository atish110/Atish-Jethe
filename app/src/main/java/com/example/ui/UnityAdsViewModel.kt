package com.example.ui

import android.app.Activity
import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.UnityAdsEventCallbacks
import com.example.ads.UnityAdsManager
import com.example.data.ActivityLogEntry
import com.example.data.AdFormat
import com.example.data.AppTab
import com.example.data.ConfigRepository
import com.example.data.ConfigValidationErrors
import com.example.data.ConfigValidator
import com.example.data.CredentialSanitizer
import com.example.data.LogCategory
import com.example.data.LogFilter
import com.example.data.LogSeverity
import com.example.data.PlacementStatus
import com.example.data.RevenueRange
import com.example.data.RevenueUiState
import com.example.data.SdkConnectionState
import com.example.data.UnityAdsConfig
import com.example.data.UnityAdsErrorAdvisor
import com.example.data.UnityMonetizationApiClient
import com.example.network.NetworkMonitor
import com.unity3d.services.banners.BannerView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class BannerMessage(
    val text: String,
    val severity: LogSeverity,
)

data class UnityAdsUiState(
    val currentTab: AppTab = AppTab.DASHBOARD,
    val savedConfig: UnityAdsConfig = UnityAdsConfig(),
    val draftConfig: UnityAdsConfig = UnityAdsConfig(),
    val isConfigLoaded: Boolean = false,
    val validationErrors: ConfigValidationErrors = ConfigValidationErrors(),
    val sdkConnectionState: SdkConnectionState = SdkConnectionState.NOT_INITIALIZED,
    val interstitialStatus: PlacementStatus = PlacementStatus.IDLE,
    val rewardedStatus: PlacementStatus = PlacementStatus.IDLE,
    val bannerStatus: PlacementStatus = PlacementStatus.IDLE,
    val lastAdResult: String = "No ad requests yet",
    val rewardsEarned: Int = 0,
    val isOnline: Boolean = true,
    val sdkVersion: String = "4.22.0",
    val activeBannerVersion: Int = 0,
    val isBannerVisible: Boolean = false,
    val statusMessage: BannerMessage? = null,
    val logs: List<ActivityLogEntry> = emptyList(),
    val logFilter: LogFilter = LogFilter.ALL,
    val maskSecrets: Boolean = true,
    val requiresRestartForNewSdkConfig: Boolean = false,
    val revenueRange: RevenueRange = RevenueRange.SEVEN_DAYS,
    val revenueState: RevenueUiState = RevenueUiState.NotConfigured,
) {
    val isDirty: Boolean
        get() = draftConfig != savedConfig

    val isSdkConfigured: Boolean
        get() = savedConfig.isSdkConfigured

    val filteredLogs: List<ActivityLogEntry>
        get() = when (logFilter) {
            LogFilter.ALL -> logs
            LogFilter.SDK -> logs.filter { it.category == LogCategory.SDK || it.category == LogCategory.NETWORK }
            LogFilter.ADS -> logs.filter { it.category == LogCategory.AD }
            LogFilter.REVENUE -> logs.filter { it.category == LogCategory.REVENUE }
            LogFilter.ERRORS -> logs.filter { it.severity == LogSeverity.ERROR }
        }

    fun statusFor(format: AdFormat): PlacementStatus = when (format) {
        AdFormat.INTERSTITIAL -> interstitialStatus
        AdFormat.REWARDED -> rewardedStatus
        AdFormat.BANNER -> bannerStatus
    }
}

class UnityAdsViewModel(application: Application) : AndroidViewModel(application) {

    private val configRepository = ConfigRepository(application.applicationContext)
    private val networkMonitor = NetworkMonitor(application.applicationContext)
    private val adsManager = UnityAdsManager(application.applicationContext)
    private val reportingClient = UnityMonetizationApiClient()

    private val logIdGen = AtomicLong(1L)
    private val formatTokens = mutableMapOf(
        AdFormat.INTERSTITIAL to AtomicInteger(0),
        AdFormat.REWARDED to AtomicInteger(0),
        AdFormat.BANNER to AtomicInteger(0),
    )
    private val lastRequestAtMs = mutableMapOf<AdFormat, Long>()
    private var currentBannerRef: BannerView? = null

    private val _uiState = MutableStateFlow(
        UnityAdsUiState(
            sdkVersion = adsManager.getSdkVersion(),
            sdkConnectionState = if (adsManager.isSdkInitialized()) {
                SdkConnectionState.INITIALIZED
            } else {
                SdkConnectionState.NOT_INITIALIZED
            },
        ),
    )
    val uiState: StateFlow<UnityAdsUiState> = _uiState.asStateFlow()

    init {
        networkMonitor.start()
        observeNetwork()
        observeSavedConfig()
        observeRewards()
        appendLog(
            tag = "SYSTEM",
            message = "Unity Ads Control Panel ready. SDK v${adsManager.getSdkVersion()} loaded.",
            category = LogCategory.SYSTEM,
            severity = LogSeverity.INFO,
        )
    }

    private fun observeNetwork() {
        viewModelScope.launch {
            var previous: Boolean? = null
            networkMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
                if (previous != null && previous != online) {
                    appendLog(
                        tag = "NETWORK",
                        message = if (online) "Internet connection restored." else "Internet connection lost.",
                        category = LogCategory.NETWORK,
                        severity = if (online) LogSeverity.SUCCESS else LogSeverity.WARNING,
                    )
                }
                previous = online
            }
        }
    }

    private fun observeSavedConfig() {
        viewModelScope.launch {
            configRepository.configFlow.collect { stored ->
                _uiState.update { state ->
                    val shouldSyncDraft = !state.isConfigLoaded
                    val needsRestart = adsManager.requiresRestartForConfig(stored.gameId, stored.testMode)
                    val nextRevenueState = if (!stored.isReportingConfigured) {
                        RevenueUiState.NotConfigured
                    } else if (state.revenueState is RevenueUiState.NotConfigured) {
                        RevenueUiState.NotConfigured
                    } else {
                        state.revenueState
                    }
                    state.copy(
                        savedConfig = stored,
                        draftConfig = if (shouldSyncDraft) stored else state.draftConfig,
                        isConfigLoaded = true,
                        requiresRestartForNewSdkConfig = needsRestart,
                        revenueState = nextRevenueState,
                    )
                }
            }
        }
    }

    private fun observeRewards() {
        viewModelScope.launch {
            configRepository.rewardsEarnedFlow.collect { count ->
                _uiState.update { it.copy(rewardsEarned = count) }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
        if (tab == AppTab.REVENUE) {
            val state = _uiState.value
            if (state.savedConfig.isReportingConfigured && state.revenueState is RevenueUiState.NotConfigured) {
                refreshRevenue()
            }
        }
    }

    // --- Configuration Editing ---

    fun updateDraftGameId(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(12)
        _uiState.update {
            it.copy(
                draftConfig = it.draftConfig.copy(gameId = digitsOnly),
                validationErrors = it.validationErrors.copy(gameIdError = null),
            )
        }
    }

    fun updateDraftInterstitialId(value: String) {
        _uiState.update {
            it.copy(
                draftConfig = it.draftConfig.copy(interstitialAdUnitId = value),
                validationErrors = it.validationErrors.copy(interstitialError = null),
            )
        }
    }

    fun updateDraftRewardedId(value: String) {
        _uiState.update {
            it.copy(
                draftConfig = it.draftConfig.copy(rewardedAdUnitId = value),
                validationErrors = it.validationErrors.copy(rewardedError = null),
            )
        }
    }

    fun updateDraftAltRewardedId(value: String) {
        _uiState.update {
            it.copy(draftConfig = it.draftConfig.copy(altRewardedAdUnitId = value))
        }
    }

    fun selectRewardedSlot(useAlt: Boolean) {
        val state = _uiState.value
        if (state.savedConfig.useAltRewarded == useAlt) return
        val updated = state.savedConfig.copy(useAltRewarded = useAlt)
        formatTokens.getValue(AdFormat.REWARDED).incrementAndGet()
        _uiState.update {
            it.copy(
                savedConfig = updated,
                draftConfig = it.draftConfig.copy(useAltRewarded = useAlt),
                rewardedStatus = PlacementStatus.IDLE,
                lastAdResult = "Rewarded unit: ${updated.activeRewardedId}",
            )
        }
        viewModelScope.launch { configRepository.saveConfig(updated) }
        appendLog(
            tag = "CONFIG",
            message = "Switched active Rewarded placement to ${CredentialSanitizer.maskId(updated.activeRewardedId)}.",
            category = LogCategory.CONFIG,
            severity = LogSeverity.INFO,
        )
    }

    fun updateDraftBannerId(value: String) {
        _uiState.update {
            it.copy(
                draftConfig = it.draftConfig.copy(bannerAdUnitId = value),
                validationErrors = it.validationErrors.copy(bannerError = null),
            )
        }
    }

    fun updateDraftTestMode(enabled: Boolean) {
        _uiState.update {
            it.copy(draftConfig = it.draftConfig.copy(testMode = enabled))
        }
    }

    fun updateDraftOrgCoreId(value: String) {
        _uiState.update {
            it.copy(draftConfig = it.draftConfig.copy(organizationCoreId = value))
        }
    }

    fun updateDraftApiKey(value: String) {
        _uiState.update {
            it.copy(draftConfig = it.draftConfig.copy(monetizationApiKey = value))
        }
    }

    fun toggleSecretMask() {
        _uiState.update { it.copy(maskSecrets = !it.maskSecrets) }
    }

    fun saveSettings() {
        val draft = _uiState.value.draftConfig
        val errors = ConfigValidator.validateAll(draft)
        if (!errors.isValid) {
            _uiState.update {
                it.copy(
                    validationErrors = errors,
                    statusMessage = BannerMessage(errors.firstError ?: "Invalid settings.", LogSeverity.ERROR),
                )
            }
            return
        }

        val normalized = draft.copy(
            gameId = draft.gameId.trim(),
            interstitialAdUnitId = draft.interstitialAdUnitId.trim(),
            rewardedAdUnitId = draft.rewardedAdUnitId.trim(),
            altRewardedAdUnitId = draft.altRewardedAdUnitId.trim(),
            bannerAdUnitId = draft.bannerAdUnitId.trim(),
            organizationCoreId = draft.organizationCoreId.trim(),
            monetizationApiKey = draft.monetizationApiKey.trim(),
        )
        viewModelScope.launch {
            configRepository.saveConfig(normalized)
            val needsRestart = adsManager.requiresRestartForConfig(normalized.gameId, normalized.testMode)
            _uiState.update {
                it.copy(
                    savedConfig = normalized,
                    draftConfig = normalized,
                    validationErrors = ConfigValidationErrors(),
                    requiresRestartForNewSdkConfig = needsRestart,
                    revenueState = if (!normalized.isReportingConfigured) RevenueUiState.NotConfigured else it.revenueState,
                    statusMessage = BannerMessage(
                        "Configuration encrypted and saved locally.",
                        LogSeverity.SUCCESS,
                    ),
                )
            }
            appendLog(
                tag = "CONFIG",
                message = "Saved encrypted config (Game ID ${CredentialSanitizer.maskId(normalized.gameId)}, Test Mode ${if (normalized.testMode) "ON" else "OFF"}).",
                category = LogCategory.CONFIG,
                severity = LogSeverity.SUCCESS,
            )
        }
    }

    fun resetSettings() {
        stopAllAds()
        viewModelScope.launch {
            configRepository.clearConfig()
            val fresh = UnityAdsConfig()
            _uiState.update {
                it.copy(
                    savedConfig = fresh,
                    draftConfig = fresh,
                    validationErrors = ConfigValidationErrors(),
                    revenueState = RevenueUiState.NotConfigured,
                    statusMessage = BannerMessage("Configuration reset to defaults.", LogSeverity.INFO),
                )
            }
            appendLog(
                tag = "CONFIG",
                message = "Configuration cleared (Test Mode restored to ON).",
                category = LogCategory.CONFIG,
                severity = LogSeverity.INFO,
            )
        }
    }

    // --- SDK Initialization & Ad Controls ---

    fun initializeSdkOnly() {
        val config = _uiState.value.savedConfig
        val gameError = ConfigValidator.validateGameId(config.gameId)
        if (gameError != null) {
            setStatusBanner(gameError, LogSeverity.ERROR)
            appendLog("SDK INIT", gameError, LogCategory.CONFIG, LogSeverity.ERROR)
            return
        }
        if (!checkOnlineAndWarn()) return
        ensureInitialized(config) {}
    }

    fun onInterstitialButtonClick(activity: Activity) {
        when (_uiState.value.interstitialStatus) {
            PlacementStatus.READY -> showAd(activity, AdFormat.INTERSTITIAL)
            PlacementStatus.LOADING, PlacementStatus.SHOWING -> Unit
            else -> loadAd(activity, AdFormat.INTERSTITIAL)
        }
    }

    fun onRewardedButtonClick(activity: Activity) {
        when (_uiState.value.rewardedStatus) {
            PlacementStatus.READY -> showAd(activity, AdFormat.REWARDED)
            PlacementStatus.LOADING, PlacementStatus.SHOWING -> Unit
            else -> loadAd(activity, AdFormat.REWARDED)
        }
    }

    fun loadAd(activity: Activity, format: AdFormat) {
        val config = _uiState.value.savedConfig
        val gameError = ConfigValidator.validateGameId(config.gameId)
        if (gameError != null) {
            setStatusBanner("$gameError Open Settings to configure.", LogSeverity.ERROR)
            updateLastResult("Missing Game ID (${format.shortLabel})")
            appendLog("CONFIG", gameError, LogCategory.CONFIG, LogSeverity.ERROR)
            return
        }

        if (!checkOnlineAndWarn()) {
            updateFormatStatus(format, PlacementStatus.ERROR)
            updateLastResult("${format.shortLabel}: Offline")
            return
        }

        // Prevent repeated automatic rapid requests (3-second cooldown per format)
        val now = SystemClock.elapsedRealtime()
        val last = lastRequestAtMs[format] ?: 0L
        if (now - last < REQUEST_COOLDOWN_MS && _uiState.value.statusFor(format) != PlacementStatus.READY) {
            setStatusBanner("Please wait a moment before requesting another ${format.shortLabel} ad.", LogSeverity.WARNING)
            return
        }
        lastRequestAtMs[format] = now

        val token = formatTokens.getValue(format).incrementAndGet()
        val isCancelled = { formatTokens.getValue(format).get() != token }
        val placementId = config.placementIdFor(format)

        updateFormatStatus(format, PlacementStatus.LOADING)
        updateLastResult("Loading ${format.shortLabel}…")

        ensureInitialized(config) {
            if (isCancelled()) return@ensureInitialized
            appendLog(
                tag = "AD LOAD",
                message = "Loading ${format.displayName} (placement ${CredentialSanitizer.maskId(placementId)})…",
                category = LogCategory.AD,
                severity = LogSeverity.INFO,
            )
            adsManager.loadAd(
                activity = activity,
                adUnitId = placementId,
                format = format,
                isCancelled = isCancelled,
                callbacks = createCallbacks(format, token),
            )
        }
    }

    fun showAd(activity: Activity, format: AdFormat) {
        val config = _uiState.value.savedConfig
        if (_uiState.value.statusFor(format) != PlacementStatus.READY) return

        if (format == AdFormat.BANNER) {
            if (currentBannerRef == null) {
                updateFormatStatus(AdFormat.BANNER, PlacementStatus.ERROR)
                setStatusBanner("Banner is unavailable. Load it again.", LogSeverity.WARNING)
                return
            }
            _uiState.update {
                it.copy(
                    bannerStatus = PlacementStatus.SHOWING,
                    isBannerVisible = true,
                    activeBannerVersion = it.activeBannerVersion + 1,
                    lastAdResult = "Banner displayed (${nowShort()})",
                    statusMessage = BannerMessage("Banner Ad displayed.", LogSeverity.SUCCESS),
                )
            }
            appendLog("AD SHOW", "Banner Ad mounted by user action.", LogCategory.AD, LogSeverity.SUCCESS)
            return
        }

        val token = formatTokens.getValue(format).get()
        updateFormatStatus(format, PlacementStatus.SHOWING)
        updateLastResult("Showing ${format.shortLabel}…")
        adsManager.showFullscreenAd(
            activity = activity,
            adUnitId = config.placementIdFor(format),
            format = format,
            callbacks = createCallbacks(format, token),
        )
    }

    fun dismissBanner() {
        clearBannerRef()
        updateFormatStatus(AdFormat.BANNER, PlacementStatus.IDLE)
        updateLastResult("Banner removed (${nowShort()})")
        appendLog("AD STOP", "Banner Ad destroyed and removed.", LogCategory.AD, LogSeverity.INFO)
    }

    fun stopAllAds() {
        AdFormat.entries.forEach { formatTokens.getValue(it).incrementAndGet() }
        clearBannerRef()
        _uiState.update {
            it.copy(
                interstitialStatus = PlacementStatus.IDLE,
                rewardedStatus = PlacementStatus.IDLE,
                bannerStatus = PlacementStatus.IDLE,
                lastAdResult = "Stopped (${nowShort()})",
                statusMessage = BannerMessage("Active ad requests cancelled.", LogSeverity.INFO),
            )
        }
        appendLog("STOP", "All pending ad requests stopped.", LogCategory.SYSTEM, LogSeverity.WARNING)
    }

    fun getActiveBannerView(): BannerView? = currentBannerRef

    // --- Revenue Reporting API ---

    fun selectRevenueRange(range: RevenueRange) {
        _uiState.update { it.copy(revenueRange = range) }
        if (_uiState.value.savedConfig.isReportingConfigured) {
            refreshRevenue()
        }
    }

    fun refreshRevenue() {
        val state = _uiState.value
        val config = state.savedConfig
        if (!config.isReportingConfigured) {
            _uiState.update { it.copy(revenueState = RevenueUiState.NotConfigured) }
            return
        }
        if (!checkOnlineAndWarn()) {
            _uiState.update { it.copy(revenueState = RevenueUiState.Error("No active internet connection.")) }
            return
        }

        _uiState.update { it.copy(revenueState = RevenueUiState.Loading) }
        appendLog(
            tag = "REVENUE",
            message = "Fetching Unity Monetization stats for last ${state.revenueRange.days} days…",
            category = LogCategory.REVENUE,
            severity = LogSeverity.INFO,
        )

        viewModelScope.launch {
            val result = reportingClient.fetchRevenueReport(
                organizationCoreId = config.organizationCoreId,
                apiKey = config.monetizationApiKey,
                gameIdFilter = config.gameId.takeIf { it.isNotBlank() },
                range = state.revenueRange,
            )
            result.onSuccess { report ->
                _uiState.update { it.copy(revenueState = RevenueUiState.Loaded(report)) }
                appendLog(
                    tag = "REVENUE",
                    message = "Stats loaded: ${report.totalImpressions} impressions, $${String.format(Locale.US, "%.2f", report.totalRevenueUsd)} est. revenue.",
                    category = LogCategory.REVENUE,
                    severity = LogSeverity.SUCCESS,
                )
            }.onFailure { err ->
                val msg = CredentialSanitizer.redactMessage(
                    err.message ?: "Failed to fetch Unity reporting stats.",
                    config.monetizationApiKey,
                    config.organizationCoreId,
                )
                _uiState.update { it.copy(revenueState = RevenueUiState.Error(msg)) }
                appendLog("REV ERR", msg, LogCategory.ERROR, LogSeverity.ERROR)
            }
        }
    }

    // --- Logs ---

    fun setLogFilter(filter: LogFilter) {
        _uiState.update { it.copy(logFilter = filter) }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    fun buildSanitizedLogExport(): String {
        val state = _uiState.value
        val header = buildString {
            appendLine("=== Unity Ads Control Panel Logs (Sanitized) ===")
            appendLine("SDK Version: ${state.sdkVersion}")
            appendLine("Game ID: ${CredentialSanitizer.maskId(state.savedConfig.gameId)}")
            appendLine("Test Mode: ${if (state.savedConfig.testMode) "ON" else "OFF"}")
            appendLine("Rewards Earned: ${state.rewardsEarned}")
            appendLine("------------------------------------------------")
        }
        return header + state.logs.asReversed().joinToString("\n") { it.toExportLine() }.ifEmpty { "(no logs)" }
    }

    fun notifyLogsCopied() {
        setStatusBanner("Sanitized logs copied to clipboard.", LogSeverity.SUCCESS)
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    // --- Internals ---

    private fun ensureInitialized(
        config: UnityAdsConfig,
        onReady: () -> Unit,
    ) {
        if (adsManager.isSdkInitialized()) {
            _uiState.update { it.copy(sdkConnectionState = SdkConnectionState.INITIALIZED) }
            onReady()
            return
        }

        _uiState.update {
            it.copy(
                sdkConnectionState = SdkConnectionState.INITIALIZING,
                statusMessage = BannerMessage("Initializing Unity Ads SDK…", LogSeverity.INFO),
            )
        }
        appendLog(
            tag = "SDK INIT",
            message = "Initializing Unity Ads SDK (Game ID ${CredentialSanitizer.maskId(config.gameId)}, Test Mode ${if (config.testMode) "ON" else "OFF"})…",
            category = LogCategory.SDK,
            severity = LogSeverity.INFO,
        )
        adsManager.initialize(
            gameId = config.gameId,
            testMode = config.testMode,
            callbacks = object : UnityAdsEventCallbacks {
                override fun onInitComplete() {
                    _uiState.update {
                        it.copy(
                            sdkConnectionState = SdkConnectionState.INITIALIZED,
                            requiresRestartForNewSdkConfig = adsManager.requiresRestartForConfig(
                                it.savedConfig.gameId,
                                it.savedConfig.testMode,
                            ),
                        )
                    }
                    appendLog(
                        tag = "SDK INIT",
                        message = "onInitializationComplete · Unity Ads SDK v${adsManager.getSdkVersion()} connected.",
                        category = LogCategory.SDK,
                        severity = LogSeverity.SUCCESS,
                    )
                    onReady()
                }

                override fun onInitFailed(errorName: String, message: String) {
                    val tip = UnityAdsErrorAdvisor.tipFor(errorName, message)
                    _uiState.update {
                        it.copy(
                            sdkConnectionState = SdkConnectionState.ERROR,
                            interstitialStatus = if (it.interstitialStatus == PlacementStatus.LOADING) PlacementStatus.ERROR else it.interstitialStatus,
                            rewardedStatus = if (it.rewardedStatus == PlacementStatus.LOADING) PlacementStatus.ERROR else it.rewardedStatus,
                            bannerStatus = if (it.bannerStatus == PlacementStatus.LOADING) PlacementStatus.ERROR else it.bannerStatus,
                            lastAdResult = "SDK init failed: $errorName (${nowShort()})",
                            statusMessage = BannerMessage("SDK init failed ($errorName): $message\nFix: $tip", LogSeverity.ERROR),
                        )
                    }
                    appendLog(
                        tag = "SDK ERR",
                        message = "onInitializationFailed [$errorName]: $message | Fix: $tip",
                        category = LogCategory.ERROR,
                        severity = LogSeverity.ERROR,
                    )
                }

                override fun onAdLoaded(format: AdFormat) = Unit
                override fun onAdFailedToLoad(format: AdFormat, errorName: String, message: String) = Unit
                override fun onAdShowStart(format: AdFormat) = Unit
                override fun onAdShowClick(format: AdFormat) = Unit
                override fun onAdShowComplete(format: AdFormat, completionState: String) = Unit
                override fun onAdShowFailure(format: AdFormat, errorName: String, message: String) = Unit
                override fun onBannerReady(bannerView: BannerView) = Unit
                override fun onBannerShown() = Unit
                override fun onBannerLeftApp() = Unit
            },
        )
    }

    private fun createCallbacks(format: AdFormat, token: Int): UnityAdsEventCallbacks =
        object : UnityAdsEventCallbacks {
            override fun onInitComplete() = Unit
            override fun onInitFailed(errorName: String, message: String) = Unit

            override fun onAdLoaded(format: AdFormat) {
                if (formatTokens.getValue(format).get() != token) return
                updateFormatStatus(format, PlacementStatus.READY)
                updateLastResult("${format.shortLabel} loaded (${nowShort()})")
                setStatusBanner(
                    when (format) {
                        AdFormat.INTERSTITIAL -> "Interstitial ready. Tap SHOW AD to display it."
                        AdFormat.REWARDED -> "Rewarded ad ready. Tap WATCH AD when you want to watch."
                        AdFormat.BANNER -> "Banner loaded. Tap Show Banner to mount it."
                    },
                    LogSeverity.SUCCESS,
                )
                appendLog(
                    tag = "AD LOAD",
                    message = "onUnityAdsAdLoaded · ${format.displayName} ready.",
                    category = LogCategory.AD,
                    severity = LogSeverity.SUCCESS,
                )
            }

            override fun onAdFailedToLoad(format: AdFormat, errorName: String, message: String) {
                if (formatTokens.getValue(format).get() != token) return
                if (format == AdFormat.BANNER) clearBannerRef()
                val tip = UnityAdsErrorAdvisor.tipFor(errorName, message)
                updateFormatStatus(format, PlacementStatus.ERROR)
                updateLastResult("${format.shortLabel} load failed: $errorName (${nowShort()})")
                setStatusBanner("${format.shortLabel} failed ($errorName): $message\nFix: $tip", LogSeverity.ERROR)
                appendLog(
                    tag = "AD ERR",
                    message = "onUnityAdsFailedToLoad [${format.shortLabel} / $errorName]: $message | Fix: $tip",
                    category = LogCategory.ERROR,
                    severity = LogSeverity.ERROR,
                )
            }

            override fun onAdShowStart(format: AdFormat) {
                updateFormatStatus(format, PlacementStatus.SHOWING)
                updateLastResult("${format.shortLabel} shown (${nowShort()})")
                appendLog(
                    tag = "AD SHOW",
                    message = "onUnityAdsShowStart · ${format.displayName} displayed.",
                    category = LogCategory.AD,
                    severity = LogSeverity.SUCCESS,
                )
            }

            override fun onAdShowClick(format: AdFormat) {
                appendLog(
                    tag = "AD CLICK",
                    message = "onUnityAdsShowClick · ${format.displayName}.",
                    category = LogCategory.AD,
                    severity = LogSeverity.INFO,
                )
            }

            override fun onAdShowComplete(format: AdFormat, completionState: String) {
                val rewardedSuccess = format == AdFormat.REWARDED && completionState == "COMPLETED"
                if (rewardedSuccess) {
                    viewModelScope.launch { configRepository.incrementRewardsEarned() }
                }
                updateFormatStatus(format, PlacementStatus.COMPLETED)
                updateLastResult("${format.shortLabel}: $completionState (${nowShort()})")
                val msg = if (rewardedSuccess) {
                    "Rewarded ad completed! +1 in-app reward granted."
                } else {
                    "${format.displayName} finished ($completionState)."
                }
                setStatusBanner(msg, if (rewardedSuccess) LogSeverity.SUCCESS else LogSeverity.INFO)
                appendLog(
                    tag = "COMPLETE",
                    message = "onUnityAdsShowComplete · ${format.shortLabel} state=$completionState${if (rewardedSuccess) " (+1 reward)" else ""}.",
                    category = LogCategory.AD,
                    severity = if (rewardedSuccess || completionState == "COMPLETED") LogSeverity.SUCCESS else LogSeverity.INFO,
                )
            }

            override fun onAdShowFailure(format: AdFormat, errorName: String, message: String) {
                val tip = UnityAdsErrorAdvisor.tipFor(errorName, message)
                updateFormatStatus(format, PlacementStatus.ERROR)
                updateLastResult("${format.shortLabel} show failed: $errorName (${nowShort()})")
                setStatusBanner("${format.shortLabel} display failed ($errorName): $message\nFix: $tip", LogSeverity.ERROR)
                appendLog(
                    tag = "SHOW ERR",
                    message = "onUnityAdsShowFailure [${format.shortLabel} / $errorName]: $message | Fix: $tip",
                    category = LogCategory.ERROR,
                    severity = LogSeverity.ERROR,
                )
            }

            override fun onBannerReady(bannerView: BannerView) {
                currentBannerRef = bannerView
            }

            override fun onBannerShown() {
                appendLog("AD SHOW", "onBannerShown · Banner visible.", LogCategory.AD, LogSeverity.SUCCESS)
            }

            override fun onBannerLeftApp() {
                appendLog("AD INFO", "onBannerLeftApplication.", LogCategory.AD, LogSeverity.INFO)
            }
        }

    private fun updateFormatStatus(format: AdFormat, status: PlacementStatus) {
        _uiState.update {
            when (format) {
                AdFormat.INTERSTITIAL -> it.copy(interstitialStatus = status)
                AdFormat.REWARDED -> it.copy(rewardedStatus = status)
                AdFormat.BANNER -> it.copy(bannerStatus = status)
            }
        }
    }

    private fun updateLastResult(text: String) {
        _uiState.update { it.copy(lastAdResult = text) }
    }

    private fun setStatusBanner(text: String, severity: LogSeverity) {
        _uiState.update { it.copy(statusMessage = BannerMessage(text, severity)) }
    }

    private fun checkOnlineAndWarn(): Boolean {
        val online = networkMonitor.checkCurrentConnectivity()
        _uiState.update { it.copy(isOnline = online) }
        if (!online) {
            setStatusBanner("No internet connection. Connect to Wi-Fi or mobile data and retry.", LogSeverity.ERROR)
            appendLog("NETWORK", "Request blocked: device is offline.", LogCategory.NETWORK, LogSeverity.ERROR)
        }
        return online
    }

    private fun clearBannerRef() {
        currentBannerRef = null
        adsManager.destroyBanner()
        _uiState.update {
            it.copy(
                isBannerVisible = false,
                activeBannerVersion = it.activeBannerVersion + 1,
            )
        }
    }

    private fun appendLog(
        tag: String,
        message: String,
        category: LogCategory,
        severity: LogSeverity,
    ) {
        val s = _uiState.value
        val sanitized = CredentialSanitizer.redactMessage(
            message,
            s.savedConfig.gameId,
            s.savedConfig.interstitialAdUnitId,
            s.savedConfig.rewardedAdUnitId,
            s.savedConfig.altRewardedAdUnitId,
            s.savedConfig.bannerAdUnitId,
            s.savedConfig.organizationCoreId,
            s.savedConfig.monetizationApiKey,
            s.draftConfig.monetizationApiKey,
        )
        val entry = ActivityLogEntry(
            id = logIdGen.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            tag = tag,
            message = sanitized,
            category = category,
            severity = severity,
        )
        _uiState.update { it.copy(logs = (listOf(entry) + it.logs).take(MAX_LOG_ENTRIES)) }
    }

    private fun nowShort(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    override fun onCleared() {
        super.onCleared()
        networkMonitor.stop()
        clearBannerRef()
    }

    private companion object {
        const val MAX_LOG_ENTRIES = 300
        const val REQUEST_COOLDOWN_MS = 3_000L
    }
}
