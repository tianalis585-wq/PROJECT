package com.dilzzxyxit.control.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import com.dilzzxyxit.control.auth.authStateFlow
import com.dilzzxyxit.control.system.LocalBridgeSync
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class ControlRepository(
    val context: Context,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        resolveFirestoreDatabaseId(context.applicationContext)
    ),
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "tianalis585@gmail.com"
        const val MAX_CLOUD_PACK_BYTES = 5 * 1024 * 1024
        private const val RAW_CHUNK_SIZE = 380 * 1024
        private const val TAG = "ControlRepo"
        private const val PACK_URI_PREFIX = "firestore://asset_packs/"

        private fun resolveFirestoreDatabaseId(appContext: Context): String {
            return try {
                val id = appContext.resources.getIdentifier(
                    "firestore_database_id",
                    "string",
                    appContext.packageName
                )
                if (id != 0) appContext.getString(id) else "(default)"
            } catch (_: Exception) {
                "(default)"
            }
        }
    }

    val isCloudSignedIn: Boolean
        get() = auth.currentUser != null && auth.currentUser?.isEmailVerified == true

    fun isBootstrapAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified &&
            user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    }

    private fun requireSignedInUid(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Belum terhubung ke Server Cloud. Ketuk SERVER OFF di atas untuk menyinkronkan ke database.")
        if (!user.isEmailVerified) {
            throw SecurityException("Email Google Admin belum terverifikasi.")
        }
        return user.uid
    }

    private fun validateSafeMediaUrlOrEmpty(raw: String, label: String): String {
        val u = raw.trim().take(600)
        if (u.isBlank()) return ""
        val allowed = u.startsWith("https://") ||
            u.matches(Regex("^firestore://asset_packs/[a-zA-Z0-9_\\-]+$")) ||
            u.startsWith("/sdcard/Download/DILZZXYXIT/") ||
            u.startsWith("/storage/emulated/0/Download/DILZZXYXIT/")
        if (!allowed) {
            throw IllegalArgumentException("$label wajib menggunakan HTTPS yang aman, Cloud Pack, atau folder DILZZXYXIT.")
        }
        return u
    }

    fun observeCloudAppConfig(): Flow<AppConfig?> = auth.authStateFlow().flatMapLatest { user ->
        if (user == null) {
            flowOf(null)
        } else {
            val docRef = db.collection("app_config").document("global")
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AppConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    unwrapAndLog(error, "GET app_config/global")
                    emit(null)
                }
        }
    }

    fun observeCloudSystemTweak(): Flow<SystemTweakConfig?> = auth.authStateFlow().flatMapLatest { user ->
        if (user == null) {
            flowOf(null)
        } else {
            val docRef = db.collection("system_tweaks").document("global")
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            SystemTweakConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    unwrapAndLog(error, "GET system_tweaks/global")
                    emit(null)
                }
        }
    }

    fun observeCloudBanners(): Flow<List<BannerItem>?> = auth.authStateFlow().flatMapLatest { user ->
        if (user == null) {
            flowOf(null)
        } else {
            db.collection("banners")
                .snapshots()
                .map<com.google.firebase.firestore.QuerySnapshot, List<BannerItem>?> { snapshot ->
                    snapshot.toObjects(
                        BannerItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.orderIndex }
                }
                .catch { error ->
                    unwrapAndLog(error, "LIST banners")
                    emit(null)
                }
        }
    }

    fun observeCloudFeatures(): Flow<List<FeatureItem>?> = auth.authStateFlow().flatMapLatest { user ->
        if (user == null) {
            flowOf(null)
        } else {
            db.collection("features")
                .snapshots()
                .map<com.google.firebase.firestore.QuerySnapshot, List<FeatureItem>?> { snapshot ->
                    snapshot.toObjects(
                        FeatureItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.orderIndex }
                }
                .catch { error ->
                    unwrapAndLog(error, "LIST features")
                    emit(null)
                }
        }
    }

    fun observeCloudModules(): Flow<List<ModuleItem>?> = auth.authStateFlow().flatMapLatest { user ->
        if (user == null) {
            flowOf(null)
        } else {
            db.collection("modules")
                .snapshots()
                .map<com.google.firebase.firestore.QuerySnapshot, List<ModuleItem>?> { snapshot ->
                    snapshot.toObjects(
                        ModuleItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.orderIndex }
                }
                .catch { error ->
                    unwrapAndLog(error, "LIST modules")
                    emit(null)
                }
        }
    }

    fun observeCloudUsers(): Flow<List<UserProfile>> = auth.authStateFlow().flatMapLatest { user ->
        if (user == null) {
            flowOf(emptyList())
        } else {
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    unwrapAndLog(error, "LIST users")
                    emit(emptyList())
                }
        }
    }

    fun observeCloudBlacklist(): Flow<List<BlacklistEntry>> = auth.authStateFlow().flatMapLatest { user ->
        if (user == null) {
            flowOf(emptyList())
        } else {
            db.collection("blacklist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BlacklistEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, "LIST blacklist")
                    emit(emptyList())
                }
        }
    }

    suspend fun syncFullStateToBridge(
        appConfig: AppConfig,
        banners: List<BannerItem>,
        features: List<FeatureItem>,
        modules: List<ModuleItem>,
        systemTweak: SystemTweakConfig
    ): Result<Unit> {
        return LocalBridgeSync.writeState(
            context = context,
            appConfig = appConfig,
            banners = banners,
            features = features,
            modules = modules,
            systemTweak = systemTweak
        )
    }

    suspend fun pushAppConfigToCloudIfSignedIn(appConfig: AppConfig): Result<Unit> =
        runCatchingExceptCancel {
            val uid = requireSignedInUid()
            val safeBgm = validateSafeMediaUrlOrEmpty(appConfig.bgmUrl, "URL BGM")
            val safeAppLogo = validateSafeMediaUrlOrEmpty(appConfig.appLogoUrl, "URL Logo App")
            val safeCtrlLogo = validateSafeMediaUrlOrEmpty(appConfig.controlLogoUrl, "URL Logo Control")
            val safeUpdateUrl = validateSafeMediaUrlOrEmpty(appConfig.updateUrl, "URL Update")
            val safeIntroUrl = validateSafeMediaUrlOrEmpty(appConfig.introVideoUrl, "URL Video Intro")
            val docRef = db.collection("app_config").document("global")
            val existing = withTimeout(15_000L) { docRef.get().await() }
            val payload = mapOf(
                "appTitle" to appConfig.appTitle.trim().ifBlank { "DilzzXy XIT" }.take(40),
                "betaTag" to appConfig.betaTag.trim().ifBlank { "PATCH" }.take(20),
                "targetPackage" to appConfig.targetPackage.trim().take(160),
                "targetAppName" to appConfig.targetAppName.trim().take(80),
                "bgmUrl" to safeBgm,
                "bgmTitle" to appConfig.bgmTitle.trim().take(80),
                "bgmEnabled" to appConfig.bgmEnabled,
                "appLogoUrl" to safeAppLogo,
                "controlLogoUrl" to safeCtrlLogo,
                "accentColorKey" to appConfig.accentColorKey.trim().ifBlank { "cyan" }.take(30),
                "featureSectionTitle" to appConfig.featureSectionTitle.trim().ifBlank { "Menu Fitur" }.take(60),
                "launchButtonText" to appConfig.launchButtonText.trim().ifBlank { "Launch App" }.take(60),
                "footerNote" to appConfig.footerNote.trim().take(160),
                "bannerIntervalSec" to appConfig.bannerIntervalSec.coerceIn(2L, 60L),
                "latestVersionCode" to appConfig.latestVersionCode.coerceIn(1L, 999999L),
                "latestVersionName" to appConfig.latestVersionName.trim().ifBlank { "1.0" }.take(30),
                "minSupportedVersionCode" to appConfig.minSupportedVersionCode.coerceIn(1L, 999999L),
                "forceUpdate" to appConfig.forceUpdate,
                "updateTitle" to appConfig.updateTitle.trim().ifBlank { "Update DilzzXy XIT Tersedia" }.take(100),
                "updateMessage" to appConfig.updateMessage.trim().take(400),
                "updateUrl" to safeUpdateUrl,
                "bottomNavEnabled" to appConfig.bottomNavEnabled,
                "navHomeLabel" to appConfig.navHomeLabel.trim().ifBlank { "Home" }.take(20),
                "navModulesLabel" to appConfig.navModulesLabel.trim().ifBlank { "Modules" }.take(20),
                "navHistoryLabel" to appConfig.navHistoryLabel.trim().ifBlank { "History" }.take(20),
                "navProfileLabel" to appConfig.navProfileLabel.trim().ifBlank { "Profile" }.take(20),
                "showModulesTab" to appConfig.showModulesTab,
                "showHistoryTab" to appConfig.showHistoryTab,
                "showProfileTab" to appConfig.showProfileTab,
                "modulesInfoTitle" to appConfig.modulesInfoTitle.trim().ifBlank { "Informasi Modules" }.take(80),
                "modulesInfoBody" to appConfig.modulesInfoBody.trim().take(500),
                "introVideoEnabled" to appConfig.introVideoEnabled,
                "introVideoUrl" to safeIntroUrl,
                "introDurationSec" to appConfig.introDurationSec.coerceIn(2L, 20L),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeout(15_000L) {
                if (existing.exists()) docRef.update(payload).await() else docRef.set(payload).await()
            }
        }

    suspend fun pushSystemTweakToCloudIfSignedIn(tweak: SystemTweakConfig): Result<Unit> =
        runCatchingExceptCancel {
            val uid = requireSignedInUid()
            val docRef = db.collection("system_tweaks").document("global")
            val existing = docRef.get().await()
            val safeSens = tweak.gestureSensitivity.takeIf {
                it in setOf("low", "balanced", "fast", "instant")
            } ?: "fast"
            val safeGlide = tweak.touchGlidePreset.takeIf {
                it in setOf("standard", "high_glide", "ultra_smooth")
            } ?: "ultra_smooth"
            val payload = mapOf(
                "dpiEnabled" to tweak.dpiEnabled,
                "dpiValue" to tweak.dpiValue.coerceIn(120, 1200),
                "animationScale" to tweak.animationScale.coerceIn(0f, 10f).toDouble(),
                "gestureSensitivity" to safeSens,
                "pointerSpeed" to tweak.pointerSpeed.coerceIn(-7, 7),
                "refreshRateHz" to tweak.refreshRateHz.coerceIn(30, 240),
                "touchGlidePreset" to safeGlide,
                "disableTouchDelay" to tweak.disableTouchDelay,
                "gpuRenderBoost" to tweak.gpuRenderBoost,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) docRef.update(payload).await() else docRef.set(payload).await()
        }

    suspend fun pushBannerToCloudIfSignedIn(banner: BannerItem): Result<Unit> =
        runCatchingExceptCancel {
            requireSignedInUid()
            val docRef = db.collection("banners").document(banner.id)
            val existing = docRef.get().await()
            val safeImg = validateSafeMediaUrlOrEmpty(
                banner.imageUrl.trim().ifBlank { "https://dilzzxyxit.panel/poster.jpg" },
                "URL Gambar Banner"
            )
            val safeVideo = validateSafeMediaUrlOrEmpty(banner.videoUrl, "URL Video Banner")
            val safeMediaType = banner.resolvedMediaType().wireValue
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to banner.title.trim().ifBlank { "Banner" }.take(100),
                        "imageUrl" to safeImg,
                        "mediaType" to safeMediaType,
                        "videoUrl" to safeVideo,
                        "orderIndex" to banner.orderIndex.coerceIn(0L, 1000L),
                        "published" to banner.published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "title" to banner.title.trim().ifBlank { "Banner" }.take(100),
                        "imageUrl" to safeImg,
                        "mediaType" to safeMediaType,
                        "videoUrl" to safeVideo,
                        "orderIndex" to banner.orderIndex.coerceIn(0L, 1000L),
                        "published" to banner.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun deleteBannerFromCloudIfSignedIn(bannerId: String): Result<Unit> =
        runCatchingExceptCancel {
            requireSignedInUid()
            db.collection("banners").document(bannerId).delete().await()
        }

    suspend fun pushFeatureToCloudIfSignedIn(feature: FeatureItem): Result<Unit> =
        runCatchingExceptCancel {
            requireSignedInUid()
            val wireType = feature.resolvedType().wireValue
            val safeUploadMethod = feature.uploadMethod.takeIf {
                it in setOf("local_bridge", "cloud_pack", "https_url")
            } ?: "local_bridge"
            val safeFlowMode = feature.copyFlowMode.takeIf {
                it in setOf("manual_select", "auto_all", "target_subfolder")
            } ?: "auto_all"
            val safeGlide = feature.touchGlidePreset.takeIf {
                it in setOf("standard", "high_glide", "ultra_smooth")
            } ?: "ultra_smooth"

            val safeZipUrl = validateSafeMediaUrlOrEmpty(feature.assetZipUrl, "URL Paket ZIP")
            val mutableFields = mapOf<String, Any>(
                "title" to feature.title.trim().ifBlank { "Fitur" }.take(80),
                "subtitle" to feature.subtitle.trim().take(250),
                "iconKey" to feature.iconKey.trim().ifBlank { "bolt" }.take(50),
                "featureType" to wireType,
                "actionLabel" to feature.actionLabel.trim().ifBlank { "Download Package Files" }.take(60),
                "assetZipUrl" to safeZipUrl,
                "targetSubfolder" to feature.targetSubfolder.trim().take(160),
                "proxyHost" to feature.proxyHost.trim().take(200),
                "proxyPort" to feature.proxyPort.coerceIn(0L, 65535L),
                "orderIndex" to feature.orderIndex.coerceIn(0L, 1000L),
                "published" to feature.published,
                "uploadMethod" to safeUploadMethod,
                "zipSourcePath" to feature.zipSourcePath.trim().take(300),
                "copyTargetDir" to feature.copyTargetDir.trim().ifBlank { "/sdcard/Android/data" }.take(300),
                "copyFlowMode" to safeFlowMode,
                "overwriteExisting" to feature.overwriteExisting,
                "useShizukuCopy" to feature.useShizukuCopy,
                "autoLaunchEnabled" to feature.autoLaunchEnabled,
                "autoLaunchPackage" to feature.autoLaunchPackage.trim().take(160),
                "autoLaunchDelayMs" to feature.autoLaunchDelayMs.coerceIn(0L, 30000L),
                "dpiEnabled" to feature.dpiEnabled,
                "dpiValue" to feature.dpiValue.coerceIn(120, 1200),
                "animationScale" to feature.animationScale.coerceIn(0f, 10f).toDouble(),
                "pointerSpeed" to feature.pointerSpeed.coerceIn(-7, 7),
                "refreshRateHz" to feature.refreshRateHz.coerceIn(30, 240),
                "touchGlidePreset" to safeGlide,
                "loadingDurationMs" to feature.loadingDurationMs.coerceIn(0L, 30000L),
                "fpsTarget" to feature.fpsTarget.coerceIn(30, 240),
                "dnsHost" to feature.dnsHost.trim().take(160),
                "badgeLabel" to feature.badgeLabel.trim().take(30),
                "accentColorKey" to feature.accentColorKey.trim().ifBlank { "cyan" }.take(30),
                "confirmBeforeRun" to feature.confirmBeforeRun,
                "hapticFeedback" to feature.hapticFeedback,
                "templateTitle" to feature.templateTitle.trim().take(100),
                "templateSubtitle" to feature.templateSubtitle.trim().take(250),
                "templatePresetsJson" to feature.templatePresetsJson.take(16000),
                "featureTier" to if (feature.isPremiumTier()) "premium" else "free",
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val docRef = db.collection("features").document(feature.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(mutableFields).await()
            } else {
                docRef.set(mutableFields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
        }

    suspend fun deleteFeatureFromCloudIfSignedIn(featureId: String): Result<Unit> =
        runCatchingExceptCancel {
            requireSignedInUid()
            db.collection("features").document(featureId).delete().await()
        }

    suspend fun pushModuleToCloudIfSignedIn(module: ModuleItem): Result<Unit> =
        runCatchingExceptCancel {
            requireSignedInUid()
            val safeFormat = module.formatTag.trim().uppercase().ifBlank { "ZIP" }.take(20)
            val safeTier = if (module.isPremiumTier()) "premium" else "free"
            val safeDownloadUrl = validateSafeMediaUrlOrEmpty(module.downloadUrl, "URL Download Module")
            val mutableFields = mapOf<String, Any>(
                "title" to module.title.trim().ifBlank { "Module" }.take(80),
                "description" to module.description.trim().take(400),
                "infoText" to module.infoText.trim().take(500),
                "category" to module.category.trim().ifBlank { "Umum" }.take(40),
                "formatTag" to safeFormat,
                "fileSizeBytes" to module.fileSizeBytes.coerceIn(0L, 1073741824L),
                "uploadedDateText" to module.uploadedDateText.trim().take(40),
                "downloadUrl" to safeDownloadUrl,
                "zipSourcePath" to module.zipSourcePath.trim().take(300),
                "copyTargetDir" to module.copyTargetDir.trim().ifBlank { "/sdcard/Android/data" }.take(300),
                "targetPackage" to module.targetPackage.trim().take(160),
                "tier" to safeTier,
                "dpiEnabled" to module.dpiEnabled,
                "dpiValue" to module.dpiValue.coerceIn(120, 1200),
                "refreshRateHz" to module.refreshRateHz.coerceIn(30, 240),
                "animationScale" to module.animationScale.coerceIn(0f, 10f).toDouble(),
                "pointerSpeed" to module.pointerSpeed.coerceIn(-7, 7),
                "orderIndex" to module.orderIndex.coerceIn(0L, 1000L),
                "published" to module.published,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("modules").document(module.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(mutableFields).await()
            } else {
                docRef.set(mutableFields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
        }

    suspend fun deleteModuleFromCloudIfSignedIn(moduleId: String): Result<Unit> =
        runCatchingExceptCancel {
            requireSignedInUid()
            db.collection("modules").document(moduleId).delete().await()
        }

    suspend fun updateMemberProfileAndSubscription(
        targetUserId: String,
        displayName: String,
        membershipTier: String,
        premiumExpiresAtMs: Long,
        bio: String,
        avatarUrl: String,
        customCardsJson: String,
        accountLocked: Boolean? = null,
        resetDeviceLock: Boolean = false,
        maxAllowedDevices: Int? = null
    ): Result<Unit> = runCatchingExceptCancel {
        requireSignedInUid()
        val cleanUid = targetUserId.trim()
        require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            "Format UID user tidak valid."
        }
        val safeAvatar = validateSafeMediaUrlOrEmpty(avatarUrl, "URL Avatar")
        val safeTier = if (membershipTier.equals("premium", ignoreCase = true)) "premium" else "free"
        val docRef = db.collection("users").document(cleanUid)
        val updates = buildMap<String, Any> {
            put("displayName", displayName.trim().ifBlank { "Member DilzzXyXit" }.take(80))
            put("membershipTier", safeTier)
            put("premiumExpiresAtMs", premiumExpiresAtMs.coerceAtLeast(0L))
            put("bio", bio.trim().take(300))
            put("avatarUrl", safeAvatar)
            put("customCardsJson", customCardsJson.take(8000))
            if (accountLocked != null) put("accountLocked", accountLocked)
            if (maxAllowedDevices != null) put("maxAllowedDevices", maxAllowedDevices.coerceIn(1, 20))
            if (resetDeviceLock) {
                put("lockedDeviceId", "")
                put("boundDeviceIds", emptyList<String>())
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
        withTimeout(15_000L) {
            docRef.update(updates).await()
        }
    }

    suspend fun resolveMediaUriForPreview(rawUrl: String): String? = withContext(Dispatchers.IO) {
        if (rawUrl.isBlank()) return@withContext null
        if (rawUrl.startsWith("/")) {
            val file = File(rawUrl)
            return@withContext if (file.exists() && file.isFile) Uri.fromFile(file).toString() else null
        }
        if (!rawUrl.startsWith(PACK_URI_PREFIX)) return@withContext rawUrl
        val packId = rawUrl.removePrefix(PACK_URI_PREFIX).trim()
        if (packId.isBlank()) return@withContext null

        val cacheDir = File(context.cacheDir, "control_media_packs").apply { mkdirs() }
        val cached = File(cacheDir, packId)
        if (cached.exists() && cached.length() > 0L) {
            return@withContext Uri.fromFile(cached).toString()
        }
        return@withContext try {
            val chunksSnap = db.collection("asset_packs")
                .document(packId)
                .collection("chunks")
                .get()
                .await()
            val ordered = chunksSnap.documents
                .mapNotNull { doc ->
                    val idx = doc.getLong("index")?.toInt() ?: return@mapNotNull null
                    val data = doc.getString("dataBase64") ?: return@mapNotNull null
                    idx to data
                }
                .sortedBy { it.first }
            if (ordered.isEmpty()) return@withContext null
            FileOutputStream(cached).use { fos ->
                ordered.forEach { (_, b64) ->
                    fos.write(Base64.decode(b64, Base64.DEFAULT))
                }
                fos.flush()
            }
            Uri.fromFile(cached).toString()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun setMemberBlacklist(
        targetUserId: String,
        blocked: Boolean,
        reason: String
    ): Result<Unit> = runCatchingExceptCancel {
        val adminUid = requireSignedInUid()
        val cleanUid = targetUserId.trim()
        require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            "Format UID user tidak valid."
        }
        val cleanReason = reason.trim().ifBlank {
            if (blocked) "Akses dibatasi oleh Control Panel." else "Akses dipulihkan."
        }.take(300)

        val docRef = db.collection("blacklist").document(cleanUid)
        val existing = docRef.get().await()
        if (existing.exists()) {
            docRef.update(
                mapOf(
                    "blocked" to blocked,
                    "reason" to cleanReason,
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "userId" to cleanUid,
                    "blocked" to blocked,
                    "reason" to cleanReason,
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun grantAdminAccess(targetUid: String, email: String): Result<Unit> =
        runCatchingExceptCancel {
            requireSignedInUid()
            val cleanUid = targetUid.trim()
            val cleanEmail = email.trim().take(160)
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "UID tidak valid." }
            require(cleanEmail.contains("@")) { "Email tidak valid." }

            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "uid" to cleanUid,
                    "email" to cleanEmail,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun uploadLocalAssetPackToCloud(
        uri: Uri,
        inspectAsZip: Boolean,
        onProgress: (Float) -> Unit
    ): Result<UploadedAssetResult> = withContext(Dispatchers.IO) {
        try {
            val adminUid = auth.currentUser?.uid
                ?: return@withContext Result.failure(
                    IllegalStateException("Hubungkan akun Google Admin di atas agar bisa upload ke Server Cloud.")
                )
            val resolver = context.contentResolver
            val mimeType = (resolver.getType(uri) ?: "application/octet-stream").take(100)
            var fileName = "asset_pack.bin"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) fileName = cursor.getString(idx)?.take(160) ?: fileName
                }
            }

            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Gagal membaca file terpilih."))

            if (bytes.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("File kosong (0 byte)."))
            }
            if (bytes.size > MAX_CLOUD_PACK_BYTES) {
                return@withContext Result.failure(
                    IllegalStateException("Ukuran file melebihi batas Cloud 5 MB. Gunakan Metode Local Bridge atau URL HTTPS.")
                )
            }

            val zipFolders = if (inspectAsZip) inspectZipBytes(bytes) else emptyList()
            val packId = "pack_${UUID.randomUUID().toString().replace("-", "").take(14)}"

            val chunks = mutableListOf<ByteArray>()
            var offset = 0
            while (offset < bytes.size) {
                val end = (offset + RAW_CHUNK_SIZE).coerceAtMost(bytes.size)
                chunks.add(bytes.copyOfRange(offset, end))
                offset = end
            }

            val packRef = db.collection("asset_packs").document(packId)
            packRef.set(
                mapOf(
                    "packId" to packId,
                    "fileName" to fileName,
                    "mimeType" to mimeType,
                    "totalBytes" to bytes.size,
                    "chunkCount" to chunks.size,
                    "uploadedBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            chunks.forEachIndexed { index, chunkBytes ->
                val encoded = Base64.encodeToString(chunkBytes, Base64.NO_WRAP)
                packRef.collection("chunks").document(index.toString()).set(
                    mapOf("index" to index, "dataBase64" to encoded)
                ).await()
                onProgress((index + 1).toFloat() / chunks.size.toFloat())
            }

            Result.success(
                UploadedAssetResult(
                    packUri = "$PACK_URI_PREFIX$packId",
                    fileName = fileName,
                    totalBytes = bytes.size,
                    zipFolders = zipFolders
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud asset pack upload failed", e)
            Result.failure(e)
        }
    }

    private fun inspectZipBytes(bytes: ByteArray): List<ZipFolderSummary> {
        val counts = linkedMapOf<String, Int>()
        val sizes = linkedMapOf<String, Long>()
        return try {
            ZipInputStream(BufferedInputStream(ByteArrayInputStream(bytes))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val clean = entry.name.trimStart('/')
                    if (clean.isNotBlank() && !clean.contains("..")) {
                        val top = clean.substringBefore('/')
                        if (top.isNotBlank() && !top.startsWith("__MACOSX")) {
                            if (!entry.isDirectory) {
                                counts[top] = (counts[top] ?: 0) + 1
                                val sz = if (entry.size > 0) entry.size else 0L
                                sizes[top] = (sizes[top] ?: 0L) + sz
                            } else if (!counts.containsKey(top)) {
                                counts[top] = 0
                                sizes[top] = 0L
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            counts.entries.map { (folder, count) ->
                ZipFolderSummary(folder, count, sizes[folder] ?: 0L)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun loadInstalledLaunchableApps(): List<InstalledAppEntry> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                    InstalledAppEntry(packageName = pkg, appName = label)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.appName.lowercase() }
        }

    private suspend inline fun runCatchingExceptCancel(crossinline block: suspend () -> Unit): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Operation error", e)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(error: Throwable, contextLabel: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Stream ($contextLabel) notice", firestoreError ?: error)
    }
}
