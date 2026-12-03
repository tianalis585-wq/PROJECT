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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dilzzxyxit.control.data.BannerItem
import com.dilzzxyxit.control.data.BannerMediaType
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

@Composable
fun BannersSectionContent(
    banners: List<BannerItem>,
    resolvePreviewMedia: suspend (String) -> String?,
    onAddBannerClick: () -> Unit,
    onEditBannerClick: (BannerItem) -> Unit,
    onTogglePublished: (BannerItem, Boolean) -> Unit,
    onDeleteBanner: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledTonalButton(
            onClick = onAddBannerClick,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = CyanElectric.copy(alpha = 0.18f),
                contentColor = CyanElectric
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("control_add_banner_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("Tambah Banner 16:9 (Gambar / Video)", fontWeight = FontWeight.Bold)
        }

        if (banners.isEmpty()) {
            Text(
                text = "Belum ada banner kustom. DilzzXy XIT memakai 3 banner bawaan.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            banners.forEach { banner ->
                val isVideo = banner.resolvedMediaType() == BannerMediaType.VIDEO
                val resolvedThumb by produceState<String?>(
                    initialValue = null,
                    banner.imageUrl
                ) {
                    value = resolvePreviewMedia(banner.imageUrl)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianSurfaceElevated.copy(alpha = 0.55f))
                        .border(
                            1.dp,
                            if (banner.published) CyanElectric.copy(0.32f) else Color.White.copy(0.08f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianVoid)
                    ) {
                        if (!resolvedThumb.isNullOrBlank()) {
                            AsyncImage(
                                model = resolvedThumb,
                                contentDescription = banner.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isVideo) Icons.Rounded.Movie else Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = if (isVideo) VioletVivid else CyanElectric,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        LiquidGlassBadge(
                            borderColor = (if (isVideo) VioletVivid else CyanElectric).copy(0.6f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = if (isVideo) "VIDEO 16:9" else "GAMBAR 16:9",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }

                        LiquidGlassBadge(
                            borderColor = Color.White.copy(0.25f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "#${banner.orderIndex}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanElectric
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = banner.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = (if (isVideo) banner.videoUrl else banner.imageUrl).ifBlank { "-" },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = banner.published,
                                onCheckedChange = { onTogglePublished(banner, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianVoid,
                                    checkedTrackColor = EmeraldLive
                                )
                            )
                            IconButton(onClick = { onEditBannerClick(banner) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit Banner", tint = CyanElectric)
                            }
                            IconButton(onClick = { onDeleteBanner(banner.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus Banner", tint = RoseBlocked)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BannerEditorSheet(
    initial: BannerItem?,
    defaultOrder: Long,
    uploadState: UploadProgressState,
    isSaving: Boolean,
    onUploadMedia: (Uri, (String) -> Unit) -> Unit,
    onSave: (String, String, BannerMediaType, String, Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    key(initial?.id ?: "new_banner") {
        var title by remember { mutableStateOf(initial?.title ?: "") }
        var mediaType by remember { mutableStateOf(initial?.resolvedMediaType() ?: BannerMediaType.IMAGE) }
        var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
        var videoUrl by remember { mutableStateOf(initial?.videoUrl ?: "") }
        var orderText by remember { mutableStateOf((initial?.orderIndex ?: defaultOrder).toString()) }
        var published by remember { mutableStateOf(initial?.published ?: true) }

        val imagePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                onUploadMedia(uri) { packUri ->
                    imageUrl = packUri
                }
            }
        }

        val videoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                onUploadMedia(uri) { packUri ->
                    videoUrl = packUri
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
                    text = if (initial == null) "Tambah Banner 16:9" else "Edit Banner 16:9",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BannerMediaType.entries.forEach { type ->
                        val selected = mediaType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) CyanElectric.copy(alpha = 0.2f)
                                    else ObsidianSurfaceElevated.copy(alpha = 0.6f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) CyanElectric else Color.White.copy(0.14f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { mediaType = type }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) CyanElectric else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Judul Banner") },
                    placeholder = { Text("Obsidian Core Update") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (mediaType == BannerMediaType.VIDEO) {
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it.trim().take(600) },
                        label = { Text("URL Video MP4 / Stream (atau Upload < 5MB)") },
                        placeholder = { Text("https://.../banner.mp4") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FilledTonalButton(
                        onClick = { videoPicker.launch(arrayOf("video/*")) },
                        enabled = !uploadState.isUploading,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = VioletVivid.copy(alpha = 0.2f),
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Pilih File Video dari Perangkat (< 5MB)")
                    }
                }

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it.trim().take(600) },
                    label = {
                        Text(
                            if (mediaType == BannerMediaType.VIDEO) "URL Poster Thumbnail (Opsional)"
                            else "URL Gambar 16:9 (atau Upload Foto)"
                        )
                    },
                    placeholder = { Text("https://.../banner.jpg") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                FilledTonalButton(
                    onClick = { imagePicker.launch(arrayOf("image/*")) },
                    enabled = !uploadState.isUploading,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CyanElectric.copy(alpha = 0.18f),
                        contentColor = CyanElectric
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Pilih Gambar dari Galeri")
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Tayang", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Switch(
                            checked = published,
                            onCheckedChange = { published = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = EmeraldLive
                            )
                        )
                    }
                }

                LiquidGlassActionButton(
                    onClick = {
                        onSave(
                            title,
                            imageUrl,
                            mediaType,
                            videoUrl,
                            orderText.toLongOrNull() ?: 0L,
                            published
                        )
                    },
                    enabled = !isSaving && !uploadState.isUploading &&
                        title.isNotBlank() &&
                        (imageUrl.isNotBlank() || (mediaType == BannerMediaType.VIDEO && videoUrl.isNotBlank()))
                ) {
                    Text(
                        text = if (isSaving) "Menyimpan..." else "Publikasikan Banner ke Server",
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
