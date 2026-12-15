package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.margoDataStore: DataStore<Preferences> by preferencesDataStore(name = "margo_credentials")

data class CloudflareCredentials(
    val apiToken: String = "",
    val accountId: String = "",
    val accountName: String = "",
    val workersSubdomain: String = "",
    val isVerified: Boolean = false,
    val darkTheme: Boolean = true,
    val autoRubikaBridge: Boolean = true
)

class CredentialsStore(private val context: Context) {
    private object Keys {
        val CF_API_TOKEN = stringPreferencesKey("cf_api_token")
        val CF_ACCOUNT_ID = stringPreferencesKey("cf_account_id")
        val CF_ACCOUNT_NAME = stringPreferencesKey("cf_account_name")
        val CF_WORKERS_SUBDOMAIN = stringPreferencesKey("cf_workers_subdomain")
        val CF_IS_VERIFIED = booleanPreferencesKey("cf_is_verified")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val AUTO_RUBIKA_BRIDGE = booleanPreferencesKey("auto_rubika_bridge")
    }

    val credentialsFlow: Flow<CloudflareCredentials> = context.margoDataStore.data.map { prefs ->
        CloudflareCredentials(
            apiToken = prefs[Keys.CF_API_TOKEN] ?: "",
            accountId = prefs[Keys.CF_ACCOUNT_ID] ?: "",
            accountName = prefs[Keys.CF_ACCOUNT_NAME] ?: "",
            workersSubdomain = prefs[Keys.CF_WORKERS_SUBDOMAIN] ?: "",
            isVerified = prefs[Keys.CF_IS_VERIFIED] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            autoRubikaBridge = prefs[Keys.AUTO_RUBIKA_BRIDGE] ?: true
        )
    }

    suspend fun saveCloudflareConfig(
        apiToken: String,
        accountId: String,
        accountName: String,
        workersSubdomain: String,
        isVerified: Boolean
    ) {
        context.margoDataStore.edit { prefs ->
            prefs[Keys.CF_API_TOKEN] = apiToken.trim()
            prefs[Keys.CF_ACCOUNT_ID] = accountId.trim()
            prefs[Keys.CF_ACCOUNT_NAME] = accountName.trim()
            prefs[Keys.CF_WORKERS_SUBDOMAIN] = workersSubdomain.trim()
            prefs[Keys.CF_IS_VERIFIED] = isVerified
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.margoDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setAutoRubikaBridge(enabled: Boolean) {
        context.margoDataStore.edit { prefs ->
            prefs[Keys.AUTO_RUBIKA_BRIDGE] = enabled
        }
    }

    suspend fun clearCredentials() {
        context.margoDataStore.edit { prefs ->
            prefs.remove(Keys.CF_API_TOKEN)
            prefs.remove(Keys.CF_ACCOUNT_ID)
            prefs.remove(Keys.CF_ACCOUNT_NAME)
            prefs.remove(Keys.CF_WORKERS_SUBDOMAIN)
            prefs[Keys.CF_IS_VERIFIED] = false
        }
    }
}
