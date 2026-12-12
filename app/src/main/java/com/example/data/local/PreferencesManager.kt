package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.SavedCloudUrl
import com.example.domain.model.ScaleMode
import com.example.domain.model.SupabaseConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "komavault_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val SUPABASE_URL = stringPreferencesKey("supabase_url")
        val SUPABASE_ANON_KEY = stringPreferencesKey("supabase_anon_key")
        val SUPABASE_BUCKET = stringPreferencesKey("supabase_bucket")
        val SUPABASE_EMAIL = stringPreferencesKey("supabase_email")
        val SUPABASE_ACCESS_TOKEN = stringPreferencesKey("supabase_access_token")
        val SUPABASE_ENABLED = booleanPreferencesKey("supabase_enabled")
        val DEFAULT_SCALE_MODE = stringPreferencesKey("default_scale_mode")
        val SHOW_PAGE_OVERLAY = booleanPreferencesKey("show_page_overlay")
        val SAVED_CLOUD_URLS = stringPreferencesKey("saved_cloud_urls")
    }

    val supabaseConfig: Flow<SupabaseConfig> = context.dataStore.data.map { prefs ->
        SupabaseConfig(
            url = prefs[Keys.SUPABASE_URL].orEmpty(),
            anonKey = prefs[Keys.SUPABASE_ANON_KEY].orEmpty(),
            bucketName = prefs[Keys.SUPABASE_BUCKET].orEmpty().ifBlank { "komavault-pages" },
            userEmail = prefs[Keys.SUPABASE_EMAIL].orEmpty(),
            accessToken = prefs[Keys.SUPABASE_ACCESS_TOKEN].orEmpty(),
            isEnabled = prefs[Keys.SUPABASE_ENABLED] ?: false
        )
    }

    val defaultScaleMode: Flow<ScaleMode> = context.dataStore.data.map { prefs ->
        runCatching { ScaleMode.valueOf(prefs[Keys.DEFAULT_SCALE_MODE] ?: "") }
            .getOrDefault(ScaleMode.FIT_WIDTH)
    }

    val showPageOverlay: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SHOW_PAGE_OVERLAY] ?: true
    }

    val savedCloudUrls: Flow<List<SavedCloudUrl>> = context.dataStore.data.map { prefs ->
        parseSavedUrls(prefs[Keys.SAVED_CLOUD_URLS].orEmpty())
    }

    suspend fun saveCloudUrl(rawUrl: String, customLabel: String? = null) {
        val cleaned = rawUrl.trim()
        if (cleaned.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseSavedUrls(prefs[Keys.SAVED_CLOUD_URLS].orEmpty()).toMutableList()
            if (current.any { it.url == cleaned }) return@edit
            val autoLabel = customLabel?.trim()?.takeIf { it.isNotBlank() }
                ?: cleaned.substringAfterLast('/').substringBefore('?').takeIf { it.isNotBlank() }
                ?: cleaned.removePrefix("https://").removePrefix("http://").substringBefore('/')
            current.add(
                0,
                SavedCloudUrl(
                    id = UUID.randomUUID().toString().take(8),
                    label = autoLabel.take(40),
                    url = cleaned
                )
            )
            prefs[Keys.SAVED_CLOUD_URLS] = encodeSavedUrls(current)
        }
    }

    suspend fun deleteCloudUrl(id: String) {
        context.dataStore.edit { prefs ->
            val current = parseSavedUrls(prefs[Keys.SAVED_CLOUD_URLS].orEmpty())
                .filterNot { it.id == id }
            prefs[Keys.SAVED_CLOUD_URLS] = encodeSavedUrls(current)
        }
    }

    private fun parseSavedUrls(json: String): List<SavedCloudUrl> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                SavedCloudUrl(
                    id = obj.getString("id"),
                    label = obj.optString("label", "Cloud Link"),
                    url = obj.getString("url"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeSavedUrls(list: List<SavedCloudUrl>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("url", item.url)
                    put("createdAt", item.createdAt)
                }
            )
        }
        return arr.toString()
    }

    suspend fun saveSupabaseConfig(config: SupabaseConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SUPABASE_URL] = config.url.trim().trimEnd('/')
            prefs[Keys.SUPABASE_ANON_KEY] = config.anonKey.trim()
            prefs[Keys.SUPABASE_BUCKET] = config.bucketName.trim().ifBlank { "komavault-pages" }
            prefs[Keys.SUPABASE_EMAIL] = config.userEmail.trim()
            prefs[Keys.SUPABASE_ACCESS_TOKEN] = config.accessToken
            prefs[Keys.SUPABASE_ENABLED] = config.isEnabled
        }
    }

    suspend fun setDefaultScaleMode(mode: ScaleMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_SCALE_MODE] = mode.name
        }
    }

    suspend fun setShowPageOverlay(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_PAGE_OVERLAY] = show
        }
    }
}
