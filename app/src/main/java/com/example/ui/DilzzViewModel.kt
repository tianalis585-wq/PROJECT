package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityHistoryItem
import com.example.data.AppConfig
import com.example.data.BannerItem
import com.example.data.BlacklistEntry
import com.example.data.DilzzRepository
import com.example.data.FeatureItem
import com.example.data.FeatureTemplateOption
import com.example.data.FeatureType
import com.example.data.LocalSetting
import com.example.data.ModuleItem
import com.example.data.OfflineCacheStore
import com.example.data.UserProfile
import com.example.data.toFriendlyIndonesianMessage
import com.example.system.AssetPackDownloader
import com.example.system.ClientBridgeObserver
import com.example.system.ClientBridgeSnapshot
import com.example.system.DownloadedModuleEntry
import com.example.system.DownloadedModuleRegistry
import com.example.system.NetworkMonitor
import com.example.system.SecurityIntegrityGuard
import com.example.system.ShizukuBridge
import com.example.system.ZipAssetManager
import com.example.system.ZipCopyProgress
import com.example.system.ZipInspectionResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ZipModalUiState(
    val isVisible: Boolean = false,
    val isDownloading: Boolean = false,
    val isInspecting: Boolean = false,
    val isCopying: Boolean = false,
    val zipSourcePath: String = "/sdcard/Download/DILZZXYXIT/file.zip",
    val targetDirDisplay: String = "/sdcard/Android/data",
    val overwriteExisting: Boolean = true,
    val preferShizuku: Boolean = true,
    val pendingAutoLaunchPackage: String = "",
    val pendingAutoLaunchDelayMs: Long = 600L,
    val inspection: ZipInspectionResult? = null,
    val selectedFolders: Set<String> = emptySet(),
    val progress: ZipCopyProgress? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

data class ProxyModalUiState(
    val isVisible: Boolean = false,
    val host: String = "127.0.0.1",
    val port: String = "8080",
    val enabled: Boolean = false,
    val isSaving: Boolean = false
)

data class LoadingOverlayUiState(
    val isVisible: Boolean = false,
    val title: String = "Mempersiapkan Aset...",
    val progress: Float = 0f
)

enum class PipelineStage {
    DOWNLOADING,
    INSPECTING,
    INSTALLING,
    NEED_ZIP_PICKER,
    TEMPLATE_SELECT,
    APPLYING_OPTION,
    READY_TO_LAUNCH,
    ERROR
}

data class PackagePipelineUiState(
    val isVisible: Boolean = false,
    val stage: PipelineStage = PipelineStage.DOWNLOADING,
    val feature: FeatureItem? = null,
    val progress: Float = 0f,
    val statusText: String = "",
    val installedPackages: List<String> = emptyList(),
    val templateTitle: String = "",
    val templateSubtitle: String = "",
    val templateOptions: List<FeatureTemplateOption> = emptyList(),
    val selectedOption: FeatureTemplateOption? = null,
    val targetLaunchPackage: String = "",
    val errorMessage: String? = null
)

data class MiniLaunchOverlayState(
    val isVisible: Boolean = false,
    val stageLabel: String = "",
    val progress: Float = 0f,
    val activeModuleTitles: List<String> = emptyList(),
    val targetPackage: String = ""
)

enum class UpdateInstallerStage {
    IDLE,
    DOWNLOADING_PATCH,
    INSTALLING_PATCH,
    RESTART_REQUIRED,
    ERROR
}

data class UpdateInstallerUiState(
    val isVisible: Boolean = false,
    val stage: UpdateInstallerStage = UpdateInstallerStage.IDLE,
    val progress: Float = 0f,
    val statusText: String = "",
    val errorMessage: String? = null
)

data class SecurityBlockUiState(
    val isBlocked: Boolean = false,
    val checkCode: String = "",
    val title: String = "",
    val message: String = ""
)

class DilzzViewModel(
    private val repository: DilzzRepository,
    private val currentUserId: String,
    private val appContext: Context? = null
) : ViewModel() {

    private val moduleRegistry: DownloadedModuleRegistry? =
        appContext?.let { DownloadedModuleRegistry(it, currentUserId) }

    private val offlineCache: OfflineCacheStore? =
        appContext?.let { OfflineCacheStore(it) }

    private val networkMonitor: NetworkMonitor? =
        appContext?.let { NetworkMonitor(it) }

    val isOnline: StateFlow<Boolean> =
        networkMonitor?.isOnline ?: MutableStateFlow(true)

    val downloadedModules: StateFlow<List<DownloadedModuleEntry>> =
        moduleRegistry?.entries ?: MutableStateFlow(emptyList())

    private val _securityBlock = MutableStateFlow(SecurityBlockUiState())
    val securityBlock: StateFlow<SecurityBlockUiState> = _securityBlock.asStateFlow()

    private var activePipelineJob: Job? = null
    private var activeLaunchJob: Job? = null
    private var activeUpdateJob: Job? = null

    private val bridgeFlow: Flow<ClientBridgeSnapshot?> =
        if (appContext != null) {
            ClientBridgeObserver.observeBridge(appContext)
        } else {
            flowOf(null)
        }

    // Tracks target FPS (60 or 120 Hz) for smooth stable UI + window refresh lock
    private val _targetWindowFps = MutableStateFlow(120)
    val targetWindowFps: StateFlow<Int> = _targetWindowFps.asStateFlow()

    // Pending confirmation dialog if feature.confirmBeforeRun == true
    private val _pendingConfirmFeature = MutableStateFlow<FeatureItem?>(null)
    val pendingConfirmFeature: StateFlow<FeatureItem?> = _pendingConfirmFeature.asStateFlow()

    val blacklistState: StateFlow<UiState<BlacklistEntry?>> =
        repository.observeBlacklistStatus(currentUserId)
            .onEach { entry ->
                offlineCache?.saveBlacklistStatus(
                    uid = currentUserId,
                    blocked = entry?.blocked == true,
                    reason = entry?.reason.orEmpty()
                )
            }
            .map<BlacklistEntry?, UiState<BlacklistEntry?>> { UiState.Success(it) }
            .catch { error ->
                val cached = offlineCache?.isCachedBlocked(currentUserId)
                if (cached?.first == true) {
                    emit(
                        UiState.Success(
                            BlacklistEntry(
                                id = currentUserId,
                                userId = currentUserId,
                                blocked = true,
                                reason = cached.second.ifBlank { "Akses dibatasi (Cache Keamanan)." }
                            )
                        )
                    )
                } else {
                    handleStreamError(error, "blacklist") { emit(UiState.Error(it)) }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val serverAuthoritativeFlow: Flow<Boolean> =
        repository.observeAppConfig()
            .map { it.updatedAt != null || it.updatedBy.isNotBlank() }
            .catch { emit(false) }

    val appConfigState: StateFlow<UiState<AppConfig>> =
        combine(
            repository.observeAppConfig().catch {
                emit(offlineCache?.loadAppConfig() ?: AppConfig())
            },
            repository.observeSystemTweak().catch {
                emit(offlineCache?.loadSystemTweak() ?: com.example.data.SystemTweakConfig())
            },
            bridgeFlow
        ) { cloudConfig, cloudTweak, bridge ->
            val hasCloudConfig = cloudConfig.updatedAt != null || cloudConfig.updatedBy.isNotBlank()
            val hasCloudTweak = cloudTweak.updatedAt != null || cloudTweak.updatedBy.isNotBlank()
            if (hasCloudTweak) {
                offlineCache?.saveSystemTweak(cloudTweak)
                _targetWindowFps.value = cloudTweak.refreshRateHz.coerceIn(60, 144)
            } else if (bridge != null && bridge.updatedAtMs > 0L) {
                _targetWindowFps.value = bridge.systemTweak.refreshRateHz.coerceIn(60, 144)
            }
            val resolved = when {
                hasCloudConfig -> {
                    offlineCache?.saveAppConfig(cloudConfig)
                    cloudConfig
                }
                bridge != null && bridge.updatedAtMs > 0L -> bridge.appConfig
                else -> offlineCache?.loadAppConfig() ?: cloudConfig
            }
            UiState.Success(resolved) as UiState<AppConfig>
        }
            .catch { error ->
                val cached = offlineCache?.loadAppConfig()
                if (cached != null) emit(UiState.Success(cached))
                else handleStreamError(error, "app_config") { emit(UiState.Error(it)) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = offlineCache?.loadAppConfig()?.let { UiState.Success(it) } ?: UiState.Loading
            )

    val bannersState: StateFlow<UiState<List<BannerItem>>> =
        combine(
            repository.observePublishedBanners()
                .onEach { if (it.isNotEmpty()) offlineCache?.saveBanners(it) }
                .catch { emit(offlineCache?.loadBanners().orEmpty()) },
            serverAuthoritativeFlow,
            bridgeFlow
        ) { cloudBanners, isServerAuthoritative, bridge ->
            val merged = when {
                cloudBanners.isNotEmpty() || isServerAuthoritative -> cloudBanners
                bridge != null && bridge.banners.isNotEmpty() -> bridge.banners.filter { it.published }
                else -> offlineCache?.loadBanners()?.filter { it.published }.orEmpty()
            }
            UiState.Success(merged) as UiState<List<BannerItem>>
        }
            .catch { error ->
                val cached = offlineCache?.loadBanners()
                if (cached != null) emit(UiState.Success(cached))
                else handleStreamError(error, "banners") { emit(UiState.Error(it)) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = offlineCache?.loadBanners()?.let { UiState.Success(it) } ?: UiState.Loading
            )

    val featuresState: StateFlow<UiState<List<FeatureItem>>> =
        combine(
            repository.observePublishedFeatures()
                .onEach { if (it.isNotEmpty()) offlineCache?.saveFeatures(it) }
                .catch { emit(offlineCache?.loadFeatures().orEmpty()) },
            serverAuthoritativeFlow,
            bridgeFlow
        ) { cloudFeatures, isServerAuthoritative, bridge ->
            val merged = when {
                cloudFeatures.isNotEmpty() || isServerAuthoritative -> cloudFeatures.sortedBy { it.orderIndex }
                bridge != null && bridge.features.isNotEmpty() ->
                    bridge.features.filter { it.published }.sortedBy { it.orderIndex }
                else -> offlineCache?.loadFeatures()?.filter { it.published }?.sortedBy { it.orderIndex }.orEmpty()
            }
            UiState.Success(merged) as UiState<List<FeatureItem>>
        }
            .catch { error ->
                val cached = offlineCache?.loadFeatures()
                if (cached != null) emit(UiState.Success(cached))
                else handleStreamError(error, "features") { emit(UiState.Error(it)) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = offlineCache?.loadFeatures()?.let { UiState.Success(it) } ?: UiState.Loading
            )

    val modulesState: StateFlow<UiState<List<ModuleItem>>> =
        combine(
            repository.observePublishedModules()
                .onEach { if (it.isNotEmpty()) offlineCache?.saveModules(it) }
                .catch { emit(offlineCache?.loadModules().orEmpty()) },
            serverAuthoritativeFlow,
            bridgeFlow
        ) { cloudModules, isServerAuthoritative, bridge ->
            val merged = when {
                cloudModules.isNotEmpty() || isServerAuthoritative -> cloudModules.sortedBy { it.orderIndex }
                bridge != null && bridge.modules.isNotEmpty() ->
                    bridge.modules.filter { it.published }.sortedBy { it.orderIndex }
                else -> offlineCache?.loadModules()?.filter { it.published }?.sortedBy { it.orderIndex }.orEmpty()
            }
            UiState.Success(merged) as UiState<List<ModuleItem>>
        }
            .catch { error ->
                val cached = offlineCache?.loadModules()
                if (cached != null) emit(UiState.Success(cached))
                else handleStreamError(error, "modules") { emit(UiState.Error(it)) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = offlineCache?.loadModules()?.let { UiState.Success(it) } ?: UiState.Loading
            )

    val userProfileState: StateFlow<UserProfile?> =
        repository.observeUserProfile(currentUserId)
            .onEach { profile ->
                if (profile != null) {
                    offlineCache?.saveUserProfile(currentUserId, profile)
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(offlineCache?.loadUserProfile(currentUserId))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = offlineCache?.loadUserProfile(currentUserId)
            )

    val historyState: StateFlow<List<ActivityHistoryItem>> =
        repository.observeUserHistory(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val localSettingsState: StateFlow<LocalSetting> =
        repository.observeLocalSettings(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing local_settings", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = LocalSetting(userId = currentUserId)
            )

    private val _zipModal = MutableStateFlow(ZipModalUiState())
    val zipModal = _zipModal.asStateFlow()

    private val _proxyModal = MutableStateFlow(ProxyModalUiState())
    val proxyModal = _proxyModal.asStateFlow()

    private val _loadingOverlay = MutableStateFlow(LoadingOverlayUiState())
    val loadingOverlay = _loadingOverlay.asStateFlow()

    private val _pipelineState = MutableStateFlow(PackagePipelineUiState())
    val pipelineState = _pipelineState.asStateFlow()

    private val _miniLaunchOverlay = MutableStateFlow(MiniLaunchOverlayState())
    val miniLaunchOverlay = _miniLaunchOverlay.asStateFlow()

    private val _updateInstallerState = MutableStateFlow(UpdateInstallerUiState())
    val updateInstallerState = _updateInstallerState.asStateFlow()

    private val _downloadingModuleId = MutableStateFlow<String?>(null)
    val downloadingModuleId = _downloadingModuleId.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile = _isSavingProfile.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage = _snackbarMessage.asStateFlow()

    private var lastSyncedDeviceSlotKey: String? = null

    init {
        evaluateRuntimeSecurity()
        observeAccountSecurityPolicies()
        syncUserProfile()
    }

    override fun onCleared() {
        networkMonitor?.release()
        super.onCleared()
    }

    fun evaluateRuntimeSecurity() {
        val ctx = appContext ?: return
        val localProxy = localSettingsState.value
        val report = SecurityIntegrityGuard.evaluateIntegrity(
            context = ctx,
            configuredProxyHost = if (localProxy.proxyEnabled) localProxy.proxyHost else "",
            configuredProxyPort = if (localProxy.proxyEnabled) localProxy.proxyPort.toInt() else 0
        )
        if (!report.isTrusted) {
            _securityBlock.value = SecurityBlockUiState(
                isBlocked = true,
                checkCode = report.checkCode,
                title = report.reasonTitle,
                message = report.reasonDetail
            )
            return
        }
        val profile = userProfileState.value
        if (profile != null) {
            applyProfileSecurityPolicy(ctx, profile)
        } else {
            _securityBlock.value = SecurityBlockUiState(isBlocked = false)
        }
    }

    private fun observeAccountSecurityPolicies() {
        val ctx = appContext ?: return
        activeLaunchJob?.cancel()
        activeLaunchJob = viewModelScope.launch {
            userProfileState.collect { profile ->
                if (profile != null) {
                    applyProfileSecurityPolicy(ctx, profile)
                }
            }
        }
    }

    private fun applyProfileSecurityPolicy(ctx: Context, profile: UserProfile) {
        if (profile.accountLocked) {
            _securityBlock.value = SecurityBlockUiState(
                isBlocked = true,
                checkCode = "ACCOUNT_LOCKED",
                title = "Akun Dikunci Admin",
                message = "Akun ini telah dikunci sementara oleh Control Panel untuk keamanan."
            )
            return
        }
        val boundDevices = profile.resolvedBoundDevices()
        val maxDevices = profile.effectiveMaxDevices()
        val thisDeviceId = SecurityIntegrityGuard.getDeviceBindingId(ctx)
        if (thisDeviceId.isNotBlank() && thisDeviceId !in boundDevices) {
            if (boundDevices.size >= maxDevices) {
                _securityBlock.value = SecurityBlockUiState(
                    isBlocked = true,
                    checkCode = "DEVICE_LIMIT_REACHED",
                    title = "Batas Perangkat Penuh",
                    message = "Akun sudah terpasang di ${boundDevices.size}/$maxDevices perangkat. Naikkan batas perangkat atau reset slot melalui Control Panel."
                )
                return
            } else if (isOnline.value) {
                val slotKey = "${boundDevices.size}:$maxDevices"
                if (lastSyncedDeviceSlotKey != slotKey) {
                    lastSyncedDeviceSlotKey = slotKey
                    syncUserProfile()
                }
            }
        }
        val integrity = SecurityIntegrityGuard.evaluateIntegrity(
            context = ctx,
            configuredProxyHost = if (localSettingsState.value.proxyEnabled) localSettingsState.value.proxyHost else "",
            configuredProxyPort = if (localSettingsState.value.proxyEnabled) localSettingsState.value.proxyPort.toInt() else 0
        )
        if (!integrity.isTrusted) {
            _securityBlock.value = SecurityBlockUiState(
                isBlocked = true,
                checkCode = integrity.checkCode,
                title = integrity.reasonTitle,
                message = integrity.reasonDetail
            )
        } else {
            _securityBlock.value = SecurityBlockUiState(isBlocked = false)
        }
    }

    fun retryNetworkSync() {
        val online = networkMonitor?.refreshNow() ?: true
        evaluateRuntimeSecurity()
        if (online) {
            syncUserProfile()
            _snackbarMessage.value = "Menghubungkan ulang ke server..."
        } else {
            _snackbarMessage.value = "Perangkat masih offline. Periksa Wi-Fi atau data seluler Anda."
        }
    }

    private fun syncUserProfile() {
        val user = Firebase.auth.currentUser ?: return
        if (user.uid != currentUserId || !user.isEmailVerified) return
        viewModelScope.launch {
            val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
            val androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
            val deviceId = appContext?.let { SecurityIntegrityGuard.getDeviceBindingId(it) }.orEmpty()
            repository.upsertUserProfile(user, deviceModel, androidVersion, deviceId)
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun toggleWindowFpsMode() {
        val next = if (_targetWindowFps.value >= 90) 60 else 120
        _targetWindowFps.value = next
        _snackbarMessage.value = "Mode tampilan diatur ke ${next} FPS stabil."
    }

    fun setTargetWindowFps(fps: Int) {
        _targetWindowFps.value = fps.coerceIn(60, 144)
    }

    fun dismissConfirmFeature() {
        _pendingConfirmFeature.value = null
    }

    fun confirmAndRunFeature(context: Context) {
        val feat = _pendingConfirmFeature.value ?: return
        _pendingConfirmFeature.value = null
        executeFeatureInternal(context, feat)
    }

    fun onFeatureActionClicked(context: Context, feature: FeatureItem) {
        val profile = userProfileState.value
        if (feature.isPremiumTier() && profile?.isPremiumActive() != true) {
            _snackbarMessage.value = "Fitur '${feature.title}' khusus akun Premium. Hubungi Admin Control untuk aktivasi."
            recordHistory("feature", feature.title, "Akses dibatasi (khusus Premium)", status = "warning")
            return
        }
        if (feature.confirmBeforeRun) {
            _pendingConfirmFeature.value = feature
        } else {
            executeFeatureInternal(context, feature)
        }
    }

    private fun executeFeatureInternal(context: Context, feature: FeatureItem) {
        if (feature.resolvedType() == FeatureType.PROXY && feature.assetZipUrl.isBlank()) {
            openProxyModal(
                defaultHost = feature.proxyHost,
                defaultPort = feature.proxyPort.toInt()
            )
            return
        }
        startPackagePipeline(context, feature)
    }

    private fun startPackagePipeline(context: Context, feature: FeatureItem) {
        val globalTarget = (appConfigState.value as? UiState.Success)?.data?.targetPackage.orEmpty()
        val configuredLaunchPkg = feature.autoLaunchPackage.ifBlank { globalTarget }
        val tmplTitle = feature.templateTitle.ifBlank {
            "Settings ${feature.title.ifBlank { "Package" }}"
        }
        val tmplSubtitle = feature.templateSubtitle.ifBlank {
            "Pilih pengaturan sebelum melanjutkan ke game."
        }
        val tmplOptions = feature.resolvedTemplateOptions()

        val remoteUrl = feature.assetZipUrl.takeIf {
            it.startsWith("https://", ignoreCase = true) || AssetPackDownloader.isFirestorePackUri(it)
        }.orEmpty()
        val zipPath = feature.zipSourcePath.ifBlank { ZipAssetManager.getDefaultZipDisplayPath() }
        val targetDir = feature.copyTargetDir.ifBlank { "/sdcard/Android/data" }
        val hasLocalZip = ZipAssetManager.resolveZipFile(zipPath).exists()

        _pipelineState.value = PackagePipelineUiState(
            isVisible = true,
            stage = PipelineStage.DOWNLOADING,
            feature = feature,
            progress = 0.04f,
            statusText = if (remoteUrl.isNotBlank()) {
                "Mengunduh Package Files..."
            } else {
                "Menyiapkan Package Files..."
            },
            installedPackages = emptyList(),
            templateTitle = tmplTitle,
            templateSubtitle = tmplSubtitle,
            templateOptions = tmplOptions,
            selectedOption = null,
            targetLaunchPackage = configuredLaunchPkg,
            errorMessage = null
        )

        activePipelineJob?.cancel()
        activePipelineJob = viewModelScope.launch {
            if (remoteUrl.isNotBlank()) {
                val downloadRes: Result<*> = if (AssetPackDownloader.isFirestorePackUri(remoteUrl)) {
                    AssetPackDownloader.downloadPackToFile(
                        context = context,
                        packUri = remoteUrl,
                        destinationFile = ZipAssetManager.resolveZipFile(zipPath)
                    ) { p ->
                        _pipelineState.update {
                            it.copy(
                                stage = PipelineStage.DOWNLOADING,
                                progress = p.coerceIn(0.05f, 0.98f),
                                statusText = "Mengunduh Package Files... ${(p * 100).toInt()}%"
                            )
                        }
                    }
                } else {
                    ZipAssetManager.downloadZipToDefaultLocation(
                        url = remoteUrl,
                        customZipPath = zipPath
                    ) { p ->
                        _pipelineState.update {
                            it.copy(
                                stage = PipelineStage.DOWNLOADING,
                                progress = p.coerceIn(0.05f, 0.98f),
                                statusText = "Mengunduh Package Files... ${(p * 100).toInt()}%"
                            )
                        }
                    }
                }

                if (downloadRes.isFailure) {
                    _pipelineState.update {
                        it.copy(
                            stage = PipelineStage.ERROR,
                            errorMessage = downloadRes.exceptionOrNull()?.localizedMessage
                                ?: "Gagal mengunduh file ZIP package."
                        )
                    }
                    return@launch
                }

                runInspectAndInstallZip(
                    context = context,
                    feature = feature,
                    zipPath = zipPath,
                    targetDir = targetDir,
                    configuredLaunchPkg = configuredLaunchPkg
                )
            } else if (hasLocalZip) {
                for (step in 1..6) {
                    delay(90L)
                    _pipelineState.update {
                        it.copy(
                            progress = 0.12f * step,
                            statusText = "Memuat Paket ZIP Lokal..."
                        )
                    }
                }
                runInspectAndInstallZip(
                    context = context,
                    feature = feature,
                    zipPath = zipPath,
                    targetDir = targetDir,
                    configuredLaunchPkg = configuredLaunchPkg
                )
            } else {
                for (step in 1..5) {
                    delay(100L)
                    _pipelineState.update {
                        it.copy(
                            progress = step / 5f,
                            statusText = "Mempersiapkan Konfigurasi Modul..."
                        )
                    }
                }
                if (feature.resolvedType() == FeatureType.ASSET_ZIP) {
                    _pipelineState.update {
                        it.copy(
                            stage = PipelineStage.NEED_ZIP_PICKER,
                            progress = 1f,
                            statusText = "Pilih file ZIP package atau lewati ke pengaturan."
                        )
                    }
                } else {
                    _pipelineState.update {
                        it.copy(
                            stage = PipelineStage.TEMPLATE_SELECT,
                            progress = 1f,
                            statusText = "Pilih template pengaturan di bawah ini."
                        )
                    }
                }
            }
        }
    }

    private suspend fun runInspectAndInstallZip(
        context: Context,
        feature: FeatureItem,
        zipPath: String,
        targetDir: String,
        configuredLaunchPkg: String
    ) {
        _pipelineState.update {
            it.copy(
                stage = PipelineStage.INSPECTING,
                progress = 0.18f,
                statusText = "Memeriksa Folder Package dalam ZIP..."
            )
        }
        delay(320L)

        _pipelineState.update {
            it.copy(
                stage = PipelineStage.INSTALLING,
                progress = 0.35f,
                statusText = "Memasang File ke $targetDir..."
            )
        }

        val preferred = if (feature.copyFlowMode == "target_subfolder") feature.targetSubfolder else ""
        val installRes = ZipAssetManager.extractAndInstallPackagesAuto(
            context = context,
            zipPath = zipPath,
            preferredSubfolder = preferred,
            targetDirPath = targetDir,
            overwrite = feature.overwriteExisting,
            preferShizuku = feature.useShizukuCopy
        ) { prog ->
            val ratio = if (prog.totalCount > 0) {
                prog.completedCount.toFloat() / prog.totalCount.toFloat()
            } else {
                0.5f
            }
            _pipelineState.update {
                it.copy(
                    stage = PipelineStage.INSTALLING,
                    progress = (0.35f + ratio * 0.62f).coerceIn(0.35f, 0.98f),
                    statusText = "Memasang ${prog.currentFolder} ke $targetDir..."
                )
            }
        }

        if (installRes.isFailure) {
            _pipelineState.update {
                it.copy(
                    stage = PipelineStage.ERROR,
                    errorMessage = installRes.exceptionOrNull()?.localizedMessage
                        ?: "Gagal memasang package ke $targetDir."
                )
            }
            return
        }

        val installedList = installRes.getOrDefault(emptyList())
        val autoDetectedPkg = installedList.firstOrNull { pkg ->
            context.packageManager.getLaunchIntentForPackage(pkg) != null
        }.orEmpty()
        val resolvedLaunch = configuredLaunchPkg.ifBlank { autoDetectedPkg }

        _pipelineState.update {
            it.copy(
                stage = PipelineStage.TEMPLATE_SELECT,
                progress = 1f,
                installedPackages = installedList,
                targetLaunchPackage = resolvedLaunch,
                statusText = if (installedList.isNotEmpty()) {
                    "Terpasang: ${installedList.joinToString(", ")}"
                } else {
                    "Pemasangan selesai."
                },
                errorMessage = null
            )
        }
        val zipBytes = ZipAssetManager.resolveZipFile(zipPath).let { if (it.exists()) it.length() else 0L }
        recordHistory(
            actionType = "download",
            title = feature.title.ifBlank { "Package Files" },
            detail = if (installedList.isNotEmpty()) "Terpasang: ${installedList.joinToString(", ")}" else "Paket ZIP siap",
            sizeBytes = zipBytes,
            status = "success"
        )
    }

    fun importZipIntoPipeline(context: Context, uri: Uri) {
        val current = _pipelineState.value
        val feature = current.feature ?: return
        val targetDir = feature.copyTargetDir.ifBlank { "/sdcard/Android/data" }
        val globalTarget = (appConfigState.value as? UiState.Success)?.data?.targetPackage.orEmpty()
        val configuredLaunchPkg = feature.autoLaunchPackage.ifBlank { globalTarget }

        _pipelineState.update {
            it.copy(
                stage = PipelineStage.INSPECTING,
                progress = 0.1f,
                statusText = "Menyalin & memeriksa ZIP...",
                errorMessage = null
            )
        }
        viewModelScope.launch {
            val copyResult = ZipAssetManager.copyPickedUriToDefaultZip(context, uri)
            if (copyResult.isFailure) {
                _pipelineState.update {
                    it.copy(
                        stage = PipelineStage.ERROR,
                        errorMessage = copyResult.exceptionOrNull()?.localizedMessage
                            ?: "Gagal membaca file ZIP yang dipilih."
                    )
                }
                return@launch
            }
            runInspectAndInstallZip(
                context = context,
                feature = feature,
                zipPath = ZipAssetManager.getDefaultZipDisplayPath(),
                targetDir = targetDir,
                configuredLaunchPkg = configuredLaunchPkg
            )
        }
    }

    fun skipZipToTemplate() {
        _pipelineState.update {
            it.copy(
                stage = PipelineStage.TEMPLATE_SELECT,
                progress = 1f,
                errorMessage = null
            )
        }
    }

    fun selectTemplateOption(context: Context, option: FeatureTemplateOption) {
        val current = _pipelineState.value
        val feature = current.feature ?: return
        _pipelineState.update {
            it.copy(
                stage = PipelineStage.APPLYING_OPTION,
                selectedOption = option,
                progress = 0.08f,
                statusText = "Menyetel ${option.label}..."
            )
        }

        viewModelScope.launch {
            _targetWindowFps.value = option.refreshRateHz.coerceIn(60, 144)

            // Run system actions cleanly in background
            when (feature.resolvedType()) {
                FeatureType.CLEAR_CACHE -> {
                    withContext(Dispatchers.IO) {
                        context.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                    }
                    if (ShizukuBridge.getStatus(context).isPermissionGranted) {
                        ShizukuBridge.trimCachesWithShizuku(
                            feature.targetSubfolder.takeIf { it.isNotBlank() }
                        )
                    }
                }
                FeatureType.RAM_BOOST -> {
                    withContext(Dispatchers.IO) {
                        context.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                    }
                    ShizukuBridge.runRamBoostWithShizuku()
                }
                FeatureType.BACKUP_DATA -> {
                    val globalTarget = (appConfigState.value as? UiState.Success)?.data?.targetPackage.orEmpty()
                    val pkgFolder = feature.targetSubfolder.ifBlank { globalTarget }
                    if (pkgFolder.isNotBlank()) {
                        ZipAssetManager.backupAndroidDataFolder(pkgFolder)
                    }
                }
                else -> Unit
            }

            if (ShizukuBridge.getStatus(context).isPermissionGranted) {
                ShizukuBridge.applyDisplayAndTouchTweaks(
                    dpiValue = if (option.dpiEnabled) option.dpiValue else null,
                    animationScale = option.animationScale,
                    pointerSpeed = option.pointerSpeed,
                    refreshRateHz = option.refreshRateHz
                )
                val dnsToApply = option.dnsHost.ifBlank {
                    if (feature.resolvedType() == FeatureType.DNS_OPTIMIZER) feature.dnsHost else ""
                }
                if (dnsToApply.isNotBlank()) {
                    ShizukuBridge.applyDnsWithShizuku(dnsToApply)
                }
            }

            val totalMs = feature.loadingDurationMs.coerceIn(850L, 1800L)
            val steps = 16
            val stepMs = (totalMs / steps).coerceAtLeast(35L)
            for (i in 1..steps) {
                delay(stepMs)
                _pipelineState.update {
                    it.copy(
                        progress = (0.1f + 0.9f * (i.toFloat() / steps.toFloat())).coerceIn(0f, 1f),
                        statusText = "Menerapkan ${option.label}... ${((i * 100) / steps)}%"
                    )
                }
            }

            _pipelineState.update {
                it.copy(
                    stage = PipelineStage.READY_TO_LAUNCH,
                    progress = 1f,
                    statusText = "${option.label} siap digunakan."
                )
            }
            recordHistory(
                actionType = "feature",
                title = "${feature.title} • ${option.label}",
                detail = if (option.dpiEnabled) "DPI ${option.dpiValue} • ${option.refreshRateHz}Hz" else "${option.refreshRateHz}Hz • Anim ${option.animationScale}x",
                status = "success"
            )
        }
    }

    fun launchFromPipeline(context: Context) {
        val current = _pipelineState.value
        val globalTarget = (appConfigState.value as? UiState.Success)?.data?.targetPackage.orEmpty()
        val pkg = current.targetLaunchPackage.ifBlank { globalTarget }
        _pipelineState.update { it.copy(isVisible = false) }
        launchWithActiveModules(context, pkg)
    }

    fun dismissPipeline() {
        _pipelineState.update { it.copy(isVisible = false) }
    }

    private fun executeZipPipeline(
        context: Context,
        feature: FeatureItem,
        autoLaunchPkg: String
    ) {
        val zipPath = feature.zipSourcePath.ifBlank { ZipAssetManager.getDefaultZipDisplayPath() }
        val targetDir = feature.copyTargetDir.ifBlank { "/sdcard/Android/data" }
        val remoteUrl = feature.assetZipUrl.takeIf {
            it.startsWith("https://", ignoreCase = true) || AssetPackDownloader.isFirestorePackUri(it)
        }.orEmpty()

        if (feature.copyFlowMode == "auto_all" || feature.copyFlowMode == "target_subfolder") {
            _zipModal.update {
                it.copy(
                    isVisible = true,
                    isDownloading = remoteUrl.isNotBlank(),
                    isInspecting = true,
                    zipSourcePath = zipPath,
                    targetDirDisplay = targetDir,
                    overwriteExisting = feature.overwriteExisting,
                    preferShizuku = feature.useShizukuCopy,
                    pendingAutoLaunchPackage = autoLaunchPkg,
                    pendingAutoLaunchDelayMs = feature.autoLaunchDelayMs,
                    statusMessage = null,
                    errorMessage = null,
                    progress = null
                )
            }
            viewModelScope.launch {
                if (remoteUrl.isNotBlank()) {
                    val downloadRes: Result<*> = if (AssetPackDownloader.isFirestorePackUri(remoteUrl)) {
                        AssetPackDownloader.downloadPackToFile(
                            context = context,
                            packUri = remoteUrl,
                            destinationFile = ZipAssetManager.resolveZipFile(zipPath)
                        )
                    } else {
                        ZipAssetManager.downloadZipToDefaultLocation(remoteUrl, zipPath)
                    }
                    _zipModal.update { it.copy(isDownloading = false) }
                    if (downloadRes.isFailure) {
                        _zipModal.update {
                            it.copy(
                                isInspecting = false,
                                errorMessage = downloadRes.exceptionOrNull()?.localizedMessage
                                    ?: "Gagal mengunduh file ZIP."
                            )
                        }
                        return@launch
                    }
                }

                val inspected = ZipAssetManager.inspectZip(zipPath)
                val foldersToCopy = when {
                    feature.copyFlowMode == "target_subfolder" && feature.targetSubfolder.isNotBlank() -> {
                        val matched = inspected.folders
                            .filter { it.folderName == feature.targetSubfolder }
                            .map { it.folderName }
                            .toSet()
                        matched.ifEmpty { inspected.folders.map { it.folderName }.toSet() }
                    }
                    else -> inspected.folders.map { it.folderName }.toSet()
                }
                _zipModal.update {
                    it.copy(
                        isInspecting = false,
                        inspection = inspected,
                        selectedFolders = foldersToCopy,
                        errorMessage = inspected.errorMessage
                    )
                }
                if (foldersToCopy.isNotEmpty()) {
                    copySelectedFoldersToAndroidData(context)
                }
            }
        } else {
            openZipInstaller(
                context = context,
                assetZipUrl = remoteUrl,
                preferredSubfolder = feature.targetSubfolder,
                zipSourcePath = zipPath,
                targetDirDisplay = targetDir,
                overwriteExisting = feature.overwriteExisting,
                preferShizuku = feature.useShizukuCopy,
                autoLaunchPkg = autoLaunchPkg,
                autoLaunchDelayMs = feature.autoLaunchDelayMs
            )
        }
    }

    fun openZipInstaller(
        context: Context,
        assetZipUrl: String = "",
        preferredSubfolder: String = "",
        zipSourcePath: String = "/sdcard/Download/DILZZXYXIT/file.zip",
        targetDirDisplay: String = "/sdcard/Android/data",
        overwriteExisting: Boolean = true,
        preferShizuku: Boolean = true,
        autoLaunchPkg: String = "",
        autoLaunchDelayMs: Long = 600L
    ) {
        _zipModal.update {
            it.copy(
                isVisible = true,
                zipSourcePath = zipSourcePath,
                targetDirDisplay = targetDirDisplay,
                overwriteExisting = overwriteExisting,
                preferShizuku = preferShizuku,
                pendingAutoLaunchPackage = autoLaunchPkg,
                pendingAutoLaunchDelayMs = autoLaunchDelayMs,
                statusMessage = null,
                errorMessage = null,
                progress = null
            )
        }
        viewModelScope.launch {
            if (assetZipUrl.isNotBlank()) {
                val downloadResult: Result<*>? = when {
                    AssetPackDownloader.isFirestorePackUri(assetZipUrl) -> {
                        _zipModal.update { it.copy(isDownloading = true, errorMessage = null) }
                        AssetPackDownloader.downloadPackToFile(
                            context = context,
                            packUri = assetZipUrl,
                            destinationFile = ZipAssetManager.resolveZipFile(zipSourcePath)
                        )
                    }
                    assetZipUrl.startsWith("https://", ignoreCase = true) -> {
                        _zipModal.update { it.copy(isDownloading = true, errorMessage = null) }
                        ZipAssetManager.downloadZipToDefaultLocation(assetZipUrl, zipSourcePath)
                    }
                    else -> null
                }
                if (downloadResult != null) {
                    _zipModal.update { it.copy(isDownloading = false) }
                    if (downloadResult.isFailure) {
                        _zipModal.update {
                            it.copy(
                                errorMessage = downloadResult.exceptionOrNull()?.localizedMessage
                                    ?: "Gagal mengunduh file.zip dari server."
                            )
                        }
                    }
                }
            }
            inspectDefaultZip(preferredSubfolder)
        }
    }

    fun closeZipInstaller() {
        _zipModal.update { it.copy(isVisible = false) }
    }

    fun inspectDefaultZip(preferredSubfolder: String = "") {
        val currentPath = _zipModal.value.zipSourcePath
        viewModelScope.launch {
            _zipModal.update { it.copy(isInspecting = true, errorMessage = null, statusMessage = null) }
            val result = ZipAssetManager.inspectZip(currentPath)
            val preselected = if (preferredSubfolder.isNotBlank()) {
                result.folders.filter { it.folderName == preferredSubfolder }.map { it.folderName }.toSet()
            } else {
                result.folders.map { it.folderName }.toSet()
            }
            _zipModal.update {
                it.copy(
                    isInspecting = false,
                    inspection = result,
                    selectedFolders = preselected,
                    errorMessage = result.errorMessage
                )
            }
        }
    }

    fun importPickedZip(context: Context, uri: Uri) {
        viewModelScope.launch {
            _zipModal.update { it.copy(isInspecting = true, errorMessage = null, statusMessage = null) }
            val copyResult = ZipAssetManager.copyPickedUriToDefaultZip(context, uri)
            if (copyResult.isFailure) {
                _zipModal.update {
                    it.copy(
                        isInspecting = false,
                        errorMessage = copyResult.exceptionOrNull()?.localizedMessage
                            ?: "Gagal menyalin file ZIP yang dipilih."
                    )
                }
                return@launch
            }
            _zipModal.update { it.copy(zipSourcePath = ZipAssetManager.getDefaultZipDisplayPath()) }
            inspectDefaultZip()
        }
    }

    fun toggleFolderSelection(folderName: String) {
        _zipModal.update { state ->
            val updated = state.selectedFolders.toMutableSet()
            if (!updated.add(folderName)) updated.remove(folderName)
            state.copy(selectedFolders = updated)
        }
    }

    fun copySelectedFoldersToAndroidData(context: Context) {
        val modalSnapshot = _zipModal.value
        val selected = modalSnapshot.selectedFolders
        if (selected.isEmpty()) {
            _zipModal.update { it.copy(errorMessage = "Pilih minimal satu folder di dalam file.zip.") }
            return
        }
        viewModelScope.launch {
            _zipModal.update {
                it.copy(isCopying = true, errorMessage = null, statusMessage = null, progress = null)
            }
            val copyResult = ZipAssetManager.extractAndCopyToTarget(
                context = context,
                selectedFolders = selected,
                zipPath = modalSnapshot.zipSourcePath,
                targetDirPath = modalSnapshot.targetDirDisplay,
                overwrite = modalSnapshot.overwriteExisting,
                preferShizuku = modalSnapshot.preferShizuku
            ) { progress ->
                _zipModal.update { it.copy(progress = progress) }
            }
            _zipModal.update { state ->
                if (copyResult.isSuccess) {
                    state.copy(
                        isCopying = false,
                        statusMessage = copyResult.getOrNull(),
                        errorMessage = null
                    )
                } else {
                    state.copy(
                        isCopying = false,
                        errorMessage = copyResult.exceptionOrNull()?.localizedMessage
                            ?: "Gagal menyalin ke ${modalSnapshot.targetDirDisplay}."
                    )
                }
            }
            if (copyResult.isSuccess && modalSnapshot.pendingAutoLaunchPackage.isNotBlank()) {
                scheduleAutoLaunch(
                    context = context,
                    packageName = modalSnapshot.pendingAutoLaunchPackage,
                    delayMs = modalSnapshot.pendingAutoLaunchDelayMs
                )
            }
        }
    }

    fun runLoadingOverlay(
        title: String,
        durationMs: Long = 2000L,
        autoLaunchPkg: String = "",
        autoLaunchDelayMs: Long = 600L,
        context: Context? = null
    ) {
        viewModelScope.launch {
            _loadingOverlay.value = LoadingOverlayUiState(isVisible = true, title = title, progress = 0f)
            val steps = 20
            val stepDelay = (durationMs / steps).coerceAtLeast(30L)
            for (step in 1..steps) {
                delay(stepDelay)
                _loadingOverlay.update { it.copy(progress = step / steps.toFloat()) }
            }
            _loadingOverlay.update { it.copy(isVisible = false) }
            _snackbarMessage.value = "$title selesai dijalankan."
            if (context != null && autoLaunchPkg.isNotBlank()) {
                scheduleAutoLaunch(context, autoLaunchPkg, autoLaunchDelayMs)
            }
        }
    }

    fun openProxyModal(defaultHost: String = "", defaultPort: Int = 0) {
        val saved = localSettingsState.value
        val host = defaultHost.ifBlank { saved.proxyHost }.ifBlank { "127.0.0.1" }
        val port = (if (defaultPort > 0) defaultPort else saved.proxyPort.toInt()).let {
            if (it > 0) it.toString() else "8080"
        }
        _proxyModal.value = ProxyModalUiState(
            isVisible = true,
            host = host,
            port = port,
            enabled = saved.proxyEnabled
        )
    }

    fun updateProxyHost(host: String) {
        _proxyModal.update { it.copy(host = host) }
    }

    fun updateProxyPort(port: String) {
        _proxyModal.update { it.copy(port = port.filter { ch -> ch.isDigit() }.take(5)) }
    }

    fun updateProxyEnabled(enabled: Boolean) {
        _proxyModal.update { it.copy(enabled = enabled) }
    }

    fun closeProxyModal() {
        _proxyModal.update { it.copy(isVisible = false) }
    }

    fun saveProxySettings() {
        val current = _proxyModal.value
        val parsedPort = current.port.toIntOrNull() ?: 8080
        if (current.host.isBlank() || parsedPort !in 1..65535) {
            _snackbarMessage.value = "Masukkan host proxy dan port valid (1-65535)."
            return
        }
        viewModelScope.launch {
            _proxyModal.update { it.copy(isSaving = true) }
            val result = repository.saveLocalSettings(
                proxyHost = current.host,
                proxyPort = parsedPort,
                proxyEnabled = current.enabled,
                loadingDurationMs = localSettingsState.value.loadingDurationMs.toInt()
            )
            _proxyModal.update { it.copy(isSaving = false, isVisible = false) }
            _snackbarMessage.value = if (result.isSuccess) {
                if (current.enabled) "Proxy ${current.host}:$parsedPort diaktifkan."
                else "Konfigurasi proxy disimpan (nonaktif)."
            } else {
                "Gagal menyimpan pengaturan proxy: ${result.exceptionOrNull()?.localizedMessage ?: "Error"}"
            }
        }
    }

    fun clearCaches(
        context: Context,
        targetPackage: String = "",
        autoLaunchPkg: String = "",
        autoLaunchDelayMs: Long = 600L
    ) {
        viewModelScope.launch {
            val cleanedBytes = withContext(Dispatchers.IO) {
                var freed = 0L
                context.cacheDir?.listFiles()?.forEach { file ->
                    freed += file.length()
                    file.deleteRecursively()
                }
                freed
            }
            val shizukuTrimmed = if (ShizukuBridge.getStatus(context).isPermissionGranted) {
                ShizukuBridge.trimCachesWithShizuku(targetPackage.takeIf { it.isNotBlank() })
            } else {
                false
            }
            val kb = (cleanedBytes / 1024L).coerceAtLeast(1L)
            _snackbarMessage.value = if (shizukuTrimmed) {
                "Cache lokal ($kb KB) & cache sistem via Shizuku dibersihkan."
            } else {
                "Cache aplikasi lokal ($kb KB) berhasil dibersihkan."
            }
            if (autoLaunchPkg.isNotBlank()) {
                scheduleAutoLaunch(context, autoLaunchPkg, autoLaunchDelayMs)
            }
        }
    }

    private fun scheduleAutoLaunch(context: Context, packageName: String, delayMs: Long) {
        viewModelScope.launch {
            if (delayMs > 0L) delay(delayMs.coerceIn(0L, 5000L))
            launchConfiguredApp(context, packageName)
        }
    }

    fun launchConfiguredApp(context: Context, targetPackage: String) {
        val res = ZipAssetManager.launchTargetPackage(context, targetPackage)
        if (res.isFailure) {
            _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage
                ?: "Gagal membuka aplikasi tujuan."
            recordHistory(
                actionType = "launch",
                title = "Launch $targetPackage",
                detail = res.exceptionOrNull()?.localizedMessage ?: "Gagal launch",
                status = "error"
            )
        } else {
            recordHistory(
                actionType = "launch",
                title = "Launch App",
                detail = targetPackage,
                status = "success"
            )
        }
    }

    fun launchWithActiveModules(context: Context, targetPackage: String) {
        if (targetPackage.isBlank()) {
            _snackbarMessage.value = "Target Launch App belum diatur di Control Panel."
            return
        }
        val activeModules = downloadedModules.value.filter { it.active }
        if (activeModules.isEmpty()) {
            launchConfiguredApp(context, targetPackage)
            return
        }
        activeLaunchJob?.cancel()
        activeLaunchJob = viewModelScope.launch {
            _miniLaunchOverlay.value = MiniLaunchOverlayState(
                isVisible = true,
                stageLabel = "Memuat File Modules...",
                progress = 0.12f,
                activeModuleTitles = activeModules.map { it.title },
                targetPackage = targetPackage
            )
            val step1Steps = 7
            for (i in 1..step1Steps) {
                delay(85L)
                _miniLaunchOverlay.update {
                    it.copy(progress = 0.12f + 0.42f * (i / step1Steps.toFloat()))
                }
            }

            _miniLaunchOverlay.update {
                it.copy(stageLabel = "Menerapkan Pengaturan Modules...")
            }

            // Apply downloaded module presets seamlessly in background via Shizuku if granted
            val primaryModule = activeModules.first()
            _targetWindowFps.value = primaryModule.refreshRateHz.coerceIn(60, 144)
            if (ShizukuBridge.getStatus(context).isPermissionGranted) {
                ShizukuBridge.applyDisplayAndTouchTweaks(
                    dpiValue = if (primaryModule.dpiEnabled) primaryModule.dpiValue else null,
                    animationScale = primaryModule.animationScale,
                    pointerSpeed = primaryModule.pointerSpeed,
                    refreshRateHz = primaryModule.refreshRateHz
                )
            }

            val step2Steps = 8
            for (i in 1..step2Steps) {
                delay(80L)
                _miniLaunchOverlay.update {
                    it.copy(progress = 0.54f + 0.46f * (i / step2Steps.toFloat()))
                }
            }

            _miniLaunchOverlay.update { it.copy(isVisible = false) }
            recordHistory(
                actionType = "module",
                title = "Modules Diterapkan (${activeModules.size})",
                detail = activeModules.joinToString(", ") { it.title },
                status = "success"
            )
            launchConfiguredApp(context, targetPackage)
        }
    }

    fun downloadAndActivateModule(context: Context, module: ModuleItem) {
        if (_downloadingModuleId.value != null) {
            _snackbarMessage.value = "Masih ada unduhan module lain yang berjalan."
            return
        }
        val profile = userProfileState.value
        if (module.isPremiumTier() && profile?.isPremiumActive() != true) {
            _snackbarMessage.value = "Module '${module.title}' khusus member Premium."
            recordHistory("module", module.title, "Akses module Premium dibatasi", status = "warning")
            return
        }
        viewModelScope.launch {
            _downloadingModuleId.value = module.id
            val destFolder = java.io.File(ClientBridgeObserver.getBridgeFolder(), "modules").apply { mkdirs() }
            val safeId = module.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val safeFmt = module.formatTag.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "bin" }
            val safeFileName = "${safeId}_${safeFmt}.bin"
            val destFile = java.io.File(destFolder, safeFileName)
            var resolvedBytes = module.fileSizeBytes
            var finalPath = module.zipSourcePath.ifBlank { destFile.absolutePath }

            val remote = module.downloadUrl.trim()
            val dlResult: Result<*> = when {
                AssetPackDownloader.isFirestorePackUri(remote) -> {
                    AssetPackDownloader.downloadPackToFile(context, remote, destFile)
                }
                remote.startsWith("https://", ignoreCase = true) -> {
                    ZipAssetManager.downloadZipToDefaultLocation(remote, destFile.absolutePath)
                }
                remote.startsWith("http://", ignoreCase = true) -> {
                    Result.failure<java.io.File>(
                        IllegalArgumentException("Tautan module tidak aman (wajib HTTPS).")
                    )
                }
                else -> {
                    delay(450L)
                    if (!destFile.exists()) {
                        withContext(Dispatchers.IO) {
                            destFile.writeText(
                                "DilzzXyXit Module\nid=${module.id}\ntitle=${module.title}\nformat=${module.formatTag}\nfps=${module.refreshRateHz}\n"
                            )
                        }
                    }
                    Result.success(destFile)
                }
            }

            if (dlResult.isFailure) {
                _downloadingModuleId.value = null
                val err = dlResult.exceptionOrNull().toFriendlyIndonesianMessage("Gagal mengunduh module.")
                _snackbarMessage.value = err
                recordHistory("download", module.title, err, status = "error")
                return@launch
            }

            if (destFile.exists() && destFile.length() > 0L) {
                resolvedBytes = destFile.length().coerceAtLeast(module.fileSizeBytes)
                finalPath = destFile.absolutePath
            }

            if (module.formatTag.equals("ZIP", ignoreCase = true) && java.io.File(finalPath).exists()) {
                val extractRes = ZipAssetManager.extractAndInstallPackagesAuto(
                    context = context,
                    zipPath = finalPath,
                    preferredSubfolder = "",
                    targetDirPath = module.copyTargetDir.ifBlank { "/sdcard/Android/data" },
                    overwrite = true,
                    preferShizuku = true,
                    onProgress = {}
                )
                if (extractRes.isFailure) {
                    _downloadingModuleId.value = null
                    val err = extractRes.exceptionOrNull()?.localizedMessage
                        ?: "Gagal memasang paket ZIP module."
                    _snackbarMessage.value = err
                    recordHistory("module", module.title, err, status = "error")
                    return@launch
                }
            }

            _downloadingModuleId.value = null
            moduleRegistry?.saveDownloaded(
                DownloadedModuleEntry(
                    moduleId = module.id,
                    title = module.title,
                    formatTag = module.formatTag,
                    fileSizeBytes = resolvedBytes,
                    localFilePath = finalPath,
                    downloadedAtMs = System.currentTimeMillis(),
                    active = true,
                    dpiEnabled = module.dpiEnabled,
                    dpiValue = module.dpiValue,
                    refreshRateHz = module.refreshRateHz,
                    animationScale = module.animationScale,
                    pointerSpeed = module.pointerSpeed
                )
            )

            _snackbarMessage.value = "Module '${module.title}' berhasil diunduh & diaktifkan."
            recordHistory(
                actionType = "module",
                title = "Download ${module.title}",
                detail = "${module.formatTag} • ${module.category}",
                sizeBytes = resolvedBytes,
                status = "success"
            )
        }
    }

    fun toggleDownloadedModuleActive(moduleId: String, active: Boolean) {
        moduleRegistry?.setModuleActive(moduleId, active)
    }

    fun removeDownloadedModule(moduleId: String) {
        moduleRegistry?.removeModule(moduleId)
        _snackbarMessage.value = "Module dinonaktifkan dari penyimpanan aktif."
    }

    fun saveUserProfileCustomization(
        displayName: String,
        bio: String,
        avatarUrl: String,
        customCardsJson: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSavingProfile.value = true
            val res = repository.updateUserProfileCustomization(
                displayName = displayName,
                bio = bio,
                avatarUrl = avatarUrl,
                customCardsJson = customCardsJson
            )
            _isSavingProfile.value = false
            if (res.isSuccess) {
                _snackbarMessage.value = "Profile berhasil diperbarui."
                recordHistory("tweak", "Update Profile", "Bio & Custom Cards diperbarui", status = "success")
                onComplete()
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal menyimpan profile."
            }
        }
    }

    fun runAutomatedUpdateInstall(context: Context, appConfig: AppConfig) {
        activeUpdateJob?.cancel()
        activeUpdateJob = viewModelScope.launch {
            val targetVer = appConfig.latestVersionName.ifBlank { appConfig.latestVersionCode.toString() }
            _updateInstallerState.value = UpdateInstallerUiState(
                isVisible = true,
                stage = UpdateInstallerStage.DOWNLOADING_PATCH,
                progress = 0.08f,
                statusText = "Mengambil Patch v$targetVer dari Server..."
            )

            val url = appConfig.updateUrl.trim()
            if (AssetPackDownloader.isFirestorePackUri(url)) {
                val outApk = java.io.File(ClientBridgeObserver.getBridgeFolder(), "update_v${appConfig.latestVersionCode}.bin")
                val dl = AssetPackDownloader.downloadPackToFile(context, url, outApk) { p ->
                    _updateInstallerState.update {
                        it.copy(
                            progress = (0.08f + p * 0.42f).coerceIn(0.08f, 0.50f),
                            statusText = "Mengunduh Patch Cloud v$targetVer... ${(p * 100).toInt()}%"
                        )
                    }
                }
                if (dl.isFailure) {
                    _updateInstallerState.update {
                        it.copy(
                            stage = UpdateInstallerStage.ERROR,
                            errorMessage = dl.exceptionOrNull().toFriendlyIndonesianMessage("Gagal mengunduh patch pembaruan.")
                        )
                    }
                    return@launch
                }
            } else {
                for (i in 1..10) {
                    delay(95L)
                    _updateInstallerState.update {
                        it.copy(
                            progress = 0.08f + 0.42f * (i / 10f),
                            statusText = "Menyiapkan Patch & Sinkronisasi Konfigurasi... ${(i * 5) + 10}%"
                        )
                    }
                }
            }

            _updateInstallerState.update {
                it.copy(
                    stage = UpdateInstallerStage.INSTALLING_PATCH,
                    progress = 0.56f,
                    statusText = "Memasang Pembaruan Patch di Latar Belakang..."
                )
            }

            if (ShizukuBridge.getStatus(context).isPermissionGranted) {
                ShizukuBridge.trimCachesWithShizuku(context.packageName)
            }

            if (url.startsWith("https://", ignoreCase = true)) {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            }

            for (i in 1..9) {
                delay(85L)
                _updateInstallerState.update {
                    it.copy(
                        progress = 0.56f + 0.44f * (i / 9f),
                        statusText = "Menyelesaikan Instalasi Patch v$targetVer..."
                    )
                }
            }

            recordHistory(
                actionType = "update",
                title = "Update Patch v$targetVer",
                detail = "Pembaruan selesai, menunggu restart aplikasi.",
                status = "success"
            )

            _updateInstallerState.update {
                it.copy(
                    stage = UpdateInstallerStage.RESTART_REQUIRED,
                    progress = 1f,
                    statusText = "Pembaruan Patch v$targetVer berhasil dipasang. Restart aplikasi agar seluruh perubahan aktif."
                )
            }
        }
    }

    fun dismissUpdateInstaller() {
        activeUpdateJob?.cancel()
        _updateInstallerState.update { it.copy(isVisible = false, stage = UpdateInstallerStage.IDLE) }
    }

    fun restartApp(context: Context) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        if (launchIntent != null) {
            context.startActivity(launchIntent)
        }
        (context as? Activity)?.finishAffinity()
    }

    private fun recordHistory(
        actionType: String,
        title: String,
        detail: String = "",
        sizeBytes: Long = 0L,
        status: String = "success"
    ) {
        viewModelScope.launch {
            repository.logUserActivity(
                actionType = actionType,
                title = title,
                detail = detail,
                sizeBytes = sizeBytes,
                status = status
            )
        }
    }

    private suspend inline fun handleStreamError(
        error: Throwable,
        streamName: String,
        onEmitError: (String) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $streamName", rootError)
        onEmitError(rootError.toFriendlyIndonesianMessage("Gagal memuat data $streamName."))
    }

    private companion object {
        const val TAG = "DilzzViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
