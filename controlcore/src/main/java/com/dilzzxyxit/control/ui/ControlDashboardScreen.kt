package com.dilzzxyxit.control.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.dilzzxyxit.control.R
import com.dilzzxyxit.control.data.BannerItem
import com.dilzzxyxit.control.data.FeatureItem
import com.dilzzxyxit.control.data.FeatureType
import com.dilzzxyxit.control.data.ModuleItem
import com.dilzzxyxit.control.ui.theme.AmberPending
import com.dilzzxyxit.control.ui.theme.CyanElectric
import com.dilzzxyxit.control.ui.theme.EmeraldLive
import com.dilzzxyxit.control.ui.theme.LiquidGlassBadge
import com.dilzzxyxit.control.ui.theme.LiquidGlassCard
import com.dilzzxyxit.control.ui.theme.ObsidianSurfaceElevated
import com.dilzzxyxit.control.ui.theme.TextPrimary
import com.dilzzxyxit.control.ui.theme.TextSecondary
import com.dilzzxyxit.control.ui.theme.VioletVivid

private enum class ControlPanelModule {
    CONFIG,
    MODULES,
    BANNERS,
    TWEAKS,
    SERVER_MEMBERS
}

@Composable
fun ControlDashboardScreen(
    viewModel: ControlViewModel,
    isCloudSignedIn: Boolean,
    cloudEmail: String?,
    onConnectCloudSync: () -> Unit,
    onDisconnectCloudSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val banners by viewModel.banners.collectAsStateWithLifecycle()
    val features by viewModel.features.collectAsStateWithLifecycle()
    val modules by viewModel.modules.collectAsStateWithLifecycle()
    val systemTweak by viewModel.systemTweak.collectAsStateWithLifecycle()
    val cloudUsers by viewModel.cloudUsers.collectAsStateWithLifecycle()
    val cloudBlacklist by viewModel.cloudBlacklist.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val uploadState by viewModel.uploadState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isApplyingTweaks by viewModel.isApplyingTweaks.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var expandedModule by rememberSaveable { mutableStateOf<ControlPanelModule?>(null) }
    var showPreviewSheet by rememberSaveable { mutableStateOf(false) }

    var showFeatureEditor by remember { mutableStateOf(false) }
    var editingFeature by remember { mutableStateOf<FeatureItem?>(null) }

    var showModuleEditor by remember { mutableStateOf(false) }
    var editingModule by remember { mutableStateOf<ModuleItem?>(null) }

    var showBannerEditor by remember { mutableStateOf(false) }
    var editingBanner by remember { mutableStateOf<BannerItem?>(null) }

    BackHandler(
        enabled = showFeatureEditor || showModuleEditor || showBannerEditor || showPreviewSheet || expandedModule != null
    ) {
        when {
            showFeatureEditor -> showFeatureEditor = false
            showModuleEditor -> showModuleEditor = false
            showBannerEditor -> showBannerEditor = false
            showPreviewSheet -> showPreviewSheet = false
            else -> expandedModule = null
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Minimalist Top Bar
                item(key = "unified_top_header") {
                    MinimalControlHeader(
                        controlLogoUrl = appConfig.controlLogoUrl,
                        accentColorKey = appConfig.accentColorKey,
                        resolvePreviewMedia = viewModel::resolvePreviewMediaUri,
                        isCloudSignedIn = isCloudSignedIn,
                        onServerStatusClick = {
                            if (isCloudSignedIn) {
                                expandedModule = if (expandedModule == ControlPanelModule.SERVER_MEMBERS) {
                                    null
                                } else {
                                    ControlPanelModule.SERVER_MEMBERS
                                }
                            } else {
                                onConnectCloudSync()
                            }
                        },
                        onOpenPreview = { showPreviewSheet = true },
                        onOpenClientApp = { viewModel.openDilzzClientApp(context) }
                    )
                }

                // 1b. Offline Network Fallback Strip
                if (!isOnline) {
                    item(key = "control_offline_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AmberPending.copy(alpha = 0.14f))
                                .border(1.dp, AmberPending.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = AmberPending, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Mode Offline — Perubahan disimpan ke Local Bridge.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberPending,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FilledTonalButton(
                                onClick = viewModel::retryNetworkSync,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AmberPending.copy(0.22f),
                                    contentColor = AmberPending
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Coba Lagi")
                            }
                        }
                    }
                }

                // 2. Compact Live Summary Strip
                item(key = "live_summary_strip") {
                    val targetLabel = appConfig.targetAppName.ifBlank {
                        appConfig.targetPackage.ifBlank { "Belum diatur" }
                    }
                    val dpiLabel = if (systemTweak.dpiEnabled) "${systemTweak.dpiValue}dp" else "Std"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianSurfaceElevated.copy(alpha = 0.5f))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                            .clickable { expandedModule = ControlPanelModule.CONFIG }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SummaryStatItem(
                            label = "Launch Target",
                            value = targetLabel,
                            accent = CyanElectric,
                            modifier = Modifier.weight(1.3f)
                        )
                        SummaryStatItem(
                            label = "Fitur Live",
                            value = "${features.count { it.published }}/${features.size}",
                            accent = EmeraldLive,
                            modifier = Modifier.weight(0.8f)
                        )
                        SummaryStatItem(
                            label = "Layar",
                            value = "${systemTweak.refreshRateHz}Hz • $dpiLabel",
                            accent = VioletVivid,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 3. Primary Workspace: Menu Fitur (Always Open)
                item(key = "primary_features_card") {
                    LiquidGlassCard(accentGlow = CyanElectric) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Extension,
                                        contentDescription = null,
                                        tint = CyanElectric,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Menu Fitur",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                FilledTonalButton(
                                    onClick = {
                                        viewModel.resetUploadState()
                                        editingFeature = null
                                        showFeatureEditor = true
                                    },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = CyanElectric.copy(alpha = 0.2f),
                                        contentColor = CyanElectric
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("control_add_feature_main_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Tambah", fontWeight = FontWeight.Bold)
                                }
                            }

                            FeaturesSectionContent(
                                features = features,
                                onAddFeatureClick = {
                                    viewModel.resetUploadState()
                                    editingFeature = null
                                    showFeatureEditor = true
                                },
                                onEditFeatureClick = { feature ->
                                    viewModel.resetUploadState()
                                    editingFeature = feature
                                    showFeatureEditor = true
                                },
                                onTogglePublished = viewModel::toggleFeaturePublished,
                                onDeleteFeature = viewModel::deleteFeature
                            )
                        }
                    }
                }

                // 4. Accordion Card 1: Logo, Tampilan, Update & Audio
                item(key = "module_config") {
                    ExpandableControlModuleCard(
                        title = "Logo, Tampilan, Update & Audio",
                        subtitle = buildString {
                            append(appConfig.appTitle.ifBlank { "DilzzXy XIT" })
                            append(" • v${appConfig.latestVersionName.ifBlank { "1.0" }}")
                            if (appConfig.forceUpdate || appConfig.minSupportedVersionCode > 1L) {
                                append(" (Wajib)")
                            }
                            if (appConfig.bgmEnabled) append(" • BGM ON")
                        },
                        icon = Icons.Rounded.Tune,
                        accent = CyanElectric,
                        expanded = expandedModule == ControlPanelModule.CONFIG,
                        onToggle = {
                            expandedModule = if (expandedModule == ControlPanelModule.CONFIG) {
                                null
                            } else {
                                ControlPanelModule.CONFIG
                            }
                        }
                    ) {
                        ConfigSectionContent(
                            appConfig = appConfig,
                            installedApps = installedApps,
                            uploadState = uploadState,
                            isSaving = isSaving,
                            resolvePreviewMedia = viewModel::resolvePreviewMediaUri,
                            onRequestInstalledApps = viewModel::loadInstalledApps,
                            onUploadLogoMedia = { uri, onDone ->
                                if (isCloudSignedIn) {
                                    viewModel.uploadFilePackToCloud(
                                        uri = uri,
                                        inspectAsZip = false
                                    ) { result -> onDone(result.packUri) }
                                } else {
                                    viewModel.stageLocalMediaToBridge(
                                        context = context,
                                        uri = uri,
                                        prefix = "logo",
                                        onStaged = onDone
                                    )
                                }
                            },
                            onUploadBgmAudio = { uri, onDone ->
                                if (isCloudSignedIn) {
                                    viewModel.uploadFilePackToCloud(
                                        uri = uri,
                                        inspectAsZip = false
                                    ) { result -> onDone(result.packUri) }
                                } else {
                                    viewModel.stageLocalMediaToBridge(
                                        context = context,
                                        uri = uri,
                                        prefix = "bgm",
                                        onStaged = onDone
                                    )
                                }
                            },
                            onUploadIntroVideo = { uri, onDone ->
                                if (isCloudSignedIn) {
                                    viewModel.uploadFilePackToCloud(
                                        uri = uri,
                                        inspectAsZip = false
                                    ) { result -> onDone(result.packUri) }
                                } else {
                                    viewModel.stageLocalMediaToBridge(
                                        context = context,
                                        uri = uri,
                                        prefix = "intro",
                                        onStaged = onDone
                                    )
                                }
                            },
                            onSaveConfig = viewModel::saveAppConfig
                        )
                    }
                }

                // 5. Accordion Card: Modules & Info Tambahan
                item(key = "module_addons") {
                    ExpandableControlModuleCard(
                        title = "Modules & Info Tambahan",
                        subtitle = "${modules.count { it.published }} aktif dari ${modules.size} module",
                        icon = Icons.Rounded.Inventory2,
                        accent = VioletVivid,
                        expanded = expandedModule == ControlPanelModule.MODULES,
                        onToggle = {
                            expandedModule = if (expandedModule == ControlPanelModule.MODULES) {
                                null
                            } else {
                                ControlPanelModule.MODULES
                            }
                        }
                    ) {
                        ModulesSectionContent(
                            modules = modules,
                            onAddModuleClick = {
                                viewModel.resetUploadState()
                                editingModule = null
                                showModuleEditor = true
                            },
                            onEditModuleClick = { mod ->
                                viewModel.resetUploadState()
                                editingModule = mod
                                showModuleEditor = true
                            },
                            onTogglePublished = viewModel::toggleModulePublished,
                            onDeleteModule = viewModel::deleteModule
                        )
                    }
                }

                // 6. Accordion Card 2: Banner 16:9
                item(key = "module_banners") {
                    ExpandableControlModuleCard(
                        title = "Banner 16:9 (Gambar & Video)",
                        subtitle = "${banners.count { it.published }} aktif dari ${banners.size} banner",
                        icon = Icons.Rounded.Movie,
                        accent = VioletVivid,
                        expanded = expandedModule == ControlPanelModule.BANNERS,
                        onToggle = {
                            expandedModule = if (expandedModule == ControlPanelModule.BANNERS) {
                                null
                            } else {
                                ControlPanelModule.BANNERS
                            }
                        }
                    ) {
                        BannersSectionContent(
                            banners = banners,
                            resolvePreviewMedia = viewModel::resolvePreviewMediaUri,
                            onAddBannerClick = {
                                viewModel.resetUploadState()
                                editingBanner = null
                                showBannerEditor = true
                            },
                            onEditBannerClick = { banner ->
                                viewModel.resetUploadState()
                                editingBanner = banner
                                showBannerEditor = true
                            },
                            onTogglePublished = viewModel::toggleBannerPublished,
                            onDeleteBanner = viewModel::deleteBanner
                        )
                    }
                }

                // 6. Accordion Card 3: DPI, Kecepatan Gestur & Layar
                item(key = "module_tweaks") {
                    ExpandableControlModuleCard(
                        title = "DPI, Kecepatan Gestur & Layar",
                        subtitle = "${if (systemTweak.dpiEnabled) "${systemTweak.dpiValue} DPI" else "DPI Standar"} • ${systemTweak.refreshRateHz}Hz • Anim ${systemTweak.animationScale}x",
                        icon = Icons.Rounded.DisplaySettings,
                        accent = EmeraldLive,
                        expanded = expandedModule == ControlPanelModule.TWEAKS,
                        onToggle = {
                            expandedModule = if (expandedModule == ControlPanelModule.TWEAKS) {
                                null
                            } else {
                                ControlPanelModule.TWEAKS
                            }
                        }
                    ) {
                        TweaksSectionContent(
                            tweakConfig = systemTweak,
                            isApplying = isApplyingTweaks,
                            onApplyTweaks = viewModel::updateAndApplySystemTweaks,
                            onResetViaShizuku = viewModel::resetSystemTweaksViaShizuku
                        )
                    }
                }

                // 7. Accordion Card 4: Server Sync, Member & Blacklist
                item(key = "module_server_members") {
                    ExpandableControlModuleCard(
                        title = "Server Sync, Member & Blacklist",
                        subtitle = if (isCloudSignedIn) {
                            "${cloudEmail ?: "Google Admin"} • ${cloudUsers.size} member • ${cloudBlacklist.count { it.blocked }} blokir"
                        } else {
                            "Belum terhubung — ketuk untuk masuk Google Admin"
                        },
                        icon = Icons.Rounded.Group,
                        accent = if (isCloudSignedIn) EmeraldLive else AmberPending,
                        expanded = expandedModule == ControlPanelModule.SERVER_MEMBERS,
                        onToggle = {
                            expandedModule = if (expandedModule == ControlPanelModule.SERVER_MEMBERS) {
                                null
                            } else {
                                ControlPanelModule.SERVER_MEMBERS
                            }
                        }
                    ) {
                        MembersSectionContent(
                            users = cloudUsers,
                            blacklistEntries = cloudBlacklist,
                            isCloudSignedIn = isCloudSignedIn,
                            cloudEmail = cloudEmail,
                            isBootstrapAdmin = viewModel.isBootstrapAdmin,
                            isSaving = isSaving,
                            resolvePreviewMedia = viewModel::resolvePreviewMediaUri,
                            onConnectCloudSync = onConnectCloudSync,
                            onDisconnectCloudSync = onDisconnectCloudSync,
                            onSetBlacklist = viewModel::setMemberBlacklist,
                            onGrantAdminAccess = viewModel::grantAdminAccess,
                            onUploadAvatarMedia = { uri, onDone ->
                                if (isCloudSignedIn) {
                                    viewModel.uploadFilePackToCloud(
                                        uri = uri,
                                        inspectAsZip = false
                                    ) { result -> onDone(result.packUri) }
                                } else {
                                    viewModel.stageLocalMediaToBridge(
                                        context = context,
                                        uri = uri,
                                        prefix = "avatar",
                                        onStaged = onDone
                                    )
                                }
                            },
                            onUpdateMemberProfile = viewModel::updateMemberProfileAndSubscription
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.size(14.dp))
                }
            }
        }
    }

    if (showModuleEditor) {
        ModuleEditorSheet(
            initial = editingModule,
            defaultOrder = modules.size.toLong(),
            defaultTargetPackage = appConfig.targetPackage,
            isCloudSignedIn = isCloudSignedIn,
            uploadState = uploadState,
            isSaving = isSaving,
            onStageLocalModule = { uri, onStaged ->
                viewModel.stageLocalModuleToBridge(context, uri, onStaged)
            },
            onUploadCloudModule = { uri, onUploaded ->
                viewModel.uploadFilePackToCloud(uri, inspectAsZip = false) { result ->
                    onUploaded(result.packUri, result.fileName, result.totalBytes.toLong())
                }
            },
            onSave = { updatedMod ->
                viewModel.saveModule(updatedMod) {
                    showModuleEditor = false
                }
            },
            onDismiss = { showModuleEditor = false }
        )
    }

    if (showFeatureEditor) {
        FeatureFullSettingsSheet(
            initial = editingFeature,
            initialType = editingFeature?.resolvedType() ?: FeatureType.ASSET_ZIP,
            defaultOrder = features.size.toLong(),
            defaultTargetPackage = appConfig.targetPackage,
            isCloudSignedIn = isCloudSignedIn,
            uploadState = uploadState,
            isSaving = isSaving,
            onStageLocalZip = { uri, onStaged ->
                viewModel.stageLocalZipToBridge(context, uri, onStaged)
            },
            onUploadCloudZip = { uri, onUploaded ->
                viewModel.uploadFilePackToCloud(uri, inspectAsZip = true) { result ->
                    onUploaded(result.packUri, result.zipFolders)
                }
            },
            onSave = { updated ->
                viewModel.saveFeature(updated) {
                    showFeatureEditor = false
                }
            },
            onDismiss = { showFeatureEditor = false }
        )
    }

    if (showBannerEditor) {
        BannerEditorSheet(
            initial = editingBanner,
            defaultOrder = banners.size.toLong(),
            uploadState = uploadState,
            isSaving = isSaving,
            onUploadMedia = { uri, onDone ->
                if (isCloudSignedIn) {
                    viewModel.uploadFilePackToCloud(
                        uri = uri,
                        inspectAsZip = false
                    ) { result -> onDone(result.packUri) }
                } else {
                    viewModel.stageLocalMediaToBridge(
                        context = context,
                        uri = uri,
                        prefix = "banner",
                        onStaged = onDone
                    )
                }
            },
            onSave = { title, imageUrl, mediaType, videoUrl, order, published ->
                viewModel.saveBanner(
                    existingId = editingBanner?.id,
                    title = title,
                    imageUrl = imageUrl,
                    mediaType = mediaType,
                    videoUrl = videoUrl,
                    orderIndex = order,
                    published = published
                ) {
                    showBannerEditor = false
                }
            },
            onDismiss = { showBannerEditor = false }
        )
    }

    if (showPreviewSheet) {
        ClientLivePreviewSheet(
            appConfig = appConfig,
            banners = banners,
            features = features,
            systemTweak = systemTweak,
            resolvePreviewMedia = viewModel::resolvePreviewMediaUri,
            onOpenRealClientApp = { viewModel.openDilzzClientApp(context) },
            onDismiss = { showPreviewSheet = false }
        )
    }
}

@Composable
private fun MinimalControlHeader(
    controlLogoUrl: String,
    accentColorKey: String,
    resolvePreviewMedia: suspend (String) -> String?,
    isCloudSignedIn: Boolean,
    onServerStatusClick: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenClientApp: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "server_live_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val serverAccent = if (isCloudSignedIn) EmeraldLive else AmberPending
    val brandAccent = when (accentColorKey.lowercase()) {
        "violet" -> VioletVivid
        "emerald" -> EmeraldLive
        "amber" -> AmberPending
        "rose" -> com.dilzzxyxit.control.ui.theme.RoseBlocked
        else -> CyanElectric
    }
    val resolvedControlLogo by produceState<String?>(initialValue = null, controlLogoUrl) {
        value = if (controlLogoUrl.isBlank()) null else resolvePreviewMedia(controlLogoUrl)
    }

    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        accentGlow = serverAccent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (!resolvedControlLogo.isNullOrBlank()) {
                        AsyncImage(
                            model = resolvedControlLogo,
                            contentDescription = "Logo Control Panel",
                            contentScale = ContentScale.Crop,
                            placeholder = painterResource(id = R.drawable.ic_control_logo),
                            error = painterResource(id = R.drawable.ic_control_logo),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(EmeraldLive, brandAccent)),
                                    RoundedCornerShape(12.dp)
                                )
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_control_logo),
                            contentDescription = "Logo Control Panel",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(EmeraldLive, brandAccent)),
                                    RoundedCornerShape(12.dp)
                                )
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.ctrl_brand_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.ctrl_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = brandAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                LiquidGlassBadge(
                    borderColor = serverAccent.copy(alpha = 0.6f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onServerStatusClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    if (isCloudSignedIn) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(dotAlpha)
                                .clip(CircleShape)
                                .background(EmeraldLive)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = AmberPending,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isCloudSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = serverAccent,
                        modifier = Modifier.size(0.dp)
                    )
                    Text(
                        text = if (isCloudSignedIn) "SERVER LIVE" else "SERVER OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = serverAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenPreview,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CyanElectric.copy(alpha = 0.16f),
                        contentColor = CyanElectric
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("control_mode_preview_button")
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Preview", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                FilledTonalButton(
                    onClick = onOpenClientApp,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = EmeraldLive.copy(alpha = 0.18f),
                        contentColor = EmeraldLive
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("control_open_client_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Buka App", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SummaryStatItem(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExpandableControlModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    LiquidGlassCard(accentGlow = if (expanded) accent else null) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Tutup" else "Buka",
                    tint = if (expanded) accent else TextSecondary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 16.dp)
                ) {
                    content()
                }
            }
        }
    }
}
