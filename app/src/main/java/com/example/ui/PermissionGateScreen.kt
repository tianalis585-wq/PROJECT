package com.example.ui

import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.system.PermissionGateState
import com.example.system.PermissionHelper
import com.example.system.ShizukuBridge
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldGranted
import com.example.ui.theme.LiquidGlassActionButton
import com.example.ui.theme.LiquidGlassBadge
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletVivid
import rikka.shizuku.Shizuku

@Composable
fun PermissionGateScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var gateState by remember { mutableStateOf(PermissionHelper.inspectPermissions(context)) }
    var overlaySkipped by rememberSaveable { mutableStateOf(false) }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        gateState = PermissionHelper.inspectPermissions(context)
    }

    val allFilesSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        gateState = PermissionHelper.inspectPermissions(context)
    }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        gateState = PermissionHelper.inspectPermissions(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                gateState = PermissionHelper.inspectPermissions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        val binderReceivedListener = Shizuku.OnBinderReceivedListener {
            gateState = PermissionHelper.inspectPermissions(context)
        }
        val binderDeadListener = Shizuku.OnBinderDeadListener {
            gateState = PermissionHelper.inspectPermissions(context)
        }
        val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == ShizukuBridge.SHIZUKU_PERMISSION_REQUEST_CODE) {
                if (grantResult != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(context, "Izin Shizuku ditolak.", Toast.LENGTH_SHORT).show()
                }
                gateState = PermissionHelper.inspectPermissions(context)
            }
        }

        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        } catch (_: Throwable) {
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            try {
                Shizuku.removeBinderReceivedListener(binderReceivedListener)
                Shizuku.removeBinderDeadListener(binderDeadListener)
                Shizuku.removeRequestPermissionResultListener(permissionResultListener)
            } catch (_: Throwable) {
            }
        }
    }

    val totalRequired = if (gateState.isShizukuRequired) 2 else 1
    val grantedCount = (if (gateState.isStorageGranted) 1 else 0) +
        (if (gateState.isShizukuRequired && gateState.isShizukuGranted) 1 else 0)

    val gateAnim = rememberInfiniteTransition(label = "gate_icons")
    val iconFloat by gateAnim.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "icon_float"
    )
    val arrowNudge by gateAnim.animateFloat(
        initialValue = 0f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_nudge"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                    contentDescription = "Logo DilzzXyXit",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .graphicsLayer { translationY = iconFloat }
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, CyanElectric.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.permission_gate_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = gateState.androidReleaseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }

                LiquidGlassBadge(
                    borderColor = if (gateState.canContinue) EmeraldGranted.copy(alpha = 0.55f)
                    else AmberPending.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "$grantedCount/$totalRequired Siap",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (gateState.canContinue) EmeraldGranted else AmberPending,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LiquidGlassCard(
                shape = RoundedCornerShape(16.dp),
                accentGlow = if (gateState.canContinue) EmeraldGranted else CyanElectric
            ) {
                Text(
                    text = stringResource(R.string.permission_gate_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp)
                )
            }

            StoragePermissionCard(
                gateState = gateState,
                onRequestClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        allFilesSettingsLauncher.launch(PermissionHelper.createAllFilesAccessIntent(context))
                    } else {
                        legacyStorageLauncher.launch(PermissionHelper.legacyRuntimeStoragePermissions())
                    }
                }
            )

            if (gateState.isShizukuRequired) {
                ShizukuPermissionCard(
                    gateState = gateState,
                    onRequestShizuku = {
                        if (!gateState.shizukuStatus.isBinderAlive) {
                            Toast.makeText(
                                context,
                                "Aktifkan layanan Shizuku terlebih dahulu, lalu tekan Berikan Izin.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            ShizukuBridge.requestShizukuPermission()
                            gateState = PermissionHelper.inspectPermissions(context)
                        }
                    },
                    onOpenShizukuApp = {
                        if (!ShizukuBridge.openShizukuApp(context)) {
                            Toast.makeText(
                                context,
                                "Aplikasi Shizuku belum terpasang di perangkat ini.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            } else {
                LiquidGlassCard(accentGlow = CyanElectric) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = CyanElectric,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Penyimpanan Android 11 ke Bawah",
                                style = MaterialTheme.typography.titleSmall,
                                color = CyanElectric
                            )
                            Text(
                                text = "Akses Shizuku tidak diwajibkan pada versi Android ini. Akses Semua File sudah mencukupi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            OverlayPermissionCard(
                isGranted = gateState.isOverlayGranted,
                isSkipped = overlaySkipped,
                onRequestClick = {
                    overlaySettingsLauncher.launch(PermissionHelper.createOverlayPermissionIntent(context))
                },
                onSkipClick = {
                    overlaySkipped = true
                }
            )

            Spacer(modifier = Modifier.weight(1f, fill = true))

            LiquidGlassActionButton(
                onClick = onContinue,
                enabled = gateState.canContinue,
                modifier = Modifier.testTag("continue_button")
            ) {
                Text(
                    text = stringResource(R.string.btn_continue),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (gateState.canContinue) ObsidianVoid else TextMuted,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = if (gateState.canContinue) ObsidianVoid else TextMuted,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            translationX = if (gateState.canContinue) arrowNudge else 0f
                        }
                )
            }

            if (!gateState.canContinue) {
                Text(
                    text = if (gateState.isShizukuRequired) {
                        "Izinkan Akses Semua File dan Shizuku untuk melanjutkan."
                    } else {
                        "Izinkan Akses Semua File untuk melanjutkan."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun StoragePermissionCard(
    gateState: PermissionGateState,
    onRequestClick: () -> Unit
) {
    val granted = gateState.isStorageGranted
    val accent = if (granted) EmeraldGranted else CyanElectric

    LiquidGlassCard(accentGlow = accent) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    val folderAnim = rememberInfiniteTransition(label = "folder_icon")
                    val folderScale by folderAnim.animateFloat(
                        initialValue = 0.94f,
                        targetValue = 1.07f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1800, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "folder_scale"
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = folderScale
                                    scaleY = folderScale
                                }
                        )
                    }
                    Text(
                        text = stringResource(R.string.perm_all_files_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                LiquidGlassBadge(
                    borderColor = if (granted) EmeraldGranted.copy(alpha = 0.55f) else AmberPending.copy(alpha = 0.55f)
                ) {
                    Icon(
                        imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (granted) EmeraldGranted else AmberPending,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (granted) stringResource(R.string.status_granted) else stringResource(R.string.status_required),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (granted) EmeraldGranted else AmberPending
                    )
                }
            }

            Text(
                text = if (gateState.sdkInt <= Build.VERSION_CODES.S_V2) {
                    stringResource(R.string.perm_all_files_desc_legacy)
                } else {
                    stringResource(R.string.perm_all_files_desc_modern)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            FilledTonalButton(
                onClick = onRequestClick,
                enabled = !granted,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CyanElectric.copy(alpha = 0.18f),
                    contentColor = CyanElectric,
                    disabledContainerColor = EmeraldGranted.copy(alpha = 0.14f),
                    disabledContentColor = EmeraldGranted
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grant_storage_button")
            ) {
                Text(
                    text = if (granted) "Izin Penyimpanan Aktif" else stringResource(R.string.btn_grant_permission),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ShizukuPermissionCard(
    gateState: PermissionGateState,
    onRequestShizuku: () -> Unit,
    onOpenShizukuApp: () -> Unit
) {
    val status = gateState.shizukuStatus
    val granted = status.isPermissionGranted
    val accent = if (granted) EmeraldGranted else VioletVivid

    LiquidGlassCard(accentGlow = accent) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    val termAnim = rememberInfiniteTransition(label = "terminal_icon")
                    val termScale by termAnim.animateFloat(
                        initialValue = 0.94f,
                        targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1700, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "term_scale"
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = termScale
                                    scaleY = termScale
                                }
                        )
                    }
                    Text(
                        text = stringResource(R.string.perm_shizuku_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                val badgeColor = when {
                    granted -> EmeraldGranted
                    status.isBinderAlive -> AmberPending
                    else -> TextSecondary
                }
                val badgeLabel = when {
                    granted -> stringResource(R.string.status_granted)
                    status.isBinderAlive -> stringResource(R.string.status_required)
                    else -> stringResource(R.string.status_shizuku_inactive)
                }

                LiquidGlassBadge(borderColor = badgeColor.copy(alpha = 0.55f)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor
                    )
                }
            }

            Text(
                text = stringResource(R.string.perm_shizuku_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onRequestShizuku,
                    enabled = !granted,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = VioletVivid.copy(alpha = 0.22f),
                        contentColor = TextPrimary,
                        disabledContainerColor = EmeraldGranted.copy(alpha = 0.14f),
                        disabledContentColor = EmeraldGranted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grant_shizuku_button")
                ) {
                    Text(
                        text = if (granted) "Shizuku Aktif" else stringResource(R.string.btn_grant_permission),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!granted) {
                    OutlinedButton(
                        onClick = onOpenShizukuApp,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianSurfaceElevated.copy(alpha = 0.5f),
                            contentColor = CyanElectric
                        ),
                        modifier = Modifier.testTag("open_shizuku_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(R.string.btn_open_shizuku))
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayPermissionCard(
    isGranted: Boolean,
    isSkipped: Boolean,
    onRequestClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    val accent = when {
        isGranted -> EmeraldGranted
        isSkipped -> TextSecondary
        else -> CyanElectric
    }

    LiquidGlassCard(accentGlow = if (isGranted) EmeraldGranted else null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Izin Tampilan Layar",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                val badgeColor = when {
                    isGranted -> EmeraldGranted
                    isSkipped -> TextSecondary
                    else -> CyanElectric
                }
                val badgeText = when {
                    isGranted -> stringResource(R.string.status_granted)
                    isSkipped -> "Dilewati"
                    else -> "Opsional"
                }

                LiquidGlassBadge(borderColor = badgeColor.copy(alpha = 0.55f)) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor
                    )
                }
            }

            Text(
                text = "Mengizinkan tampilan overlay di atas aplikasi lain. Bersifat opsional dan bisa langsung dilewati.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onRequestClick,
                    enabled = !isGranted,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CyanElectric.copy(alpha = 0.18f),
                        contentColor = CyanElectric,
                        disabledContainerColor = EmeraldGranted.copy(alpha = 0.14f),
                        disabledContentColor = EmeraldGranted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grant_overlay_button")
                ) {
                    Text(
                        text = if (isGranted) "Tampilan Layar Aktif" else "Berikan Izin",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!isGranted && !isSkipped) {
                    OutlinedButton(
                        onClick = onSkipClick,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianSurfaceElevated.copy(alpha = 0.5f),
                            contentColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("skip_overlay_button")
                    ) {
                        Text(text = "Skip")
                    }
                }
            }
        }
    }
}
