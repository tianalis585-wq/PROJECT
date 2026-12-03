package com.example.ui

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ProfileCardCodec
import com.example.data.ProfileCardItem
import com.example.data.UserProfile
import com.example.system.AssetPackDownloader
import com.example.system.ShizukuBridge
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletVivid
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileTabScreen(
    userProfile: UserProfile?,
    isSavingProfile: Boolean,
    accentColor: Color,
    onSaveProfile: (displayName: String, bio: String, avatarUrl: String, customCardsJson: String, onDone: () -> Unit) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val firebaseUser = remember { Firebase.auth.currentUser }
    val displayName = userProfile?.displayName?.ifBlank { null }
        ?: firebaseUser?.displayName?.ifBlank { null }
        ?: "Member DilzzXy XIT"
    val email = userProfile?.email?.ifBlank { null } ?: firebaseUser?.email.orEmpty()
    val isPremium = userProfile?.isPremiumActive() == true
    val cards = remember(userProfile?.customCardsJson) {
        ProfileCardCodec.decode(userProfile?.customCardsJson.orEmpty())
    }
    val shizukuStatus = remember { ShizukuBridge.getStatus(context) }

    val avatarUri by produceState<Any?>(
        initialValue = userProfile?.avatarUrl?.takeIf { it.isNotBlank() },
        userProfile?.avatarUrl
    ) {
        val raw = userProfile?.avatarUrl.orEmpty()
        value = when {
            raw.isBlank() -> null
            raw.startsWith("/") -> File(raw).takeIf { it.exists() }
            else -> AssetPackDownloader.resolveMediaUri(context, raw)
        }
    }

    var showEditSheet by remember { mutableStateOf(false) }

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
            item(key = "profile_hero_card") {
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    accentGlow = if (isPremium) AmberPending else accentColor
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(accentColor.copy(alpha = 0.25f), VioletVivid.copy(alpha = 0.25f))
                                    )
                                )
                                .border(
                                    2.dp,
                                    if (isPremium) AmberPending else accentColor,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarUri != null) {
                                AsyncImage(
                                    model = avatarUri,
                                    contentDescription = displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(86.dp)
                                )
                            } else {
                                Text(
                                    text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "D",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = accentColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (email.isNotBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        // Premium vs Free Badge & Expiry
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassBadge(
                                borderColor = (if (isPremium) AmberPending else EmeraldGranted).copy(alpha = 0.7f)
                            ) {
                                Icon(
                                    imageVector = if (isPremium) Icons.Rounded.WorkspacePremium else Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = if (isPremium) AmberPending else EmeraldGranted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isPremium) "AKUN PREMIUM" else "AKUN FREE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPremium) AmberPending else EmeraldGranted,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (isPremium && userProfile != null) {
                                val expLabel = if (userProfile.premiumExpiresAtMs == 0L) {
                                    "Lifetime"
                                } else {
                                    "Exp ${SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date(userProfile.premiumExpiresAtMs))}"
                                }
                                LiquidGlassBadge(borderColor = CyanElectric.copy(alpha = 0.55f)) {
                                    Text(expLabel, style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                                }
                            }
                        }

                        if (!userProfile?.bio.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ObsidianSurfaceElevated.copy(alpha = 0.6f))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = userProfile?.bio.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { showEditSheet = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = accentColor.copy(alpha = 0.18f),
                                contentColor = accentColor
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Edit Profile, Bio & Card", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (cards.isNotEmpty()) {
                item(key = "profile_custom_cards") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Kartu Profile",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        cards.forEach { card ->
                            val cardColor = when (card.accentColorKey.lowercase()) {
                                "violet" -> VioletVivid
                                "emerald" -> EmeraldGranted
                                "amber" -> AmberPending
                                else -> CyanElectric
                            }
                            LiquidGlassCard(
                                shape = RoundedCornerShape(18.dp),
                                accentGlow = cardColor
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = card.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cardColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = card.value,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "profile_device_status") {
                LiquidGlassCard(shape = RoundedCornerShape(20.dp), accentGlow = CyanElectric.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = CyanElectric)
                            Text(
                                text = "Perangkat & Sistem",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Model: ${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "Shizuku: ${if (shizukuStatus.isPermissionGranted) "Aktif & Terhubung" else "Mode Opsional / Belum Aktif"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (shizukuStatus.isPermissionGranted) EmeraldGranted else AmberPending
                        )
                    }
                }
            }

            item(key = "profile_sign_out") {
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseBlocked),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Keluar Akun", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showEditSheet) {
        ProfileEditorBottomSheet(
            initialName = displayName,
            initialBio = userProfile?.bio.orEmpty(),
            initialAvatarUrl = userProfile?.avatarUrl.orEmpty(),
            initialCards = cards,
            isSaving = isSavingProfile,
            onSave = { name, bio, avatar, cardsJson ->
                onSaveProfile(name, bio, avatar, cardsJson) {
                    showEditSheet = false
                }
            },
            onDismiss = { showEditSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditorBottomSheet(
    initialName: String,
    initialBio: String,
    initialAvatarUrl: String,
    initialCards: List<ProfileCardItem>,
    isSaving: Boolean,
    onSave: (displayName: String, bio: String, avatarUrl: String, customCardsJson: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(initialName) }
    var bio by remember { mutableStateOf(initialBio) }
    var avatarUrl by remember { mutableStateOf(initialAvatarUrl) }
    var cards by remember { mutableStateOf(initialCards) }
    var newCardTitle by remember { mutableStateOf("") }
    var newCardValue by remember { mutableStateOf("") }
    var newCardColor by remember { mutableStateOf("cyan") }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val localPath = copyAvatarLocally(context, uri)
                if (!localPath.isNullOrBlank()) {
                    avatarUrl = localPath
                }
            }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Kustomisasi Profile",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text("Nama Tampilan") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(240) },
                label = { Text("Bio Profile") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = avatarUrl,
                    onValueChange = { avatarUrl = it.trim().take(600) },
                    label = { Text("URL Foto / Avatar Lokal") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        avatarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CyanElectric.copy(0.2f),
                        contentColor = CyanElectric
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = "Pilih Foto", modifier = Modifier.size(18.dp))
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            Text("Kartu Profile (${cards.size})", style = MaterialTheme.typography.titleSmall, color = VioletVivid, fontWeight = FontWeight.Bold)
            cards.forEachIndexed { idx, card ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated.copy(alpha = 0.6f))
                        .border(1.dp, CyanElectric.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(card.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text(card.value, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    IconButton(onClick = { cards = cards.filterIndexed { i, _ -> i != idx } }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = RoseBlocked)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newCardTitle,
                    onValueChange = { newCardTitle = it.take(50) },
                    label = { Text("Judul Card") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = newCardValue,
                    onValueChange = { newCardValue = it.take(160) },
                    label = { Text("Isi Card") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.2f)
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("cyan" to "Cyan", "violet" to "Violet", "emerald" to "Emerald", "amber" to "Amber").forEach { (k, lbl) ->
                    FilterChip(
                        selected = newCardColor == k,
                        onClick = { newCardColor = k },
                        label = { Text(lbl) }
                    )
                }
                FilledTonalButton(
                    onClick = {
                        if (newCardTitle.isNotBlank() || newCardValue.isNotBlank()) {
                            cards = cards + ProfileCardItem(
                                id = "card_${System.currentTimeMillis()}",
                                title = newCardTitle.trim().ifBlank { "Info" },
                                value = newCardValue.trim(),
                                accentColorKey = newCardColor
                            )
                            newCardTitle = ""
                            newCardValue = ""
                        }
                    },
                    enabled = newCardTitle.isNotBlank() || newCardValue.isNotBlank()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Tambah Card")
                }
            }

            LiquidGlassActionButton(
                onClick = {
                    onSave(
                        name.trim().ifBlank { initialName },
                        bio.trim(),
                        avatarUrl.trim(),
                        ProfileCardCodec.encode(cards)
                    )
                },
                enabled = !isSaving
            ) {
                Text(
                    text = if (isSaving) "Menyimpan..." else "Simpan Profile",
                    style = MaterialTheme.typography.labelLarge,
                    color = ObsidianVoid,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.size(16.dp))
        }
    }
}

private suspend fun copyAvatarLocally(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.filesDir, "avatars").apply { mkdirs() }
        val target = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        target.absolutePath
    }.getOrNull()
}
