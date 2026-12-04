package com.example.data.preferences

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream

@Serializable
data class SonicPassBackupEnvelope(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val displayName: String = "Sonic Pass",
    val username: String = "listener",
    val vault: AccountVaultSnapshot = AccountVaultSnapshot(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

sealed interface BackupImportResult {
    data class Success(val envelope: SonicPassBackupEnvelope) : BackupImportResult
    data class Error(val message: String) : BackupImportResult
}

object SonicPassBackupManager {

    private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024 // 5 MB safety limit

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun encodeBackupJson(
        displayName: String,
        username: String,
        vault: AccountVaultSnapshot,
    ): String {
        val envelope = SonicPassBackupEnvelope(
            schemaVersion = SonicPassBackupEnvelope.CURRENT_SCHEMA_VERSION,
            exportedAtMs = System.currentTimeMillis(),
            displayName = displayName,
            username = username,
            vault = vault,
        )
        return jsonCodec.encodeToString(envelope)
    }

    fun parseAndValidateBackup(rawJson: String): BackupImportResult {
        if (rawJson.isBlank()) {
            return BackupImportResult.Error("Backup file is empty.")
        }
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return BackupImportResult.Error("Backup file exceeds the 5 MB safety limit.")
        }
        val parsed = runCatching {
            jsonCodec.decodeFromString<SonicPassBackupEnvelope>(rawJson)
        }.getOrNull() ?: return BackupImportResult.Error("Invalid Sonic Pass JSON backup format.")

        if (parsed.schemaVersion < 1 || parsed.schemaVersion > SonicPassBackupEnvelope.CURRENT_SCHEMA_VERSION) {
            return BackupImportResult.Error("Unsupported backup version: ${parsed.schemaVersion}.")
        }
        if (parsed.username.isBlank() && parsed.displayName.isBlank()) {
            return BackupImportResult.Error("Backup metadata is missing profile identity.")
        }
        return BackupImportResult.Success(parsed)
    }

    suspend fun writeBackupToUri(
        context: Context,
        uri: Uri,
        displayName: String,
        username: String,
        vault: AccountVaultSnapshot,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val content = encodeBackupJson(displayName, username, vault)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Could not open destination file for backup.")
        }
    }

    suspend fun readBackupFromUri(
        context: Context,
        uri: Uri,
    ): BackupImportResult = withContext(Dispatchers.IO) {
        val rawText = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val baos = ByteArrayOutputStream()
                val buf = ByteArray(16_384)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BACKUP_BYTES) {
                        return@withContext BackupImportResult.Error("Backup file exceeds the 5 MB safety limit.")
                    }
                    baos.write(buf, 0, read)
                }
                baos.toString(Charsets.UTF_8.name())
            }
        }.getOrNull() ?: return@withContext BackupImportResult.Error("Unable to read selected backup file.")

        parseAndValidateBackup(rawText)
    }
}
