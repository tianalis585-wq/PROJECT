package com.dilzzxyxit.control.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dilzzxyxit.control.data.FeatureItem
import com.dilzzxyxit.control.data.FeatureTemplateCodec
import com.dilzzxyxit.control.data.FeatureTemplateOption
import com.dilzzxyxit.control.data.FeatureType
import com.dilzzxyxit.control.data.ZipFolderSummary
import com.dilzzxyxit.control.ui.theme.AmberPending
import com.dilzzxyxit.control.ui.theme.CyanElectric
import com.dilzzxyxit.control.ui.theme.EmeraldLive
import com.dilzzxyxit.control.ui.theme.LiquidGlassActionButton
import com.dilzzxyxit.control.ui.theme.LiquidGlassBadge
import com.dilzzxyxit.control.ui.theme.ObsidianSurface
import com.dilzzxyxit.control.ui.theme.ObsidianSurfaceElevated
import com.dilzzxyxit.control.ui.theme.ObsidianVoid
import com.dilzzxyxit.control.ui.theme.RoseBlocked
import com.dilzzxyxit.control.ui.theme.TextPrimary
import com.dilzzxyxit.control.ui.theme.TextSecondary
import com.dilzzxyxit.control.ui.theme.VioletVivid
import com.dilzzxyxit.control.ui.theme.obsidianTextFieldColors

private data class IconChoice(
    val key: String,
    val label: String,
    val icon: ImageVector
)

private val FEATURE_ICON_CHOICES = listOf(
    IconChoice("archive", "ZIP", Icons.Rounded.Archive),
    IconChoice("bolt", "Boost", Icons.Rounded.Bolt),
    IconChoice("fps", "FPS", Icons.Rounded.Speed),
    IconChoice("memory", "RAM", Icons.Rounded.Memory),
    IconChoice("dns", "DNS", Icons.Rounded.Dns),
    IconChoice("backup", "Backup", Icons.Rounded.Backup),
    IconChoice("loading", "Loading", Icons.Rounded.HourglassTop),
    IconChoice("proxy", "Proxy", Icons.Rounded.VpnKey),
    IconChoice("clear_cache", "Cache", Icons.Rounded.CleaningServices),
    IconChoice("rocket", "Launch", Icons.Rounded.RocketLaunch),
    IconChoice("display", "DPI", Icons.Rounded.DisplaySettings),
    IconChoice("touch", "Layar", Icons.Rounded.TouchApp),
    IconChoice("layers", "Data", Icons.Rounded.Layers),
    IconChoice("storage", "Storage", Icons.Rounded.SdStorage),
    IconChoice("shield", "Shizuku", Icons.Rounded.Shield),
    IconChoice("security", "Guard", Icons.Rounded.Security),
    IconChoice("wifi", "Ping", Icons.Rounded.Wifi),
    IconChoice("tune", "Tune", Icons.Rounded.Tune),
    IconChoice("gamepad", "Game", Icons.Rounded.Gamepad),
    IconChoice("cloud_download", "Cloud", Icons.Rounded.CloudDownload),
    IconChoice("stars", "Special", Icons.Rounded.AutoAwesome)
)

@Composable
fun FeaturesSectionContent(
    features: List<FeatureItem>,
    onAddFeatureClick: () -> Unit,
    onEditFeatureClick: (FeatureItem) -> Unit,
    onTogglePublished: (FeatureItem, Boolean) -> Unit,
    onDeleteFeature: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (features.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurfaceElevated.copy(alpha = 0.45f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onAddFeatureClick)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Extension,
                    contentDescription = null,
                    tint = CyanElectric,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Belum Ada Fitur",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ketuk + Tambah untuk membuat fitur & pengaturan ke server.",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        } else {
            features.forEach { feature ->
                val icon = resolveFeatureIcon(feature.iconKey, feature.resolvedType())
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianSurfaceElevated.copy(alpha = 0.55f))
                        .border(
                            1.dp,
                            if (feature.published) CyanElectric.copy(alpha = 0.34f)
                            else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { onEditFeatureClick(feature) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(CyanElectric.copy(alpha = 0.15f))
                                .border(1.dp, CyanElectric.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = feature.title,
                                tint = CyanElectric,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = feature.title.ifBlank { feature.resolvedType().label },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val isPrem = feature.isPremiumTier()
                                LiquidGlassBadge(
                                    borderColor = (if (isPrem) AmberPending else EmeraldLive).copy(0.6f)
                                ) {
                                    Text(
                                        text = if (isPrem) "PREMIUM" else "FREE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPrem) AmberPending else EmeraldLive,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (feature.badgeLabel.isNotBlank()) {
                                    LiquidGlassBadge(borderColor = CyanElectric.copy(0.5f)) {
                                        Text(
                                            text = feature.badgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanElectric,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = buildString {
                                    append(feature.resolvedType().label)
                                    append(" • #${feature.orderIndex}")
                                    if (feature.autoLaunchEnabled) append(" • Auto Launch")
                                    if (feature.dpiEnabled) append(" • ${feature.dpiValue}dp")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Switch(
                            checked = feature.published,
                            onCheckedChange = { onTogglePublished(feature, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = EmeraldLive
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (feature.assetZipUrl.isNotBlank()) {
                                "Sumber: ${if (feature.assetZipUrl.startsWith("firestore://")) "Cloud Server" else feature.uploadMethod}"
                            } else {
                                "Tombol: ${feature.actionLabel}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onEditFeatureClick(feature) }) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Setting Fitur",
                                    tint = CyanElectric,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteFeature(feature.id) }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Hapus Fitur",
                                    tint = RoseBlocked,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeatureFullSettingsSheet(
    initial: FeatureItem?,
    initialType: FeatureType,
    defaultOrder: Long,
    defaultTargetPackage: String,
    isCloudSignedIn: Boolean,
    uploadState: UploadProgressState,
    isSaving: Boolean,
    onStageLocalZip: (Uri, (path: String, fileName: String, folders: List<ZipFolderSummary>) -> Unit) -> Unit,
    onUploadCloudZip: (Uri, (String, List<ZipFolderSummary>) -> Unit) -> Unit,
    onSave: (FeatureItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    key(initial?.id ?: "new_${initialType.wireValue}") {
        var featureType by remember { mutableStateOf(initial?.resolvedType() ?: initialType) }
        var titleEditedManually by remember { mutableStateOf(initial != null) }
        var iconKey by remember {
            mutableStateOf(initial?.iconKey ?: defaultIconForType(initialType))
        }
        var title by remember {
            mutableStateOf(initial?.title ?: defaultTitleForType(initialType))
        }
        var subtitle by remember {
            mutableStateOf(initial?.subtitle ?: defaultSubtitleForType(initialType))
        }
        var actionLabel by remember {
            mutableStateOf(initial?.actionLabel?.ifBlank { "Download Package Files" } ?: "Download Package Files")
        }

        // Visual badge, tier, accent, haptic & confirm
        var badgeLabel by remember { mutableStateOf(initial?.badgeLabel ?: "VIP") }
        var featureTier by remember { mutableStateOf(initial?.featureTier?.ifBlank { "free" } ?: "free") }
        var accentColorKey by remember { mutableStateOf(initial?.accentColorKey ?: "cyan") }
        var confirmBeforeRun by remember { mutableStateOf(initial?.confirmBeforeRun ?: false) }
        var hapticFeedback by remember { mutableStateOf(initial?.hapticFeedback ?: true) }

        // Upload method & ZIP copy pipeline
        var uploadMethod by remember {
            mutableStateOf(
                initial?.uploadMethod ?: if (isCloudSignedIn) "cloud_pack" else "local_bridge"
            )
        }
        var assetZipUrl by remember { mutableStateOf(initial?.assetZipUrl ?: "") }
        var zipSourcePath by remember {
            mutableStateOf(initial?.zipSourcePath ?: "/sdcard/Download/DILZZXYXIT/file.zip")
        }
        var copyTargetDir by remember {
            mutableStateOf(initial?.copyTargetDir ?: "/sdcard/Android/data")
        }
        var targetSubfolder by remember { mutableStateOf(initial?.targetSubfolder ?: "") }
        var copyFlowMode by remember { mutableStateOf(initial?.copyFlowMode ?: "auto_all") }
        var overwriteExisting by remember { mutableStateOf(initial?.overwriteExisting ?: true) }
        var useShizukuCopy by remember { mutableStateOf(initial?.useShizukuCopy ?: true) }

        // Auto Launch App setting
        var autoLaunchEnabled by remember { mutableStateOf(initial?.autoLaunchEnabled ?: false) }
        var autoLaunchPackage by remember {
            mutableStateOf(
                initial?.autoLaunchPackage?.ifBlank { defaultTargetPackage } ?: defaultTargetPackage
            )
        }
        var autoLaunchDelayMs by remember {
            mutableIntStateOf((initial?.autoLaunchDelayMs ?: 600L).toInt())
        }

        // Display DPI, Gesture Speed, FPS & Smooth Screen per feature
        var dpiEnabled by remember { mutableStateOf(initial?.dpiEnabled ?: false) }
        var dpiValue by remember { mutableIntStateOf(initial?.dpiValue ?: 411) }
        var animationScale by remember { mutableFloatStateOf(initial?.animationScale ?: 0.5f) }
        var pointerSpeed by remember { mutableIntStateOf(initial?.pointerSpeed ?: 4) }
        var refreshRateHz by remember { mutableIntStateOf(initial?.refreshRateHz ?: 120) }
        var fpsTarget by remember { mutableIntStateOf(initial?.fpsTarget ?: 120) }
        var touchGlidePreset by remember { mutableStateOf(initial?.touchGlidePreset ?: "ultra_smooth") }

        // Proxy / Loading / DNS / Order
        var proxyHost by remember { mutableStateOf(initial?.proxyHost ?: "127.0.0.1") }
        var proxyPort by remember {
            mutableStateOf((initial?.proxyPort?.takeIf { it > 0 } ?: 8080L).toString())
        }
        var loadingDurationMs by remember {
            mutableIntStateOf((initial?.loadingDurationMs ?: 1500L).toInt())
        }
        var dnsHost by remember { mutableStateOf(initial?.dnsHost ?: "dns.google") }
        var orderText by remember { mutableStateOf((initial?.orderIndex ?: defaultOrder).toString()) }
        var published by remember { mutableStateOf(initial?.published ?: true) }
        var detectedZipFolders by remember { mutableStateOf<List<ZipFolderSummary>>(emptyList()) }

        // Settings Template Builder
        var templateTitle by remember {
            mutableStateOf(initial?.templateTitle ?: "Pilih Pengaturan Fitur")
        }
        var templateSubtitle by remember {
            mutableStateOf(
                initial?.templateSubtitle
                    ?: "Pilih salah satu tombol pengaturan sebelum menjalankan game."
            )
        }
        var templateOptions by remember {
            mutableStateOf(
                FeatureTemplateCodec.decode(initial?.templatePresetsJson.orEmpty()).ifEmpty {
                    FeatureTemplateCodec.defaultPresetsForFeature(
                        dpiEnabled = initial?.dpiEnabled ?: false,
                        dpiValue = initial?.dpiValue ?: 411,
                        animationScale = initial?.animationScale ?: 0.5f,
                        pointerSpeed = initial?.pointerSpeed ?: 4,
                        refreshRateHz = initial?.refreshRateHz ?: 120,
                        touchGlidePreset = initial?.touchGlidePreset ?: "ultra_smooth"
                    )
                }
            )
        }
        var newOptionLabel by remember { mutableStateOf("") }
        var newOptionDesc by remember { mutableStateOf("") }
        var newOptionFps by remember { mutableIntStateOf(120) }
        var newOptionDpiEnabled by remember { mutableStateOf(false) }
        var newOptionDpi by remember { mutableIntStateOf(460) }
        var newOptionGlide by remember { mutableStateOf("ultra_smooth") }

        // Accordion collapse state (clean, minimalist)
        var expandZipPipeline by remember {
            mutableStateOf(
                featureType == FeatureType.ASSET_ZIP || featureType == FeatureType.BACKUP_DATA
            )
        }
        var expandAutoLaunch by remember { mutableStateOf(autoLaunchEnabled) }
        var expandTweaks by remember {
            mutableStateOf(
                featureType == FeatureType.SYSTEM_TWEAK || featureType == FeatureType.FPS_LOCK
            )
        }
        var expandTemplate by remember { mutableStateOf(false) }
        var expandTypeSpecific by remember {
            mutableStateOf(
                featureType in setOf(
                    FeatureType.PROXY,
                    FeatureType.DNS_OPTIMIZER,
                    FeatureType.LOADING,
                    FeatureType.FPS_LOCK
                )
            )
        }

        val zipPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                if (uploadMethod == "cloud_pack") {
                    onUploadCloudZip(uri) { packUri, folders ->
                        assetZipUrl = packUri
                        detectedZipFolders = folders
                        if (targetSubfolder.isBlank() && folders.isNotEmpty()) {
                            targetSubfolder = folders.first().folderName
                        }
                    }
                } else {
                    onStageLocalZip(uri) { path, _, folders ->
                        zipSourcePath = path
                        assetZipUrl = path
                        detectedZipFolders = folders
                        if (targetSubfolder.isBlank() && folders.isNotEmpty()) {
                            targetSubfolder = folders.first().folderName
                        }
                    }
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initial == null) "Tambah Fitur Baru" else "Setting Fitur",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                if (!isCloudSignedIn) {
                    Text(
                        text = "Server belum terhubung — hubungkan akun Google Admin di header agar tersinkron ke semua perangkat.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberPending,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AmberPending.copy(alpha = 0.12f))
                            .border(1.dp, AmberPending.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    )
                }

                // Core Identity: Type, Icon strip, Text, Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeatureType.entries.forEach { type ->
                        FilterChip(
                            selected = featureType == type,
                            onClick = {
                                featureType = type
                                if (!titleEditedManually) {
                                    title = defaultTitleForType(type)
                                    subtitle = defaultSubtitleForType(type)
                                    iconKey = defaultIconForType(type)
                                }
                                expandZipPipeline = type == FeatureType.ASSET_ZIP || type == FeatureType.BACKUP_DATA
                                expandTweaks = type == FeatureType.SYSTEM_TWEAK || type == FeatureType.FPS_LOCK
                                expandTypeSpecific = type in setOf(
                                    FeatureType.PROXY,
                                    FeatureType.DNS_OPTIMIZER,
                                    FeatureType.LOADING,
                                    FeatureType.FPS_LOCK
                                )
                            },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanElectric.copy(0.22f),
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                }

                // Compact Horizontal Icon Picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FEATURE_ICON_CHOICES.forEach { opt ->
                        val selected = iconKey == opt.key
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) CyanElectric.copy(0.22f)
                                    else ObsidianSurfaceElevated.copy(0.55f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) CyanElectric else Color.White.copy(0.1f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { iconKey = opt.key }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                opt.icon,
                                contentDescription = opt.label,
                                tint = if (selected) CyanElectric else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                opt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) CyanElectric else TextSecondary
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        titleEditedManually = true
                        title = it.take(80)
                    },
                    label = { Text("Nama Fitur") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it.take(250) },
                    label = { Text("Deskripsi Singkat") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = actionLabel,
                        onValueChange = { actionLabel = it.take(60) },
                        label = { Text("Teks Tombol") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.7f)
                    )
                    OutlinedTextField(
                        value = badgeLabel,
                        onValueChange = { badgeLabel = it.take(20) },
                        label = { Text("Badge") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Jenis Akses:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    FilterChip(
                        selected = featureTier.equals("free", ignoreCase = true),
                        onClick = { featureTier = "free" },
                        label = { Text("Free / Biasa") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldLive.copy(alpha = 0.22f),
                            selectedLabelColor = EmeraldLive
                        )
                    )
                    FilterChip(
                        selected = featureTier.equals("premium", ignoreCase = true),
                        onClick = { featureTier = "premium" },
                        label = { Text("Premium") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberPending.copy(alpha = 0.22f),
                            selectedLabelColor = AmberPending
                        )
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "cyan" to "Cyan",
                        "violet" to "Violet",
                        "emerald" to "Emerald",
                        "amber" to "Amber",
                        "rose" to "Rose"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = accentColorKey == key,
                            onClick = { accentColorKey = key },
                            label = { Text(label) }
                        )
                    }
                }

                // 1. Auto Launch Accordion
                SheetAccordionSection(
                    title = "Otomatis Launch App",
                    summary = if (autoLaunchEnabled) {
                        "Aktif (${autoLaunchPackage.ifBlank { "Global" }})"
                    } else "Manual",
                    accent = EmeraldLive,
                    expanded = expandAutoLaunch,
                    onToggle = { expandAutoLaunch = !expandAutoLaunch }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Otomatis Buka Aplikasi", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = autoLaunchEnabled,
                            onCheckedChange = { autoLaunchEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = EmeraldLive)
                        )
                    }
                    if (autoLaunchEnabled) {
                        OutlinedTextField(
                            value = autoLaunchPackage,
                            onValueChange = { autoLaunchPackage = it.trim().take(160) },
                            label = { Text("Package Tujuan (Kosong = Global)") },
                            placeholder = { Text("com.whatsapp / com.dts.freefireth") },
                            singleLine = true,
                            colors = obsidianTextFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Delay Buka App: ${autoLaunchDelayMs} ms", style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                        Slider(
                            value = autoLaunchDelayMs.toFloat(),
                            onValueChange = { autoLaunchDelayMs = it.toInt() },
                            valueRange = 0f..3000f,
                            colors = SliderDefaults.colors(thumbColor = EmeraldLive, activeTrackColor = EmeraldLive)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Dialog Konfirmasi Sebelum Jalankan", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = confirmBeforeRun, onCheckedChange = { confirmBeforeRun = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Getar Haptic Saat Ketuk", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = hapticFeedback, onCheckedChange = { hapticFeedback = it })
                    }
                }

                // 2. ZIP Upload & Copy Pipeline Accordion
                SheetAccordionSection(
                    title = "File ZIP & Alur Penyalinan",
                    summary = "${uploadMethod} -> ${copyTargetDir.removePrefix("/sdcard/")}",
                    accent = CyanElectric,
                    expanded = expandZipPipeline,
                    onToggle = { expandZipPipeline = !expandZipPipeline }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "cloud_pack" to "Cloud Server (<5MB)",
                            "https_url" to "Link HTTPS",
                            "local_bridge" to "Lokal Bridge"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = uploadMethod == key,
                                onClick = { uploadMethod = key },
                                label = { Text(label) }
                            )
                        }
                    }

                    if (uploadMethod != "https_url") {
                        FilledTonalButton(
                            onClick = {
                                zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                            },
                            enabled = !uploadState.isUploading,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CyanElectric.copy(0.22f),
                                contentColor = CyanElectric
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = if (uploadMethod == "cloud_pack") "Pilih & Upload ZIP ke Server" else "Pilih File ZIP Lokal",
                                fontWeight = FontWeight.Bold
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

                    if (detectedZipFolders.isNotEmpty()) {
                        Text("Folder di dalam ZIP:", style = MaterialTheme.typography.labelSmall, color = EmeraldLive)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            detectedZipFolders.forEach { folder ->
                                FilterChip(
                                    selected = targetSubfolder == folder.folderName,
                                    onClick = { targetSubfolder = folder.folderName },
                                    label = { Text("${folder.folderName} (${folder.fileCount})") }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = if (uploadMethod == "local_bridge") zipSourcePath else assetZipUrl,
                        onValueChange = {
                            if (uploadMethod == "local_bridge") zipSourcePath = it.take(250)
                            else assetZipUrl = it.trim().take(600)
                        },
                        label = {
                            Text(if (uploadMethod == "local_bridge") "Path ZIP Sumber" else "URL / Server Pack ID ZIP")
                        },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Folder Tujuan & Alur Salin", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("/sdcard/Android/data", "/sdcard/Android/obb", "/sdcard/Download/DILZZXYXIT").forEach { dir ->
                            FilterChip(
                                selected = copyTargetDir == dir,
                                onClick = { copyTargetDir = dir },
                                label = { Text(dir.removePrefix("/sdcard/")) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = targetSubfolder,
                        onValueChange = { targetSubfolder = it.trim().take(160) },
                        label = { Text("Subfolder Package Target (Contoh: com.dts.freefireth)") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "auto_all" to "Salin Otomatis Semua",
                            "target_subfolder" to "Folder Spesifik",
                            "manual_select" to "Pilih Manual"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = copyFlowMode == mode,
                                onClick = { copyFlowMode = mode },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Timpa File Lama", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = overwriteExisting, onCheckedChange = { overwriteExisting = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Prioritas Shizuku (Android 12+)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = useShizukuCopy, onCheckedChange = { useShizukuCopy = it })
                    }
                }

                // 3. DPI, Gestur, FPS & Licin Layar Accordion
                SheetAccordionSection(
                    title = "DPI, Kecepatan Gestur & Licin Layar",
                    summary = "${if (dpiEnabled) "${dpiValue}dp" else "Std DPI"} • ${refreshRateHz}Hz • Anim ${animationScale}x",
                    accent = VioletVivid,
                    expanded = expandTweaks,
                    onToggle = { expandTweaks = !expandTweaks }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Custom DPI (${dpiValue}dp)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = dpiEnabled, onCheckedChange = { dpiEnabled = it })
                    }
                    if (dpiEnabled) {
                        Slider(
                            value = dpiValue.toFloat(),
                            onValueChange = { dpiValue = it.toInt() },
                            valueRange = 280f..720f,
                            colors = SliderDefaults.colors(thumbColor = CyanElectric, activeTrackColor = CyanElectric)
                        )
                    }

                    Text("Kecepatan Gestur / Animasi: ${animationScale}x", style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0f, 0.25f, 0.5f, 1.0f).forEach { scale ->
                            FilterChip(
                                selected = kotlin.math.abs(animationScale - scale) < 0.05f,
                                onClick = { animationScale = scale },
                                label = { Text("${scale}x") }
                            )
                        }
                    }

                    Text(
                        text = "Licin Layar (Pointer): ${if (pointerSpeed >= 0) "+$pointerSpeed" else pointerSpeed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldLive
                    )
                    Slider(
                        value = pointerSpeed.toFloat(),
                        onValueChange = { pointerSpeed = it.toInt() },
                        valueRange = -7f..7f,
                        steps = 13,
                        colors = SliderDefaults.colors(thumbColor = EmeraldLive, activeTrackColor = EmeraldLive)
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(60, 90, 120, 144).forEach { hz ->
                            FilterChip(
                                selected = refreshRateHz == hz,
                                onClick = {
                                    refreshRateHz = hz
                                    fpsTarget = hz
                                },
                                label = { Text("${hz}Hz") }
                            )
                        }
                        listOf("standard" to "Std", "high_glide" to "High Glide", "ultra_smooth" to "Ultra Licin").forEach { (k, lbl) ->
                            FilterChip(
                                selected = touchGlidePreset == k,
                                onClick = { touchGlidePreset = k },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }

                // 4. Optional Type-Specific Parameters
                if (featureType in setOf(
                        FeatureType.PROXY,
                        FeatureType.DNS_OPTIMIZER,
                        FeatureType.LOADING,
                        FeatureType.FPS_LOCK
                    )
                ) {
                    SheetAccordionSection(
                        title = "Pengaturan Khusus ${featureType.label}",
                        summary = when (featureType) {
                            FeatureType.PROXY -> "$proxyHost:$proxyPort"
                            FeatureType.DNS_OPTIMIZER -> dnsHost
                            FeatureType.LOADING -> "${loadingDurationMs}ms"
                            FeatureType.FPS_LOCK -> "${fpsTarget} FPS"
                            else -> ""
                        },
                        accent = CyanElectric,
                        expanded = expandTypeSpecific,
                        onToggle = { expandTypeSpecific = !expandTypeSpecific }
                    ) {
                        when (featureType) {
                            FeatureType.PROXY -> {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = proxyHost,
                                        onValueChange = { proxyHost = it.trim().take(200) },
                                        label = { Text("Proxy Host") },
                                        singleLine = true,
                                        colors = obsidianTextFieldColors(),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(2f)
                                    )
                                    OutlinedTextField(
                                        value = proxyPort,
                                        onValueChange = { proxyPort = it.filter { c -> c.isDigit() }.take(5) },
                                        label = { Text("Port") },
                                        singleLine = true,
                                        colors = obsidianTextFieldColors(),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            FeatureType.DNS_OPTIMIZER -> {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "dns.google" to "Google DNS",
                                        "1dot1dot1dot1.cloudflare-dns.com" to "Cloudflare 1.1.1.1",
                                        "dns.adguard-dns.com" to "AdGuard DNS",
                                        "off" to "Matikan"
                                    ).forEach { (host, label) ->
                                        FilterChip(
                                            selected = dnsHost == host,
                                            onClick = { dnsHost = host },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = dnsHost,
                                    onValueChange = { dnsHost = it.trim().take(120) },
                                    label = { Text("Host Private DNS") },
                                    singleLine = true,
                                    colors = obsidianTextFieldColors(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            FeatureType.LOADING -> {
                                Text("Durasi Overlay: $loadingDurationMs ms", style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                                Slider(
                                    value = loadingDurationMs.toFloat(),
                                    onValueChange = { loadingDurationMs = it.toInt() },
                                    valueRange = 500f..6000f,
                                    colors = SliderDefaults.colors(thumbColor = VioletVivid, activeTrackColor = VioletVivid)
                                )
                            }

                            FeatureType.FPS_LOCK -> {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(60 to "60 FPS", 90 to "90 FPS", 120 to "120 FPS", 144 to "144 FPS").forEach { (fps, lbl) ->
                                        FilterChip(
                                            selected = fpsTarget == fps,
                                            onClick = {
                                                fpsTarget = fps
                                                refreshRateHz = fps
                                            },
                                            label = { Text(lbl) }
                                        )
                                    }
                                }
                            }

                            else -> Unit
                        }
                    }
                }

                // 5. Settings Template Builder Accordion
                SheetAccordionSection(
                    title = "GUI Settings Template (${templateOptions.size} Pilihan)",
                    summary = templateTitle,
                    accent = EmeraldLive,
                    expanded = expandTemplate,
                    onToggle = { expandTemplate = !expandTemplate }
                ) {
                    OutlinedTextField(
                        value = templateTitle,
                        onValueChange = { templateTitle = it.take(80) },
                        label = { Text("Judul Template Settings") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = templateSubtitle,
                        onValueChange = { templateSubtitle = it.take(180) },
                        label = { Text("Keterangan Template") },
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    templateOptions.forEachIndexed { idx, opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianSurface.copy(alpha = 0.7f))
                                .border(1.dp, CyanElectric.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(opt.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                val spec = buildString {
                                    append("${opt.refreshRateHz}Hz • ${opt.touchGlidePreset}")
                                    if (opt.dpiEnabled) append(" • ${opt.dpiValue} DPI")
                                }
                                Text(
                                    text = if (opt.description.isNotBlank()) "${opt.description} ($spec)" else spec,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    templateOptions = templateOptions.filterIndexed { i, _ -> i != idx }
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus Pilihan", tint = RoseBlocked)
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    OutlinedTextField(
                        value = newOptionLabel,
                        onValueChange = { newOptionLabel = it.take(50) },
                        label = { Text("Tombol Pilihan Baru (Mis. Sensi 120Hz)") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newOptionDesc,
                        onValueChange = { newOptionDesc = it.take(120) },
                        label = { Text("Deskripsi Singkat (Opsional)") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(60, 90, 120).forEach { hz ->
                            FilterChip(
                                selected = newOptionFps == hz,
                                onClick = { newOptionFps = hz },
                                label = { Text("${hz}Hz") }
                            )
                        }
                        FilterChip(
                            selected = newOptionDpiEnabled,
                            onClick = { newOptionDpiEnabled = !newOptionDpiEnabled },
                            label = { Text(if (newOptionDpiEnabled) "DPI $newOptionDpi" else "Custom DPI") }
                        )
                        listOf("ultra_smooth" to "Ultra Licin", "high_glide" to "High Glide", "standard" to "Standar").forEach { (k, lbl) ->
                            FilterChip(
                                selected = newOptionGlide == k,
                                onClick = { newOptionGlide = k },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    if (newOptionDpiEnabled) {
                        Slider(
                            value = newOptionDpi.toFloat(),
                            onValueChange = { newOptionDpi = it.toInt() },
                            valueRange = 320f..680f,
                            colors = SliderDefaults.colors(thumbColor = CyanElectric, activeTrackColor = CyanElectric)
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (newOptionLabel.isNotBlank()) {
                                templateOptions = templateOptions + FeatureTemplateOption(
                                    id = "opt_${System.currentTimeMillis()}",
                                    label = newOptionLabel.trim(),
                                    description = newOptionDesc.trim(),
                                    dpiEnabled = newOptionDpiEnabled,
                                    dpiValue = newOptionDpi,
                                    animationScale = if (newOptionGlide == "ultra_smooth") 0.25f else 0.5f,
                                    pointerSpeed = if (newOptionGlide == "ultra_smooth") 6 else 4,
                                    refreshRateHz = newOptionFps,
                                    touchGlidePreset = newOptionGlide
                                )
                                newOptionLabel = ""
                                newOptionDesc = ""
                            }
                        },
                        enabled = newOptionLabel.isNotBlank(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = EmeraldLive.copy(0.2f),
                            contentColor = EmeraldLive
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Tambah Tombol Template", fontWeight = FontWeight.Bold)
                    }
                }

                // Order & Published
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = orderText,
                        onValueChange = { orderText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Urutan") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tayang Live", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Switch(
                            checked = published,
                            onCheckedChange = { published = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = EmeraldLive)
                        )
                    }
                }

                LiquidGlassActionButton(
                    onClick = {
                        onSave(
                            FeatureItem(
                                id = initial?.id.orEmpty(),
                                title = title.ifBlank { featureType.label },
                                subtitle = subtitle,
                                iconKey = iconKey,
                                featureType = featureType.wireValue,
                                actionLabel = actionLabel.ifBlank { "Download Package Files" },
                                assetZipUrl = assetZipUrl,
                                targetSubfolder = targetSubfolder,
                                proxyHost = proxyHost,
                                proxyPort = proxyPort.toLongOrNull() ?: 0L,
                                orderIndex = orderText.toLongOrNull() ?: 0L,
                                published = published,
                                uploadMethod = uploadMethod,
                                zipSourcePath = zipSourcePath,
                                copyTargetDir = copyTargetDir,
                                copyFlowMode = copyFlowMode,
                                overwriteExisting = overwriteExisting,
                                useShizukuCopy = useShizukuCopy,
                                autoLaunchEnabled = autoLaunchEnabled,
                                autoLaunchPackage = autoLaunchPackage,
                                autoLaunchDelayMs = autoLaunchDelayMs.toLong(),
                                dpiEnabled = dpiEnabled,
                                dpiValue = dpiValue,
                                animationScale = animationScale,
                                pointerSpeed = pointerSpeed,
                                refreshRateHz = refreshRateHz,
                                touchGlidePreset = touchGlidePreset,
                                loadingDurationMs = loadingDurationMs.toLong(),
                                fpsTarget = fpsTarget,
                                dnsHost = dnsHost,
                                badgeLabel = badgeLabel,
                                accentColorKey = accentColorKey,
                                confirmBeforeRun = confirmBeforeRun,
                                hapticFeedback = hapticFeedback,
                                templateTitle = templateTitle.trim(),
                                templateSubtitle = templateSubtitle.trim(),
                                templatePresetsJson = FeatureTemplateCodec.encode(templateOptions),
                                featureTier = featureTier
                            )
                        )
                    },
                    enabled = !isSaving && !uploadState.isUploading && title.isNotBlank()
                ) {
                    Text(
                        text = if (isSaving) "Menyinkronkan..." else "Simpan & Sinkronkan Real-Time",
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsidianVoid,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun SheetAccordionSection(
    title: String,
    summary: String,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceElevated.copy(alpha = 0.6f))
            .border(
                1.dp,
                if (expanded) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                if (!expanded && summary.isNotBlank()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Tutup bagian" else "Buka bagian",
                tint = TextSecondary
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
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }
        }
    }
}

private fun defaultIconForType(type: FeatureType): String = when (type) {
    FeatureType.ASSET_ZIP -> "archive"
    FeatureType.SYSTEM_TWEAK -> "display"
    FeatureType.FPS_LOCK -> "fps"
    FeatureType.RAM_BOOST -> "memory"
    FeatureType.DNS_OPTIMIZER -> "dns"
    FeatureType.BACKUP_DATA -> "backup"
    FeatureType.LOADING -> "loading"
    FeatureType.PROXY -> "proxy"
    FeatureType.CLEAR_CACHE -> "clear_cache"
    FeatureType.CUSTOM -> "bolt"
}

private fun defaultTitleForType(type: FeatureType): String = when (type) {
    FeatureType.ASSET_ZIP -> "Inject Assets Pack"
    FeatureType.SYSTEM_TWEAK -> "DPI & Smooth Screen"
    FeatureType.FPS_LOCK -> "FPS Stabilizer 120Hz"
    FeatureType.RAM_BOOST -> "RAM & Process Booster"
    FeatureType.DNS_OPTIMIZER -> "DNS & Ping Optimizer"
    FeatureType.BACKUP_DATA -> "Backup Folder Data"
    FeatureType.LOADING -> "Loading Overlay"
    FeatureType.PROXY -> "Private Proxy Bridge"
    FeatureType.CLEAR_CACHE -> "Cache Cleaner"
    FeatureType.CUSTOM -> "Custom Modul"
}

private fun defaultSubtitleForType(type: FeatureType): String = when (type) {
    FeatureType.ASSET_ZIP -> "Unduh & pasang folder package ke /sdcard/Android/data."
    FeatureType.SYSTEM_TWEAK -> "Atur DPI layar, kecepatan gestur, dan respons sentuhan."
    FeatureType.FPS_LOCK -> "Kunci refresh rate 120/60 FPS stabil."
    FeatureType.RAM_BOOST -> "Bebaskan RAM & proses latar belakang via Shizuku."
    FeatureType.DNS_OPTIMIZER -> "Atur Private DNS latensi rendah."
    FeatureType.BACKUP_DATA -> "Cadangkan folder Android/data ke Download/DILZZXYXIT."
    FeatureType.LOADING -> "Jalankan overlay loading sebelum buka target app."
    FeatureType.PROXY -> "Atur rute proxy & port panel."
    FeatureType.CLEAR_CACHE -> "Bersihkan cache lokal dan cache Shizuku."
    FeatureType.CUSTOM -> ""
}

fun resolveFeatureIcon(iconKey: String, type: FeatureType): ImageVector {
    return FEATURE_ICON_CHOICES.firstOrNull { it.key.equals(iconKey, ignoreCase = true) }?.icon
        ?: when (type) {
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
