package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppConfig
import com.example.data.FeatureTemplateOption
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldGranted
import com.example.ui.theme.LiquidGlassActionButton
import com.example.ui.theme.LiquidGlassBadge
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseBlocked
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletVivid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZipExtractorSheet(
    state: ZipModalUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onCopyToAndroidData: () -> Unit,
    onPickExternalZip: (android.net.Uri) -> Unit
) {
    if (!state.isVisible) return

    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickExternalZip(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianDeep,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderZip,
                        contentDescription = null,
                        tint = CyanElectric,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.zip_sheet_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = state.inspection?.zipDisplayPath ?: "/sdcard/Download/DILZZXYXIT/file.zip",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanElectric
                        )
                    }
                }
                TextButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Pindai Ulang",
                        tint = CyanElectric,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.zip_sheet_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            if (state.isDownloading || state.isInspecting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = CyanElectric,
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = if (state.isDownloading) "Mengunduh paket file.zip..." else "Membaca isi file.zip...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            } else {
                val inspection = state.inspection
                if (inspection == null || !inspection.exists) {
                    LiquidGlassCard(accentGlow = VioletVivid) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "file.zip belum ditemukan",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Letakkan arsip di /sdcard/Download/DILZZXYXIT/file.zip atau pilih file ZIP secara manual dari penyimpanan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else if (inspection.folders.isEmpty()) {
                    LiquidGlassCard {
                        Text(
                            text = "Isi file.zip kosong atau tidak memiliki folder target.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(inspection.folders, key = { it.folderName }) { folder ->
                            val isSelected = folder.folderName in state.selectedFolders
                            LiquidGlassCard(
                                accentGlow = if (isSelected) CyanElectric else null,
                                modifier = Modifier.clickable { onToggleFolder(folder.folderName) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Archive,
                                            contentDescription = null,
                                            tint = if (isSelected) CyanElectric else TextSecondary
                                        )
                                        Column {
                                            Text(
                                                text = folder.folderName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "${folder.fileCount} berkas -> ${state.targetDirDisplay}/${folder.folderName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { onToggleFolder(folder.folderName) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = CyanElectric,
                                            checkmarkColor = ObsidianVoid
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.isCopying) {
                val prog = state.progress
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Menyalin ${prog?.currentFolder ?: "..."} (${prog?.completedCount ?: 0}/${prog?.totalCount ?: 0})",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanElectric
                    )
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = CyanElectric,
                        trackColor = ObsidianVoid
                    )
                }
            }

            if (!state.statusMessage.isNullOrBlank()) {
                LiquidGlassBadge(
                    borderColor = EmeraldGranted.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldGranted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = state.statusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldGranted
                    )
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                LiquidGlassBadge(
                    borderColor = RoseBlocked.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoseBlocked
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        zipPickerLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed"))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(text = stringResource(R.string.btn_pick_zip))
                }
            }

            val canCopy = !state.isCopying &&
                !state.isDownloading &&
                !state.isInspecting &&
                state.selectedFolders.isNotEmpty()

            LiquidGlassActionButton(
                onClick = onCopyToAndroidData,
                enabled = canCopy,
                modifier = Modifier.testTag("copy_zip_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = if (canCopy) ObsidianVoid else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Salin ke ${state.targetDirDisplay}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (canCopy) ObsidianVoid else TextMuted,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyConfigSheet(
    state: ProxyModalUiState,
    onDismiss: () -> Unit,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onSave: () -> Unit
) {
    if (!state.isVisible) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianDeep,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VpnKey,
                    contentDescription = null,
                    tint = CyanElectric
                )
                Text(
                    text = "Konfigurasi Proxy",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            OutlinedTextField(
                value = state.host,
                onValueChange = onHostChange,
                label = { Text("Host / IP Proxy") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.port,
                onValueChange = onPortChange,
                label = { Text("Port") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Aktifkan Profil Proxy",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                Switch(
                    checked = state.enabled,
                    onCheckedChange = onEnabledChange
                )
            }

            LiquidGlassActionButton(
                onClick = onSave,
                enabled = !state.isSaving
            ) {
                Text(
                    text = if (state.isSaving) "Menyimpan..." else "Simpan Proxy",
                    style = MaterialTheme.typography.labelLarge,
                    color = ObsidianVoid,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun LoadingOverlayDialog(state: LoadingOverlayUiState) {
    if (!state.isVisible) return

    Dialog(onDismissRequest = {}) {
        LiquidGlassCard(accentGlow = CyanElectric) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(
                    color = CyanElectric,
                    strokeWidth = 3.dp
                )
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = VioletVivid,
                    trackColor = ObsidianVoid
                )
                Text(
                    text = "${(state.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanElectric
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PackagePipelineOverlayDialog(
    state: PackagePipelineUiState,
    onPickZip: (Uri) -> Unit,
    onSkipToTemplate: () -> Unit,
    onSelectOption: (FeatureTemplateOption) -> Unit,
    onLaunchGame: () -> Unit,
    onSkipClose: () -> Unit
) {
    if (!state.isVisible) return

    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickZip(uri)
        }
    }

    val isBusy = state.stage == PipelineStage.DOWNLOADING ||
        state.stage == PipelineStage.INSPECTING ||
        state.stage == PipelineStage.INSTALLING ||
        state.stage == PipelineStage.APPLYING_OPTION

    Dialog(
        onDismissRequest = { if (!isBusy) onSkipClose() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isBusy,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid.copy(alpha = 0.62f))
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            val accent = when (state.stage) {
                PipelineStage.READY_TO_LAUNCH -> EmeraldGranted
                PipelineStage.ERROR -> RoseBlocked
                PipelineStage.APPLYING_OPTION -> VioletVivid
                else -> CyanElectric
            }

            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                accentGlow = accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("package_pipeline_overlay")
            ) {
                AnimatedContent(
                    targetState = state.stage,
                    transitionSpec = {
                        fadeIn(tween(260, easing = FastOutSlowInEasing))
                            .togetherWith(fadeOut(tween(200)))
                    },
                    label = "pipeline_stage_anim"
                ) { stage ->
                    when (stage) {
                        PipelineStage.DOWNLOADING,
                        PipelineStage.INSPECTING,
                        PipelineStage.INSTALLING,
                        PipelineStage.APPLYING_OPTION -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                KineticPackageCoreVisual(
                                    progress = state.progress,
                                    stage = stage
                                )

                                Text(
                                    text = when (stage) {
                                        PipelineStage.DOWNLOADING -> "Mengunduh Package Files"
                                        PipelineStage.INSPECTING -> "Memeriksa Package dalam ZIP"
                                        PipelineStage.INSTALLING -> "Memasang File ke Android/data"
                                        PipelineStage.APPLYING_OPTION -> "Menyetel Pengaturan"
                                        else -> ""
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = state.statusText.ifBlank { "Memproses paket di latar belakang..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                ) {
                                    PipelineStepChip(
                                        label = "1. Unduh",
                                        active = stage == PipelineStage.DOWNLOADING,
                                        done = stage != PipelineStage.DOWNLOADING
                                    )
                                    PipelineStepChip(
                                        label = "2. Scan & Pasang",
                                        active = stage == PipelineStage.INSPECTING || stage == PipelineStage.INSTALLING,
                                        done = stage == PipelineStage.APPLYING_OPTION
                                    )
                                    PipelineStepChip(
                                        label = "3. Setel",
                                        active = stage == PipelineStage.APPLYING_OPTION,
                                        done = false
                                    )
                                }
                            }
                        }

                        PipelineStage.NEED_ZIP_PICKER -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderZip,
                                    contentDescription = null,
                                    tint = CyanElectric,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "Pilih File Package ZIP",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "File ZIP belum ditemukan secara otomatis. Pilih file ZIP dari penyimpanan untuk dipasang ke Android/data atau lanjut langsung ke pengaturan.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                LiquidGlassActionButton(
                                    onClick = {
                                        zipPickerLauncher.launch(
                                            arrayOf("application/zip", "application/x-zip-compressed")
                                        )
                                    },
                                    enabled = true,
                                    modifier = Modifier.testTag("pipeline_pick_zip_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FileOpen,
                                        contentDescription = null,
                                        tint = ObsidianVoid,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Pilih File ZIP",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ObsidianVoid,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onSkipToTemplate,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("Buka Settings")
                                    }
                                    TextButton(
                                        onClick = onSkipClose,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Batal", color = TextSecondary)
                                    }
                                }
                            }
                        }

                        PipelineStage.TEMPLATE_SELECT -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(CyanElectric.copy(alpha = 0.16f))
                                                .border(1.dp, CyanElectric.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = null,
                                                tint = CyanElectric,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = state.templateTitle,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = state.templateSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }

                                    IconButton(onClick = onSkipClose) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Tutup",
                                            tint = TextSecondary
                                        )
                                    }
                                }

                                if (state.installedPackages.isNotEmpty()) {
                                    LiquidGlassCard(
                                        shape = RoundedCornerShape(16.dp),
                                        accentGlow = EmeraldGranted
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = EmeraldGranted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Terpasang ke Android/data",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = EmeraldGranted,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                state.installedPackages.forEach { pkg ->
                                                    LiquidGlassBadge(borderColor = EmeraldGranted.copy(alpha = 0.45f)) {
                                                        Text(
                                                            text = pkg,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    state.templateOptions.forEachIndexed { idx, option ->
                                        LiquidGlassCard(
                                            shape = RoundedCornerShape(18.dp),
                                            accentGlow = CyanElectric,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSelectOption(option) }
                                                .testTag("template_option_button_$idx")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(11.dp))
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(
                                                                    CyanElectric.copy(alpha = 0.24f),
                                                                    VioletVivid.copy(alpha = 0.22f)
                                                                )
                                                            )
                                                        )
                                                        .border(
                                                            1.dp,
                                                            CyanElectric.copy(alpha = 0.48f),
                                                            RoundedCornerShape(11.dp)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Bolt,
                                                        contentDescription = null,
                                                        tint = CyanElectric,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }

                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = option.label,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (option.description.isNotBlank()) {
                                                        Text(
                                                            text = option.description,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = TextSecondary
                                                        )
                                                    }
                                                }

                                                LiquidGlassBadge(borderColor = CyanElectric.copy(alpha = 0.45f)) {
                                                    Text(
                                                        text = if (option.dpiEnabled) "${option.dpiValue} DPI" else "${option.refreshRateHz}Hz",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = CyanElectric,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PipelineStage.READY_TO_LAUNCH -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldGranted.copy(alpha = 0.16f))
                                        .border(1.5.dp, EmeraldGranted.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Pengaturan Selesai",
                                        tint = EmeraldGranted,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }

                                Text(
                                    text = "Pengaturan Diterapkan",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = state.selectedOption?.let {
                                        "${it.label} siap dijalankan."
                                    } ?: "Konfigurasi siap dijalankan.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )

                                if (state.targetLaunchPackage.isNotBlank()) {
                                    LiquidGlassBadge(borderColor = CyanElectric.copy(alpha = 0.45f)) {
                                        Text(
                                            text = state.targetLaunchPackage,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanElectric,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                LiquidGlassActionButton(
                                    onClick = onLaunchGame,
                                    enabled = state.targetLaunchPackage.isNotBlank(),
                                    modifier = Modifier.testTag("pipeline_launch_game_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RocketLaunch,
                                        contentDescription = null,
                                        tint = if (state.targetLaunchPackage.isNotBlank()) ObsidianVoid else TextMuted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "Launch Game",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (state.targetLaunchPackage.isNotBlank()) ObsidianVoid else TextMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = onSkipClose,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pipeline_skip_button")
                                ) {
                                    Text(
                                        text = "Skip",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        PipelineStage.ERROR -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = RoseBlocked,
                                    modifier = Modifier.size(46.dp)
                                )
                                Text(
                                    text = "Proses Gagal",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.errorMessage ?: "Terjadi kesalahan saat memproses file package.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = onSkipClose,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pipeline_error_close_button")
                                ) {
                                    Text("Tutup", color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineStepChip(
    label: String,
    active: Boolean,
    done: Boolean
) {
    val color = when {
        done -> EmeraldGranted
        active -> CyanElectric
        else -> TextMuted
    }
    LiquidGlassBadge(
        borderColor = color.copy(alpha = if (active || done) 0.55f else 0.25f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = if (active || done) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun KineticPackageCoreVisual(
    progress: Float,
    stage: PipelineStage
) {
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.05f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "kinetic_progress"
    )

    val transition = rememberInfiniteTransition(label = "kinetic_core")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_orbit"
    )
    val innerAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_orbit"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val particleTravel by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_stream"
    )

    val primaryColor = when (stage) {
        PipelineStage.INSTALLING -> EmeraldGranted
        PipelineStage.APPLYING_OPTION -> VioletVivid
        else -> CyanElectric
    }
    val secondaryColor = when (stage) {
        PipelineStage.INSTALLING -> CyanElectric
        PipelineStage.APPLYING_OPTION -> CyanElectric
        else -> VioletVivid
    }

    Box(
        modifier = Modifier.size(164.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            // Pulsing energy aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.24f),
                        secondaryColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // Dual counter-rotating orbital arcs
            val outerStroke = 4.dp.toPx()
            val outerInset = 8.dp.toPx()
            val outerSize = size.minDimension - outerInset * 2
            drawArc(
                brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, Color.Transparent, primaryColor)),
                startAngle = outerAngle,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = androidx.compose.ui.geometry.Size(outerSize, outerSize),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = secondaryColor.copy(alpha = 0.65f),
                startAngle = outerAngle + 180f,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = androidx.compose.ui.geometry.Size(outerSize, outerSize),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )

            val innerInset = 18.dp.toPx()
            val innerSize = size.minDimension - innerInset * 2
            drawArc(
                color = primaryColor.copy(alpha = 0.45f),
                startAngle = innerAngle,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = androidx.compose.ui.geometry.Size(innerSize, innerSize),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Liquid sphere with rising sinusoidal wave
            val sphereRadius = maxR - 25.dp.toPx()
            val spherePath = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        center.x - sphereRadius,
                        center.y - sphereRadius,
                        center.x + sphereRadius,
                        center.y + sphereRadius
                    )
                )
            }
            clipPath(spherePath) {
                drawCircle(
                    color = ObsidianSurfaceElevated.copy(alpha = 0.85f),
                    radius = sphereRadius,
                    center = center
                )

                val fillRatio = smoothProgress.coerceIn(0.08f, 0.96f)
                val waterTopY = center.y + sphereRadius - (sphereRadius * 2f * fillRatio)
                val amp = 6.dp.toPx()

                val wavePath = Path().apply {
                    val left = center.x - sphereRadius
                    val right = center.x + sphereRadius
                    moveTo(left, center.y + sphereRadius + 10f)
                    lineTo(left, waterTopY)
                    var x = left
                    val step = 6f
                    while (x <= right + step) {
                        val norm = (x - left) / (sphereRadius * 2f)
                        val y = waterTopY + sin(norm * 2f * PI.toFloat() + wavePhase) * amp
                        lineTo(x, y)
                        x += step
                    }
                    lineTo(right, center.y + sphereRadius + 10f)
                    close()
                }
                drawPath(
                    path = wavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.72f),
                            secondaryColor.copy(alpha = 0.56f)
                        ),
                        startY = waterTopY - amp,
                        endY = center.y + sphereRadius
                    )
                )
            }

            drawCircle(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.6f), primaryColor.copy(alpha = 0.7f))
                ),
                radius = sphereRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Inward converging stream particles
            for (i in 0 until 8) {
                val pFrac = (particleTravel + i * 0.125f) % 1f
                val angleRad = (i * 45.0 + outerAngle * 0.4) * (PI / 180.0)
                val dist = maxR * (1f - pFrac * 0.42f)
                val px = center.x + (cos(angleRad) * dist).toFloat()
                val py = center.y + (sin(angleRad) * dist).toFloat()
                drawCircle(
                    color = (if (i % 2 == 0) primaryColor else secondaryColor).copy(alpha = (1f - pFrac) * 0.85f),
                    radius = (3.2f * (1f - pFrac * 0.5f)).dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        Text(
            text = "${(smoothProgress * 100).toInt()}%",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MiniModuleLaunchOverlayDialog(
    state: MiniLaunchOverlayState
) {
    if (!state.isVisible) return

    val smoothProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0.05f, 1f),
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "mini_module_progress"
    )
    val spinTransition = rememberInfiniteTransition(label = "mini_module_spin")
    val ringRotation by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_ring_rot"
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                accentGlow = CyanElectric,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp)
                    .widthIn(max = 380.dp)
                    .testTag("mini_module_launch_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 3.5.dp.toPx()
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(CyanElectric, VioletVivid, EmeraldGranted, Color.Transparent)
                                ),
                                startAngle = ringRotation,
                                sweepAngle = 250f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(CyanElectric.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = CyanElectric,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Text(
                        text = "Menyiapkan Modules",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = state.stageLabel.ifBlank { "Memuat File Modules..." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyanElectric,
                        textAlign = TextAlign.Center
                    )

                    LinearProgressIndicator(
                        progress = { smoothProgress },
                        color = CyanElectric,
                        trackColor = ObsidianSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )

                    if (state.activeModuleTitles.isNotEmpty()) {
                        val previewTitles = state.activeModuleTitles.take(4)
                        val extraCount = state.activeModuleTitles.size - previewTitles.size
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            previewTitles.forEach { title ->
                                LiquidGlassBadge(borderColor = CyanElectric.copy(alpha = 0.45f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (extraCount > 0) {
                                LiquidGlassBadge(borderColor = VioletVivid.copy(alpha = 0.5f)) {
                                    Text(
                                        text = "+$extraCount lainnya",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VioletVivid
                                    )
                                }
                            }
                        }
                    }

                    if (state.targetPackage.isNotBlank()) {
                        Text(
                            text = "Target: ${state.targetPackage}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OptionalUpdateInstallerDialog(
    state: UpdateInstallerUiState,
    appConfig: AppConfig,
    onRestartApp: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!state.isVisible || state.stage == UpdateInstallerStage.IDLE) return

    val canDismiss = state.stage == UpdateInstallerStage.RESTART_REQUIRED ||
        state.stage == UpdateInstallerStage.ERROR
    val smoothProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "optional_patch_progress"
    )
    val accent = when (state.stage) {
        UpdateInstallerStage.RESTART_REQUIRED -> EmeraldGranted
        UpdateInstallerStage.ERROR -> RoseBlocked
        else -> AmberPending
    }

    Dialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid.copy(alpha = 0.56f)),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                accentGlow = accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp)
                    .testTag("optional_update_installer_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (state.stage) {
                        UpdateInstallerStage.DOWNLOADING_PATCH,
                        UpdateInstallerStage.INSTALLING_PATCH -> {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(AmberPending.copy(alpha = 0.16f))
                                    .border(1.dp, AmberPending.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = AmberPending,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Text(
                                text = "Memasang Patch v${appConfig.latestVersionName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = state.statusText.ifBlank { "Memproses paket pembaruan..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )

                            LinearProgressIndicator(
                                progress = { smoothProgress },
                                color = AmberPending,
                                trackColor = ObsidianSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )

                            Text(
                                text = "${(smoothProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberPending,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        UpdateInstallerStage.RESTART_REQUIRED -> {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldGranted.copy(alpha = 0.16f))
                                    .border(1.dp, EmeraldGranted.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldGranted,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            Text(
                                text = "Patch Berhasil Dipasang",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = state.statusText.ifBlank {
                                    "Restart aplikasi agar seluruh perubahan patch diterapkan dengan sempurna."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )

                            LiquidGlassActionButton(
                                onClick = onRestartApp,
                                enabled = true,
                                modifier = Modifier.testTag("optional_update_restart_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = ObsidianVoid,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Restart Sekarang",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ObsidianVoid,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("optional_update_later_button")
                            ) {
                                Text("Nanti", color = TextSecondary)
                            }
                        }

                        UpdateInstallerStage.ERROR -> {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(RoseBlocked.copy(alpha = 0.16f))
                                    .border(1.dp, RoseBlocked.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = RoseBlocked,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Text(
                                text = "Gagal Memasang Patch",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = state.errorMessage ?: state.statusText.ifBlank { "Terjadi kendala saat memasang patch." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoseBlocked,
                                textAlign = TextAlign.Center
                            )

                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Tutup", color = TextPrimary)
                            }
                        }

                        UpdateInstallerStage.IDLE -> Unit
                    }
                }
            }
        }
    }
}

