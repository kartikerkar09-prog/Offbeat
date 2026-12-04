package com.example.data.preferences

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class VaultPlaylist(
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val trackIds: List<String>,
    val isDemoPlaylist: Boolean = false,
)

@Serializable
data class VaultListenEvent(
    val songId: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val secondsListened: Int,
    val isQualifiedPlay: Boolean,
    val dateTimestamp: Long,
)

@Serializable
data class VaultPreferences(
    val demoModeEnabled: Boolean? = null,
    val lowEndModeOverride: Boolean? = null,
    val startupSoundEnabled: Boolean = true,
)

@Serializable
data class AccountVaultSnapshot(
    val likedTrackTimestamps: Map<String, Long> = emptyMap(),
    val playlists: List<VaultPlaylist> = emptyList(),
    val listenEvents: List<VaultListenEvent> = emptyList(),
    val preferences: VaultPreferences = VaultPreferences(),
)

/**
 * File-confined per-account vault storing playlists, liked songs, Wrapped listen history, and user preferences
 * so multiple local Sonic Pass profiles and Guest mode keep distinct state or transfer seamlessly.
 */
class AccountDataVault(context: Context) {

    private val vaultDir: File by lazy {
        File(context.filesDir, "account_vaults").apply { mkdirs() }
    }

    fun loadVault(accountId: String): AccountVaultSnapshot? {
        val file = vaultFileFor(accountId) ?: return null
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString<AccountVaultSnapshot>(file.readText())
        }.getOrNull()
    }

    fun saveVault(accountId: String, snapshot: AccountVaultSnapshot) {
        val file = vaultFileFor(accountId) ?: return
        runCatching {
            file.writeText(json.encodeToString(snapshot))
        }
    }

    fun deleteVault(accountId: String) {
        val file = vaultFileFor(accountId) ?: return
        runCatching {
            if (file.exists()) file.delete()
        }
    }

    private fun vaultFileFor(accountId: String): File? {
        val safeId = accountId.replace(Regex("[^a-zA-Z0-9_-]"), "")
        if (safeId.isEmpty()) return null
        val candidate = File(vaultDir, "$safeId.json")
        val baseCanonical = vaultDir.canonicalPath + File.separator
        return candidate.takeIf { it.canonicalPath.startsWith(baseCanonical) }
    }

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        /**
         * Pure merge function carrying over Guest playlists, likes, Wrapped history, and preferences
         * into a target Sonic Pass vault without losing existing Sonic Pass entries.
         */
        fun mergeGuestIntoTarget(
            guest: AccountVaultSnapshot,
            target: AccountVaultSnapshot,
        ): AccountVaultSnapshot {
            // Merge liked tracks keeping the newer likedAt timestamp
            val mergedLikes = target.likedTrackTimestamps.toMutableMap()
            guest.likedTrackTimestamps.forEach { (trackId, ts) ->
                val existing = mergedLikes[trackId]
                if (existing == null || ts > existing) {
                    mergedLikes[trackId] = ts
                }
            }

            // Merge playlists: if same name & demo flag exists in target, union trackIds cleanly; otherwise append
            val mergedPlaylists = target.playlists.toMutableList()
            for (gPl in guest.playlists) {
                val matchIdx = mergedPlaylists.indexOfFirst {
                    it.name.equals(gPl.name, ignoreCase = true) && it.isDemoPlaylist == gPl.isDemoPlaylist
                }
                if (matchIdx >= 0) {
                    val existing = mergedPlaylists[matchIdx]
                    val combinedTracks = (existing.trackIds + gPl.trackIds).distinct()
                    mergedPlaylists[matchIdx] = existing.copy(
                        trackIds = combinedTracks,
                        updatedAt = maxOf(existing.updatedAt, gPl.updatedAt),
                    )
                } else {
                    mergedPlaylists.add(gPl)
                }
            }

            // Merge Wrapped listen events deduplicated cleanly by (songId, dateTimestamp, secondsListened)
            val seenEvents = HashSet<String>(target.listenEvents.size + guest.listenEvents.size)
            val mergedEvents = ArrayList<VaultListenEvent>(target.listenEvents.size + guest.listenEvents.size)
            fun addIfNew(ev: VaultListenEvent) {
                val key = "${ev.songId}|${ev.dateTimestamp}|${ev.secondsListened}"
                if (seenEvents.add(key)) {
                    mergedEvents.add(ev)
                }
            }
            target.listenEvents.forEach(::addIfNew)
            guest.listenEvents.forEach(::addIfNew)
            mergedEvents.sortByDescending { it.dateTimestamp }

            // Carry over active preferences when target hasn't explicitly overridden them
            val mergedPrefs = VaultPreferences(
                demoModeEnabled = target.preferences.demoModeEnabled ?: guest.preferences.demoModeEnabled,
                lowEndModeOverride = target.preferences.lowEndModeOverride ?: guest.preferences.lowEndModeOverride,
                startupSoundEnabled = guest.preferences.startupSoundEnabled,
            )

            return AccountVaultSnapshot(
                likedTrackTimestamps = mergedLikes,
                playlists = mergedPlaylists,
                listenEvents = mergedEvents,
                preferences = mergedPrefs,
            )
        }
    }
}
