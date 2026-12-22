package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AdFormat(
    val displayName: String,
    val shortLabel: String,
    val defaultPlacementId: String,
) {
    INTERSTITIAL(
        displayName = "Interstitial Ad",
        shortLabel = "Interstitial",
        defaultPlacementId = "Interstitial_Android",
    ),
    REWARDED(
        displayName = "Rewarded Ad",
        shortLabel = "Rewarded",
        defaultPlacementId = "Rewarded_Android",
    ),
    BANNER(
        displayName = "Banner Ad",
        shortLabel = "Banner",
        defaultPlacementId = "Banner_Android",
    );
}

data class UnityAdsConfig(
    val gameId: String = DEFAULT_GAME_ID,
    val interstitialAdUnitId: String = DEFAULT_INTERSTITIAL_ID,
    val rewardedAdUnitId: String = DEFAULT_REWARDED_ID,
    val altRewardedAdUnitId: String = DEFAULT_ALT_REWARDED_ID,
    val useAltRewarded: Boolean = false,
    val bannerAdUnitId: String = DEFAULT_BANNER_ID,
    val testMode: Boolean = true,
    val organizationCoreId: String = "",
    val monetizationApiKey: String = "",
) {
    val activeRewardedId: String
        get() = if (useAltRewarded && altRewardedAdUnitId.isNotBlank()) {
            altRewardedAdUnitId.trim()
        } else {
            rewardedAdUnitId.trim().ifEmpty { DEFAULT_REWARDED_ID }
        }

    fun placementIdFor(format: AdFormat): String = when (format) {
        AdFormat.INTERSTITIAL -> interstitialAdUnitId.trim().ifEmpty { DEFAULT_INTERSTITIAL_ID }
        AdFormat.REWARDED -> activeRewardedId
        AdFormat.BANNER -> bannerAdUnitId.trim().ifEmpty { DEFAULT_BANNER_ID }
    }

    val isSdkConfigured: Boolean
        get() = ConfigValidator.validateGameId(gameId) == null

    val isReportingConfigured: Boolean
        get() = organizationCoreId.trim().isNotEmpty() && monetizationApiKey.trim().isNotEmpty()

    companion object {
        const val DEFAULT_GAME_ID = "800549588"
        const val DEFAULT_INTERSTITIAL_ID = "BP_Interstitial_Android"
        const val DEFAULT_REWARDED_ID = "BP_Rewarded_Android"
        const val DEFAULT_ALT_REWARDED_ID = "Atish_Jethe"
        const val DEFAULT_BANNER_ID = "Banner_Android"
    }
}

enum class SdkConnectionState(val label: String) {
    NOT_INITIALIZED("Not Initialized"),
    INITIALIZING("Initializing…"),
    INITIALIZED("Connected"),
    ERROR("Failed"),
}

enum class PlacementStatus(val label: String) {
    IDLE("Idle"),
    LOADING("Loading…"),
    READY("Ready"),
    SHOWING("Showing"),
    COMPLETED("Completed"),
    ERROR("Error"),
}

enum class LogCategory {
    SDK,
    AD,
    REVENUE,
    CONFIG,
    NETWORK,
    ERROR,
    SYSTEM,
}

enum class LogSeverity {
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
}

data class ActivityLogEntry(
    val id: Long,
    val timestampMs: Long,
    val tag: String,
    val message: String,
    val category: LogCategory,
    val severity: LogSeverity,
) {
    fun formattedTime(): String {
        val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return formatter.format(Date(timestampMs))
    }

    fun toExportLine(): String = "[${formattedTime()}] [$tag] $message"
}

enum class LogFilter {
    ALL,
    SDK,
    ADS,
    REVENUE,
    ERRORS,
}

enum class AppTab {
    DASHBOARD,
    REVENUE,
    LOGS,
    SETTINGS,
}

enum class RevenueRange(val days: Int, val label: String) {
    SEVEN_DAYS(7, "7D"),
    FOURTEEN_DAYS(14, "14D"),
    THIRTY_DAYS(30, "30D"),
}

data class DailyRevenuePoint(
    val dateLabel: String, // YYYY-MM-DD
    val revenueUsd: Double,
    val impressions: Long,
    val rewardedCompletions: Long,
)

data class RevenueReport(
    val totalImpressions: Long,
    val totalRevenueUsd: Double,
    val ecpmUsd: Double,
    val rewardedCompletions: Long,
    val dailyPoints: List<DailyRevenuePoint>,
    val fetchedAtMs: Long,
)

sealed interface RevenueUiState {
    data object NotConfigured : RevenueUiState
    data object Loading : RevenueUiState
    data class Loaded(val report: RevenueReport) : RevenueUiState
    data class Error(val message: String) : RevenueUiState
}

data class ConfigValidationErrors(
    val gameIdError: String? = null,
    val interstitialError: String? = null,
    val rewardedError: String? = null,
    val bannerError: String? = null,
) {
    val isValid: Boolean
        get() = gameIdError == null && interstitialError == null && rewardedError == null && bannerError == null

    val firstError: String?
        get() = gameIdError ?: interstitialError ?: rewardedError ?: bannerError
}

object ConfigValidator {
    private val gameIdRegex = Regex("^[0-9]{4,12}$")
    private val adUnitRegex = Regex("^[A-Za-z0-9_\\-\\.]{1,100}$")

    fun validateGameId(gameId: String): String? {
        val trimmed = gameId.trim()
        return when {
            trimmed.isEmpty() -> "Enter your Android Unity Game ID."
            !gameIdRegex.matches(trimmed) -> "Unity Game ID must be digits only (4–12 characters)."
            else -> null
        }
    }

    fun validatePlacementId(value: String, label: String): String? {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> "Enter an Android $label Ad Unit ID."
            !adUnitRegex.matches(trimmed) -> "$label ID has invalid characters."
            else -> null
        }
    }

    fun validateAll(config: UnityAdsConfig): ConfigValidationErrors = ConfigValidationErrors(
        gameIdError = validateGameId(config.gameId),
        interstitialError = validatePlacementId(config.interstitialAdUnitId, "Interstitial"),
        rewardedError = validatePlacementId(config.rewardedAdUnitId, "Rewarded"),
        bannerError = validatePlacementId(config.bannerAdUnitId, "Banner"),
    )
}

object CredentialSanitizer {
    fun maskId(value: String): String {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> "<empty>"
            trimmed.length <= 2 -> "*".repeat(trimmed.length)
            trimmed.length <= 4 -> "${"*".repeat(trimmed.length - 1)}${trimmed.takeLast(1)}"
            else -> "••••${trimmed.takeLast(3)}"
        }
    }

    fun redactMessage(raw: String, vararg secrets: String): String {
        var result = raw
        secrets.forEach { secret ->
            val trimmed = secret.trim()
            if (trimmed.length >= 4 && result.contains(trimmed)) {
                result = result.replace(trimmed, maskId(trimmed))
            }
        }
        return result
    }
}

object UnityAdsErrorAdvisor {
    fun tipFor(errorName: String, rawMessage: String): String {
        val code = errorName.uppercase(Locale.US)
        val msg = rawMessage.lowercase(Locale.US)
        return when {
            code.contains("AD_BLOCKER") || msg.contains("ad blocker") || msg.contains("blocked") ->
                "Disable any VPN, Private DNS (like AdGuard), or ad blocker and retry."
            code.contains("INVALID_ARGUMENT") || msg.contains("gameid") || msg.contains("invalid") ->
                "Verify you entered the Android Game ID (not iOS) from Unity Cloud → Monetization → Settings."
            code.contains("NO_FILL") ->
                "No ad fill returned. Confirm Test Mode is ON and the placement ID exists in Unity Cloud."
            code.contains("INITIALIZE_FAILED") || code.contains("NOT_INITIALIZED") ->
                "SDK failed to initialize. Verify your Game ID, check internet access, and restart the app."
            code.contains("INTERNAL_ERROR") || msg.contains("timeout") || msg.contains("network") ->
                "Switch from restricted Wi-Fi to mobile data (or disable VPN/firewall) and retry."
            else ->
                "Check your Unity Cloud placement IDs, keep Test Mode ON, and retry on a stable network."
        }
    }
}
