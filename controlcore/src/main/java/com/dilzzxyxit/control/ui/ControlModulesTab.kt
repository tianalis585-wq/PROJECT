package com.dilzzxyxit.control.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dilzzxyxit.control.data.ModuleItem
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MODULE_FORMAT_OPTIONS = listOf("ZIP", "CFG", "SCRIPT", "TWEAK", "TXT")
private val MODULE_CATEGORY_OPTIONS = listOf("Umum", "Performance", "Visual", "Touch", "Network")

@Composable
fun ModulesSectionContent(
    modules: List<ModuleItem>,
    onAddModuleClick: () -> Unit,
    onEditModuleClick: (ModuleItem) -> Unit,
    onTogglePublished: (ModuleItem, Boolean) -> Unit,
    onDeleteModule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FilledTonalButton(
            onClick = onAddModuleClick,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = VioletVivid.copy(alpha = 0.2f),
                contentColor = TextPrimary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("control_add_module_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("Tambah Module Baru", fontWeight = FontWeight.Bold)
        }

        if (modules.isEmpty()) {
            Text(
                text = "Belum ada module tambahan. Ketuk Tambah Module Baru untuk menyinkronkan ke Menu Modules client.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        } else {
            modules.forEach { mod ->
                val isPrem = mod.isPremiumTier()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurfaceElevated.copy(alpha = 0.55f))
                        .border(
                            1.dp,
                            if (mod.published) VioletVivid.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onEditModuleClick(mod) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VioletVivid.copy(alpha = 0.18f))
                                .border(1.dp, VioletVivid.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = mod.title,
                                tint = VioletVivid,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = mod.title.ifBlank { "Module" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                LiquidGlassBadge(borderColor = CyanElectric.copy(0.45f)) {
                                    Text(
                                        text = mod.formatTag.ifBlank { "ZIP" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanElectric,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LiquidGlassBadge(
                                    borderColor = (if (isPrem) AmberPending else EmeraldLive).copy(0.55f)
                                ) {
                                    Text(
                                        text = if (isPrem) "PREMIUM" else "FREE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPrem) AmberPending else EmeraldLive,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = buildString {
                                    append(mod.category.ifBlank { "Umum" })
                                    append(" • ")
                                    append(formatModuleByteSize(mod.fileSizeBytes))
                                    if (mod.uploadedDateText.isNotBlank()) {
                                        append(" • ${mod.uploadedDateText}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = mod.published,
                            onCheckedChange = { onTogglePublished(mod, it) },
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
                            text = "${mod.refreshRateHz}Hz • ${if (mod.dpiEnabled) "${mod.dpiValue} DPI" else "DPI Std"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Row {
                            IconButton(onClick = { onEditModuleClick(mod) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit Module", tint = CyanElectric, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteModule(mod.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus Module", tint = RoseBlocked, modifier = Modifier.size(18.dp))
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
fun ModuleEditorSheet(
    initial: ModuleItem?,
    defaultOrder: Long,
    defaultTargetPackage: String,
    isCloudSignedIn: Boolean,
    uploadState: UploadProgressState,
    isSaving: Boolean,
    onStageLocalModule: (Uri, (path: String, fileName: String, totalBytes: Long) -> Unit) -> Unit,
    onUploadCloudModule: (Uri, (packUri: String, fileName: String, totalBytes: Long) -> Unit) -> Unit,
    onSave: (ModuleItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayLabel = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
    }

    key(initial?.id ?: "new_module") {
        var title by remember { mutableStateOf(initial?.title ?: "") }
        var description by remember { mutableStateOf(initial?.description ?: "") }
        var infoText by remember { mutableStateOf(initial?.infoText ?: "") }
        var category by remember { mutableStateOf(initial?.category?.ifBlank { "Umum" } ?: "Umum") }
        var formatTag by remember { mutableStateOf(initial?.formatTag?.ifBlank { "ZIP" } ?: "ZIP") }
        var tier by remember { mutableStateOf(initial?.tier?.ifBlank { "free" } ?: "free") }
        var fileSizeBytes by remember { mutableLongStateOf(initial?.fileSizeBytes ?: 262144L) }
        var fileSizeKbInput by remember {
            mutableStateOf(((initial?.fileSizeBytes ?: 262144L) / 1024L).coerceAtLeast(1L).toString())
        }
        var uploadedDateText by remember {
            mutableStateOf(initial?.uploadedDateText?.ifBlank { todayLabel } ?: todayLabel)
        }
        var downloadUrl by remember { mutableStateOf(initial?.downloadUrl ?: "") }
        var zipSourcePath by remember {
            mutableStateOf(initial?.zipSourcePath ?: "/sdcard/Download/DILZZXYXIT/file.zip")
        }
        var copyTargetDir by remember {
            mutableStateOf(initial?.copyTargetDir ?: "/sdcard/Android/data")
        }
        var targetPackage by remember {
            mutableStateOf(initial?.targetPackage?.ifBlank { defaultTargetPackage } ?: defaultTargetPackage)
        }
        var dpiEnabled by remember { mutableStateOf(initial?.dpiEnabled ?: false) }
        var dpiValue by remember { mutableIntStateOf(initial?.dpiValue ?: 440) }
        var refreshRateHz by remember { mutableIntStateOf(initial?.refreshRateHz ?: 120) }
        var animationScale by remember { mutableFloatStateOf(initial?.animationScale ?: 0.5f) }
        var pointerSpeed by remember { mutableIntStateOf(initial?.pointerSpeed ?: 5) }
        var orderText by remember { mutableStateOf((initial?.orderIndex ?: defaultOrder).toString()) }
        var published by remember { mutableStateOf(initial?.published ?: true) }

        val filePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                if (isCloudSignedIn) {
                    onUploadCloudModule(uri) { packUri, fileName, totalBytes ->
                        downloadUrl = packUri
                        if (title.isBlank()) title = fileName.substringBeforeLast('.')
                        val ext = fileName.substringAfterLast('.', "").uppercase()
                        if (ext in MODULE_FORMAT_OPTIONS) formatTag = ext
                        if (totalBytes > 0L) {
                            fileSizeBytes = totalBytes
                            fileSizeKbInput = (totalBytes / 1024L).coerceAtLeast(1L).toString()
                        }
                        uploadedDateText = todayLabel
                    }
                } else {
                    onStageLocalModule(uri) { path, fileName, totalBytes ->
                        zipSourcePath = path
                        downloadUrl = path
                        if (title.isBlank()) title = fileName.substringBeforeLast('.')
                        val ext = fileName.substringAfterLast('.', "").uppercase()
                        if (ext in MODULE_FORMAT_OPTIONS) formatTag = ext
                        if (totalBytes > 0L) {
                            fileSizeBytes = totalBytes
                            fileSizeKbInput = (totalBytes / 1024L).coerceAtLeast(1L).toString()
                        }
                        uploadedDateText = todayLabel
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
                    text = if (initial == null) "Tambah Module Baru" else "Edit Module",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Nama Module") },
                    placeholder = { Text("Mis. Ultra Touch Config v3") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("module_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(250) },
                    label = { Text("Deskripsi Singkat") },
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = infoText,
                    onValueChange = { infoText = it.take(400) },
                    label = { Text("Info Tambahan Module (Opsional)") },
                    minLines = 2,
                    maxLines = 4,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Format Isi Module", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MODULE_FORMAT_OPTIONS.forEach { fmt ->
                        FilterChip(
                            selected = formatTag.equals(fmt, ignoreCase = true),
                            onClick = { formatTag = fmt },
                            label = { Text(fmt) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanElectric.copy(0.22f),
                                selectedLabelColor = CyanElectric
                            )
                        )
                    }
                }

                Text("Kategori & Tier Akses", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MODULE_CATEGORY_OPTIONS.forEach { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = tier.equals("free", ignoreCase = true),
                        onClick = { tier = "free" },
                        label = { Text("Free / Biasa") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldLive.copy(0.22f),
                            selectedLabelColor = EmeraldLive
                        )
                    )
                    FilterChip(
                        selected = tier.equals("premium", ignoreCase = true),
                        onClick = { tier = "premium" },
                        label = { Text("Premium") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberPending.copy(0.22f),
                            selectedLabelColor = AmberPending
                        )
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                FilledTonalButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    enabled = !uploadState.isUploading,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CyanElectric.copy(0.2f),
                        contentColor = CyanElectric
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (isCloudSignedIn) "Pilih & Upload File Module ke Server" else "Pilih File Module Lokal",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (uploadState.isUploading) {
                    LinearProgressIndicator(
                        progress = { uploadState.progress },
                        color = CyanElectric,
                        trackColor = ObsidianSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = downloadUrl,
                    onValueChange = { downloadUrl = it.trim().take(600) },
                    label = { Text("URL / Pack ID Module") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fileSizeKbInput,
                        onValueChange = { raw ->
                            val clean = raw.filter(Char::isDigit).take(7)
                            fileSizeKbInput = clean
                            fileSizeBytes = (clean.toLongOrNull() ?: 0L) * 1024L
                        },
                        label = { Text("Ukuran (KB)") },
                        supportingText = { Text(formatModuleByteSize(fileSizeBytes), color = CyanElectric) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = uploadedDateText,
                        onValueChange = { uploadedDateText = it.take(40) },
                        label = { Text("Tanggal Upload") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.2f)
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                Text("Pengaturan Saat Launch (Overlay Mini)", style = MaterialTheme.typography.labelLarge, color = CyanElectric)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Custom DPI (${dpiValue}dp)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(checked = dpiEnabled, onCheckedChange = { dpiEnabled = it })
                }
                if (dpiEnabled) {
                    Slider(
                        value = dpiValue.toFloat(),
                        onValueChange = { dpiValue = it.toInt() },
                        valueRange = 300f..700f,
                        colors = SliderDefaults.colors(thumbColor = CyanElectric, activeTrackColor = CyanElectric)
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120, 144).forEach { hz ->
                        FilterChip(
                            selected = refreshRateHz == hz,
                            onClick = { refreshRateHz = hz },
                            label = { Text("${hz}Hz") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = orderText,
                        onValueChange = { orderText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Urutan") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tayang Live", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Switch(checked = published, onCheckedChange = { published = it })
                    }
                }

                LiquidGlassActionButton(
                    onClick = {
                        onSave(
                            ModuleItem(
                                id = initial?.id.orEmpty(),
                                title = title.trim().ifBlank { "Module" },
                                description = description.trim(),
                                infoText = infoText.trim(),
                                category = category.trim().ifBlank { "Umum" },
                                formatTag = formatTag.trim().ifBlank { "ZIP" },
                                fileSizeBytes = fileSizeBytes,
                                uploadedDateText = uploadedDateText.trim().ifBlank { todayLabel },
                                downloadUrl = downloadUrl.trim(),
                                zipSourcePath = zipSourcePath.trim(),
                                copyTargetDir = copyTargetDir.trim(),
                                targetPackage = targetPackage.trim(),
                                tier = tier,
                                dpiEnabled = dpiEnabled,
                                dpiValue = dpiValue,
                                refreshRateHz = refreshRateHz,
                                animationScale = animationScale,
                                pointerSpeed = pointerSpeed,
                                orderIndex = orderText.toLongOrNull() ?: 0L,
                                published = published
                            )
                        )
                    },
                    enabled = !isSaving && !uploadState.isUploading && title.isNotBlank()
                ) {
                    Text(
                        text = if (isSaving) "Menyinkronkan..." else "Simpan Module ke Server",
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

internal fun formatModuleByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) {
        String.format(Locale.US, "%.2f MB", kb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}
