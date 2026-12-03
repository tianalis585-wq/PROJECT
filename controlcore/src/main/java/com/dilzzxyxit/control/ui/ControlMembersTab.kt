package com.dilzzxyxit.control.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dilzzxyxit.control.data.BlacklistEntry
import com.dilzzxyxit.control.data.ProfileCardCodec
import com.dilzzxyxit.control.data.ProfileCardItem
import com.dilzzxyxit.control.data.UserProfile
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

@Composable
fun MembersSectionContent(
    users: List<UserProfile>,
    blacklistEntries: List<BlacklistEntry>,
    isCloudSignedIn: Boolean,
    cloudEmail: String?,
    isBootstrapAdmin: Boolean,
    isSaving: Boolean,
    resolvePreviewMedia: suspend (String) -> String?,
    onConnectCloudSync: () -> Unit,
    onDisconnectCloudSync: () -> Unit,
    onSetBlacklist: (userId: String, blocked: Boolean, reason: String) -> Unit,
    onGrantAdminAccess: (uid: String, email: String) -> Unit,
    onUploadAvatarMedia: (Uri, (String) -> Unit) -> Unit,
    onUpdateMemberProfile: (
        uid: String,
        displayName: String,
        membershipTier: String,
        premiumExpiresAtMs: Long,
        bio: String,
        avatarUrl: String,
        customCardsJson: String,
        accountLocked: Boolean?,
        resetDeviceLock: Boolean,
        maxAllowedDevices: Int?,
        onDone: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var blockTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingMember by remember { mutableStateOf<UserProfile?>(null) }
    var showManualBlockDialog by remember { mutableStateOf(false) }
    var showAddAdminDialog by remember { mutableStateOf(false) }

    val blacklistByUid = remember(blacklistEntries) {
        blacklistEntries.associateBy { it.userId.ifBlank { it.id } }
    }

    val filteredUsers = remember(users, searchQuery) {
        if (searchQuery.isBlank()) users
        else users.filter {
            it.displayName.contains(searchQuery, ignoreCase = true) ||
                it.email.contains(searchQuery, ignoreCase = true) ||
                it.userId.contains(searchQuery, ignoreCase = true) ||
                it.deviceModel.contains(searchQuery, ignoreCase = true)
        }
    }

    val orphanBlocked = remember(blacklistEntries, users, searchQuery) {
        val knownUids = users.mapTo(mutableSetOf()) { it.userId.ifBlank { it.id } }
        blacklistEntries.filter { entry ->
            val uid = entry.userId.ifBlank { entry.id }
            entry.blocked && uid !in knownUids && (searchQuery.isBlank() || uid.contains(searchQuery, true))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Admin Connection Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianSurfaceElevated.copy(alpha = 0.6f))
                .border(
                    1.dp,
                    (if (isCloudSignedIn) EmeraldLive else RoseBlocked).copy(alpha = 0.35f),
                    RoundedCornerShape(14.dp)
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCloudSignedIn) "Server Cloud Terhubung" else "Server Belum Terhubung",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isCloudSignedIn) {
                        cloudEmail ?: "Google Admin"
                    } else {
                        "Hubungkan akun Google Admin agar perubahan tersimpan ke database server."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCloudSignedIn) EmeraldLive else TextSecondary
                )
            }
            if (isCloudSignedIn) {
                TextButton(onClick = onDisconnectCloudSync) {
                    Text("Putuskan", color = RoseBlocked, fontWeight = FontWeight.Bold)
                }
            } else {
                FilledTonalButton(
                    onClick = onConnectCloudSync,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CyanElectric.copy(0.2f),
                        contentColor = CyanElectric
                    )
                ) {
                    Text("Hubungkan", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (isCloudSignedIn) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = CyanElectric)
                },
                label = { Text("Cari nama, email, atau UID") },
                singleLine = true,
                colors = obsidianTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { showManualBlockDialog = true },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = RoseBlocked.copy(alpha = 0.18f),
                        contentColor = RoseBlocked
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PersonOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Blokir UID", maxLines = 1)
                }

                if (isBootstrapAdmin) {
                    FilledTonalButton(
                        onClick = { showAddAdminDialog = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = VioletVivid.copy(alpha = 0.2f),
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("+ Admin", maxLines = 1)
                    }
                }
            }

            if (filteredUsers.isEmpty() && orphanBlocked.isEmpty()) {
                Text(
                    text = "Belum ada member terdaftar atau sesuai pencarian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            } else {
                filteredUsers.forEach { user ->
                    val uid = user.userId.ifBlank { user.id }
                    val entry = blacklistByUid[uid]
                    val isBlocked = entry?.blocked == true

                    MemberStatusRow(
                        displayName = user.displayName.ifBlank { "Member DilzzXyXit" },
                        subtitle = "${user.email.ifBlank { user.deviceModel }} • ${user.resolvedBoundDevices().size}/${user.effectiveMaxDevices()} HP",
                        uid = uid,
                        isBlocked = isBlocked,
                        isPremium = user.isPremiumActive(),
                        expirySummary = formatPremiumSummary(user),
                        reason = entry?.reason.orEmpty(),
                        isSaving = isSaving,
                        canEditProfile = true,
                        onEditProfile = { editingMember = user },
                        onCopyUid = {
                            runCatching {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Member UID", uid))
                                Toast.makeText(context, "UID disalin", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onToggleBlock = {
                            if (isBlocked) {
                                onSetBlacklist(uid, false, "Akses dipulihkan oleh admin.")
                            } else {
                                blockTarget = uid to user.displayName.ifBlank { uid }
                            }
                        }
                    )
                }

                orphanBlocked.forEach { entry ->
                    val uid = entry.userId.ifBlank { entry.id }
                    MemberStatusRow(
                        displayName = "UID Diblokir Manual",
                        subtitle = entry.reason,
                        uid = uid,
                        isBlocked = true,
                        isPremium = false,
                        expirySummary = "",
                        reason = entry.reason,
                        isSaving = isSaving,
                        canEditProfile = false,
                        onEditProfile = {},
                        onCopyUid = {
                            runCatching {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Member UID", uid))
                                Toast.makeText(context, "UID disalin", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onToggleBlock = {
                            onSetBlacklist(uid, false, "Akses dipulihkan oleh admin.")
                        }
                    )
                }
            }
        }
    }

    editingMember?.let { member ->
        MemberProfileEditorSheet(
            member = member,
            isSaving = isSaving,
            resolvePreviewMedia = resolvePreviewMedia,
            onUploadAvatarMedia = onUploadAvatarMedia,
            onSave = { name, tier, expMs, bio, avatar, cardsJson, locked, resetDev, maxDevices ->
                val uid = member.userId.ifBlank { member.id }
                onUpdateMemberProfile(uid, name, tier, expMs, bio, avatar, cardsJson, locked, resetDev, maxDevices) {
                    editingMember = null
                }
            },
            onDismiss = { editingMember = null }
        )
    }

    blockTarget?.let { (uid, name) ->
        BlacklistReasonDialog(
            targetName = name,
            onConfirm = { reason ->
                onSetBlacklist(uid, true, reason)
                blockTarget = null
            },
            onDismiss = { blockTarget = null }
        )
    }

    if (showManualBlockDialog) {
        ManualBlacklistDialog(
            onConfirm = { uid, reason ->
                onSetBlacklist(uid, true, reason)
                showManualBlockDialog = false
            },
            onDismiss = { showManualBlockDialog = false }
        )
    }

    if (showAddAdminDialog) {
        AddAdminDialog(
            onConfirm = { uid, email ->
                onGrantAdminAccess(uid, email)
                showAddAdminDialog = false
            },
            onDismiss = { showAddAdminDialog = false }
        )
    }
}

@Composable
private fun MemberStatusRow(
    displayName: String,
    subtitle: String,
    uid: String,
    isBlocked: Boolean,
    isPremium: Boolean,
    expirySummary: String,
    reason: String,
    isSaving: Boolean,
    canEditProfile: Boolean,
    onEditProfile: () -> Unit,
    onCopyUid: () -> Unit,
    onToggleBlock: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurfaceElevated.copy(alpha = 0.55f))
            .border(
                1.dp,
                (if (isBlocked) RoseBlocked else if (isPremium) AmberPending else CyanElectric).copy(alpha = 0.28f),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (expirySummary.isNotBlank()) "$subtitle • $expirySummary" else subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (canEditProfile) {
                    LiquidGlassBadge(
                        borderColor = (if (isPremium) AmberPending else TextSecondary).copy(0.6f)
                    ) {
                        Text(
                            text = if (isPremium) "PREMIUM" else "FREE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPremium) AmberPending else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                LiquidGlassBadge(
                    borderColor = if (isBlocked) RoseBlocked.copy(0.6f) else EmeraldLive.copy(0.55f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isBlocked) RoseBlocked else EmeraldLive)
                    )
                    Text(
                        text = if (isBlocked) "BLOKIR" else "AKTIF",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBlocked) RoseBlocked else EmeraldLive
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = uid,
                style = MaterialTheme.typography.labelSmall,
                color = CyanElectric,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCopyUid, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Salin UID",
                    tint = CyanElectric,
                    modifier = Modifier.size(15.dp)
                )
            }
            if (canEditProfile) {
                FilledTonalButton(
                    onClick = onEditProfile,
                    enabled = !isSaving,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AmberPending.copy(alpha = 0.18f),
                        contentColor = AmberPending
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("member_edit_profile_button_$uid")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Kelola")
                }
            }
            if (isBlocked) {
                OutlinedButton(
                    onClick = onToggleBlock,
                    enabled = !isSaving,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldLive),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Buka")
                }
            } else {
                FilledTonalButton(
                    onClick = onToggleBlock,
                    enabled = !isSaving,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = RoseBlocked.copy(alpha = 0.18f),
                        contentColor = RoseBlocked
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Blokir")
                }
            }
        }

        if (isBlocked && reason.isNotBlank()) {
            Text(
                text = "Alasan: $reason",
                style = MaterialTheme.typography.labelSmall,
                color = RoseBlocked
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MemberProfileEditorSheet(
    member: UserProfile,
    isSaving: Boolean,
    resolvePreviewMedia: suspend (String) -> String?,
    onUploadAvatarMedia: (Uri, (String) -> Unit) -> Unit,
    onSave: (
        displayName: String,
        membershipTier: String,
        premiumExpiresAtMs: Long,
        bio: String,
        avatarUrl: String,
        customCardsJson: String,
        accountLocked: Boolean,
        resetDeviceLock: Boolean,
        maxAllowedDevices: Int
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    key(member.userId.ifBlank { member.id }) {
        var displayName by remember { mutableStateOf(member.displayName) }
        var membershipTier by remember { mutableStateOf(member.membershipTier.ifBlank { "free" }) }
        var premiumExpiresAtMs by remember { mutableLongStateOf(member.premiumExpiresAtMs) }
        var bio by remember { mutableStateOf(member.bio) }
        var avatarUrl by remember { mutableStateOf(member.avatarUrl) }
        var cards by remember { mutableStateOf(ProfileCardCodec.decode(member.customCardsJson)) }
        var accountLocked by remember { mutableStateOf(member.accountLocked) }
        var resetDeviceLock by remember { mutableStateOf(false) }
        var maxAllowedDevices by remember { mutableIntStateOf(member.effectiveMaxDevices()) }
        var newCardTitle by remember { mutableStateOf("") }
        var newCardValue by remember { mutableStateOf("") }
        var newCardColor by remember { mutableStateOf("cyan") }

        val resolvedAvatar by produceState<String?>(initialValue = null, avatarUrl) {
            value = if (avatarUrl.isBlank()) null else resolvePreviewMedia(avatarUrl)
        }

        val avatarPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                onUploadAvatarMedia(uri) { packUri ->
                    avatarUrl = packUri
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid)
                            .border(1.5.dp, CyanElectric, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!resolvedAvatar.isNullOrBlank()) {
                            AsyncImage(
                                model = resolvedAvatar,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(52.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = CyanElectric)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kelola Member & Langganan",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = member.email.ifBlank { member.userId },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Tier Free / Premium Toggle
                Text("Badge & Paket Langganan", style = MaterialTheme.typography.labelLarge, color = AmberPending)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = membershipTier.equals("free", ignoreCase = true),
                        onClick = { membershipTier = "free" },
                        label = { Text("FREE (Biasa)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldLive.copy(0.22f),
                            selectedLabelColor = EmeraldLive
                        )
                    )
                    FilterChip(
                        selected = membershipTier.equals("premium", ignoreCase = true),
                        onClick = { membershipTier = "premium" },
                        leadingIcon = {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("PREMIUM") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberPending.copy(0.24f),
                            selectedLabelColor = AmberPending
                        ),
                        modifier = Modifier.testTag("member_tier_premium_chip")
                    )
                }

                if (membershipTier.equals("premium", ignoreCase = true)) {
                    val now = System.currentTimeMillis()
                    val dayMs = 86_400_000L
                    Text(
                        text = "Masa Berlaku: ${formatExpiryReadable(premiumExpiresAtMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanElectric,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = premiumExpiresAtMs in (now + 5 * dayMs)..(now + 9 * dayMs),
                            onClick = { premiumExpiresAtMs = System.currentTimeMillis() + 7 * dayMs },
                            label = { Text("+7 Hari") }
                        )
                        FilterChip(
                            selected = premiumExpiresAtMs in (now + 28 * dayMs)..(now + 32 * dayMs),
                            onClick = { premiumExpiresAtMs = System.currentTimeMillis() + 30 * dayMs },
                            label = { Text("+30 Hari") }
                        )
                        FilterChip(
                            selected = premiumExpiresAtMs in (now + 88 * dayMs)..(now + 92 * dayMs),
                            onClick = { premiumExpiresAtMs = System.currentTimeMillis() + 90 * dayMs },
                            label = { Text("+90 Hari") }
                        )
                        FilterChip(
                            selected = premiumExpiresAtMs == 0L,
                            onClick = { premiumExpiresAtMs = 0L },
                            label = { Text("Lifetime") }
                        )
                        FilterChip(
                            selected = premiumExpiresAtMs > 0L && premiumExpiresAtMs <= now,
                            onClick = { premiumExpiresAtMs = System.currentTimeMillis() - dayMs },
                            label = { Text("Expired") }
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    label = { Text("Nama Tampilan Profile") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(240) },
                    label = { Text("Bio Profile") },
                    placeholder = { Text("Tulis bio member...") },
                    minLines = 2,
                    maxLines = 4,
                    colors = obsidianTextFieldColors(),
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
                        label = { Text("URL / Pack Avatar") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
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
                            containerColor = CyanElectric.copy(0.18f),
                            contentColor = CyanElectric
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                Text("Custom Profile Cards (${cards.size})", style = MaterialTheme.typography.labelLarge, color = VioletVivid)
                cards.forEachIndexed { idx, card ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurfaceElevated.copy(0.6f))
                            .border(1.dp, CyanElectric.copy(0.25f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(card.value, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        IconButton(onClick = { cards = cards.filterIndexed { i, _ -> i != idx } }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus Card", tint = RoseBlocked)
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
                        colors = obsidianTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newCardValue,
                        onValueChange = { newCardValue = it.take(160) },
                        label = { Text("Isi Card") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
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
                        enabled = newCardTitle.isNotBlank() || newCardValue.isNotBlank(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = EmeraldLive.copy(0.2f),
                            contentColor = EmeraldLive
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Tambah Card")
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                Text("Keamanan Perangkat & Kunci Akun", style = MaterialTheme.typography.labelLarge, color = CyanElectric)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated.copy(0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kunci Akun (Account Lock)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (accountLocked) "Akun dibekukan sementara" else "Akses akun normal",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (accountLocked) RoseBlocked else TextSecondary
                        )
                    }
                    Switch(
                        checked = accountLocked,
                        onCheckedChange = { accountLocked = it }
                    )
                }

                val activeBoundDevices = if (resetDeviceLock) emptyList() else member.resolvedBoundDevices()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated.copy(0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Devices,
                                contentDescription = "Kuota Perangkat",
                                tint = CyanElectric,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Kuota Multi-Perangkat (${activeBoundDevices.size} / $maxAllowedDevices aktif)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (activeBoundDevices.size >= maxAllowedDevices) AmberPending else EmeraldLive,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Default 3 perangkat (bisa diatur 1–20 slot)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        if (activeBoundDevices.isNotEmpty()) {
                            TextButton(
                                onClick = { resetDeviceLock = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("member_reset_devices_button")
                            ) {
                                Text("Reset Semua", color = AmberPending, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Batas Maksimal Perangkat",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { if (maxAllowedDevices > 1) maxAllowedDevices -= 1 },
                                enabled = maxAllowedDevices > 1,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("member_quota_dec")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Kurangi kuota perangkat",
                                    tint = if (maxAllowedDevices > 1) CyanElectric else TextSecondary
                                )
                            }
                            Text(
                                text = "$maxAllowedDevices HP",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { if (maxAllowedDevices < 20) maxAllowedDevices += 1 },
                                enabled = maxAllowedDevices < 20,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("member_quota_inc")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Tambah kuota perangkat",
                                    tint = if (maxAllowedDevices < 20) CyanElectric else TextSecondary
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 3, 5, 10).forEach { preset ->
                            FilterChip(
                                selected = maxAllowedDevices == preset,
                                onClick = { maxAllowedDevices = preset },
                                label = {
                                    Text(
                                        text = if (preset == 3) "3 (Default)" else "$preset HP",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanElectric.copy(alpha = 0.22f),
                                    selectedLabelColor = CyanElectric,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    if (activeBoundDevices.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            activeBoundDevices.forEachIndexed { idx, devId ->
                                Text(
                                    text = "Slot ${idx + 1}: ${devId.take(18)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else if (resetDeviceLock) {
                        Text(
                            text = "Seluruh slot perangkat akan dikosongkan saat disimpan (member dapat login ulang di perangkat baru).",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberPending
                        )
                    } else {
                        Text(
                            text = "Belum ada perangkat yang terdaftar pada slot akun ini.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                LiquidGlassActionButton(
                    onClick = {
                        onSave(
                            displayName.trim().ifBlank { member.displayName.ifBlank { "Member" } },
                            membershipTier,
                            premiumExpiresAtMs,
                            bio.trim(),
                            avatarUrl.trim(),
                            ProfileCardCodec.encode(cards),
                            accountLocked,
                            resetDeviceLock,
                            maxAllowedDevices
                        )
                    },
                    enabled = !isSaving,
                    modifier = Modifier.testTag("member_save_profile_button")
                ) {
                    Text(
                        text = if (isSaving) "Menyimpan..." else "Simpan Perubahan Member",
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

private fun formatPremiumSummary(user: UserProfile): String {
    if (!user.membershipTier.equals("premium", ignoreCase = true)) return "Free"
    if (user.premiumExpiresAtMs == 0L) return "Premium Lifetime"
    val now = System.currentTimeMillis()
    if (user.premiumExpiresAtMs <= now) return "Premium Expired"
    val fmt = SimpleDateFormat("dd MMM yy", Locale.forLanguageTag("id-ID"))
    return "Exp ${fmt.format(Date(user.premiumExpiresAtMs))}"
}

private fun formatExpiryReadable(expiresAtMs: Long): String {
    if (expiresAtMs == 0L) return "Lifetime (Tanpa Batas)"
    val fmt = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID"))
    val suffix = if (expiresAtMs <= System.currentTimeMillis()) " (Sudah Kedaluwarsa)" else ""
    return fmt.format(Date(expiresAtMs)) + suffix
}

@Composable
private fun BlacklistReasonDialog(
    targetName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("Akses dibatasi oleh admin DilzzXyXit Control.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Blacklist $targetName?", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(300) },
                label = { Text("Alasan Blacklist") },
                colors = obsidianTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason) }) {
                Text("Blokir Sekarang", color = RoseBlocked, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun ManualBlacklistDialog(
    onConfirm: (uid: String, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("Akses dibatasi oleh admin Control.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Blokir UID Member Manual", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it.trim() },
                    label = { Text("Firebase Auth UID") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(300) },
                    label = { Text("Alasan") },
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (uid.isNotBlank()) onConfirm(uid, reason) },
                enabled = uid.isNotBlank()
            ) {
                Text("Blokir", color = RoseBlocked, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun AddAdminDialog(
    onConfirm: (uid: String, email: String) -> Unit,
    onDismiss: () -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = CyanElectric)
                Text("Tambah Admin Control", color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it.trim() },
                    label = { Text("UID Google Admin Baru") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim() },
                    label = { Text("Email Google") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(uid, email) },
                enabled = uid.isNotBlank() && email.contains("@")
            ) {
                Text("Tambahkan", color = CyanElectric, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TextSecondary)
            }
        }
    )
}
