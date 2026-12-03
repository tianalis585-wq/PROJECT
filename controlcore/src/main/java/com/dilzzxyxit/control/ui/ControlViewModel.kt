package com.dilzzxyxit.control.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dilzzxyxit.control.data.AppConfig
import com.dilzzxyxit.control.data.BannerItem
import com.dilzzxyxit.control.data.BannerMediaType
import com.dilzzxyxit.control.data.BlacklistEntry
import com.dilzzxyxit.control.data.ControlRepository
import com.dilzzxyxit.control.data.FeatureItem
import com.dilzzxyxit.control.data.InstalledAppEntry
import com.dilzzxyxit.control.data.ModuleItem
import com.dilzzxyxit.control.data.SystemTweakConfig
import com.dilzzxyxit.control.data.UploadedAssetResult
import com.dilzzxyxit.control.data.UserProfile
import com.dilzzxyxit.control.data.ZipFolderSummary
import com.dilzzxyxit.control.system.ControlNetworkMonitor
import com.dilzzxyxit.control.system.ControlShizukuBridge
import com.dilzzxyxit.control.system.LocalBridgeSync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class UploadProgressState(
    val isUploading: Boolean = false,
    val progress: Float = 0f,
    val uploadedResult: UploadedAssetResult? = null,
    val error: String? = null
)

class ControlViewModel(
    private val repository: ControlRepository
) : ViewModel() {

    private val _appConfig = MutableStateFlow(AppConfig())
    val appConfig = _appConfig.asStateFlow()

    private val _banners = MutableStateFlow<List<BannerItem>>(emptyList())
    val banners = _banners.asStateFlow()

    private val _features = MutableStateFlow<List<FeatureItem>>(emptyList())
    val features = _features.asStateFlow()

    private val _modules = MutableStateFlow<List<ModuleItem>>(emptyList())
    val modules = _modules.asStateFlow()

    private val _systemTweak = MutableStateFlow(SystemTweakConfig())
    val systemTweak = _systemTweak.asStateFlow()

    val cloudUsers: StateFlow<List<UserProfile>> =
        repository.observeCloudUsers()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cloudBlacklist: StateFlow<List<BlacklistEntry>> =
        repository.observeCloudBlacklist()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _installedApps = MutableStateFlow<List<InstalledAppEntry>>(emptyList())
    val installedApps = _installedApps.asStateFlow()

    private val _uploadState = MutableStateFlow(UploadProgressState())
    val uploadState = _uploadState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    private val _isApplyingTweaks = MutableStateFlow(false)
    val isApplyingTweaks = _isApplyingTweaks.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage = _snackbarMessage.asStateFlow()

    private val networkMonitor = ControlNetworkMonitor(repository.context)
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val isCloudSignedIn: Boolean
        get() = repository.isCloudSignedIn

    val isBootstrapAdmin: Boolean
        get() = repository.isBootstrapAdmin()

    init {
        reloadFromLocalBridge()
        observeServerStreams()
    }

    override fun onCleared() {
        networkMonitor.release()
        super.onCleared()
    }

    fun retryNetworkSync() {
        val online = networkMonitor.refreshNow()
        _snackbarMessage.value = if (online) {
            "Koneksi tersedia. Sinkronisasi Server aktif."
        } else {
            "Perangkat masih offline. Perubahan tetap tersimpan ke Local Bridge."
        }
    }

    private fun observeServerStreams() {
        viewModelScope.launch {
            repository.observeCloudAppConfig().collect { remote ->
                if (remote != null) {
                    _appConfig.value = remote
                    persistLocalBridge()
                }
            }
        }
        viewModelScope.launch {
            repository.observeCloudSystemTweak().collect { remote ->
                if (remote != null) {
                    _systemTweak.value = remote
                    persistLocalBridge()
                }
            }
        }
        viewModelScope.launch {
            repository.observeCloudBanners().collect { remoteList ->
                if (remoteList != null) {
                    _banners.value = remoteList
                    persistLocalBridge()
                }
            }
        }
        viewModelScope.launch {
            repository.observeCloudFeatures().collect { remoteList ->
                if (remoteList != null) {
                    _features.value = remoteList
                    persistLocalBridge()
                }
            }
        }
        viewModelScope.launch {
            repository.observeCloudModules().collect { remoteList ->
                if (remoteList != null) {
                    _modules.value = remoteList
                    persistLocalBridge()
                }
            }
        }
    }

    fun reloadFromLocalBridge() {
        val snap = LocalBridgeSync.readState()
        _appConfig.value = snap.appConfig
        _banners.value = snap.banners
        _features.value = snap.features
        _modules.value = snap.modules
        _systemTweak.value = snap.systemTweak
    }

    fun postStatusMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun resetUploadState() {
        _uploadState.value = UploadProgressState()
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = repository.loadInstalledLaunchableApps()
        }
    }

    suspend fun resolvePreviewMediaUri(rawUrl: String): String? =
        repository.resolveMediaUriForPreview(rawUrl)

    fun saveAppConfig(draft: AppConfig) {
        viewModelScope.launch {
            _isSaving.value = true
            val updated = draft.copy(
                id = "global",
                appTitle = draft.appTitle.trim().ifBlank { "DilzzXy XIT" },
                betaTag = draft.betaTag.trim().ifBlank { "PATCH" },
                targetPackage = draft.targetPackage.trim(),
                targetAppName = draft.targetAppName.trim(),
                bgmUrl = draft.bgmUrl.trim(),
                bgmTitle = draft.bgmTitle.trim(),
                appLogoUrl = draft.appLogoUrl.trim(),
                controlLogoUrl = draft.controlLogoUrl.trim(),
                accentColorKey = draft.accentColorKey.trim().ifBlank { "cyan" },
                featureSectionTitle = draft.featureSectionTitle.trim().ifBlank { "Menu Fitur" },
                launchButtonText = draft.launchButtonText.trim().ifBlank { "Launch App" },
                footerNote = draft.footerNote.trim(),
                bannerIntervalSec = draft.bannerIntervalSec.coerceIn(2L, 60L),
                latestVersionCode = draft.latestVersionCode.coerceIn(1L, 999999L),
                latestVersionName = draft.latestVersionName.trim().ifBlank { "1.0" },
                minSupportedVersionCode = draft.minSupportedVersionCode.coerceIn(1L, 999999L),
                updateTitle = draft.updateTitle.trim().ifBlank { "Update DilzzXy XIT Tersedia" },
                updateMessage = draft.updateMessage.trim(),
                updateUrl = draft.updateUrl.trim(),
                bottomNavEnabled = draft.bottomNavEnabled,
                navHomeLabel = draft.navHomeLabel.trim().ifBlank { "Home" }.take(20),
                navModulesLabel = draft.navModulesLabel.trim().ifBlank { "Modules" }.take(20),
                navHistoryLabel = draft.navHistoryLabel.trim().ifBlank { "History" }.take(20),
                navProfileLabel = draft.navProfileLabel.trim().ifBlank { "Profile" }.take(20),
                showModulesTab = draft.showModulesTab,
                showHistoryTab = draft.showHistoryTab,
                showProfileTab = draft.showProfileTab,
                modulesInfoTitle = draft.modulesInfoTitle.trim().ifBlank { "Informasi Modules" }.take(80),
                modulesInfoBody = draft.modulesInfoBody.trim().take(500),
                introVideoEnabled = draft.introVideoEnabled,
                introVideoUrl = draft.introVideoUrl.trim(),
                introDurationSec = draft.introDurationSec.coerceIn(2L, 20L)
            )
            _appConfig.value = updated
            val localRes = persistLocalBridge()
            val cloudRes = repository.pushAppConfigToCloudIfSignedIn(updated)
            _isSaving.value = false
            _snackbarMessage.value = buildSyncFeedback(
                successLabel = "Logo, Tampilan, Update & Konfigurasi tersinkron real-time ke Server.",
                localRes = localRes,
                cloudRes = cloudRes
            )
        }
    }

    fun saveBanner(
        existingId: String?,
        title: String,
        imageUrl: String,
        mediaType: BannerMediaType,
        videoUrl: String,
        orderIndex: Long,
        published: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val docId = existingId?.takeIf { it.isNotBlank() }
                ?: "banner_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val item = BannerItem(
                id = docId,
                title = title.trim().ifBlank { "Banner 16:9" },
                imageUrl = imageUrl.trim(),
                mediaType = mediaType.wireValue,
                videoUrl = videoUrl.trim(),
                orderIndex = orderIndex,
                published = published
            )
            val nextList = (_banners.value.filterNot { it.id == docId } + item)
                .sortedBy { it.orderIndex }
            _banners.value = nextList
            val localRes = persistLocalBridge()
            val cloudRes = repository.pushBannerToCloudIfSignedIn(item)
            _isSaving.value = false
            _snackbarMessage.value = buildSyncFeedback(
                successLabel = "Banner 16:9 tersinkron real-time ke Server.",
                localRes = localRes,
                cloudRes = cloudRes
            )
            onComplete()
        }
    }

    fun toggleBannerPublished(banner: BannerItem, published: Boolean) {
        viewModelScope.launch {
            val updated = banner.copy(published = published)
            _banners.value = _banners.value.map { if (it.id == banner.id) updated else it }
            persistLocalBridge()
            val cloudRes = repository.pushBannerToCloudIfSignedIn(updated)
            if (cloudRes.isFailure) {
                _snackbarMessage.value = formatCloudError(cloudRes.exceptionOrNull())
            }
        }
    }

    fun deleteBanner(bannerId: String) {
        viewModelScope.launch {
            _banners.value = _banners.value.filterNot { it.id == bannerId }
            persistLocalBridge()
            val cloudRes = repository.deleteBannerFromCloudIfSignedIn(bannerId)
            _snackbarMessage.value = if (cloudRes.isSuccess) {
                "Banner dihapus dari Server."
            } else {
                "Dihapus lokal. ${formatCloudError(cloudRes.exceptionOrNull())}"
            }
        }
    }

    fun saveFeature(
        feature: FeatureItem,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val docId = feature.id.ifBlank {
                "feat_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            }
            val finalFeature = feature.copy(id = docId)
            val nextList = (_features.value.filterNot { it.id == docId } + finalFeature)
                .sortedBy { it.orderIndex }
            _features.value = nextList
            val localRes = persistLocalBridge()
            val cloudRes = repository.pushFeatureToCloudIfSignedIn(finalFeature)
            _isSaving.value = false
            _snackbarMessage.value = buildSyncFeedback(
                successLabel = "Fitur '${finalFeature.title}' tersinkron real-time ke Server.",
                localRes = localRes,
                cloudRes = cloudRes
            )
            onComplete()
        }
    }

    fun toggleFeaturePublished(feature: FeatureItem, published: Boolean) {
        viewModelScope.launch {
            val updated = feature.copy(published = published)
            _features.value = _features.value.map { if (it.id == feature.id) updated else it }
            persistLocalBridge()
            val cloudRes = repository.pushFeatureToCloudIfSignedIn(updated)
            if (cloudRes.isFailure) {
                _snackbarMessage.value = formatCloudError(cloudRes.exceptionOrNull())
            }
        }
    }

    fun deleteFeature(featureId: String) {
        viewModelScope.launch {
            _features.value = _features.value.filterNot { it.id == featureId }
            persistLocalBridge()
            val cloudRes = repository.deleteFeatureFromCloudIfSignedIn(featureId)
            _snackbarMessage.value = if (cloudRes.isSuccess) {
                "Fitur dihapus dari Server."
            } else {
                "Dihapus lokal. ${formatCloudError(cloudRes.exceptionOrNull())}"
            }
        }
    }

    fun saveModule(
        module: ModuleItem,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val docId = module.id.ifBlank {
                "mod_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            }
            val finalModule = module.copy(id = docId)
            val nextList = (_modules.value.filterNot { it.id == docId } + finalModule)
                .sortedBy { it.orderIndex }
            _modules.value = nextList
            val localRes = persistLocalBridge()
            val cloudRes = repository.pushModuleToCloudIfSignedIn(finalModule)
            _isSaving.value = false
            _snackbarMessage.value = buildSyncFeedback(
                successLabel = "Module '${finalModule.title}' tersinkron real-time ke Server.",
                localRes = localRes,
                cloudRes = cloudRes
            )
            onComplete()
        }
    }

    fun toggleModulePublished(module: ModuleItem, published: Boolean) {
        viewModelScope.launch {
            val updated = module.copy(published = published)
            _modules.value = _modules.value.map { if (it.id == module.id) updated else it }
            persistLocalBridge()
            val cloudRes = repository.pushModuleToCloudIfSignedIn(updated)
            if (cloudRes.isFailure) {
                _snackbarMessage.value = formatCloudError(cloudRes.exceptionOrNull())
            }
        }
    }

    fun deleteModule(moduleId: String) {
        viewModelScope.launch {
            _modules.value = _modules.value.filterNot { it.id == moduleId }
            persistLocalBridge()
            val cloudRes = repository.deleteModuleFromCloudIfSignedIn(moduleId)
            _snackbarMessage.value = if (cloudRes.isSuccess) {
                "Module dihapus dari Server."
            } else {
                "Module dihapus lokal. ${formatCloudError(cloudRes.exceptionOrNull())}"
            }
        }
    }

    fun updateAndApplySystemTweaks(
        config: SystemTweakConfig,
        applyViaShizukuNow: Boolean
    ) {
        viewModelScope.launch {
            _systemTweak.value = config
            val localRes = persistLocalBridge()
            val cloudRes = repository.pushSystemTweakToCloudIfSignedIn(config)
            if (applyViaShizukuNow) {
                _isApplyingTweaks.value = true
                val res = ControlShizukuBridge.applyDisplayAndTouchTweaks(
                    context = repository.context,
                    dpiValue = if (config.dpiEnabled) config.dpiValue else null,
                    animationScale = config.animationScale,
                    pointerSpeed = config.pointerSpeed,
                    refreshRateHz = config.refreshRateHz
                )
                _isApplyingTweaks.value = false
                val shizukuMsg = res.getOrElse {
                    it.localizedMessage ?: "Gagal menerapkan tweak via Shizuku."
                }
                _snackbarMessage.value = if (cloudRes.isSuccess) {
                    "$shizukuMsg • Tersinkron ke Server."
                } else {
                    "$shizukuMsg • ${formatCloudError(cloudRes.exceptionOrNull())}"
                }
            } else {
                _snackbarMessage.value = buildSyncFeedback(
                    successLabel = "Pengaturan DPI, Gestur & FPS tersinkron real-time ke Server.",
                    localRes = localRes,
                    cloudRes = cloudRes
                )
            }
        }
    }

    fun resetSystemTweaksViaShizuku() {
        viewModelScope.launch {
            _isApplyingTweaks.value = true
            val res = ControlShizukuBridge.resetDisplayDpi(repository.context)
            val resetConfig = SystemTweakConfig()
            _systemTweak.value = resetConfig
            persistLocalBridge()
            val cloudRes = repository.pushSystemTweakToCloudIfSignedIn(resetConfig)
            _isApplyingTweaks.value = false
            val baseMsg = res.getOrElse {
                it.localizedMessage ?: "Gagal mereset tweak perangkat."
            }
            _snackbarMessage.value = if (cloudRes.isSuccess) {
                "$baseMsg • Server diperbarui."
            } else {
                "$baseMsg • ${formatCloudError(cloudRes.exceptionOrNull())}"
            }
        }
    }

    fun stageLocalZipToBridge(
        context: Context,
        uri: Uri,
        onStaged: (path: String, fileName: String, folders: List<ZipFolderSummary>) -> Unit
    ) {
        viewModelScope.launch {
            _uploadState.value = UploadProgressState(isUploading = true, progress = 0.4f)
            val res = LocalBridgeSync.copyPickedZipToLocalBridge(context, uri)
            if (res.isSuccess) {
                val staged = res.getOrThrow()
                _uploadState.value = UploadProgressState(
                    isUploading = false,
                    progress = 1f,
                    uploadedResult = UploadedAssetResult(
                        packUri = staged.filePath,
                        fileName = staged.fileName,
                        totalBytes = staged.totalBytes.toInt(),
                        zipFolders = staged.folders
                    )
                )
                onStaged(staged.filePath, staged.fileName, staged.folders)
                _snackbarMessage.value = "ZIP '${staged.fileName}' siap di /sdcard/Download/DILZZXYXIT/file.zip."
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "Gagal memproses file ZIP."
                _uploadState.value = UploadProgressState(isUploading = false, error = msg)
                _snackbarMessage.value = msg
            }
        }
    }

    fun stageLocalMediaToBridge(
        context: Context,
        uri: Uri,
        prefix: String,
        onStaged: (localPath: String) -> Unit
    ) {
        viewModelScope.launch {
            _uploadState.value = UploadProgressState(isUploading = true, progress = 0.5f)
            val res = LocalBridgeSync.copyPickedMediaToLocalBridge(context, uri, prefix)
            _uploadState.value = UploadProgressState(isUploading = false, progress = 1f)
            if (res.isSuccess) {
                onStaged(res.getOrThrow())
                _snackbarMessage.value = "Media lokal disiapkan."
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal menyalin media."
            }
        }
    }

    fun stageLocalModuleToBridge(
        context: Context,
        uri: Uri,
        onStaged: (path: String, fileName: String, totalBytes: Long) -> Unit
    ) {
        viewModelScope.launch {
            _uploadState.value = UploadProgressState(isUploading = true, progress = 0.45f)
            val res = LocalBridgeSync.copyPickedModuleToLocalBridge(context, uri)
            if (res.isSuccess) {
                val staged = res.getOrThrow()
                _uploadState.value = UploadProgressState(
                    isUploading = false,
                    progress = 1f,
                    uploadedResult = UploadedAssetResult(
                        packUri = staged.filePath,
                        fileName = staged.fileName,
                        totalBytes = staged.totalBytes.toInt(),
                        zipFolders = staged.folders
                    )
                )
                onStaged(staged.filePath, staged.fileName, staged.totalBytes)
                _snackbarMessage.value = "File module '${staged.fileName}' siap disinkronkan."
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "Gagal memproses file module."
                _uploadState.value = UploadProgressState(isUploading = false, error = msg)
                _snackbarMessage.value = msg
            }
        }
    }

    fun uploadFilePackToCloud(
        uri: Uri,
        inspectAsZip: Boolean,
        onUploaded: (UploadedAssetResult) -> Unit
    ) {
        viewModelScope.launch {
            _uploadState.value = UploadProgressState(isUploading = true, progress = 0.05f)
            val res = repository.uploadLocalAssetPackToCloud(
                uri = uri,
                inspectAsZip = inspectAsZip
            ) { progress ->
                _uploadState.update { it.copy(progress = progress) }
            }
            if (res.isSuccess) {
                val uploaded = res.getOrThrow()
                _uploadState.value = UploadProgressState(
                    isUploading = false,
                    progress = 1f,
                    uploadedResult = uploaded
                )
                onUploaded(uploaded)
                _snackbarMessage.value = "Upload Cloud selesai (${uploaded.fileName})."
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "Gagal mengunggah ke Cloud."
                _uploadState.value = UploadProgressState(isUploading = false, error = msg)
                _snackbarMessage.value = msg
            }
        }
    }

    fun openDilzzClientApp(context: Context) {
        val res = LocalBridgeSync.openDilzzClientApp(context)
        if (res.isFailure) {
            _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage
                ?: "Gagal membuka DilzzXy XIT."
        }
    }

    fun setMemberBlacklist(targetUserId: String, blocked: Boolean, reason: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.setMemberBlacklist(targetUserId, blocked, reason)
            _isSaving.value = false
            _snackbarMessage.value = if (res.isSuccess) {
                if (blocked) "Member $targetUserId diblokir real-time." else "Blokir $targetUserId dibuka."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Gagal memperbarui blacklist."
            }
        }
    }

    fun grantAdminAccess(targetUid: String, email: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.grantAdminAccess(targetUid, email)
            _isSaving.value = false
            _snackbarMessage.value = if (res.isSuccess) {
                "Akses Admin Cloud diberikan untuk $email."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Gagal menambah admin."
            }
        }
    }

    fun updateMemberProfileAndSubscription(
        targetUserId: String,
        displayName: String,
        membershipTier: String,
        premiumExpiresAtMs: Long,
        bio: String,
        avatarUrl: String,
        customCardsJson: String,
        accountLocked: Boolean? = null,
        resetDeviceLock: Boolean = false,
        maxAllowedDevices: Int? = null,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.updateMemberProfileAndSubscription(
                targetUserId = targetUserId,
                displayName = displayName,
                membershipTier = membershipTier,
                premiumExpiresAtMs = premiumExpiresAtMs,
                bio = bio,
                avatarUrl = avatarUrl,
                customCardsJson = customCardsJson,
                accountLocked = accountLocked,
                resetDeviceLock = resetDeviceLock,
                maxAllowedDevices = maxAllowedDevices
            )
            _isSaving.value = false
            _snackbarMessage.value = if (res.isSuccess) {
                if (resetDeviceLock) "Profile diperbarui & seluruh slot perangkat direset."
                else "Profile & kuota perangkat member berhasil diperbarui."
            } else {
                formatCloudError(res.exceptionOrNull())
            }
            if (res.isSuccess) onComplete()
        }
    }

    private fun buildSyncFeedback(
        successLabel: String,
        localRes: Result<Unit>,
        cloudRes: Result<Unit>
    ): String {
        return when {
            cloudRes.isSuccess -> successLabel
            localRes.isSuccess -> "Tersimpan lokal. ${formatCloudError(cloudRes.exceptionOrNull())}"
            else -> formatCloudError(cloudRes.exceptionOrNull() ?: localRes.exceptionOrNull())
        }
    }

    private fun formatCloudError(error: Throwable?): String {
        val raw = error?.localizedMessage ?: return "Sinkronisasi server belum terhubung."
        return when {
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Akses tulis Server ditolak. Pastikan login Admin terverifikasi & seluruh URL memakai HTTPS."
            raw.contains("UNAVAILABLE", ignoreCase = true) ||
                raw.contains("DEADLINE_EXCEEDED", ignoreCase = true) ||
                raw.contains("timed out", ignoreCase = true) ->
                "Jaringan terputus/timeout. Perubahan disimpan lokal sementara."
            else -> raw
        }
    }

    private suspend fun persistLocalBridge(): Result<Unit> {
        return repository.syncFullStateToBridge(
            appConfig = _appConfig.value,
            banners = _banners.value,
            features = _features.value,
            modules = _modules.value,
            systemTweak = _systemTweak.value
        )
    }
}
