package com.example.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.system.AssetPackDownloader
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.AppConfig
import com.example.data.BannerMediaType
import com.example.data.FeatureItem
import com.example.data.FeatureType
import com.example.data.UserProfile
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldGranted
import com.example.ui.theme.LiquidGlassActionButton
import com.example.ui.theme.LiquidGlassBadge
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseBlocked
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletVivid
import kotlinx.coroutines.delay

private sealed interface ResolvedBanner {
    val title: String

    data class LocalDrawable(val resId: Int, override val title: String) : ResolvedBanner
    data class RemoteImage(val url: String, override val title: String) : ResolvedBanner
    data class RemoteVideo(
        val videoUrl: String,
        val posterUrl: String,
        override val title: String
    ) : ResolvedBanner
}

private enum class ClientNavTab {
    HOME,
    MODULES,
    HISTORY,
    PROFILE
}

@Composable
fun DashboardScreen(
    viewModel: DilzzViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appConfigState by viewModel.appConfigState.collectAsStateWithLifecycle()
    val bannersState by viewModel.bannersState.collectAsStateWithLifecycle()
    val featuresState by viewModel.featuresState.collectAsStateWithLifecycle()
    val modulesState by viewModel.modulesState.collectAsStateWithLifecycle()
    val downloadedModules by viewModel.downloadedModules.collectAsStateWithLifecycle()
    val downloadingModuleId by viewModel.downloadingModuleId.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfileState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val zipModalState by viewModel.zipModal.collectAsStateWithLifecycle()
    val proxyModalState by viewModel.proxyModal.collectAsStateWithLifecycle()
    val loadingOverlayState by viewModel.loadingOverlay.collectAsStateWithLifecycle()
    val pipelineState by viewModel.pipelineState.collectAsStateWithLifecycle()
    val miniLaunchOverlay by viewModel.miniLaunchOverlay.collectAsStateWithLifecycle()
    val updateInstallerState by viewModel.updateInstallerState.collectAsStateWithLifecycle()
    val targetWindowFps by viewModel.targetWindowFps.collectAsStateWithLifecycle()
    val pendingConfirmFeature by viewModel.pendingConfirmFeature.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val appConfig = (appConfigState as? UiState.Success)?.data ?: AppConfig()
    val brandAccent = rememberAccentColor(appConfig.accentColorKey)
    val isUserPremium = remember(userProfile) { userProfile?.isPremiumActive() == true }
    val installedVersionCode = BuildConfig.VERSION_CODE.toLong()
    var dismissedOptionalUpdateVersion by rememberSaveable { mutableStateOf(-1L) }
    val hasOptionalUpdate = installedVersionCode < appConfig.latestVersionCode &&
        dismissedOptionalUpdateVersion != appConfig.latestVersionCode
    val remoteBanners = (bannersState as? UiState.Success)?.data.orEmpty()
    var isBgmMuted by rememberSaveable { mutableStateOf(false) }
    var currentTab by rememberSaveable { mutableStateOf(ClientNavTab.HOME) }

    LaunchedEffect(
        appConfig.bottomNavEnabled,
        appConfig.showModulesTab,
        appConfig.showHistoryTab,
        appConfig.showProfileTab
    ) {
        if (!appConfig.bottomNavEnabled) {
            currentTab = ClientNavTab.HOME
        } else {
            when (currentTab) {
                ClientNavTab.MODULES -> if (!appConfig.showModulesTab) currentTab = ClientNavTab.HOME
                ClientNavTab.HISTORY -> if (!appConfig.showHistoryTab) currentTab = ClientNavTab.HOME
                ClientNavTab.PROFILE -> if (!appConfig.showProfileTab) currentTab = ClientNavTab.HOME
                ClientNavTab.HOME -> Unit
            }
        }
    }

    BackHandler(enabled = currentTab != ClientNavTab.HOME) {
        currentTab = ClientNavTab.HOME
    }

    BackgroundSoundEffect(
        bgmUrl = appConfig.bgmUrl,
        bgmEnabled = appConfig.bgmEnabled,
        isUserMuted = isBgmMuted
    )

    val resolvedBanners: List<ResolvedBanner> = remember(remoteBanners) {
        if (remoteBanners.isNotEmpty()) {
            remoteBanners.map { item ->
                if (item.resolvedMediaType() == BannerMediaType.VIDEO && item.videoUrl.isNotBlank()) {
                    ResolvedBanner.RemoteVideo(
                        videoUrl = item.videoUrl,
                        posterUrl = item.imageUrl,
                        title = item.title
                    )
                } else {
                    ResolvedBanner.RemoteImage(
                        url = item.imageUrl,
                        title = item.title
                    )
                }
            }
        } else {
            listOf(
                ResolvedBanner.LocalDrawable(
                    resId = R.drawable.img_banner_obsidian_core,
                    title = "DilzzXy XIT"
                ),
                ResolvedBanner.LocalDrawable(
                    resId = R.drawable.img_banner_shizuku_bridge,
                    title = "Manajemen Aset & Sistem"
                ),
                ResolvedBanner.LocalDrawable(
                    resId = R.drawable.img_banner_asset_nexus,
                    title = "Sinkronisasi Real-Time"
                )
            )
        }
    }

    val isBlurActive = pipelineState.isVisible ||
        miniLaunchOverlay.isVisible ||
        updateInstallerState.isVisible
    val blurModifier = if (isBlurActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(18.dp)
    } else {
        Modifier
    }

    val activeModuleCount = remember(downloadedModules) {
        downloadedModules.count { it.active }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    if (currentTab == ClientNavTab.HOME) {
                        DashboardLaunchFooter(
                            appConfig = appConfig,
                            activeModuleCount = activeModuleCount,
                            includeNavigationBarPadding = false,
                            onLaunchClick = {
                                viewModel.launchWithActiveModules(context, appConfig.targetPackage)
                            }
                        )
                    }
                    if (appConfig.bottomNavEnabled) {
                        LiquidGlassFloatingBottomBar(
                            currentTab = currentTab,
                            appConfig = appConfig,
                            accentColor = brandAccent,
                            onSelectTab = { selected ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentTab = selected
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 220, easing = FastOutSlowInEasing))
                        .togetherWith(fadeOut(tween(durationMillis = 160, easing = FastOutSlowInEasing)))
                },
                label = "dashboard_tab_transition",
                modifier = Modifier.fillMaxSize()
            ) { activeTab ->
                when (activeTab) {
                    ClientNavTab.HOME -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(key = "top_header") {
                    DashboardTopBar(
                        appTitle = appConfig.appTitle.ifBlank { stringResource(R.string.brand_header_title) },
                        betaTag = appConfig.betaTag.ifBlank { stringResource(R.string.beta_badge) },
                        appLogoUrl = appConfig.appLogoUrl,
                        accentColor = brandAccent,
                        targetFps = targetWindowFps,
                        onToggleFps = viewModel::toggleWindowFpsMode,
                        bgmTitle = appConfig.bgmTitle,
                        bgmEnabled = appConfig.bgmEnabled,
                        bgmUrl = appConfig.bgmUrl,
                        isBgmMuted = isBgmMuted,
                        onToggleBgmMute = { isBgmMuted = !isBgmMuted },
                        onSignOut = onSignOut
                    )
                }

                if (!isOnline) {
                    item(key = "client_offline_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AmberPending.copy(alpha = 0.14f))
                                .border(1.dp, AmberPending.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = "Mode Offline",
                                    tint = AmberPending,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Mode Offline • Menampilkan data cache lokal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberPending,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FilledTonalButton(
                                onClick = viewModel::retryNetworkSync,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AmberPending.copy(alpha = 0.22f),
                                    contentColor = AmberPending
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("client_offline_retry_button")
                            ) {
                                Text("Coba Lagi")
                            }
                        }
                    }
                }

                if (hasOptionalUpdate) {
                    item(key = "optional_update_banner") {
                        OptionalUpdateBannerCard(
                            appConfig = appConfig,
                            onDismiss = { dismissedOptionalUpdateVersion = appConfig.latestVersionCode },
                            onUpdateClick = {
                                viewModel.runAutomatedUpdateInstall(context, appConfig)
                            }
                        )
                    }
                }

                item(key = "auto_banner_16_9") {
                    BannerTransitionCarousel(
                        banners = resolvedBanners,
                        accentColor = brandAccent,
                        intervalMillis = appConfig.bannerIntervalSec.coerceIn(2L, 60L) * 1000L
                    )
                }

                item(key = "menu_fitur_header") {
                    val headerAnim = rememberInfiniteTransition(label = "header_ext")
                    val extScale by headerAnim.animateFloat(
                        initialValue = 0.92f,
                        targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1800, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "ext_scale"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(brandAccent.copy(alpha = 0.14f))
                                    .border(1.dp, brandAccent.copy(alpha = 0.4f), RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Extension,
                                    contentDescription = null,
                                    tint = brandAccent,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer {
                                            scaleX = extScale
                                            scaleY = extScale
                                        }
                                )
                            }
                            Column {
                                Text(
                                    text = appConfig.featureSectionTitle.ifBlank { stringResource(R.string.menu_feature_title) },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                            }
                        }

                        val count = (featuresState as? UiState.Success)?.data?.size ?: 0
                        if (count > 0) {
                            Text(
                                text = "$count Aktif",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                when (val state = featuresState) {
                    is UiState.Loading -> {
                        item(key = "features_loading") {
                            LiquidGlassCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = CyanElectric,
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Menyinkronkan Menu Fitur dari Cloud...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "features_error") {
                            LiquidGlassCard {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            item(key = "features_empty") {
                                EmptyFeatureMenuCard()
                            }
                        } else {
                            items(state.data, key = { it.id }) { feature ->
                                FeatureMenuCard(
                                    feature = feature,
                                    isUserPremium = isUserPremium,
                                    onActionClick = {
                                        if (feature.hapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        viewModel.onFeatureActionClicked(context, feature)
                                    }
                                )
                            }
                        }
                    }
                }

                if (appConfig.footerNote.isNotBlank()) {
                    item(key = "footer_note") {
                        LiquidGlassCard(
                            shape = RoundedCornerShape(16.dp),
                            accentGlow = brandAccent.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = appConfig.footerNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
                        }
                    }

                    ClientNavTab.MODULES -> {
                        ModulesTabScreen(
                            appConfig = appConfig,
                            modulesState = modulesState,
                            downloadedModules = downloadedModules,
                            downloadingModuleId = downloadingModuleId,
                            userProfile = userProfile,
                            accentColor = brandAccent,
                            onDownloadModule = { module ->
                                viewModel.downloadAndActivateModule(context, module)
                            },
                            onToggleModuleActive = { moduleId, active ->
                                viewModel.toggleDownloadedModuleActive(moduleId, active)
                            },
                            onRemoveModule = { moduleId ->
                                viewModel.removeDownloadedModule(moduleId)
                            }
                        )
                    }

                    ClientNavTab.HISTORY -> {
                        HistoryTabScreen(
                            appConfig = appConfig,
                            history = historyState,
                            accentColor = brandAccent
                        )
                    }

                    ClientNavTab.PROFILE -> {
                        ProfileTabScreen(
                            userProfile = userProfile,
                            isSavingProfile = isSavingProfile,
                            accentColor = brandAccent,
                            onSaveProfile = { displayName, bio, avatarUrl, cardsJson, onDone ->
                                viewModel.saveUserProfileCustomization(
                                    displayName = displayName,
                                    bio = bio,
                                    avatarUrl = avatarUrl,
                                    customCardsJson = cardsJson,
                                    onComplete = onDone
                                )
                            },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
        }

        if (isBlurActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.42f))
            )
        }
    }

    pendingConfirmFeature?.let { confirmFeature ->
        AlertDialog(
            onDismissRequest = viewModel::dismissConfirmFeature,
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = "Jalankan ${confirmFeature.title}?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = confirmFeature.subtitle.ifBlank { "Modul ini akan langsung dijalankan sesuai pengaturan Control Panel." },
                    color = TextSecondary
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = { viewModel.confirmAndRunFeature(context) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CyanElectric.copy(alpha = 0.2f),
                        contentColor = CyanElectric
                    )
                ) {
                    Text("Jalankan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissConfirmFeature) {
                    Text("Batal", color = TextSecondary)
                }
            }
        )
    }

    ZipExtractorSheet(
        state = zipModalState,
        onDismiss = viewModel::closeZipInstaller,
        onRefresh = { viewModel.inspectDefaultZip() },
        onToggleFolder = viewModel::toggleFolderSelection,
        onCopyToAndroidData = { viewModel.copySelectedFoldersToAndroidData(context) },
        onPickExternalZip = { uri -> viewModel.importPickedZip(context, uri) }
    )

    ProxyConfigSheet(
        state = proxyModalState,
        onDismiss = viewModel::closeProxyModal,
        onHostChange = viewModel::updateProxyHost,
        onPortChange = viewModel::updateProxyPort,
        onEnabledChange = viewModel::updateProxyEnabled,
        onSave = viewModel::saveProxySettings
    )

    LoadingOverlayDialog(state = loadingOverlayState)

    PackagePipelineOverlayDialog(
        state = pipelineState,
        onPickZip = { uri -> viewModel.importZipIntoPipeline(context, uri) },
        onSkipToTemplate = viewModel::skipZipToTemplate,
        onSelectOption = { option -> viewModel.selectTemplateOption(context, option) },
        onLaunchGame = { viewModel.launchFromPipeline(context) },
        onSkipClose = viewModel::dismissPipeline
    )

    MiniModuleLaunchOverlayDialog(state = miniLaunchOverlay)

    OptionalUpdateInstallerDialog(
        state = updateInstallerState,
        appConfig = appConfig,
        onRestartApp = { viewModel.restartApp(context) },
        onDismiss = viewModel::dismissUpdateInstaller
    )
}

@Composable
private fun OptionalUpdateBannerCard(
    appConfig: AppConfig,
    onDismiss: () -> Unit,
    onUpdateClick: () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(18.dp),
        accentGlow = AmberPending,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("optional_update_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = AmberPending,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appConfig.updateTitle.ifBlank { "Pembaruan v${appConfig.latestVersionName} Tersedia" },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (appConfig.updateMessage.isNotBlank()) {
                        Text(
                            text = appConfig.updateMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Nanti", color = TextSecondary)
                }
                FilledTonalButton(
                    onClick = onUpdateClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AmberPending.copy(alpha = 0.22f),
                        contentColor = AmberPending
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Update v${appConfig.latestVersionName}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DashboardTopBar(
    appTitle: String,
    betaTag: String,
    appLogoUrl: String,
    accentColor: Color,
    targetFps: Int,
    onToggleFps: () -> Unit,
    bgmTitle: String,
    bgmEnabled: Boolean,
    bgmUrl: String,
    isBgmMuted: Boolean,
    onToggleBgmMute: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val resolvedLogo by produceState<Any?>(
        initialValue = if (appLogoUrl.isBlank()) null else appLogoUrl,
        appLogoUrl
    ) {
        value = if (appLogoUrl.isBlank()) null
        else AssetPackDownloader.resolveMediaUri(context, appLogoUrl)
    }

    val hudTransition = rememberInfiniteTransition(label = "hud_top_icons")
    val logoFloat by hudTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_float"
    )
    val fpsSpin by hudTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fps_needle"
    )

    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        accentGlow = accentColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurfaceElevated.copy(alpha = 0.6f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                        .testTag("dashboard_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.sign_out),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Live 120 / 60 FPS Toggle Chip
                val isHighFps = targetFps >= 90
                LiquidGlassBadge(
                    borderColor = if (isHighFps) accentColor.copy(alpha = 0.55f) else VioletVivid.copy(alpha = 0.5f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFps)
                        .testTag("fps_mode_badge")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = "Mode FPS $targetFps",
                        tint = if (isHighFps) accentColor else VioletVivid,
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer { rotationZ = fpsSpin }
                    )
                    Text(
                        text = "${targetFps}FPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHighFps) accentColor else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                SoundControlChip(
                    bgmTitle = bgmTitle,
                    bgmEnabled = bgmEnabled,
                    bgmUrl = bgmUrl,
                    isUserMuted = isBgmMuted,
                    onToggleMute = onToggleBgmMute
                )
            }

            // Top-right corner signature identity: slanted italic "DilzzXy XIT" + BETA badge + animated logo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("top_right_brand_header")
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.graphicsLayer { rotationZ = -3.5f }
                ) {
                    Text(
                        text = buildAnnotatedString {
                            val parts = appTitle.split(" ", limit = 2)
                            if (parts.size == 2) {
                                withStyle(SpanStyle(color = TextPrimary)) { append(parts[0] + " ") }
                                withStyle(
                                    SpanStyle(
                                        brush = Brush.horizontalGradient(
                                            listOf(accentColor, VioletVivid)
                                        )
                                    )
                                ) { append(parts[1]) }
                            } else {
                                withStyle(SpanStyle(color = TextPrimary)) { append(appTitle) }
                            }
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LiquidGlassBadge(
                        borderColor = accentColor.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = betaTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (resolvedLogo != null) {
                    AsyncImage(
                        model = resolvedLogo,
                        contentDescription = "Logo $appTitle",
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                        error = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer { translationY = logoFloat }
                            .clip(RoundedCornerShape(13.dp))
                            .border(
                                1.2.dp,
                                Brush.linearGradient(
                                    listOf(Color.White.copy(0.55f), accentColor, VioletVivid)
                                ),
                                RoundedCornerShape(13.dp)
                            )
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                        contentDescription = "Logo $appTitle",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer { translationY = logoFloat }
                            .clip(RoundedCornerShape(13.dp))
                            .border(
                                1.2.dp,
                                Brush.linearGradient(
                                    listOf(Color.White.copy(0.55f), accentColor, VioletVivid)
                                ),
                                RoundedCornerShape(13.dp)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun BannerTransitionCarousel(
    banners: List<ResolvedBanner>,
    accentColor: Color,
    intervalMillis: Long
) {
    val context = LocalContext.current
    var currentIndex by remember { mutableIntStateOf(0) }
    val safeIndex = if (banners.isEmpty()) 0 else currentIndex.coerceIn(0, banners.lastIndex)

    LaunchedEffect(banners.size, safeIndex, intervalMillis) {
        if (banners.size > 1) {
            delay(intervalMillis.coerceIn(2000L, 60000L))
            currentIndex = (safeIndex + 1) % banners.size
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidGlassCard(
            shape = RoundedCornerShape(24.dp),
            accentGlow = accentColor,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .testTag("banner_carousel_16_9")
        ) {
            AnimatedContent(
                targetState = safeIndex,
                transitionSpec = {
                    (fadeIn(tween(durationMillis = 650, easing = FastOutSlowInEasing)) +
                        scaleIn(
                            initialScale = 0.985f,
                            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                        )).togetherWith(
                        fadeOut(tween(durationMillis = 500, easing = FastOutSlowInEasing))
                    )
                },
                label = "banner_crossfade",
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val banner = banners.getOrNull(page) ?: return@AnimatedContent
                Box(modifier = Modifier.fillMaxSize()) {
                    when (banner) {
                        is ResolvedBanner.LocalDrawable -> {
                            Image(
                                painter = painterResource(id = banner.resId),
                                contentDescription = banner.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        is ResolvedBanner.RemoteImage -> {
                            val resolvedModel by produceState<Any?>(
                                initialValue = if (AssetPackDownloader.isFirestorePackUri(banner.url)) null else banner.url,
                                banner.url
                            ) {
                                value = AssetPackDownloader.resolveMediaUri(context, banner.url)
                            }
                            AsyncImage(
                                model = resolvedModel ?: R.drawable.img_banner_obsidian_core,
                                contentDescription = banner.title,
                                contentScale = ContentScale.Crop,
                                placeholder = painterResource(id = R.drawable.img_banner_obsidian_core),
                                error = painterResource(id = R.drawable.img_banner_obsidian_core),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        is ResolvedBanner.RemoteVideo -> {
                            VideoBannerSurface(
                                videoUrl = banner.videoUrl,
                                isCurrentPage = page == safeIndex
                            )
                        }
                    }

                    if (banner.title.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.84f))
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = banner.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (banners.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                banners.forEachIndexed { index, _ ->
                    val selected = safeIndex == index
                    val pillWidth by animateDpAsState(
                        targetValue = if (selected) 24.dp else 7.dp,
                        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                        label = "banner_pill_width"
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { currentIndex = index }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(pillWidth)
                                .clip(CircleShape)
                                .background(
                                    if (selected) {
                                        Brush.horizontalGradient(listOf(CyanElectric, VioletVivid))
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(
                                                TextMuted.copy(alpha = 0.45f),
                                                TextMuted.copy(alpha = 0.45f)
                                            )
                                        )
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFeatureMenuCard() {
    val radarTransition = rememberInfiniteTransition(label = "empty_radar")
    val pulse by radarTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radar_pulse"
    )

    LiquidGlassCard(
        accentGlow = VioletVivid,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_feature_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(78.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = VioletVivid.copy(alpha = 0.24f),
                        radius = size.minDimension * 0.46f * pulse,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = CyanElectric.copy(alpha = 0.16f),
                        radius = size.minDimension * 0.36f,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(ObsidianSurfaceElevated.copy(alpha = 0.78f))
                        .border(1.dp, VioletVivid.copy(alpha = 0.45f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderSpecial,
                        contentDescription = null,
                        tint = VioletVivid,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                scaleX = pulse
                                scaleY = pulse
                            }
                    )
                }
            }

            Text(
                text = stringResource(R.string.empty_feature_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.empty_feature_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FeatureMenuCard(
    feature: FeatureItem,
    isUserPremium: Boolean,
    onActionClick: () -> Unit
) {
    val type = feature.resolvedType()
    val icon = rememberFeatureIcon(feature.iconKey, type)
    val accent = rememberAccentColor(feature.accentColorKey)
    val isPremiumFeature = feature.isPremiumTier()
    val badgeText = feature.badgeLabel.ifBlank { if (isPremiumFeature) "VIP" else "REGULER" }
    val actionText = if (feature.actionLabel.isBlank() || feature.actionLabel == "Download Assets Files") {
        "Download Package Files"
    } else {
        feature.actionLabel
    }

    // Smooth GPU-accelerated per-icon animation (zero layout re-measure for 120 FPS stability)
    val iconTransition = rememberInfiniteTransition(label = "feat_icon_${feature.id}")
    val continuousRotation by iconTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "feat_spin"
    )
    val softPulse by iconTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "feat_pulse"
    )
    val verticalGlide by iconTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "feat_glide"
    )
    val wiggleTilt by iconTransition.animateFloat(
        initialValue = -9f,
        targetValue = 9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "feat_tilt"
    )

    val iconMotionModifier = Modifier.graphicsLayer {
        when (type) {
            FeatureType.LOADING -> rotationZ = continuousRotation
            FeatureType.FPS_LOCK, FeatureType.RAM_BOOST -> {
                scaleX = softPulse
                scaleY = softPulse
            }
            FeatureType.CLEAR_CACHE -> rotationZ = wiggleTilt
            FeatureType.ASSET_ZIP, FeatureType.BACKUP_DATA -> translationY = verticalGlide
            else -> {
                scaleX = softPulse
                scaleY = softPulse
                translationY = verticalGlide * 0.5f
            }
        }
    }

    LiquidGlassCard(
        accentGlow = accent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feature_card_${feature.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Initial upfront view: Badge + Animated Icon + Nama Fitur (clean Liquid Glass)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.24f),
                                    VioletVivid.copy(alpha = 0.20f)
                                )
                            )
                        )
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = feature.title,
                        tint = accent,
                        modifier = Modifier
                            .size(26.dp)
                            .then(iconMotionModifier)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassBadge(borderColor = accent.copy(alpha = 0.55f)) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (isPremiumFeature) {
                            LiquidGlassBadge(
                                borderColor = AmberPending.copy(alpha = 0.7f),
                                containerColor = AmberPending.copy(alpha = 0.16f)
                            ) {
                                if (!isUserPremium) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Khusus Premium",
                                        tint = AmberPending,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                                Text(
                                    text = "PREMIUM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberPending,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else {
                            LiquidGlassBadge(
                                borderColor = EmeraldGranted.copy(alpha = 0.5f),
                                containerColor = EmeraldGranted.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "FREE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldGranted,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = feature.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Red Liquid Glass Action Button: "Download Package Files"
            val btnInteraction = remember { MutableInteractionSource() }
            val isPressed by btnInteraction.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (isPressed) 0.97f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "red_cta_scale"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFEF4444),
                                Color(0xFFDC2626),
                                Color(0xFFB91C1C)
                            )
                        ),
                        shape = RoundedCornerShape(15.dp)
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.55f),
                                Color(0xFFFCA5A5).copy(alpha = 0.5f),
                                Color(0xFF7F1D1D).copy(alpha = 0.6f)
                            )
                        ),
                        shape = RoundedCornerShape(15.dp)
                    )
                    .clickable(
                        role = Role.Button,
                        interactionSource = btnInteraction,
                        indication = ripple(color = Color.White),
                        onClick = onActionClick
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .testTag("feature_download_package_button_${feature.id}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { translationY = verticalGlide * 0.5f }
                    )
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardLaunchFooter(
    appConfig: AppConfig,
    activeModuleCount: Int = 0,
    includeNavigationBarPadding: Boolean = true,
    onLaunchClick: () -> Unit
) {
    val canLaunch = appConfig.targetPackage.isNotBlank()
    val baseLaunchText = appConfig.launchButtonText.ifBlank { stringResource(R.string.btn_launch_app) }
    val accentColor = rememberAccentColor(appConfig.accentColorKey)
    val label = if (canLaunch) {
        val targetName = appConfig.targetAppName.ifBlank { appConfig.targetPackage }
        val modSuffix = if (activeModuleCount > 0) " • $activeModuleCount Mod" else ""
        "$baseLaunchText • $targetName$modSuffix"
    } else {
        "$baseLaunchText (Belum Tersedia)"
    }

    val footerAnim = rememberInfiniteTransition(label = "launch_rocket")
    val rocketGlide by footerAnim.animateFloat(
        initialValue = -1.5f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rocket_glide"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (includeNavigationBarPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            accentGlow = if (canLaunch) accentColor else null,
            modifier = Modifier.widthIn(max = 600.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
            ) {
                LiquidGlassActionButton(
                    onClick = onLaunchClick,
                    enabled = canLaunch,
                    modifier = Modifier.testTag("launch_app_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RocketLaunch,
                        contentDescription = null,
                        tint = if (canLaunch) ObsidianVoid else TextMuted,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                if (canLaunch) {
                                    translationX = rocketGlide
                                    translationY = -rocketGlide
                                }
                            }
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (canLaunch) ObsidianVoid else TextMuted,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassFloatingBottomBar(
    currentTab: ClientNavTab,
    appConfig: AppConfig,
    accentColor: Color,
    onSelectTab: (ClientNavTab) -> Unit
) {
    val visibleTabs = remember(
        appConfig.showModulesTab,
        appConfig.showHistoryTab,
        appConfig.showProfileTab
    ) {
        buildList {
            add(ClientNavTab.HOME)
            if (appConfig.showModulesTab) add(ClientNavTab.MODULES)
            if (appConfig.showHistoryTab) add(ClientNavTab.HISTORY)
            if (appConfig.showProfileTab) add(ClientNavTab.PROFILE)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            shape = RoundedCornerShape(26.dp),
            accentGlow = accentColor,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("floating_liquid_bottom_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleTabs.forEach { tab ->
                    val selected = tab == currentTab
                    val itemIcon = when (tab) {
                        ClientNavTab.HOME -> Icons.Rounded.Home
                        ClientNavTab.MODULES -> Icons.Rounded.Extension
                        ClientNavTab.HISTORY -> Icons.Rounded.History
                        ClientNavTab.PROFILE -> Icons.Rounded.Person
                    }
                    val itemLabel = when (tab) {
                        ClientNavTab.HOME -> appConfig.navHomeLabel.ifBlank { "Home" }
                        ClientNavTab.MODULES -> appConfig.navModulesLabel.ifBlank { "Modules" }
                        ClientNavTab.HISTORY -> appConfig.navHistoryLabel.ifBlank { "History" }
                        ClientNavTab.PROFILE -> appConfig.navProfileLabel.ifBlank { "Profile" }
                    }
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "nav_icon_scale_${tab.name}"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            accentColor.copy(alpha = 0.24f),
                                            VioletVivid.copy(alpha = 0.18f)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.Transparent)
                                    )
                                }
                            )
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        width = 1.dp,
                                        color = accentColor.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(
                                role = Role.Tab,
                                onClick = { onSelectTab(tab) }
                            )
                            .padding(vertical = 7.dp, horizontal = 4.dp)
                            .testTag("bottom_nav_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = itemIcon,
                            contentDescription = itemLabel,
                            tint = if (selected) accentColor else TextSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Text(
                            text = itemLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) TextPrimary else TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun rememberAccentColor(key: String): Color = when (key.lowercase()) {
    "violet" -> VioletVivid
    "emerald" -> EmeraldGranted
    "amber" -> AmberPending
    "rose" -> RoseBlocked
    else -> CyanElectric
}

private fun rememberFeatureIcon(iconKey: String, type: FeatureType): ImageVector {
    return when (iconKey.lowercase()) {
        "archive", "zip", "assets" -> Icons.Rounded.Archive
        "loading", "loader" -> Icons.Rounded.HourglassTop
        "proxy", "vpn", "network" -> Icons.Rounded.VpnKey
        "cache", "clean", "clear_cache" -> Icons.Rounded.CleaningServices
        "rocket", "launch" -> Icons.Rounded.RocketLaunch
        "display", "dpi" -> Icons.Rounded.DisplaySettings
        "speed", "gesture", "fps" -> Icons.Rounded.Speed
        "touch", "screen" -> Icons.Rounded.TouchApp
        "layers", "data" -> Icons.Rounded.Layers
        "storage" -> Icons.Rounded.SdStorage
        "shield", "shizuku" -> Icons.Rounded.Shield
        "security" -> Icons.Rounded.Security
        "wifi", "ping" -> Icons.Rounded.Wifi
        "dns" -> Icons.Rounded.Dns
        "backup" -> Icons.Rounded.Backup
        "gamepad", "game" -> Icons.Rounded.Gamepad
        "cloud_download", "cloud" -> Icons.Rounded.CloudDownload
        "memory", "ram" -> Icons.Rounded.Memory
        "stars", "special" -> Icons.Rounded.AutoAwesome
        "tune", "settings" -> Icons.Rounded.Tune
        "bolt", "boost" -> Icons.Rounded.Bolt
        else -> when (type) {
            FeatureType.ASSET_ZIP -> Icons.Rounded.Archive
            FeatureType.SYSTEM_TWEAK -> Icons.Rounded.DisplaySettings
            FeatureType.FPS_LOCK -> Icons.Rounded.Speed
            FeatureType.RAM_BOOST -> Icons.Rounded.Memory
            FeatureType.DNS_OPTIMIZER -> Icons.Rounded.Dns
            FeatureType.BACKUP_DATA -> Icons.Rounded.Backup
            FeatureType.LOADING -> Icons.Rounded.HourglassTop
            FeatureType.PROXY -> Icons.Rounded.VpnKey
            FeatureType.CLEAR_CACHE -> Icons.Rounded.CleaningServices
            FeatureType.CUSTOM -> Icons.Rounded.Bolt
        }
    }
}
