package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class DilzzRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Pengguna harus login dengan Google terlebih dahulu.")
        if (!user.isEmailVerified) {
            throw SecurityException("Email akun Google belum terverifikasi.")
        }
        return user.uid
    }

    fun observeBlacklistStatus(userId: String): Flow<BlacklistEntry?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID sesi tidak cocok." }
        val docRef = db.collection("blacklist").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BlacklistEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    fun observeAppConfig(): Flow<AppConfig> = flow {
        val uid = requireUserId()
        val docRef = db.collection("app_config").document("global")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AppConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AppConfig()
                    } else {
                        AppConfig()
                    }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun fetchPublicAppConfig(): AppConfig? {
        return try {
            val snapshot = withTimeout(12_000L) {
                db.collection("app_config").document("global").get().await()
            }
            if (snapshot.exists()) {
                snapshot.toObject(
                    AppConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun observeSystemTweak(): Flow<SystemTweakConfig> = flow {
        val uid = requireUserId()
        val docRef = db.collection("system_tweaks").document("global")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            SystemTweakConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: SystemTweakConfig()
                    } else {
                        SystemTweakConfig()
                    }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    fun observePublishedBanners(): Flow<List<BannerItem>> = flow {
        val uid = requireUserId()
        val path = "banners"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BannerItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.orderIndex }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePublishedFeatures(): Flow<List<FeatureItem>> = flow {
        val uid = requireUserId()
        val path = "features"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FeatureItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.orderIndex }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePublishedModules(): Flow<List<ModuleItem>> = flow {
        val uid = requireUserId()
        val path = "modules"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModuleItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.orderIndex }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID sesi tidak cocok." }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    fun observeUserHistory(userId: String): Flow<List<ActivityHistoryItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID sesi tidak cocok." }
        val path = "users/$userId/history"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActivityHistoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.timestampMs }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeLocalSettings(userId: String): Flow<LocalSetting> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID sesi tidak cocok." }
        val docRef = db.collection("users").document(userId)
            .collection("local_settings").document("default")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            LocalSetting::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: LocalSetting(userId = userId)
                    } else {
                        LocalSetting(userId = userId)
                    }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        user: FirebaseUser,
        deviceModel: String,
        androidVersion: String,
        deviceBindingId: String = ""
    ): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "UID tidak cocok." }
            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Member DilzzXyXit")
                .take(80)
            val safeModel = deviceModel.ifBlank { "Android Device" }.take(100)
            val safeOs = androidVersion.ifBlank { "Android" }.take(40)
            val safeEmail = user.email?.takeIf { it.isNotBlank() }?.take(160)
            val safeDeviceId = deviceBindingId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(128)

            val docRef = db.collection("users").document(uid)
            val existing = withTimeout(15_000L) { docRef.get().await() }
            if (existing.exists()) {
                val existingLegacyId = existing.getString("lockedDeviceId").orEmpty().trim()
                val existingBoundRaw = (existing.get("boundDeviceIds") as? List<*>)
                    ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotBlank() } }
                    .orEmpty()
                val maxDevices = (existing.getLong("maxAllowedDevices")?.toInt() ?: 3).coerceIn(1, 20)

                val combinedDevices = linkedSetOf<String>().apply {
                    if (existingLegacyId.isNotBlank()) add(existingLegacyId)
                    addAll(existingBoundRaw)
                }
                if (safeDeviceId.isNotBlank() &&
                    !combinedDevices.contains(safeDeviceId) &&
                    combinedDevices.size < maxDevices
                ) {
                    combinedDevices.add(safeDeviceId)
                }
                val finalBoundDevices = combinedDevices.toList()

                val updates = buildMap<String, Any> {
                    if (safeEmail != null) put("email", safeEmail)
                    put("deviceModel", safeModel)
                    put("androidVersion", safeOs)
                    if (existingLegacyId.isBlank() && safeDeviceId.isNotBlank()) {
                        put("lockedDeviceId", safeDeviceId)
                    }
                    if (finalBoundDevices != existingBoundRaw) {
                        put("boundDeviceIds", finalBoundDevices)
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                withTimeout(15_000L) { docRef.update(updates).await() }
            } else {
                val initialBound = if (safeDeviceId.isNotBlank()) listOf(safeDeviceId) else emptyList()
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    put("deviceModel", safeModel)
                    put("androidVersion", safeOs)
                    put("membershipTier", "free")
                    put("premiumExpiresAtMs", 0L)
                    put("bio", "")
                    put("avatarUrl", "")
                    put("customCardsJson", "[]")
                    if (safeDeviceId.isNotBlank()) put("lockedDeviceId", safeDeviceId)
                    put("boundDeviceIds", initialBound)
                    put("maxAllowedDevices", 3)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                withTimeout(15_000L) { docRef.set(payload).await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfileCustomization(
        displayName: String,
        bio: String,
        avatarUrl: String,
        customCardsJson: String
    ): Result<Unit> {
        val uidOrNull = auth.currentUser?.uid
        val docPath = "users/${uidOrNull ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "Member DilzzXyXit" }.take(80)
            val safeAvatar = avatarUrl.trim().take(600)
            if (safeAvatar.isNotBlank() &&
                !safeAvatar.startsWith("https://") &&
                !safeAvatar.startsWith("firestore://asset_packs/") &&
                !safeAvatar.startsWith("/sdcard/Download/DILZZXYXIT/") &&
                !safeAvatar.startsWith("/storage/emulated/0/Download/DILZZXYXIT/")
            ) {
                return Result.failure(IllegalArgumentException("URL foto profil harus menggunakan HTTPS atau aset lokal resmi."))
            }
            withTimeout(15_000L) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "displayName" to safeName,
                        "bio" to bio.trim().take(300),
                        "avatarUrl" to safeAvatar,
                        "customCardsJson" to customCardsJson.take(8000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logUserActivity(
        actionType: String,
        title: String,
        detail: String = "",
        sizeBytes: Long = 0L,
        status: String = "success"
    ): Result<Unit> {
        val uidOrNull = auth.currentUser?.uid
        val safeId = "hist_${System.currentTimeMillis()}_${(100..999).random()}"
        val docPath = "users/${uidOrNull ?: "unauthenticated"}/history/$safeId"
        return try {
            val uid = requireUserId()
            val safeType = actionType.takeIf {
                it in setOf("download", "launch", "module", "feature", "tweak", "update")
            } ?: "feature"
            val safeStatus = status.takeIf {
                it in setOf("success", "warning", "error")
            } ?: "success"
            val payload = mapOf(
                "userId" to uid,
                "actionType" to safeType,
                "title" to title.trim().ifBlank { "Aktivitas" }.take(100),
                "detail" to detail.trim().take(300),
                "sizeBytes" to sizeBytes.coerceIn(0L, 1073741824L),
                "status" to safeStatus,
                "timestampMs" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(uid)
                .collection("history")
                .document(safeId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveLocalSettings(
        proxyHost: String,
        proxyPort: Int,
        proxyEnabled: Boolean,
        loadingDurationMs: Int
    ): Result<Unit> {
        val uidOrNull = auth.currentUser?.uid
        val docPath = "users/${uidOrNull ?: "unauthenticated"}/local_settings/default"
        return try {
            val uid = requireUserId()
            val safeHost = proxyHost.trim().take(200)
            val safePort = proxyPort.coerceIn(0, 65535)
            val safeDuration = loadingDurationMs.coerceIn(0, 30000)

            val docRef = db.collection("users").document(uid)
                .collection("local_settings").document("default")
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "proxyHost" to safeHost,
                        "proxyPort" to safePort,
                        "proxyEnabled" to proxyEnabled,
                        "loadingDurationMs" to safeDuration,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "proxyHost" to safeHost,
                        "proxyPort" to safePort,
                        "proxyEnabled" to proxyEnabled,
                        "loadingDurationMs" to safeDuration,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
