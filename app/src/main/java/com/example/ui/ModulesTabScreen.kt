package com.example.ui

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.ModuleItem
import com.example.data.UserProfile
import com.example.system.DownloadedModuleEntry
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldGranted
import com.example.ui.theme.LiquidGlassBadge
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseBlocked
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletVivid
import java.util.Locale

private val FORMAT_FILTER_CHIPS = listOf("Semua", "ZIP", "CFG", "SCRIPT", "TWEAK", "TXT")

@Composable
fun ModulesTabScreen(
    appConfig: AppConfig,
    modulesState: UiState<List<ModuleItem>>,
    downloadedModules: List<DownloadedModuleEntry>,
    downloadingModuleId: String?,
    userProfile: UserProfile?,
    accentColor: Color,
    onDownloadModule: (ModuleItem) -> Unit,
    onToggleModuleActive: (String, Boolean) -> Unit,
    onRemoveModule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFormat by rememberSaveable { mutableStateOf("Semua") }
    var showInfoDialog by rememberSaveable { mutableStateOf(false) }

    val downloadedById = remember(downloadedModules) {
        downloadedModules.associateBy { it.moduleId }
    }
    val isUserPremium = userProfile?.isPremiumActive() == true

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "modules_header") {
                LiquidGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    accentGlow = accentColor
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accentColor.copy(alpha = 0.16f))
                                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Inventory2,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = appConfig.navModulesLabel.ifBlank { "Modules" },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${downloadedModules.count { it.active }} module aktif saat launch",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldGranted
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showInfoDialog = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("modules_info_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = "Informasi Modules",
                                        tint = accentColor
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        searchExpanded = !searchExpanded
                                        if (!searchExpanded) searchQuery = ""
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("modules_search_button")
                                ) {
                                    Icon(
                                        imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = "Cari Module",
                                        tint = accentColor
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = searchExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.take(80) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = accentColor)
                                },
                                label = { Text("Cari nama, kategori, atau deskripsi module...") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("modules_search_input")
                            )
                        }
                    }
                }
            }

            if (appConfig.modulesInfoBody.isNotBlank()) {
                item(key = "modules_info_banner") {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        accentGlow = VioletVivid.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showInfoDialog = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = VioletVivid,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = appConfig.modulesInfoTitle.ifBlank { "Informasi Modules" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = appConfig.modulesInfoBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Format Filter Chips
            item(key = "modules_format_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FORMAT_FILTER_CHIPS.forEach { fmt ->
                        val selected = selectedFormat.equals(fmt, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFormat = fmt },
                            label = {
                                Text(
                                    text = fmt,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.22f),
                                selectedLabelColor = accentColor
                            ),
                            modifier = Modifier.testTag("modules_format_chip_$fmt")
                        )
                    }
                }
            }

            when (modulesState) {
                is UiState.Loading -> {
                    item(key = "modules_loading") {
                        LiquidGlassCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = accentColor, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Text("Memuat daftar modules dari server...", color = TextSecondary)
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "modules_error") {
                        LiquidGlassCard {
                            Text(
                                text = modulesState.message,
                                color = RoseBlocked,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val filtered = modulesState.data.filter { mod ->
                        val matchesFmt = selectedFormat == "Semua" ||
                            mod.formatTag.equals(selectedFormat, ignoreCase = true)
                        val q = searchQuery.trim()
                        val matchesSearch = q.isBlank() ||
                            mod.title.contains(q, ignoreCase = true) ||
                            mod.description.contains(q, ignoreCase = true) ||
                            mod.category.contains(q, ignoreCase = true) ||
                            mod.formatTag.contains(q, ignoreCase = true) ||
                            mod.infoText.contains(q, ignoreCase = true)
                        matchesFmt && matchesSearch
                    }

                    if (filtered.isEmpty()) {
                        item(key = "modules_empty") {
                            LiquidGlassCard(accentGlow = VioletVivid) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = VioletVivid, modifier = Modifier.size(34.dp))
                                    Text(
                                        text = if (modulesState.data.isEmpty()) "Belum Ada Module" else "Module Tidak Ditemukan",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (modulesState.data.isEmpty()) {
                                            "Tambahkan module dari Control Panel agar muncul di sini."
                                        } else {
                                            "Ubah kata kunci atau filter format untuk melihat module lain."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { mod ->
                            val downloaded = downloadedById[mod.id]
                            val isDownloading = downloadingModuleId == mod.id
                            val lockedByTier = mod.isPremiumTier() && !isUserPremium
                            ClientModuleCard(
                                module = mod,
                                downloadedEntry = downloaded,
                                isDownloading = isDownloading,
                                lockedByTier = lockedByTier,
                                accentColor = accentColor,
                                onDownload = { onDownloadModule(mod) },
                                onToggleActive = { active -> onToggleModuleActive(mod.id, active) },
                                onRemove = { onRemoveModule(mod.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = ObsidianSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = accentColor)
                    Text(
                        text = appConfig.modulesInfoTitle.ifBlank { "Informasi Modules" },
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Text(
                    text = appConfig.modulesInfoBody.ifBlank {
                        "Unduh module sesuai format dan kebutuhan Anda. Module yang aktif akan otomatis diterapkan dengan overlay mini saat Launch App ditekan."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Mengerti", color = accentColor, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ClientModuleCard(
    module: ModuleItem,
    downloadedEntry: DownloadedModuleEntry?,
    isDownloading: Boolean,
    lockedByTier: Boolean,
    accentColor: Color,
    onDownload: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onRemove: () -> Unit
) {
    var showDetailInfo by remember { mutableStateOf(false) }
    val isPrem = module.isPremiumTier()

    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        accentGlow = when {
            downloadedEntry?.active == true -> EmeraldGranted
            isPrem -> AmberPending
            else -> accentColor
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("client_module_card_${module.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accentColor.copy(alpha = 0.22f), VioletVivid.copy(alpha = 0.22f))
                            )
                        )
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = module.title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LiquidGlassBadge(borderColor = accentColor.copy(alpha = 0.55f)) {
                            Text(
                                text = module.formatTag.ifBlank { "ZIP" },
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LiquidGlassBadge(
                            borderColor = (if (isPrem) AmberPending else EmeraldGranted).copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = if (isPrem) "PREMIUM" else "FREE",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPrem) AmberPending else EmeraldGranted,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = module.title.ifBlank { "Module" },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (module.infoText.isNotBlank()) {
                    IconButton(onClick = { showDetailInfo = !showDetailInfo }) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Info Module",
                            tint = VioletVivid
                        )
                    }
                }
            }

            if (module.description.isNotBlank()) {
                Text(
                    text = module.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            AnimatedVisibility(visible = showDetailInfo && module.infoText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated.copy(alpha = 0.65f))
                        .border(1.dp, VioletVivid.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = module.infoText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            // Metadata strip: Size (KB/MB), Upload date, Refresh rate / DPI
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.SdStorage, contentDescription = null, tint = CyanElectric, modifier = Modifier.size(14.dp))
                    Text(
                        text = formatClientByteSize(downloadedEntry?.fileSizeBytes ?: module.fileSizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanElectric,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (module.uploadedDateText.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                        Text(
                            text = module.uploadedDateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Text(
                    text = "${module.refreshRateHz}Hz",
                    style = MaterialTheme.typography.labelSmall,
                    color = VioletVivid,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (downloadedEntry != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurfaceElevated.copy(alpha = 0.6f))
                        .border(
                            1.dp,
                            (if (downloadedEntry.active) EmeraldGranted else Color.White).copy(alpha = 0.25f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (downloadedEntry.active) "Terpasang & Aktif Saat Launch" else "Terunduh (Nonaktif)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (downloadedEntry.active) EmeraldGranted else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = downloadedEntry.active,
                            onCheckedChange = onToggleActive,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = EmeraldGranted
                            )
                        )
                        IconButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus Module",
                                tint = RoseBlocked
                            )
                        }
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = onDownload,
                    enabled = !isDownloading,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (lockedByTier) AmberPending.copy(alpha = 0.18f) else accentColor.copy(alpha = 0.2f),
                        contentColor = if (lockedByTier) AmberPending else accentColor
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("download_module_button_${module.id}")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(color = accentColor, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Mengunduh Module...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = if (lockedByTier) Icons.Rounded.Lock else Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (lockedByTier) "Khusus Akun Premium" else "Download Module",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

internal fun formatClientByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) {
        String.format(Locale.US, "%.2f MB", kb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}
