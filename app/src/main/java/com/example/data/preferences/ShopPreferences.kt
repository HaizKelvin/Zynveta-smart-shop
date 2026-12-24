package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AuthSession
import com.example.domain.ShopSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.shopDataStore by preferencesDataStore(name = "zynveta_shop_prefs")

class ShopPreferences(private val context: Context) {
    private object Keys {
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val SHOP_CODE = stringPreferencesKey("shop_code")
        val BACKEND_URL = stringPreferencesKey("backend_base_url")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val LAST_SYNCED = longPreferencesKey("last_synced_millis")

        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val ACTIVE_USER_ID = longPreferencesKey("active_user_id")
        val ACTIVE_USER_NAME = stringPreferencesKey("active_user_name")
        val ACTIVE_USER_CONTACT = stringPreferencesKey("active_user_contact")
        val ACTIVE_SHOP_ID = longPreferencesKey("active_shop_id")
        val PURGED_LEGACY_SAMPLES = booleanPreferencesKey("purged_legacy_samples_v1")

        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val BIOMETRIC_USER_ID = longPreferencesKey("biometric_user_id")
        val BIOMETRIC_USER_EMAIL = stringPreferencesKey("biometric_user_email")
    }

    val settingsFlow: Flow<ShopSettings> = context.shopDataStore.data.map { prefs ->
        ShopSettings(
            shopName = prefs[Keys.SHOP_NAME] ?: "My Shop",
            ownerName = prefs[Keys.OWNER_NAME] ?: "Shop Owner",
            shopCode = prefs[Keys.SHOP_CODE] ?: "NEW-SHOP",
            backendBaseUrl = prefs[Keys.BACKEND_URL] ?: "",
            authToken = prefs[Keys.AUTH_TOKEN] ?: "",
            lastSyncedMillis = prefs[Keys.LAST_SYNCED] ?: 0L
        )
    }

    val authSessionFlow: Flow<AuthSession> = context.shopDataStore.data.map { prefs ->
        AuthSession(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            userId = prefs[Keys.ACTIVE_USER_ID] ?: 0L,
            fullName = prefs[Keys.ACTIVE_USER_NAME] ?: "",
            contact = prefs[Keys.ACTIVE_USER_CONTACT] ?: "",
            activeShopId = prefs[Keys.ACTIVE_SHOP_ID] ?: 0L
        )
    }

    val biometricEnabledFlow: Flow<Boolean> = context.shopDataStore.data.map { prefs ->
        prefs[Keys.BIOMETRIC_ENABLED] ?: false
    }

    val biometricSavedEmailFlow: Flow<String> = context.shopDataStore.data.map { prefs ->
        prefs[Keys.BIOMETRIC_USER_EMAIL] ?: ""
    }

    suspend fun getBiometricUserId(): Long? {
        val prefs = context.shopDataStore.data.first()
        val enabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false
        val userId = prefs[Keys.BIOMETRIC_USER_ID] ?: 0L
        return if (enabled && userId > 0L) userId else null
    }

    suspend fun setBiometricEnrollment(enabled: Boolean, userId: Long = 0L, email: String = "") {
        context.shopDataStore.edit { prefs ->
            if (enabled && userId > 0L && email.isNotBlank()) {
                prefs[Keys.BIOMETRIC_ENABLED] = true
                prefs[Keys.BIOMETRIC_USER_ID] = userId
                prefs[Keys.BIOMETRIC_USER_EMAIL] = email.trim()
            } else {
                prefs[Keys.BIOMETRIC_ENABLED] = false
                prefs[Keys.BIOMETRIC_USER_ID] = 0L
                prefs[Keys.BIOMETRIC_USER_EMAIL] = ""
            }
        }
    }

    suspend fun getSettings(): ShopSettings = settingsFlow.first()

    suspend fun setAuthSession(
        userId: Long,
        fullName: String,
        contact: String,
        activeShopId: Long = 0L
    ) {
        context.shopDataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.ACTIVE_USER_ID] = userId
            prefs[Keys.ACTIVE_USER_NAME] = fullName
            prefs[Keys.ACTIVE_USER_CONTACT] = contact
            prefs[Keys.ACTIVE_SHOP_ID] = activeShopId
        }
    }

    suspend fun setActiveShop(
        shopId: Long,
        shopName: String,
        ownerName: String,
        shopCode: String
    ) {
        context.shopDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SHOP_ID] = shopId
            prefs[Keys.SHOP_NAME] = shopName
            prefs[Keys.OWNER_NAME] = ownerName
            prefs[Keys.SHOP_CODE] = shopCode
        }
    }

    suspend fun clearSession() {
        context.shopDataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
            prefs[Keys.ACTIVE_USER_ID] = 0L
            prefs[Keys.ACTIVE_USER_NAME] = ""
            prefs[Keys.ACTIVE_USER_CONTACT] = ""
            prefs[Keys.ACTIVE_SHOP_ID] = 0L
            prefs[Keys.AUTH_TOKEN] = ""
        }
    }

    suspend fun updateBackendSettings(
        shopName: String,
        ownerName: String,
        shopCode: String,
        backendBaseUrl: String,
        authToken: String
    ) {
        context.shopDataStore.edit { prefs ->
            prefs[Keys.SHOP_NAME] = shopName.trim().ifBlank { "My Shop" }
            prefs[Keys.OWNER_NAME] = ownerName.trim().ifBlank { "Shop Owner" }
            prefs[Keys.SHOP_CODE] = shopCode.trim().uppercase().ifBlank { "NEW-SHOP" }
            prefs[Keys.BACKEND_URL] = backendBaseUrl.trim()
            prefs[Keys.AUTH_TOKEN] = authToken.trim()
        }
    }

    suspend fun hasPurgedLegacySamples(): Boolean {
        return context.shopDataStore.data.first()[Keys.PURGED_LEGACY_SAMPLES] ?: false
    }

    suspend fun markLegacySamplesPurged() {
        context.shopDataStore.edit { prefs ->
            prefs[Keys.PURGED_LEGACY_SAMPLES] = true
            if (prefs[Keys.SHOP_CODE] == "ZYN-NRB-0412") {
                prefs[Keys.SHOP_NAME] = "My Shop"
                prefs[Keys.OWNER_NAME] = "Shop Owner"
                prefs[Keys.SHOP_CODE] = "NEW-SHOP"
                prefs[Keys.IS_LOGGED_IN] = false
                prefs[Keys.ACTIVE_USER_ID] = 0L
                prefs[Keys.ACTIVE_USER_NAME] = ""
                prefs[Keys.ACTIVE_USER_CONTACT] = ""
                prefs[Keys.ACTIVE_SHOP_ID] = 0L
            }
        }
    }

    suspend fun updateLastSynced(timestampMillis: Long) {
        context.shopDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED] = timestampMillis
        }
    }
}
