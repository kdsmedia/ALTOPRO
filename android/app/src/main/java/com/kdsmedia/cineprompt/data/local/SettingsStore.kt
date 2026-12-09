package com.kdsmedia.cineprompt.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kdsmedia.cineprompt.data.model.AiProvider
import com.kdsmedia.cineprompt.data.model.AppSettings
import com.kdsmedia.cineprompt.data.model.StudioForm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

private val Context.settingsDataStore by preferencesDataStore(name = "cineprompt_settings")

class SettingsStore(private val context: Context) {

    private val secure = SecureKeyStore(context)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val providerKey = stringPreferencesKey("provider")
    private val grokModelKey = stringPreferencesKey("grok_model")
    private val videoModelKey = stringPreferencesKey("video_model")
    private val formKey = stringPreferencesKey("studio_form")
    private val revisionKey = intPreferencesKey("revision")

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            geminiKey = secure.get(KEY_GEMINI).orEmpty(),
            grokKey = secure.get(KEY_GROK).orEmpty(),
            provider = runCatching {
                AiProvider.valueOf(prefs[providerKey] ?: AiProvider.AUTO.name)
            }.getOrDefault(AiProvider.AUTO),
            grokModel = prefs[grokModelKey] ?: "grok-4-7",
            videoModel = prefs[videoModelKey] ?: "gemini-omni-1.1-flash"
        )
    }.flowOn(Dispatchers.IO)

    val form: Flow<StudioForm> = context.settingsDataStore.data.map { prefs ->
        prefs[formKey]?.let { raw ->
            runCatching { json.decodeFromString(StudioForm.serializer(), raw) }.getOrNull()
        } ?: StudioForm()
    }.flowOn(Dispatchers.IO)

    suspend fun saveKeys(geminiKey: String, grokKey: String) = withContext(Dispatchers.IO) {
        secure.put(KEY_GEMINI, geminiKey.trim())
        secure.put(KEY_GROK, grokKey.trim())
        bumpRevision()
    }

    suspend fun saveProvider(provider: AiProvider) {
        context.settingsDataStore.edit { it[providerKey] = provider.name }
    }

    suspend fun saveGrokModel(model: String) {
        context.settingsDataStore.edit { it[grokModelKey] = model }
    }

    suspend fun saveVideoModel(model: String) {
        context.settingsDataStore.edit { it[videoModelKey] = model }
    }

    suspend fun saveForm(form: StudioForm) {
        context.settingsDataStore.edit { it[formKey] = json.encodeToString(StudioForm.serializer(), form) }
    }

    private suspend fun bumpRevision() {
        context.settingsDataStore.edit { prefs ->
            prefs[revisionKey] = (prefs[revisionKey] ?: 0) + 1
        }
    }

    private companion object {
        const val KEY_GEMINI = "gemini_api_key"
        const val KEY_GROK = "grok_api_key"
    }
}
