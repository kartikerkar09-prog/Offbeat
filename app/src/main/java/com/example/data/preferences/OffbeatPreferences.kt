package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AudioEffectsConfig
import com.example.data.model.GlowConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.offbeatDataStore: DataStore<Preferences> by preferencesDataStore(name = "offbeat_prefs")

class OffbeatPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PERMISSION_PROMPTED_ONCE = booleanPreferencesKey("permission_prompted_once")
        val SAF_FOLDER_URIS = stringSetPreferencesKey("saf_folder_uris")
        val LAST_PLAYED_TRACK_ID = stringPreferencesKey("last_played_track_id")
        val LAST_PLAYED_POSITION_MS = longPreferencesKey("last_played_position_ms")
        val LAST_SCAN_TIMESTAMP = longPreferencesKey("last_scan_timestamp")
        val DEMO_MODE_ENABLED = booleanPreferencesKey("demo_mode_enabled")
        val DEMO_PLAYLIST_IDS = stringSetPreferencesKey("demo_playlist_ids")
        val LOW_END_MODE_OVERRIDE = booleanPreferencesKey("low_end_mode_override")
        val STARTUP_SOUND_ENABLED = booleanPreferencesKey("startup_sound_enabled")
        val GLOW_CONFIG_JSON = stringPreferencesKey("glow_config_json")
        val AUDIO_EFFECTS_CONFIG_JSON = stringPreferencesKey("audio_effects_config_json")
    }

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val onboardingCompleted: Flow<Boolean> = context.offbeatDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    val permissionPromptedOnce: Flow<Boolean> = context.offbeatDataStore.data.map { prefs ->
        prefs[Keys.PERMISSION_PROMPTED_ONCE] ?: false
    }

    val safFolderUris: Flow<Set<String>> = context.offbeatDataStore.data.map { prefs ->
        prefs[Keys.SAF_FOLDER_URIS] ?: emptySet()
    }

    val lastPlayedTrackId: Flow<String?> = context.offbeatDataStore.data.map { prefs ->
        prefs[Keys.LAST_PLAYED_TRACK_ID]
    }

    val lastScanTimestamp: Flow<Long> = context.offbeatDataStore.data.map { prefs ->
        prefs[Keys.LAST_SCAN_TIMESTAMP] ?: 0L
    }

    val demoModeEnabled: Flow<Boolean?> = context.offbeatDataStore.data.map { prefs ->
        prefs[Keys.DEMO_MODE_ENABLED]
    }

    val demoPlaylistIds: Flow<Set<Long>> = context.offbeatDataStore.data.map { prefs ->
        (prefs[Keys.DEMO_PLAYLIST_IDS] ?: emptySet()).mapNotNull { it.toLongOrNull() }.toSet()
    }

    val lowEndModeOverride: Flow<Boolean?> = context.offbeatDataStore.data.map { prefs ->
        prefs[Keys.LOW_END_MODE_OVERRIDE]
    }

    val startupSoundEnabled: Flow<Boolean> = context.offbeatDataStore.data.map { prefs ->
        prefs[Keys.STARTUP_SOUND_ENABLED] ?: true
    }

    val glowConfig: Flow<GlowConfig> = context.offbeatDataStore.data.map { prefs ->
        val raw = prefs[Keys.GLOW_CONFIG_JSON]
        if (raw.isNullOrBlank()) {
            GlowConfig()
        } else {
            runCatching { jsonCodec.decodeFromString<GlowConfig>(raw) }.getOrDefault(GlowConfig())
        }
    }

    val audioEffectsConfig: Flow<AudioEffectsConfig> = context.offbeatDataStore.data.map { prefs ->
        val raw = prefs[Keys.AUDIO_EFFECTS_CONFIG_JSON]
        if (raw.isNullOrBlank()) {
            AudioEffectsConfig()
        } else {
            runCatching { jsonCodec.decodeFromString<AudioEffectsConfig>(raw) }.getOrDefault(AudioEffectsConfig())
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.offbeatDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setPermissionPromptedOnce(prompted: Boolean) {
        context.offbeatDataStore.edit { prefs ->
            prefs[Keys.PERMISSION_PROMPTED_ONCE] = prompted
        }
    }

    suspend fun addSafFolderUri(uriString: String) {
        context.offbeatDataStore.edit { prefs ->
            val current = prefs[Keys.SAF_FOLDER_URIS] ?: emptySet()
            prefs[Keys.SAF_FOLDER_URIS] = current + uriString
        }
    }

    suspend fun removeSafFolderUri(uriString: String) {
        context.offbeatDataStore.edit { prefs ->
            val current = prefs[Keys.SAF_FOLDER_URIS] ?: emptySet()
            prefs[Keys.SAF_FOLDER_URIS] = current - uriString
        }
    }

    suspend fun saveLastPlayed(trackId: String, positionMs: Long) {
        context.offbeatDataStore.edit { prefs ->
            prefs[Keys.LAST_PLAYED_TRACK_ID] = trackId
            prefs[Keys.LAST_PLAYED_POSITION_MS] = positionMs
        }
    }

    suspend fun setLastScanTimestamp(timestamp: Long) {
        context.offbeatDataStore.edit { prefs ->
            prefs[Keys.LAST_SCAN_TIMESTAMP] = timestamp
        }
    }

    suspend fun setDemoModeEnabled(enabled: Boolean?) {
        context.offbeatDataStore.edit { prefs ->
            if (enabled == null) {
                prefs.remove(Keys.DEMO_MODE_ENABLED)
            } else {
                prefs[Keys.DEMO_MODE_ENABLED] = enabled
            }
        }
    }

    suspend fun setDemoPlaylistIds(ids: Set<Long>) {
        context.offbeatDataStore.edit { prefs ->
            prefs[Keys.DEMO_PLAYLIST_IDS] = ids.map { it.toString() }.toSet()
        }
    }

    suspend fun setLowEndModeOverride(enabled: Boolean?) {
        context.offbeatDataStore.edit { prefs ->
            if (enabled == null) {
                prefs.remove(Keys.LOW_END_MODE_OVERRIDE)
            } else {
                prefs[Keys.LOW_END_MODE_OVERRIDE] = enabled
            }
        }
    }

    suspend fun setStartupSoundEnabled(enabled: Boolean) {
        context.offbeatDataStore.edit { prefs ->
            prefs[Keys.STARTUP_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setGlowConfig(config: GlowConfig) {
        context.offbeatDataStore.edit { prefs ->
            prefs[Keys.GLOW_CONFIG_JSON] = jsonCodec.encodeToString(config)
        }
    }

    suspend fun setAudioEffectsConfig(config: AudioEffectsConfig) {
        context.offbeatDataStore.edit { prefs ->
            prefs[Keys.AUDIO_EFFECTS_CONFIG_JSON] = jsonCodec.encodeToString(config)
        }
    }
}
