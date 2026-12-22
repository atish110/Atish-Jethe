package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.controlPanelDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "unity_ads_control_panel_secure_prefs",
)

class ConfigRepository(private val context: Context) {

    private object Keys {
        val GAME_ID_ENC = stringPreferencesKey("game_id_enc")
        val INTERSTITIAL_ID_ENC = stringPreferencesKey("interstitial_id_enc")
        val REWARDED_ID_ENC = stringPreferencesKey("rewarded_id_enc")
        val ALT_REWARDED_ID_ENC = stringPreferencesKey("alt_rewarded_id_enc")
        val USE_ALT_REWARDED = booleanPreferencesKey("use_alt_rewarded")
        val BANNER_ID_ENC = stringPreferencesKey("banner_id_enc")
        val TEST_MODE = booleanPreferencesKey("test_mode")
        val ORG_CORE_ID_ENC = stringPreferencesKey("org_core_id_enc")
        val API_KEY_ENC = stringPreferencesKey("stats_api_key_enc")
        val REWARDS_EARNED = intPreferencesKey("rewards_earned_count")
        val PREFILL_VERSION = intPreferencesKey("prefill_version")
    }

    val configFlow: Flow<UnityAdsConfig> = context.controlPanelDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val prefillVer = prefs[Keys.PREFILL_VERSION] ?: 0
            if (prefillVer < CURRENT_PREFILL_VERSION) {
                UnityAdsConfig(
                    gameId = UnityAdsConfig.DEFAULT_GAME_ID,
                    interstitialAdUnitId = UnityAdsConfig.DEFAULT_INTERSTITIAL_ID,
                    rewardedAdUnitId = UnityAdsConfig.DEFAULT_REWARDED_ID,
                    altRewardedAdUnitId = UnityAdsConfig.DEFAULT_ALT_REWARDED_ID,
                    useAltRewarded = false,
                    bannerAdUnitId = UnityAdsConfig.DEFAULT_BANNER_ID,
                    testMode = true,
                    organizationCoreId = SecureConfigCrypto.decrypt(prefs[Keys.ORG_CORE_ID_ENC].orEmpty()),
                    monetizationApiKey = SecureConfigCrypto.decrypt(prefs[Keys.API_KEY_ENC].orEmpty()),
                )
            } else {
                val gameId = SecureConfigCrypto.decrypt(prefs[Keys.GAME_ID_ENC].orEmpty())
                    .ifBlank { UnityAdsConfig.DEFAULT_GAME_ID }
                val interstitial = SecureConfigCrypto.decrypt(prefs[Keys.INTERSTITIAL_ID_ENC].orEmpty())
                    .ifBlank { UnityAdsConfig.DEFAULT_INTERSTITIAL_ID }
                val rewarded = SecureConfigCrypto.decrypt(prefs[Keys.REWARDED_ID_ENC].orEmpty())
                    .ifBlank { UnityAdsConfig.DEFAULT_REWARDED_ID }
                val altRewarded = SecureConfigCrypto.decrypt(prefs[Keys.ALT_REWARDED_ID_ENC].orEmpty())
                    .ifBlank { UnityAdsConfig.DEFAULT_ALT_REWARDED_ID }
                val banner = SecureConfigCrypto.decrypt(prefs[Keys.BANNER_ID_ENC].orEmpty())
                    .ifBlank { UnityAdsConfig.DEFAULT_BANNER_ID }
                val orgId = SecureConfigCrypto.decrypt(prefs[Keys.ORG_CORE_ID_ENC].orEmpty())
                val apiKey = SecureConfigCrypto.decrypt(prefs[Keys.API_KEY_ENC].orEmpty())

                UnityAdsConfig(
                    gameId = gameId,
                    interstitialAdUnitId = interstitial,
                    rewardedAdUnitId = rewarded,
                    altRewardedAdUnitId = altRewarded,
                    useAltRewarded = prefs[Keys.USE_ALT_REWARDED] ?: false,
                    bannerAdUnitId = banner,
                    testMode = prefs[Keys.TEST_MODE] ?: true,
                    organizationCoreId = orgId,
                    monetizationApiKey = apiKey,
                )
            }
        }

    val rewardsEarnedFlow: Flow<Int> = context.controlPanelDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> prefs[Keys.REWARDS_EARNED] ?: 0 }

    suspend fun saveConfig(config: UnityAdsConfig) {
        context.controlPanelDataStore.edit { prefs ->
            prefs[Keys.PREFILL_VERSION] = CURRENT_PREFILL_VERSION
            prefs[Keys.GAME_ID_ENC] = SecureConfigCrypto.encrypt(config.gameId.trim())
            prefs[Keys.INTERSTITIAL_ID_ENC] = SecureConfigCrypto.encrypt(config.interstitialAdUnitId.trim())
            prefs[Keys.REWARDED_ID_ENC] = SecureConfigCrypto.encrypt(config.rewardedAdUnitId.trim())
            prefs[Keys.ALT_REWARDED_ID_ENC] = SecureConfigCrypto.encrypt(config.altRewardedAdUnitId.trim())
            prefs[Keys.USE_ALT_REWARDED] = config.useAltRewarded
            prefs[Keys.BANNER_ID_ENC] = SecureConfigCrypto.encrypt(config.bannerAdUnitId.trim())
            prefs[Keys.TEST_MODE] = config.testMode
            prefs[Keys.ORG_CORE_ID_ENC] = SecureConfigCrypto.encrypt(config.organizationCoreId.trim())
            prefs[Keys.API_KEY_ENC] = SecureConfigCrypto.encrypt(config.monetizationApiKey.trim())
        }
    }

    suspend fun incrementRewardsEarned() {
        context.controlPanelDataStore.edit { prefs ->
            val current = prefs[Keys.REWARDS_EARNED] ?: 0
            prefs[Keys.REWARDS_EARNED] = current + 1
        }
    }

    suspend fun clearConfig() {
        context.controlPanelDataStore.edit { prefs ->
            prefs[Keys.PREFILL_VERSION] = CURRENT_PREFILL_VERSION
            prefs[Keys.GAME_ID_ENC] = SecureConfigCrypto.encrypt(UnityAdsConfig.DEFAULT_GAME_ID)
            prefs[Keys.INTERSTITIAL_ID_ENC] = SecureConfigCrypto.encrypt(UnityAdsConfig.DEFAULT_INTERSTITIAL_ID)
            prefs[Keys.REWARDED_ID_ENC] = SecureConfigCrypto.encrypt(UnityAdsConfig.DEFAULT_REWARDED_ID)
            prefs[Keys.ALT_REWARDED_ID_ENC] = SecureConfigCrypto.encrypt(UnityAdsConfig.DEFAULT_ALT_REWARDED_ID)
            prefs[Keys.USE_ALT_REWARDED] = false
            prefs[Keys.BANNER_ID_ENC] = SecureConfigCrypto.encrypt(UnityAdsConfig.DEFAULT_BANNER_ID)
            prefs.remove(Keys.ORG_CORE_ID_ENC)
            prefs.remove(Keys.API_KEY_ENC)
            prefs[Keys.TEST_MODE] = true
        }
    }

    private companion object {
        const val CURRENT_PREFILL_VERSION = 1
    }
}
