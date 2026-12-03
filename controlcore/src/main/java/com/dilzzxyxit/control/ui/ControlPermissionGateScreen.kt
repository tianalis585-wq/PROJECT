package com.dilzzxyxit.control.ui

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dilzzxyxit.control.R
import com.dilzzxyxit.control.system.ControlPermissionGateState
import com.dilzzxyxit.control.system.ControlPermissionHelper
import com.dilzzxyxit.control.system.ControlShizukuBridge
import com.dilzzxyxit.control.ui.theme.AmberPending
import com.dilzzxyxit.control.ui.theme.CyanElectric
import com.dilzzxyxit.control.ui.theme.EmeraldLive
import com.dilzzxyxit.control.ui.theme.LiquidGlassActionButton
import com.dilzzxyxit.control.ui.theme.LiquidGlassBadge
import com.dilzzxyxit.control.ui.theme.LiquidGlassCard
import com.dilzzxyxit.control.ui.theme.ObsidianSurfaceElevated
import com.dilzzxyxit.control.ui.theme.ObsidianVoid
import com.dilzzxyxit.control.ui.theme.RoseBlocked
import com.dilzzxyxit.control.ui.theme.SlateDisabled
import com.dilzzxyxit.control.ui.theme.TextMuted
import com.dilzzxyxit.control.ui.theme.TextPrimary
import com.dilzzxyxit.control.ui.theme.TextSecondary
import com.dilzzxyxit.control.ui.theme.VioletVivid
import rikka.shizuku.Shizuku

@Composable
fun ControlPermissionGateScreen(
    onContinueSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var gateState by remember {
        mutableStateOf(ControlPermissionHelper.inspectPermissions(context))
    }

    val refreshPermissions: () -> Unit = remember(context) {
        { gateState = ControlPermissionHelper.inspectPermissions(context) }
    }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshPermissions()
    }

    val allFilesSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        val shizukuPermListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == ControlShizukuBridge.SHIZUKU_PERMISSION_REQUEST_CODE &&
                grantResult == PackageManager.PERMISSION_GRANTED
            ) {
                refreshPermissions()
            } else {
                refreshPermissions()
            }
        }
        val binderReceivedListener = Shizuku.OnBinderReceivedListener { refreshPermissions() }
        val binderDeadListener = Shizuku.OnBinderDeadListener { refreshPermissions() }

        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        try {
            Shizuku.addRequestPermissionResultListener(shizukuPermListener)
            Shizuku.addBinderReceivedListener(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
        } catch (_: Throwable) {
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            try {
                Shizuku.removeRequestPermissionResultListener(shizukuPermListener)
                Shizuku.removeBinderReceivedListener(binderReceivedListener)
                Shizuku.removeBinderDeadListener(binderDeadListener)
            } catch (_: Throwable) {
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassActionButton(
                    onClick = onContinueSuccess,
                    enabled = gateState.canContinue,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .testTag("continue_control_panel_button")
                ) {
                    Icon(
                        imageVector = if (gateState.canContinue) {
                            Icons.AutoMirrored.Rounded.ArrowForward
                        } else {
                            Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        tint = if (gateState.canContinue) ObsidianVoid else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.ctrl_btn_continue),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (gateState.canContinue) ObsidianVoid else TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "control_gate_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_control_logo),
                                contentDescription = "Logo Control Panel",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .border(
                                        1.2.dp,
                                        Brush.linearGradient(listOf(EmeraldLive, CyanElectric)),
                                        RoundedCornerShape(15.dp)
                                    )
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.ctrl_brand_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.ctrl_permission_gate_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldLive
                                )
                            }
                        }
                    }
                }

                item(key = "control_gate_summary") {
                    LiquidGlassCard(accentGlow = EmeraldLive) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = EmeraldLive
                                )
                                Text(
                                    text = gateState.androidReleaseLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanElectric
                                )
                            }
                            Text(
                                text = stringResource(R.string.ctrl_permission_gate_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                item(key = "control_perm_all_files") {
                    val storageDesc = if (gateState.sdkInt >= Build.VERSION_CODES.R) {
                        stringResource(R.string.ctrl_perm_all_files_desc_modern)
                    } else {
                        stringResource(R.string.ctrl_perm_all_files_desc_legacy)
                    }

                    ControlPermissionCard(
                        stepCode = "Langkah 1",
                        title = stringResource(R.string.ctrl_perm_all_files_title),
                        description = storageDesc,
                        icon = Icons.Rounded.FolderOpen,
                        isGranted = gateState.isStorageGranted,
                        statusText = if (gateState.isStorageGranted) {
                            stringResource(R.string.ctrl_status_granted)
                        } else {
                            stringResource(R.string.ctrl_status_required)
                        },
                        primaryActionLabel = stringResource(R.string.ctrl_btn_grant_permission),
                        primaryActionEnabled = !gateState.isStorageGranted,
                        testTag = "control_grant_storage_button",
                        onPrimaryAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                allFilesSettingsLauncher.launch(
                                    ControlPermissionHelper.createAllFilesAccessIntent(context)
                                )
                            } else {
                                legacyStorageLauncher.launch(
                                    ControlPermissionHelper.legacyRuntimeStoragePermissions()
                                )
                            }
                        }
                    )
                }

                if (gateState.isShizukuRequired) {
                    item(key = "control_perm_shizuku") {
                        ControlShizukuPermissionCard(
                            gateState = gateState,
                            onRequestPermission = {
                                val immediate = ControlShizukuBridge.requestShizukuPermission()
                                if (immediate) refreshPermissions()
                            },
                            onOpenShizuku = {
                                ControlShizukuBridge.openShizukuApp(context)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlPermissionCard(
    stepCode: String,
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    statusText: String,
    primaryActionLabel: String,
    primaryActionEnabled: Boolean,
    testTag: String,
    onPrimaryAction: () -> Unit
) {
    val accent by animateColorAsState(
        targetValue = if (isGranted) EmeraldLive else AmberPending,
        label = "control_perm_accent"
    )

    LiquidGlassCard(accentGlow = if (isGranted) EmeraldLive else CyanElectric) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(110.dp)
                    .clip(CircleShape)
                    .background(accent)
            )

            Column(
                modifier = Modifier.weight(1f),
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = accent)
                        }
                        Column {
                            Text(stepCode, style = MaterialTheme.typography.labelSmall, color = accent)
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    LiquidGlassBadge(borderColor = accent.copy(alpha = 0.55f)) {
                        if (isGranted) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldLive,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(statusText, style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }

                Text(text = description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                if (!isGranted) {
                    FilledTonalButton(
                        onClick = onPrimaryAction,
                        enabled = primaryActionEnabled,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CyanElectric.copy(alpha = 0.18f),
                            contentColor = CyanElectric
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(testTag)
                    ) {
                        Text(primaryActionLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlShizukuPermissionCard(
    gateState: ControlPermissionGateState,
    onRequestPermission: () -> Unit,
    onOpenShizuku: () -> Unit
) {
    val shizuku = gateState.shizukuStatus
    val accent = when {
        shizuku.isPermissionGranted -> EmeraldLive
        shizuku.isBinderAlive -> AmberPending
        else -> RoseBlocked
    }

    val statusText = when {
        shizuku.isPermissionGranted -> stringResource(R.string.ctrl_status_granted)
        !shizuku.isAppInstalled -> "Shizuku Belum Terpasang"
        !shizuku.isBinderAlive -> stringResource(R.string.ctrl_status_shizuku_inactive)
        else -> stringResource(R.string.ctrl_status_required)
    }

    LiquidGlassCard(accentGlow = accent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(126.dp)
                    .clip(CircleShape)
                    .background(accent)
            )

            Column(
                modifier = Modifier.weight(1f),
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent)
                        }
                        Column {
                            Text("Langkah 2", style = MaterialTheme.typography.labelSmall, color = accent)
                            Text(
                                text = stringResource(R.string.ctrl_perm_shizuku_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    LiquidGlassBadge(borderColor = accent.copy(alpha = 0.55f)) {
                        Text(statusText, style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }

                Text(
                    text = stringResource(R.string.ctrl_perm_shizuku_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                if (!shizuku.isPermissionGranted) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onRequestPermission,
                            enabled = shizuku.isBinderAlive,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CyanElectric.copy(alpha = 0.18f),
                                contentColor = CyanElectric,
                                disabledContainerColor = SlateDisabled.copy(alpha = 0.35f)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("control_grant_shizuku_button")
                        ) {
                            Text(stringResource(R.string.ctrl_btn_grant_permission), maxLines = 1)
                        }

                        if (shizuku.isAppInstalled) {
                            OutlinedButton(
                                onClick = onOpenShizuku,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = VioletVivid,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.ctrl_btn_open_shizuku), color = TextPrimary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
