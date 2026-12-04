package com.example.data.preferences

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private val Context.accountsDataStore: DataStore<Preferences> by preferencesDataStore(name = "offbeat_accounts")

@Immutable
data class UserProfile(
    val id: String,
    val displayName: String,
    val username: String,
    val bio: String,
    val avatarPath: String?,
    val isGuest: Boolean,
    val createdAtMs: Long,
)

@Serializable
internal data class StoredAccountRecord(
    val id: String,
    val displayName: String,
    val username: String,
    val bio: String = "Listening off-grid",
    val avatarPath: String? = null,
    val isGuest: Boolean = false,
    val passwordSaltHex: String? = null,
    val passwordHashHex: String? = null,
    val createdAtMs: Long = 0L,
)

@Serializable
internal data class AccountsStoreSnapshot(
    val activeAccountId: String? = null,
    val accounts: List<StoredAccountRecord> = emptyList(),
)

sealed interface AuthResult {
    data class Success(val profile: UserProfile) : AuthResult
    data class Error(val message: String) : AuthResult
}

/**
 * 100% offline-first multi-account & profile manager backed by DataStore + salted PBKDF2-HMAC-SHA256
 * password verification and locally persisted square-cropped JPEG avatars.
 */
class LocalAccountManager(private val context: Context) {

    private object Keys {
        val ACCOUNTS_JSON = stringPreferencesKey("accounts_snapshot_json")
    }

    private val avatarsDir: File by lazy {
        File(context.filesDir, "avatars").apply { mkdirs() }
    }

    private val snapshotFlow: Flow<AccountsStoreSnapshot> = context.accountsDataStore.data.map { prefs ->
        val raw = prefs[Keys.ACCOUNTS_JSON]
        if (raw.isNullOrBlank()) {
            AccountsStoreSnapshot()
        } else {
            runCatching { json.decodeFromString<AccountsStoreSnapshot>(raw) }
                .getOrDefault(AccountsStoreSnapshot())
        }
    }

    val activeProfile: Flow<UserProfile?> = snapshotFlow.map { snap ->
        val activeId = snap.activeAccountId ?: return@map null
        snap.accounts.firstOrNull { it.id == activeId }?.toPublicProfile()
    }

    val savedProfiles: Flow<List<UserProfile>> = snapshotFlow.map { snap ->
        snap.accounts
            .sortedWith(compareByDescending<StoredAccountRecord> { it.id == snap.activeAccountId }.thenByDescending { it.createdAtMs })
            .map { it.toPublicProfile() }
    }

    /**
     * Ensures an active session exists on startup—opening directly into Guest mode by default
     * so users never hit a blocking login wall at launch.
     */
    suspend fun ensureActiveSessionOrGuest(): UserProfile = withContext(Dispatchers.IO) {
        val current = snapshotFlow.first()
        val existingActive = current.activeAccountId?.let { id ->
            current.accounts.firstOrNull { it.id == id }
        }
        if (existingActive != null) {
            return@withContext existingActive.toPublicProfile()
        }
        continueAsGuest()
    }

    suspend fun registerAccount(
        displayName: String,
        usernameOrEmail: String,
        password: String,
        bio: String = "Listening off-grid",
        pendingAvatarUri: Uri? = null,
        preCroppedAvatarPath: String? = null,
        carryGuestAvatarPath: String? = null,
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanDisplay = displayName.trim()
        val cleanUser = normalizeUsername(usernameOrEmail)
        if (cleanDisplay.length !in 1..40) {
            return@withContext AuthResult.Error("Enter a display name (up to 40 characters).")
        }
        if (cleanUser.length < 2 || cleanUser.contains(' ')) {
            return@withContext AuthResult.Error("Enter a valid @handle or email (no spaces).")
        }
        if (password.length < 4) {
            return@withContext AuthResult.Error("Password must be at least 4 characters.")
        }

        val current = snapshotFlow.first()
        if (current.accounts.any { !it.isGuest && it.username.equals(cleanUser, ignoreCase = true) }) {
            return@withContext AuthResult.Error("A Sonic Pass with @$cleanUser already exists.")
        }

        val newId = "acc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2HmacSha256(password, salt)

        val savedAvatarPath = when {
            !preCroppedAvatarPath.isNullOrBlank() -> copyAvatarInternal(preCroppedAvatarPath, newId)
            pendingAvatarUri != null -> saveCroppedAvatarInternal(newId, pendingAvatarUri)
            !carryGuestAvatarPath.isNullOrBlank() -> copyAvatarInternal(carryGuestAvatarPath, newId)
            else -> null
        }

        val record = StoredAccountRecord(
            id = newId,
            displayName = cleanDisplay,
            username = cleanUser,
            bio = bio.trim().ifBlank { "Listening off-grid" }.take(90),
            avatarPath = savedAvatarPath,
            isGuest = false,
            passwordSaltHex = salt.toHex(),
            passwordHashHex = hash.toHex(),
            createdAtMs = System.currentTimeMillis(),
        )

        saveSnapshot(
            current.copy(
                activeAccountId = record.id,
                accounts = current.accounts + record,
            )
        )
        AuthResult.Success(record.toPublicProfile())
    }

    suspend fun signIn(
        usernameOrEmail: String,
        password: String,
        carryGuestAvatarPath: String? = null,
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanUser = normalizeUsername(usernameOrEmail)
        if (cleanUser.isEmpty() || password.isEmpty()) {
            return@withContext AuthResult.Error("Enter both @handle/email and password.")
        }

        val current = snapshotFlow.first()
        val match = current.accounts.firstOrNull {
            !it.isGuest && it.username.equals(cleanUser, ignoreCase = true)
        } ?: return@withContext AuthResult.Error("No local Sonic Pass found for \"@$cleanUser\".")

        val saltHex = match.passwordSaltHex
        val hashHex = match.passwordHashHex
        if (saltHex.isNullOrBlank() || hashHex.isNullOrBlank() || !verifyPassword(password, saltHex, hashHex)) {
            return@withContext AuthResult.Error("Incorrect password. Please try again.")
        }

        val resolvedAvatar = if (match.avatarPath.isNullOrBlank() && !carryGuestAvatarPath.isNullOrBlank()) {
            copyAvatarInternal(carryGuestAvatarPath, match.id)
        } else {
            match.avatarPath
        }
        val updatedMatch = if (resolvedAvatar != match.avatarPath) match.copy(avatarPath = resolvedAvatar) else match
        val updatedAccounts = current.accounts.map { if (it.id == updatedMatch.id) updatedMatch else it }

        saveSnapshot(current.copy(activeAccountId = updatedMatch.id, accounts = updatedAccounts))
        AuthResult.Success(updatedMatch.toPublicProfile())
    }

    suspend fun continueAsGuest(): UserProfile = withContext(Dispatchers.IO) {
        val current = snapshotFlow.first()
        val existingGuest = current.accounts.firstOrNull { it.id == GUEST_ID || it.isGuest }
        val guestRecord = existingGuest ?: StoredAccountRecord(
            id = GUEST_ID,
            displayName = "Guest Listener",
            username = "guest",
            bio = "Off-grid music explorer",
            avatarPath = null,
            isGuest = true,
            passwordSaltHex = null,
            passwordHashHex = null,
            createdAtMs = System.currentTimeMillis(),
        )
        val updatedList = if (existingGuest != null) current.accounts else current.accounts + guestRecord
        saveSnapshot(
            current.copy(
                activeAccountId = guestRecord.id,
                accounts = updatedList,
            )
        )
        guestRecord.toPublicProfile()
    }

    suspend fun switchToAccount(accountId: String, password: String? = null): AuthResult = withContext(Dispatchers.IO) {
        val current = snapshotFlow.first()
        val target = current.accounts.firstOrNull { it.id == accountId }
            ?: return@withContext AuthResult.Error("Sonic Pass profile not found.")

        if (target.isGuest) {
            saveSnapshot(current.copy(activeAccountId = target.id))
            return@withContext AuthResult.Success(target.toPublicProfile())
        }

        val entered = password.orEmpty()
        val saltHex = target.passwordSaltHex
        val hashHex = target.passwordHashHex
        if (entered.isEmpty() || saltHex.isNullOrBlank() || hashHex.isNullOrBlank() || !verifyPassword(entered, saltHex, hashHex)) {
            return@withContext AuthResult.Error("Incorrect password for ${target.displayName}.")
        }

        saveSnapshot(current.copy(activeAccountId = target.id))
        AuthResult.Success(target.toPublicProfile())
    }

    suspend fun logoutToGuest(resetGuestProfile: Boolean = false): UserProfile = withContext(Dispatchers.IO) {
        val current = snapshotFlow.first()
        if (resetGuestProfile) {
            val existingGuest = current.accounts.firstOrNull { it.id == GUEST_ID || it.isGuest }
            existingGuest?.avatarPath?.let { deleteAvatarIfInsideDir(it) }
            val freshGuest = StoredAccountRecord(
                id = GUEST_ID,
                displayName = "Guest Listener",
                username = "guest",
                bio = "Off-grid music explorer",
                avatarPath = null,
                isGuest = true,
                passwordSaltHex = null,
                passwordHashHex = null,
                createdAtMs = System.currentTimeMillis(),
            )
            val withoutGuest = current.accounts.filterNot { it.id == GUEST_ID || it.isGuest }
            saveSnapshot(
                current.copy(
                    activeAccountId = freshGuest.id,
                    accounts = withoutGuest + freshGuest,
                )
            )
            return@withContext freshGuest.toPublicProfile()
        }
        continueAsGuest()
    }

    suspend fun logout() {
        logoutToGuest(resetGuestProfile = false)
    }

    suspend fun updateActiveProfileInfo(displayName: String, bio: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanName = displayName.trim()
        if (cleanName.length !in 1..40) {
            return@withContext AuthResult.Error("Display name must be 1–40 characters.")
        }
        val cleanBio = bio.trim().ifBlank { "Listening off-grid" }.take(90)
        val current = snapshotFlow.first()
        val activeId = current.activeAccountId ?: return@withContext AuthResult.Error("No active profile.")
        var updatedRecord: StoredAccountRecord? = null
        val updatedAccounts = current.accounts.map { rec ->
            if (rec.id == activeId) {
                rec.copy(displayName = cleanName, bio = cleanBio).also { updatedRecord = it }
            } else rec
        }
        val result = updatedRecord ?: return@withContext AuthResult.Error("No active profile.")
        saveSnapshot(current.copy(accounts = updatedAccounts))
        AuthResult.Success(result.toPublicProfile())
    }

    suspend fun updateActiveAvatar(uri: Uri): String? = withContext(Dispatchers.IO) {
        val current = snapshotFlow.first()
        val activeId = current.activeAccountId ?: return@withContext null
        val activeRec = current.accounts.firstOrNull { it.id == activeId } ?: return@withContext null
        val newPath = saveCroppedAvatarInternal(activeId, uri) ?: return@withContext null

        // Remove old avatar file cleanly after new file is written
        activeRec.avatarPath?.let { old -> deleteAvatarIfInsideDir(old) }

        val updatedAccounts = current.accounts.map { rec ->
            if (rec.id == activeId) rec.copy(avatarPath = newPath) else rec
        }
        saveSnapshot(current.copy(accounts = updatedAccounts))
        newPath
    }

    suspend fun updateActiveAvatarFromCroppedFile(croppedFilePath: String): String? = withContext(Dispatchers.IO) {
        val current = snapshotFlow.first()
        val activeId = current.activeAccountId ?: return@withContext null
        val activeRec = current.accounts.firstOrNull { it.id == activeId } ?: return@withContext null
        val baseCanonical = avatarsDir.canonicalPath + File.separator
        val candidate = File(croppedFilePath)
        if (!candidate.canonicalPath.startsWith(baseCanonical) || !candidate.exists()) {
            return@withContext null
        }
        val finalPath = copyAvatarInternal(candidate.absolutePath, activeId) ?: return@withContext null
        if (candidate.absolutePath != finalPath) {
            deleteAvatarIfInsideDir(candidate.absolutePath)
        }
        activeRec.avatarPath?.let { old -> deleteAvatarIfInsideDir(old) }

        val updatedAccounts = current.accounts.map { rec ->
            if (rec.id == activeId) rec.copy(avatarPath = finalPath) else rec
        }
        saveSnapshot(current.copy(accounts = updatedAccounts))
        finalPath
    }

    suspend fun removeActiveAvatar() = withContext(Dispatchers.IO) {
        val current = snapshotFlow.first()
        val activeId = current.activeAccountId ?: return@withContext
        val activeRec = current.accounts.firstOrNull { it.id == activeId } ?: return@withContext
        activeRec.avatarPath?.let { old -> deleteAvatarIfInsideDir(old) }
        val updatedAccounts = current.accounts.map { rec ->
            if (rec.id == activeId) rec.copy(avatarPath = null) else rec
        }
        saveSnapshot(current.copy(accounts = updatedAccounts))
    }

    private suspend fun saveSnapshot(snapshot: AccountsStoreSnapshot) {
        context.accountsDataStore.edit { prefs ->
            prefs[Keys.ACCOUNTS_JSON] = json.encodeToString(snapshot)
        }
    }

    private fun saveCroppedAvatarInternal(accountId: String, uri: Uri): String? {
        return runCatching {
            val safeId = accountId.replace(Regex("[^a-zA-Z0-9_-]"), "")
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var inSample = 1
            while ((srcW / inSample) > 720 && (srcH / inSample) > 720) {
                inSample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = inSample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val side = minOf(decoded.width, decoded.height)
            val cropX = (decoded.width - side) / 2
            val cropY = (decoded.height - side) / 2
            val squared = Bitmap.createBitmap(decoded, cropX, cropY, side, side)
            if (squared !== decoded) decoded.recycle()

            val targetPx = minOf(side, 360)
            val scaled = if (side != targetPx) {
                Bitmap.createScaledBitmap(squared, targetPx, targetPx, true).also {
                    if (it !== squared) squared.recycle()
                }
            } else squared

            val targetFile = File(avatarsDir, "${safeId}_${System.currentTimeMillis()}.jpg")
            val baseCanonical = avatarsDir.canonicalPath + File.separator
            if (!targetFile.canonicalPath.startsWith(baseCanonical)) {
                scaled.recycle()
                return@runCatching null
            }

            FileOutputStream(targetFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            scaled.recycle()
            targetFile.absolutePath
        }.getOrNull()
    }

    private fun copyAvatarInternal(sourcePath: String, targetAccountId: String): String? {
        return runCatching {
            val baseCanonical = avatarsDir.canonicalPath + File.separator
            val srcFile = File(sourcePath)
            if (!srcFile.canonicalPath.startsWith(baseCanonical) || !srcFile.exists()) {
                return@runCatching null
            }
            val safeId = targetAccountId.replace(Regex("[^a-zA-Z0-9_-]"), "")
            val destFile = File(avatarsDir, "${safeId}_${System.currentTimeMillis()}.jpg")
            if (!destFile.canonicalPath.startsWith(baseCanonical)) return@runCatching null
            srcFile.copyTo(destFile, overwrite = true)
            destFile.absolutePath
        }.getOrNull()
    }

    private fun deleteAvatarIfInsideDir(path: String) {
        runCatching {
            val f = File(path)
            val baseCanonical = avatarsDir.canonicalPath + File.separator
            if (f.canonicalPath.startsWith(baseCanonical) && f.exists()) {
                f.delete()
            }
        }
    }

    private fun StoredAccountRecord.toPublicProfile(): UserProfile {
        val validAvatar = avatarPath?.takeIf { File(it).exists() }
        return UserProfile(
            id = id,
            displayName = displayName,
            username = username,
            bio = bio,
            avatarPath = validAvatar,
            isGuest = isGuest,
            createdAtMs = createdAtMs,
        )
    }

    companion object {
        const val GUEST_ID = "guest_default"
        private const val PBKDF2_ITERATIONS = 10_000
        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun normalizeUsername(raw: String): String = raw.trim().removePrefix("@").lowercase()

        /**
         * Pure RFC 8018 PBKDF2-HMAC-SHA256 implementation compatible with Android API 24+ and JVM tests.
         */
        fun pbkdf2HmacSha256(
            password: String,
            salt: ByteArray,
            iterations: Int = PBKDF2_ITERATIONS,
            keyLengthBytes: Int = 32,
        ): ByteArray {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(password.toByteArray(Charsets.UTF_8), "HmacSHA256"))

            val blocks = (keyLengthBytes + 31) / 32
            val out = ByteArray(blocks * 32)
            for (blockIndex in 1..blocks) {
                val intBlock = byteArrayOf(
                    ((blockIndex ushr 24) and 0xFF).toByte(),
                    ((blockIndex ushr 16) and 0xFF).toByte(),
                    ((blockIndex ushr 8) and 0xFF).toByte(),
                    (blockIndex and 0xFF).toByte(),
                )
                mac.update(salt)
                var u = mac.doFinal(intBlock)
                val t = u.copyOf()
                for (i in 2..iterations) {
                    u = mac.doFinal(u)
                    for (j in t.indices) {
                        t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                    }
                }
                System.arraycopy(t, 0, out, (blockIndex - 1) * 32, 32)
            }
            return out.copyOf(keyLengthBytes)
        }

        fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
            val salt = hexToBytes(saltHex) ?: return false
            val expected = hexToBytes(expectedHashHex) ?: return false
            val candidate = pbkdf2HmacSha256(password, salt, keyLengthBytes = expected.size)
            return MessageDigest.isEqual(candidate, expected)
        }

        fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

        fun hexToBytes(hex: String): ByteArray? {
            if (hex.length % 2 != 0) return null
            return runCatching {
                ByteArray(hex.length / 2) { idx ->
                    hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
                }
            }.getOrNull()
        }
    }
}
