package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import com.example.data.AdFormat
import com.example.data.CredentialSanitizer
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

interface UnityAdsEventCallbacks {
    fun onInitComplete()
    fun onInitFailed(errorName: String, message: String)
    fun onAdLoaded(format: AdFormat)
    fun onAdFailedToLoad(format: AdFormat, errorName: String, message: String)
    fun onAdShowStart(format: AdFormat)
    fun onAdShowClick(format: AdFormat)
    fun onAdShowComplete(format: AdFormat, completionState: String)
    fun onAdShowFailure(format: AdFormat, errorName: String, message: String)
    fun onBannerReady(bannerView: BannerView)
    fun onBannerShown()
    fun onBannerLeftApp()
}

class UnityAdsManager(
    private val appContext: Context,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeBannerView: BannerView? = null

    @Volatile
    private var initializedGameId: String? = null

    @Volatile
    private var initializedTestMode: Boolean? = null

    @Volatile
    private var isInitializing: Boolean = false

    fun getSdkVersion(): String = runCatching {
        UnityAds.version.ifBlank { "4.22.0" }
    }.getOrDefault("4.22.0")

    fun isSdkInitialized(): Boolean = runCatching {
        UnityAds.isInitialized
    }.getOrDefault(false)

    fun requiresRestartForConfig(gameId: String, testMode: Boolean): Boolean {
        val currentId = initializedGameId ?: return false
        val currentTestMode = initializedTestMode ?: return false
        if (!isSdkInitialized()) return false
        return currentId != gameId.trim() || currentTestMode != testMode
    }

    fun initialize(
        gameId: String,
        testMode: Boolean,
        callbacks: UnityAdsEventCallbacks,
    ) {
        val trimmedGameId = gameId.trim()
        if (isSdkInitialized()) {
            postToMain { callbacks.onInitComplete() }
            return
        }
        if (isInitializing) return

        isInitializing = true
        initializedGameId = trimmedGameId
        initializedTestMode = testMode

        Log.d(
            TAG,
            "Initializing Unity Ads SDK v${getSdkVersion()} (game=${CredentialSanitizer.maskId(trimmedGameId)}, testMode=$testMode)",
        )

        runCatching {
            UnityAds.initialize(
                appContext,
                trimmedGameId,
                testMode,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        isInitializing = false
                        Log.i(TAG, "Unity Ads SDK initialized")
                        postToMain { callbacks.onInitComplete() }
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError?,
                        message: String?,
                    ) {
                        isInitializing = false
                        initializedGameId = null
                        initializedTestMode = null
                        val safeMessage = CredentialSanitizer.redactMessage(
                            message ?: "Unknown initialization error",
                            trimmedGameId,
                        )
                        Log.e(TAG, "SDK init failed: ${error?.name} - $safeMessage")
                        postToMain {
                            callbacks.onInitFailed(
                                errorName = error?.name ?: "INITIALIZATION_ERROR",
                                message = safeMessage,
                            )
                        }
                    }
                },
            )
        }.onFailure { throwable ->
            isInitializing = false
            initializedGameId = null
            initializedTestMode = null
            val safeError = CredentialSanitizer.redactMessage(
                throwable.message ?: "Unexpected error during SDK initialization",
                trimmedGameId,
            )
            postToMain { callbacks.onInitFailed("EXCEPTION", safeError) }
        }
    }

    fun loadAd(
        activity: Activity,
        adUnitId: String,
        format: AdFormat,
        isCancelled: () -> Boolean,
        callbacks: UnityAdsEventCallbacks,
    ) {
        val trimmedUnit = adUnitId.trim()
        if (format == AdFormat.BANNER) {
            loadBannerAd(activity, trimmedUnit, isCancelled, callbacks)
            return
        }

        Log.d(TAG, "Loading ${format.displayName} (placement=${CredentialSanitizer.maskId(trimmedUnit)})")

        runCatching {
            UnityAds.load(
                trimmedUnit,
                UnityAdsLoadOptions(),
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(placementId: String?) {
                        Log.i(TAG, "${format.displayName} loaded")
                        postToMain {
                            if (!isCancelled()) callbacks.onAdLoaded(format)
                        }
                    }

                    override fun onUnityAdsFailedToLoad(
                        placementId: String?,
                        error: UnityAds.UnityAdsLoadError?,
                        message: String?,
                    ) {
                        val safeMessage = CredentialSanitizer.redactMessage(
                            message ?: "Failed to load ad",
                            trimmedUnit,
                        )
                        Log.e(TAG, "${format.displayName} load failed: ${error?.name} - $safeMessage")
                        postToMain {
                            if (!isCancelled()) {
                                callbacks.onAdFailedToLoad(format, error?.name ?: "LOAD_ERROR", safeMessage)
                            }
                        }
                    }
                },
            )
        }.onFailure { throwable ->
            val safeError = CredentialSanitizer.redactMessage(
                throwable.message ?: "Unexpected load error",
                trimmedUnit,
            )
            postToMain {
                if (!isCancelled()) {
                    callbacks.onAdFailedToLoad(format, "EXCEPTION", safeError)
                }
            }
        }
    }

    fun showFullscreenAd(
        activity: Activity,
        adUnitId: String,
        format: AdFormat,
        callbacks: UnityAdsEventCallbacks,
    ) {
        val trimmedUnit = adUnitId.trim()
        if (activity.isFinishing || activity.isDestroyed) {
            callbacks.onAdShowFailure(format, "ACTIVITY_INVALID", "Activity is no longer active.")
            return
        }

        runCatching {
            UnityAds.show(
                activity,
                trimmedUnit,
                UnityAdsShowOptions(),
                object : IUnityAdsShowListener {
                    override fun onUnityAdsShowFailure(
                        placementId: String?,
                        error: UnityAds.UnityAdsShowError?,
                        message: String?,
                    ) {
                        val safeMessage = CredentialSanitizer.redactMessage(
                            message ?: "Ad failed to display",
                            trimmedUnit,
                        )
                        postToMain {
                            callbacks.onAdShowFailure(format, error?.name ?: "SHOW_ERROR", safeMessage)
                        }
                    }

                    override fun onUnityAdsShowStart(placementId: String?) {
                        postToMain { callbacks.onAdShowStart(format) }
                    }

                    override fun onUnityAdsShowClick(placementId: String?) {
                        postToMain { callbacks.onAdShowClick(format) }
                    }

                    override fun onUnityAdsShowComplete(
                        placementId: String?,
                        state: UnityAds.UnityAdsShowCompletionState?,
                    ) {
                        postToMain { callbacks.onAdShowComplete(format, state?.name ?: "UNKNOWN") }
                    }
                },
            )
        }.onFailure { throwable ->
            val safeError = CredentialSanitizer.redactMessage(
                throwable.message ?: "Unexpected show error",
                trimmedUnit,
            )
            postToMain { callbacks.onAdShowFailure(format, "EXCEPTION", safeError) }
        }
    }

    private fun loadBannerAd(
        activity: Activity,
        adUnitId: String,
        isCancelled: () -> Boolean,
        callbacks: UnityAdsEventCallbacks,
    ) {
        destroyBanner()
        runCatching {
            val banner = BannerView(activity, adUnitId, UnityBannerSize(320, 50))
            activeBannerView = banner
            banner.listener = object : BannerView.IListener {
                override fun onBannerLoaded(bannerAdView: BannerView?) {
                    postToMain {
                        if (!isCancelled() && bannerAdView != null) {
                            callbacks.onBannerReady(bannerAdView)
                            callbacks.onAdLoaded(AdFormat.BANNER)
                        } else {
                            bannerAdView?.destroy()
                        }
                    }
                }

                override fun onBannerShown(bannerAdView: BannerView?) {
                    postToMain { callbacks.onBannerShown() }
                }

                override fun onBannerClick(bannerAdView: BannerView?) {
                    postToMain { callbacks.onAdShowClick(AdFormat.BANNER) }
                }

                override fun onBannerFailedToLoad(
                    bannerAdView: BannerView?,
                    errorInfo: BannerErrorInfo?,
                ) {
                    val safeMessage = CredentialSanitizer.redactMessage(
                        errorInfo?.errorMessage ?: "Banner failed to load",
                        adUnitId,
                    )
                    val code = errorInfo?.errorCode?.name ?: "BANNER_LOAD_ERROR"
                    postToMain {
                        if (!isCancelled()) {
                            callbacks.onAdFailedToLoad(AdFormat.BANNER, code, safeMessage)
                        }
                    }
                }

                override fun onBannerLeftApplication(bannerView: BannerView?) {
                    postToMain { callbacks.onBannerLeftApp() }
                }
            }
            banner.load()
        }.onFailure { throwable ->
            destroyBanner()
            val safeError = CredentialSanitizer.redactMessage(
                throwable.message ?: "Unexpected banner error",
                adUnitId,
            )
            postToMain {
                if (!isCancelled()) {
                    callbacks.onAdFailedToLoad(AdFormat.BANNER, "EXCEPTION", safeError)
                }
            }
        }
    }

    fun destroyBanner() {
        val current = activeBannerView ?: return
        activeBannerView = null
        postToMain {
            runCatching {
                current.listener = null
                (current.parent as? ViewGroup)?.removeView(current)
                current.destroy()
            }
        }
    }

    private fun postToMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private companion object {
        const val TAG = "UnityAdsControlPanel"
    }
}
