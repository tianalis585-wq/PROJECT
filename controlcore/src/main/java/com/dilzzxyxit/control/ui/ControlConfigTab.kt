package com.dilzzxyxit.control.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.dilzzxyxit.control.R
import com.dilzzxyxit.control.data.AppConfig
import com.dilzzxyxit.control.data.InstalledAppEntry
import com.dilzzxyxit.control.ui.theme.AmberPending
import com.dilzzxyxit.control.ui.theme.CyanElectric
import com.dilzzxyxit.control.ui.theme.EmeraldLive
import com.dilzzxyxit.control.ui.theme.LiquidGlassActionButton
import com.dilzzxyxit.control.ui.theme.ObsidianSurface
import com.dilzzxyxit.control.ui.theme.ObsidianSurfaceElevated
import com.dilzzxyxit.control.ui.theme.ObsidianVoid
import com.dilzzxyxit.control.ui.theme.RoseBlocked
import com.dilzzxyxit.control.ui.theme.TextPrimary
import com.dilzzxyxit.control.ui.theme.TextSecondary
import com.dilzzxyxit.control.ui.theme.VioletVivid
import com.dilzzxyxit.control.ui.theme.obsidianTextFieldColors
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

private enum class ConfigSubSection(val label: String) {
    BRANDING_UI("Logo & UI"),
    TARGET_BGM("Target & Media"),
    APP_UPDATE("Update APK"),
    NAV_MODULES("Nav & Info")
}

private val AccentThemeChoices = listOf(
    "cyan" to ("Cyan" to CyanElectric),
    "violet" to ("Violet" to VioletVivid),
    "emerald" to ("Emerald" to EmeraldLive),
    "amber" to ("Amber" to AmberPending),
    "rose" to ("Rose" to RoseBlocked)
)

@Composable
fun ConfigSectionContent(
    appConfig: AppConfig,
    installedApps: List<InstalledAppEntry>,
    uploadState: UploadProgressState,
    isSaving: Boolean,
    resolvePreviewMedia: suspend (String) -> String?,
    onRequestInstalledApps: () -> Unit,
    onUploadLogoMedia: (Uri, (String) -> Unit) -> Unit,
    onUploadBgmAudio: (Uri, (String) -> Unit) -> Unit,
    onUploadIntroVideo: (Uri, (String) -> Unit) -> Unit,
    onSaveConfig: (AppConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeSubSection by rememberSaveable { mutableStateOf(ConfigSubSection.BRANDING_UI) }

    // Branding & Logo
    var appTitle by remember(appConfig.appTitle) { mutableStateOf(appConfig.appTitle.ifBlank { "DilzzXy XIT" }) }
    var betaTag by remember(appConfig.betaTag) { mutableStateOf(appConfig.betaTag.ifBlank { "PATCH" }) }
    var appLogoUrl by remember(appConfig.appLogoUrl) { mutableStateOf(appConfig.appLogoUrl) }
    var controlLogoUrl by remember(appConfig.controlLogoUrl) { mutableStateOf(appConfig.controlLogoUrl) }

    // UI Customization
    var accentColorKey by remember(appConfig.accentColorKey) { mutableStateOf(appConfig.accentColorKey.ifBlank { "cyan" }) }
    var featureSectionTitle by remember(appConfig.featureSectionTitle) { mutableStateOf(appConfig.featureSectionTitle.ifBlank { "Menu Fitur" }) }
    var launchButtonText by remember(appConfig.launchButtonText) { mutableStateOf(appConfig.launchButtonText.ifBlank { "Launch App" }) }
    var footerNote by remember(appConfig.footerNote) { mutableStateOf(appConfig.footerNote) }
    var bannerIntervalSec by remember(appConfig.bannerIntervalSec) {
        mutableFloatStateOf(appConfig.bannerIntervalSec.coerceIn(2L, 30L).toFloat())
    }

    // Target & BGM
    var targetPackage by remember(appConfig.targetPackage) { mutableStateOf(appConfig.targetPackage) }
    var targetAppName by remember(appConfig.targetAppName) { mutableStateOf(appConfig.targetAppName) }
    var bgmUrl by remember(appConfig.bgmUrl) { mutableStateOf(appConfig.bgmUrl) }
    var bgmTitle by remember(appConfig.bgmTitle) { mutableStateOf(appConfig.bgmTitle) }
    var bgmEnabled by remember(appConfig.bgmEnabled) { mutableStateOf(appConfig.bgmEnabled) }

    // Cloud Update Gate
    var latestVersionCodeText by remember(appConfig.latestVersionCode) {
        mutableStateOf(appConfig.latestVersionCode.coerceAtLeast(1L).toString())
    }
    var latestVersionName by remember(appConfig.latestVersionName) {
        mutableStateOf(appConfig.latestVersionName.ifBlank { "1.0" })
    }
    var minSupportedVersionCodeText by remember(appConfig.minSupportedVersionCode) {
        mutableStateOf(appConfig.minSupportedVersionCode.coerceAtLeast(1L).toString())
    }
    var forceUpdate by remember(appConfig.forceUpdate) { mutableStateOf(appConfig.forceUpdate) }
    var updateTitle by remember(appConfig.updateTitle) {
        mutableStateOf(appConfig.updateTitle.ifBlank { "Update DilzzXy XIT Tersedia" })
    }
    var updateMessage by remember(appConfig.updateMessage) {
        mutableStateOf(appConfig.updateMessage)
    }
    var updateUrl by remember(appConfig.updateUrl) { mutableStateOf(appConfig.updateUrl) }

    // Floating Liquid Glass Bottom Nav & Modules Info
    var bottomNavEnabled by remember(appConfig.bottomNavEnabled) { mutableStateOf(appConfig.bottomNavEnabled) }
    var navHomeLabel by remember(appConfig.navHomeLabel) { mutableStateOf(appConfig.navHomeLabel.ifBlank { "Home" }) }
    var navModulesLabel by remember(appConfig.navModulesLabel) { mutableStateOf(appConfig.navModulesLabel.ifBlank { "Modules" }) }
    var navHistoryLabel by remember(appConfig.navHistoryLabel) { mutableStateOf(appConfig.navHistoryLabel.ifBlank { "History" }) }
    var navProfileLabel by remember(appConfig.navProfileLabel) { mutableStateOf(appConfig.navProfileLabel.ifBlank { "Profile" }) }
    var showModulesTab by remember(appConfig.showModulesTab) { mutableStateOf(appConfig.showModulesTab) }
    var showHistoryTab by remember(appConfig.showHistoryTab) { mutableStateOf(appConfig.showHistoryTab) }
    var showProfileTab by remember(appConfig.showProfileTab) { mutableStateOf(appConfig.showProfileTab) }
    var modulesInfoTitle by remember(appConfig.modulesInfoTitle) {
        mutableStateOf(appConfig.modulesInfoTitle.ifBlank { "Informasi Modules" })
    }
    var modulesInfoBody by remember(appConfig.modulesInfoBody) {
        mutableStateOf(appConfig.modulesInfoBody)
    }

    // Video Loading Intro
    var introVideoEnabled by remember(appConfig.introVideoEnabled) { mutableStateOf(appConfig.introVideoEnabled) }
    var introVideoUrl by remember(appConfig.introVideoUrl) { mutableStateOf(appConfig.introVideoUrl) }
    var introDurationSec by remember(appConfig.introDurationSec) {
        mutableFloatStateOf(appConfig.introDurationSec.coerceIn(2L, 15L).toFloat())
    }
    var showIntroVideoPreview by remember { mutableStateOf(false) }

    var showAppPickerDialog by remember { mutableStateOf(false) }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var isLoadingAudioPreview by remember { mutableStateOf(false) }
    var previewPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            previewPlayer?.release()
            previewPlayer = null
        }
    }

    val clientLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadLogoMedia(uri) { packUri ->
                appLogoUrl = packUri
            }
        }
    }

    val controlLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadLogoMedia(uri) { packUri ->
                controlLogoUrl = packUri
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadBgmAudio(uri) { packUri ->
                bgmUrl = packUri
                if (bgmTitle.isBlank()) bgmTitle = "Custom BGM"
                bgmEnabled = true
            }
        }
    }

    val introVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadIntroVideo(uri) { packUri ->
                introVideoUrl = packUri
                introVideoEnabled = true
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Minimalist 4-pill scrollable sub-selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianVoid.copy(alpha = 0.6f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ConfigSubSection.entries.forEach { section ->
                val selected = activeSubSection == section
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) CyanElectric.copy(alpha = 0.22f) else Color.Transparent
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) CyanElectric.copy(alpha = 0.55f) else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { activeSubSection = section }
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) CyanElectric else TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        when (activeSubSection) {
            ConfigSubSection.BRANDING_UI -> {
                LogoPickerRowCard(
                    title = "Logo DilzzXy XIT",
                    logoUrl = appLogoUrl,
                    fallbackDrawable = null,
                    resolvePreviewMedia = resolvePreviewMedia,
                    isUploading = uploadState.isUploading,
                    onPickLogo = {
                        clientLogoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onResetLogo = { appLogoUrl = "" },
                    onUrlChange = { appLogoUrl = it.trim().take(600) },
                    testTagPrefix = "control_client_logo"
                )

                LogoPickerRowCard(
                    title = "Logo Control Panel",
                    logoUrl = controlLogoUrl,
                    fallbackDrawable = R.drawable.ic_control_logo,
                    resolvePreviewMedia = resolvePreviewMedia,
                    isUploading = uploadState.isUploading,
                    onPickLogo = {
                        controlLogoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onResetLogo = { controlLogoUrl = "" },
                    onUrlChange = { controlLogoUrl = it.trim().take(600) },
                    testTagPrefix = "control_panel_logo"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = appTitle,
                        onValueChange = { appTitle = it.take(40) },
                        label = { Text("Nama App") },
                        placeholder = { Text("DilzzXy XIT") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(2f)
                            .testTag("control_app_title_input")
                    )
                    OutlinedTextField(
                        value = betaTag,
                        onValueChange = { betaTag = it.take(20) },
                        label = { Text("Badge Mode") },
                        placeholder = { Text("PATCH") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Theme Accent Color Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Brush, contentDescription = null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Warna Aksen Utama",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccentThemeChoices.forEach { (key, pair) ->
                            val (label, color) = pair
                            val selected = accentColorKey.equals(key, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) color.copy(alpha = 0.22f)
                                        else ObsidianSurfaceElevated.copy(alpha = 0.5f)
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) color else Color.White.copy(alpha = 0.12f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { accentColorKey = key }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) color else TextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = featureSectionTitle,
                        onValueChange = { featureSectionTitle = it.take(60) },
                        label = { Text("Judul Menu Fitur") },
                        placeholder = { Text("Menu Fitur") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = launchButtonText,
                        onValueChange = { launchButtonText = it.take(60) },
                        label = { Text("Teks Tombol Launch") },
                        placeholder = { Text("Launch App") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = footerNote,
                    onValueChange = { footerNote = it.take(160) },
                    label = { Text("Catatan / Pengumuman Footer (Opsional)") },
                    placeholder = { Text("Pesan singkat di bawah dashboard DilzzXy XIT") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurfaceElevated.copy(alpha = 0.45f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Interval Transisi Banner 16:9",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${bannerIntervalSec.roundToLong()} Detik",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanElectric,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = bannerIntervalSec,
                        onValueChange = { bannerIntervalSec = it },
                        valueRange = 2f..20f,
                        steps = 17,
                        colors = SliderDefaults.colors(
                            thumbColor = CyanElectric,
                            activeTrackColor = CyanElectric,
                            inactiveTrackColor = ObsidianVoid
                        )
                    )
                }
            }

            ConfigSubSection.TARGET_BGM -> {
                OutlinedTextField(
                    value = targetPackage,
                    onValueChange = { targetPackage = it.trim().take(160) },
                    label = { Text("Package Target Launch App") },
                    placeholder = { Text("com.whatsapp / com.dts.freefireth") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("control_target_package_input")
                )
                OutlinedTextField(
                    value = targetAppName,
                    onValueChange = { targetAppName = it.take(80) },
                    label = { Text("Nama Tampilan Launch App") },
                    placeholder = { Text("WhatsApp / Free Fire") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            onRequestInstalledApps()
                            showAppPickerDialog = true
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CyanElectric.copy(alpha = 0.16f),
                            contentColor = CyanElectric
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Pilih App", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            targetPackage = ""
                            targetAppName = ""
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseBlocked),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Kosongkan", maxLines = 1)
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Suara Latar Belakang (BGM)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Putar audio looping di DilzzXy XIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = bgmEnabled,
                        onCheckedChange = { bgmEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = CyanElectric
                        )
                    )
                }

                if (bgmEnabled || bgmUrl.isNotBlank()) {
                    OutlinedTextField(
                        value = bgmTitle,
                        onValueChange = { bgmTitle = it.take(80) },
                        label = { Text("Judul Lagu / BGM") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bgmUrl,
                        onValueChange = { bgmUrl = it.trim().take(600) },
                        label = { Text("URL Audio / Cloud Pack") },
                        placeholder = { Text("https://... atau Upload Audio") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            enabled = !uploadState.isUploading,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = VioletVivid.copy(alpha = 0.2f),
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Upload Audio", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                if (isPreviewPlaying) {
                                    previewPlayer?.stop()
                                    previewPlayer?.release()
                                    previewPlayer = null
                                    isPreviewPlaying = false
                                } else if (bgmUrl.isNotBlank()) {
                                    scope.launch {
                                        isLoadingAudioPreview = true
                                        val targetUri = resolvePreviewMedia(bgmUrl)
                                        isLoadingAudioPreview = false
                                        if (!targetUri.isNullOrBlank()) {
                                            previewPlayer?.release()
                                            previewPlayer = ExoPlayer.Builder(context).build().apply {
                                                setMediaItem(MediaItem.fromUri(targetUri))
                                                repeatMode = Player.REPEAT_MODE_ONE
                                                prepare()
                                                play()
                                            }
                                            isPreviewPlaying = true
                                        }
                                    }
                                }
                            },
                            enabled = (bgmUrl.isNotBlank() && !isLoadingAudioPreview) || isPreviewPlaying,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = CyanElectric,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = when {
                                    isLoadingAudioPreview -> "Memuat..."
                                    isPreviewPlaying -> "Stop"
                                    else -> "Tes Audio"
                                },
                                color = CyanElectric,
                                maxLines = 1
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Animasi Video Loading Masuk App",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tampil saat masuk DilzzXy XIT lalu perlahan menghilang smooth ke Login",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = introVideoEnabled,
                        onCheckedChange = { introVideoEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = VioletVivid
                        ),
                        modifier = Modifier.testTag("control_intro_video_switch")
                    )
                }

                if (introVideoEnabled || introVideoUrl.isNotBlank()) {
                    OutlinedTextField(
                        value = introVideoUrl,
                        onValueChange = { introVideoUrl = it.trim().take(600) },
                        label = { Text("URL Video Intro / Cloud Pack") },
                        placeholder = { Text("https://... atau Upload Video MP4") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("control_intro_video_url_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                introVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            enabled = !uploadState.isUploading,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = VioletVivid.copy(alpha = 0.22f),
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("control_upload_intro_video_button")
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Upload Video", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showIntroVideoPreview = true },
                            enabled = introVideoUrl.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = CyanElectric,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text("Pratinjau", color = CyanElectric, maxLines = 1)
                        }
                        if (introVideoUrl.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    introVideoUrl = ""
                                    introVideoEnabled = false
                                }
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Video Intro", tint = RoseBlocked)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianSurfaceElevated.copy(alpha = 0.45f))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Durasi Loading Video Intro",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${introDurationSec.roundToLong()} Detik",
                                style = MaterialTheme.typography.labelMedium,
                                color = VioletVivid,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = introDurationSec,
                            onValueChange = { introDurationSec = it },
                            valueRange = 2f..15f,
                            steps = 12,
                            colors = SliderDefaults.colors(
                                thumbColor = VioletVivid,
                                activeTrackColor = VioletVivid,
                                inactiveTrackColor = ObsidianVoid
                            )
                        )
                    }
                }
            }

            ConfigSubSection.APP_UPDATE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wajib Update APK Lama",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "User dengan versi di bawah batas otomatis diminta update",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = forceUpdate,
                        onCheckedChange = { forceUpdate = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = AmberPending
                        ),
                        modifier = Modifier.testTag("control_force_update_switch")
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val currentLatest = latestVersionCodeText.toLongOrNull() ?: 1L
                        val currentMin = minSupportedVersionCodeText.toLongOrNull() ?: 1L
                        val nextCode = (maxOf(currentLatest, currentMin) + 1L).coerceAtMost(999999L)
                        latestVersionCodeText = nextCode.toString()
                        minSupportedVersionCodeText = nextCode.toString()
                        latestVersionName = "$nextCode.0"
                        forceUpdate = true
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AmberPending.copy(alpha = 0.2f),
                        contentColor = AmberPending
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("control_bump_version_button")
                ) {
                    Icon(Icons.Rounded.Upgrade, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Naikkan +1 Versi & Paksa Update APK Lama", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = latestVersionCodeText,
                        onValueChange = { latestVersionCodeText = it.filter(Char::isDigit).take(6) },
                        label = { Text("Versi Terbaru") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = latestVersionName,
                        onValueChange = { latestVersionName = it.take(30) },
                        label = { Text("Nama Versi") },
                        placeholder = { Text("2.0") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minSupportedVersionCodeText,
                        onValueChange = { minSupportedVersionCodeText = it.filter(Char::isDigit).take(6) },
                        label = { Text("Min. Wajib") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = updateTitle,
                    onValueChange = { updateTitle = it.take(100) },
                    label = { Text("Judul Layar Update") },
                    placeholder = { Text("Update DilzzXy XIT Tersedia") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = updateMessage,
                    onValueChange = { updateMessage = it.take(400) },
                    label = { Text("Pesan Detail Update") },
                    placeholder = { Text("Silakan update ke versi terbaru agar fitur & logo sinkron.") },
                    minLines = 2,
                    maxLines = 4,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = updateUrl,
                    onValueChange = { updateUrl = it.trim().take(600) },
                    label = { Text("URL Download APK / Halaman Update (HTTPS)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("control_update_url_input")
                )
            }

            ConfigSubSection.NAV_MODULES -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Floating Bottom Navigation Bar",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tata letak Liquid Glass di dekat gesture bawah layar",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = bottomNavEnabled,
                        onCheckedChange = { bottomNavEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = CyanElectric
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = navHomeLabel,
                        onValueChange = { navHomeLabel = it.take(20) },
                        label = { Text("Tab Utama") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = navModulesLabel,
                        onValueChange = { navModulesLabel = it.take(20) },
                        label = { Text("Tab Modules") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = navHistoryLabel,
                        onValueChange = { navHistoryLabel = it.take(20) },
                        label = { Text("Tab History") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = navProfileLabel,
                        onValueChange = { navProfileLabel = it.take(20) },
                        label = { Text("Tab Profile") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan Tab Modules", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(checked = showModulesTab, onCheckedChange = { showModulesTab = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan Tab History", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(checked = showHistoryTab, onCheckedChange = { showHistoryTab = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan Tab Profile", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(checked = showProfileTab, onCheckedChange = { showProfileTab = it })
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                OutlinedTextField(
                    value = modulesInfoTitle,
                    onValueChange = { modulesInfoTitle = it.take(80) },
                    label = { Text("Judul Informasi Menu Modules") },
                    placeholder = { Text("Informasi Modules") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = modulesInfoBody,
                    onValueChange = { modulesInfoBody = it.take(500) },
                    label = { Text("Teks Informasi Tambahan Modules") },
                    placeholder = { Text("Informasi penting mengenai kegunaan modules & cara kerja...") },
                    minLines = 3,
                    maxLines = 5,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("control_modules_info_body_input")
                )
            }
        }

        if (uploadState.isUploading) {
            LinearProgressIndicator(
                progress = { uploadState.progress },
                color = CyanElectric,
                trackColor = ObsidianSurfaceElevated,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!uploadState.error.isNullOrBlank()) {
            Text(
                text = uploadState.error,
                style = MaterialTheme.typography.labelSmall,
                color = RoseBlocked
            )
        }

        LiquidGlassActionButton(
            onClick = {
                val parsedLatest = latestVersionCodeText.toLongOrNull()?.coerceIn(1L, 999999L) ?: 1L
                val parsedMin = minSupportedVersionCodeText.toLongOrNull()?.coerceIn(1L, 999999L) ?: 1L
                onSaveConfig(
                    appConfig.copy(
                        id = "global",
                        appTitle = appTitle.trim().ifBlank { "DilzzXy XIT" },
                        betaTag = betaTag.trim().ifBlank { "PATCH" },
                        appLogoUrl = appLogoUrl.trim(),
                        controlLogoUrl = controlLogoUrl.trim(),
                        accentColorKey = accentColorKey,
                        featureSectionTitle = featureSectionTitle.trim().ifBlank { "Menu Fitur" },
                        launchButtonText = launchButtonText.trim().ifBlank { "Launch App" },
                        footerNote = footerNote.trim(),
                        bannerIntervalSec = bannerIntervalSec.roundToLong().coerceIn(2L, 60L),
                        targetPackage = targetPackage.trim(),
                        targetAppName = targetAppName.trim(),
                        bgmUrl = bgmUrl.trim(),
                        bgmTitle = bgmTitle.trim(),
                        bgmEnabled = bgmEnabled,
                        latestVersionCode = parsedLatest,
                        latestVersionName = latestVersionName.trim().ifBlank { "$parsedLatest.0" },
                        minSupportedVersionCode = parsedMin,
                        forceUpdate = forceUpdate,
                        updateTitle = updateTitle.trim().ifBlank { "Update DilzzXy XIT Tersedia" },
                        updateMessage = updateMessage.trim(),
                        updateUrl = updateUrl.trim(),
                        bottomNavEnabled = bottomNavEnabled,
                        navHomeLabel = navHomeLabel.trim().ifBlank { "Home" },
                        navModulesLabel = navModulesLabel.trim().ifBlank { "Modules" },
                        navHistoryLabel = navHistoryLabel.trim().ifBlank { "History" },
                        navProfileLabel = navProfileLabel.trim().ifBlank { "Profile" },
                        showModulesTab = showModulesTab,
                        showHistoryTab = showHistoryTab,
                        showProfileTab = showProfileTab,
                        modulesInfoTitle = modulesInfoTitle.trim().ifBlank { "Informasi Modules" },
                        modulesInfoBody = modulesInfoBody.trim(),
                        introVideoEnabled = introVideoEnabled,
                        introVideoUrl = introVideoUrl.trim(),
                        introDurationSec = introDurationSec.roundToLong().coerceIn(2L, 15L)
                    )
                )
            },
            enabled = !isSaving && !uploadState.isUploading,
            modifier = Modifier.testTag("control_save_config_button")
        ) {
            Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = ObsidianVoid)
            Text(
                text = if (isSaving) "Menyinkronkan..." else "Simpan & Sinkronkan ke Server",
                style = MaterialTheme.typography.labelLarge,
                color = ObsidianVoid,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showAppPickerDialog) {
        InstalledAppsPickerDialog(
            apps = installedApps,
            onSelect = { app ->
                targetPackage = app.packageName
                targetAppName = app.appName
                showAppPickerDialog = false
            },
            onDismiss = { showAppPickerDialog = false }
        )
    }

    if (showIntroVideoPreview && introVideoUrl.isNotBlank()) {
        IntroVideoPreviewDialog(
            videoUrl = introVideoUrl,
            resolvePreviewMedia = resolvePreviewMedia,
            onDismiss = { showIntroVideoPreview = false }
        )
    }
}

@Composable
private fun IntroVideoPreviewDialog(
    videoUrl: String,
    resolvePreviewMedia: suspend (String) -> String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resolvedUri by produceState<String?>(initialValue = null, videoUrl) {
        value = resolvePreviewMedia(videoUrl)
    }
    var dialogPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            dialogPlayer?.release()
            dialogPlayer = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = "Pratinjau Video Loading Intro",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 360.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianVoid)
                    .border(1.dp, VioletVivid.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                val target = resolvedUri
                if (target.isNullOrBlank()) {
                    Text(
                        text = "Memuat media video...",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    val player = remember(target) {
                        ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(target))
                            repeatMode = Player.REPEAT_MODE_ONE
                            prepare()
                            play()
                        }.also { dialogPlayer = it }
                    }
                    DisposableEffect(player) {
                        onDispose {
                            player.release()
                            if (dialogPlayer === player) dialogPlayer = null
                        }
                    }
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                this.player = player
                                useController = true
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        },
                        update = { view ->
                            if (view.player !== player) view.player = player
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 360.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = CyanElectric, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun LogoPickerRowCard(
    title: String,
    logoUrl: String,
    fallbackDrawable: Int?,
    resolvePreviewMedia: suspend (String) -> String?,
    isUploading: Boolean,
    onPickLogo: () -> Unit,
    onResetLogo: () -> Unit,
    onUrlChange: (String) -> Unit,
    testTagPrefix: String
) {
    val resolvedLogo by produceState<String?>(initialValue = null, logoUrl) {
        value = if (logoUrl.isBlank()) null else resolvePreviewMedia(logoUrl)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurfaceElevated.copy(alpha = 0.5f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid)
                    .border(1.dp, CyanElectric.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    !resolvedLogo.isNullOrBlank() -> {
                        AsyncImage(
                            model = resolvedLogo,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                    fallbackDrawable != null -> {
                        Image(
                            painter = painterResource(id = fallbackDrawable),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = title,
                            tint = CyanElectric,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (logoUrl.isBlank()) "Default bawaan" else "Kustom Cloud/Lokal aktif",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (logoUrl.isBlank()) TextSecondary else EmeraldLive
                )
            }

            FilledTonalButton(
                onClick = onPickLogo,
                enabled = !isUploading,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CyanElectric.copy(alpha = 0.18f),
                    contentColor = CyanElectric
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("${testTagPrefix}_pick_button")
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Pilih", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }

            if (logoUrl.isNotBlank()) {
                IconButton(onClick = onResetLogo) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Logo", tint = RoseBlocked)
                }
            }
        }

        OutlinedTextField(
            value = logoUrl,
            onValueChange = onUrlChange,
            label = { Text("URL / Pack Logo (Opsional)") },
            placeholder = { Text("https://... atau Pilih gambar") },
            singleLine = true,
            colors = obsidianTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun InstalledAppsPickerDialog(
    apps: List<InstalledAppEntry>,
    onSelect: (InstalledAppEntry) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.appName.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = "Pilih Aplikasi Tujuan",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Cari nama atau package (mis. whatsapp)") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianSurfaceElevated.copy(alpha = 0.6f))
                                .border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(12.dp))
                                .clickable { onSelect(app) }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanElectric,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = CyanElectric)
            }
        }
    )
}
