package com.example.ui

import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.system.NetworkMonitor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.AppConfig
import com.example.data.BlacklistEntry
import com.example.system.AssetPackDownloader
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldGranted
import com.example.ui.theme.LiquidGlassActionButton
import com.example.ui.theme.LiquidGlassBadge
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseBlocked
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletVivid

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    appConfig: AppConfig = AppConfig()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val networkMonitor = remember(context) { NetworkMonitor(context) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.release() }
    }
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val resolvedLogo by produceState<Any?>(
        initialValue = null,
        appConfig.appLogoUrl
    ) {
        value = if (appConfig.appLogoUrl.isBlank()) null
        else AssetPackDownloader.resolveMediaUri(context, appConfig.appLogoUrl)
    }

    val motion = rememberInfiniteTransition(label = "auth_cockpit_motion")
    val orbitAngle by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auth_orbit_angle"
    )
    val beaconAlpha by motion.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beacon_alpha"
    )

    val brandTitle = appConfig.appTitle.ifBlank { stringResource(R.string.brand_header_title) }
    val modeBadge = appConfig.betaTag.ifBlank { stringResource(R.string.beta_badge) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Asymmetric Cockpit Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassBadge(
                    borderColor = EmeraldGranted.copy(alpha = 0.45f),
                    containerColor = ObsidianSurfaceElevated.copy(alpha = 0.65f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(EmeraldGranted.copy(alpha = beaconAlpha))
                    )
                    Text(
                        text = "PROXY CLOUD 24/1",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldGranted,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.graphicsLayer { rotationZ = -3f }
                ) {
                    Text(
                        text = brandTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LiquidGlassBadge(borderColor = CyanElectric.copy(alpha = 0.6f)) {
                        Text(
                            text = modeBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanElectric,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Asymmetric Layered Glass Hero Module
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(30.dp),
                    accentGlow = CyanElectric,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            CyanElectric.copy(alpha = 0.16f),
                                            VioletVivid.copy(alpha = 0.08f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.85f, size.height * 0.18f),
                                        radius = size.width * 0.72f
                                    ),
                                    center = Offset(size.width * 0.85f, size.height * 0.18f),
                                    radius = size.width * 0.72f
                                )
                            }
                            .padding(22.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(92.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawArc(
                                            brush = Brush.sweepGradient(
                                                listOf(
                                                    CyanElectric,
                                                    Color.Transparent,
                                                    VioletVivid,
                                                    Color.Transparent
                                                )
                                            ),
                                            startAngle = orbitAngle,
                                            sweepAngle = 260f,
                                            useCenter = false,
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                    }

                                    if (resolvedLogo != null) {
                                        AsyncImage(
                                            model = resolvedLogo,
                                            contentDescription = "Logo $brandTitle",
                                            contentScale = ContentScale.Crop,
                                            placeholder = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                                            error = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .border(
                                                    1.4.dp,
                                                    Brush.linearGradient(
                                                        listOf(Color.White.copy(0.6f), CyanElectric, VioletVivid)
                                                    ),
                                                    RoundedCornerShape(20.dp)
                                                )
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                                            contentDescription = "Logo $brandTitle",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .border(
                                                    1.4.dp,
                                                    Brush.linearGradient(
                                                        listOf(Color.White.copy(0.6f), CyanElectric, VioletVivid)
                                                    ),
                                                    RoundedCornerShape(20.dp)
                                                )
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "AKSES PANEL UTAMA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanElectric,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = buildAnnotatedString {
                                            val parts = brandTitle.split(" ", limit = 2)
                                            if (parts.size == 2) {
                                                withStyle(SpanStyle(color = TextPrimary)) { append(parts[0] + " ") }
                                                withStyle(
                                                    SpanStyle(
                                                        brush = Brush.horizontalGradient(
                                                            listOf(CyanElectric, VioletVivid)
                                                        )
                                                    )
                                                ) { append(parts[1]) }
                                            } else {
                                                withStyle(SpanStyle(color = TextPrimary)) { append(brandTitle) }
                                            }
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontStyle = FontStyle.Italic,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                            Text(
                                text = stringResource(R.string.auth_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary.copy(alpha = 0.92f),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.testTag("auth_subtitle_text")
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AuthCapabilityPill(
                                    icon = Icons.Rounded.CloudQueue,
                                    label = "Proxy Cloud 24/1",
                                    accent = CyanElectric
                                )
                                AuthCapabilityPill(
                                    icon = Icons.Rounded.Tune,
                                    label = "Aksesibilitas Lengkap",
                                    accent = VioletVivid
                                )
                                AuthCapabilityPill(
                                    icon = Icons.Rounded.Bolt,
                                    label = "Fitur & Module Patch",
                                    accent = EmeraldGranted
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Frosted Liquid Glass Login Action Dock
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                accentGlow = VioletVivid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = CyanElectric,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Otentikasi Akun Google",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Sinkron Cloud",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    if (!isOnline) {
                        LiquidGlassBadge(
                            borderColor = AmberPending.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_offline_banner")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = AmberPending,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Perangkat offline — sambungkan internet untuk login Google.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberPending
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        LiquidGlassBadge(
                            borderColor = RoseBlocked.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoseBlocked
                            )
                        }
                    }

                    LiquidGlassActionButton(
                        onClick = {
                            if (!networkMonitor.refreshNow()) {
                                errorMessage = "Tidak ada koneksi internet. Periksa Wi-Fi atau data seluler Anda."
                                return@LiquidGlassActionButton
                            }
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier.testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ObsidianVoid,
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "Memverifikasi Kredensial...",
                                style = MaterialTheme.typography.labelLarge,
                                color = ObsidianVoid,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = ObsidianVoid,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = stringResource(R.string.sign_in_google),
                                style = MaterialTheme.typography.labelLarge,
                                color = ObsidianVoid,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthCapabilityPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun BlacklistScreen(
    entry: BlacklistEntry,
    userUid: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            accentGlow = RoseBlocked
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = "Akun Diblokir",
                    tint = RoseBlocked,
                    modifier = Modifier.size(64.dp)
                )

                Text(
                    text = stringResource(R.string.blacklist_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = entry.reason.ifBlank { stringResource(R.string.blacklist_subtitle) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                LiquidGlassBadge(borderColor = RoseBlocked.copy(alpha = 0.4f)) {
                    Text(
                        text = "UID: $userUid",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                LiquidGlassActionButton(
                    onClick = onSignOut,
                    enabled = true,
                    modifier = Modifier.testTag("blacklist_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = ObsidianVoid,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.sign_out),
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsidianVoid,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun UpdateRequiredGateScreen(
    appConfig: AppConfig,
    installedVersionCode: Long,
    installedVersionName: String,
    installerState: UpdateInstallerUiState,
    onStartAutomatedUpdate: () -> Unit,
    onRestartApp: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accentColor = when (appConfig.accentColorKey.lowercase()) {
        "violet" -> VioletVivid
        "emerald" -> EmeraldGranted
        "amber" -> AmberPending
        "rose" -> RoseBlocked
        else -> CyanElectric
    }
    val resolvedLogo by produceState<Any?>(
        initialValue = if (appConfig.appLogoUrl.isBlank()) null else appConfig.appLogoUrl,
        appConfig.appLogoUrl
    ) {
        value = if (appConfig.appLogoUrl.isBlank()) null
        else AssetPackDownloader.resolveMediaUri(context, appConfig.appLogoUrl)
    }

    val smoothProgress by animateFloatAsState(
        targetValue = installerState.progress.coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "update_gate_progress"
    )
    val isInstallingOrDone = installerState.isVisible &&
        installerState.stage != UpdateInstallerStage.IDLE

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        val backgroundBlur = if (isInstallingOrDone && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(12.dp)
        } else {
            Modifier
        }

        // Underlying subtle decorative gate backdrop
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(backgroundBlur)
        )

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("mandatory_update_gate_card"),
            accentGlow = when (installerState.stage) {
                UpdateInstallerStage.RESTART_REQUIRED -> EmeraldGranted
                UpdateInstallerStage.INSTALLING_PATCH, UpdateInstallerStage.DOWNLOADING_PATCH -> CyanElectric
                else -> accentColor
            }
        ) {
            AnimatedContent(
                targetState = installerState.stage,
                transitionSpec = {
                    fadeIn(tween(240)).togetherWith(fadeOut(tween(180)))
                },
                label = "mandatory_update_stage"
            ) { stage ->
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (resolvedLogo != null) {
                        AsyncImage(
                            model = resolvedLogo,
                            contentDescription = appConfig.appTitle.ifBlank { "DilzzXy XIT" },
                            contentScale = ContentScale.Crop,
                            placeholder = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                            error = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(1.5.dp, accentColor, RoundedCornerShape(20.dp))
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_dilzzxyxit_logo),
                            contentDescription = appConfig.appTitle.ifBlank { "DilzzXy XIT" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(1.5.dp, accentColor, RoundedCornerShape(20.dp))
                        )
                    }

                    when (stage) {
                        UpdateInstallerStage.DOWNLOADING_PATCH,
                        UpdateInstallerStage.INSTALLING_PATCH -> {
                            LiquidGlassBadge(borderColor = CyanElectric.copy(alpha = 0.65f)) {
                                Text(
                                    text = if (stage == UpdateInstallerStage.DOWNLOADING_PATCH) {
                                        "MENGUNDUH PATCH"
                                    } else {
                                        "MEMASANG PATCH"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanElectric,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "Instalasi Pembaruan Real-Time",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = installerState.statusText.ifBlank { "Memasang perubahan patch..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )

                            CircularProgressIndicator(
                                progress = { smoothProgress },
                                color = CyanElectric,
                                trackColor = ObsidianVoid,
                                strokeWidth = 4.dp,
                                modifier = Modifier.size(56.dp)
                            )

                            LinearProgressIndicator(
                                progress = { smoothProgress },
                                color = CyanElectric,
                                trackColor = ObsidianVoid,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                            )

                            Text(
                                text = "${(smoothProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = CyanElectric,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        UpdateInstallerStage.RESTART_REQUIRED -> {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldGranted.copy(alpha = 0.16f))
                                    .border(1.5.dp, EmeraldGranted, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Pembaruan Selesai",
                                    tint = EmeraldGranted,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            LiquidGlassBadge(borderColor = EmeraldGranted.copy(alpha = 0.65f)) {
                                Text(
                                    text = "RESTART DIPERLUKAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldGranted,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "Patch Berhasil Dipasang",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = installerState.statusText.ifBlank {
                                    "Restart aplikasi sekarang agar seluruh perubahan patch aktif sempurna."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )

                            LiquidGlassActionButton(
                                onClick = onRestartApp,
                                enabled = true,
                                modifier = Modifier.testTag("mandatory_update_restart_button")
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
                        }

                        else -> {
                            LiquidGlassBadge(borderColor = AmberPending.copy(alpha = 0.65f)) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = AmberPending,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "PEMBARUAN PATCH WAJIB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberPending,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = appConfig.updateTitle.ifBlank { "Update ${appConfig.appTitle.ifBlank { "DilzzXy XIT" }} Tersedia" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = appConfig.updateMessage.ifBlank {
                                    "Versi aplikasi yang Anda gunakan sudah usang. Sistem akan memasang pembaruan patch terbaru lalu me-restart aplikasi."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassBadge(borderColor = RoseBlocked.copy(alpha = 0.45f)) {
                                    Text(
                                        text = "Terpasang: v$installedVersionName ($installedVersionCode)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoseBlocked
                                    )
                                }
                                LiquidGlassBadge(borderColor = EmeraldGranted.copy(alpha = 0.55f)) {
                                    Text(
                                        text = "Server: v${appConfig.latestVersionName.ifBlank { appConfig.latestVersionCode.toString() }} (${appConfig.latestVersionCode})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldGranted
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            LiquidGlassActionButton(
                                onClick = onStartAutomatedUpdate,
                                enabled = true,
                                modifier = Modifier.testTag("mandatory_update_action_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = ObsidianVoid,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Update & Pasang Sekarang",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ObsidianVoid,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = onSignOut,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Keluar Akun")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityBlockedScreen(
    title: String,
    message: String,
    checkCode: String,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
    showSignOut: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {}

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("security_blocked_card"),
            accentGlow = RoseBlocked
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(RoseBlocked.copy(alpha = 0.14f))
                        .border(1.5.dp, RoseBlocked.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GppBad,
                        contentDescription = "Akses Keamanan Diblokir",
                        tint = RoseBlocked,
                        modifier = Modifier.size(38.dp)
                    )
                }

                if (checkCode.isNotBlank()) {
                    LiquidGlassBadge(borderColor = RoseBlocked.copy(alpha = 0.55f)) {
                        Text(
                            text = "PROTEKSI • $checkCode",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoseBlocked,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = title.ifBlank { "Keamanan Sistem Terdeteksi" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = message.ifBlank {
                        "Akses aplikasi ditangguhkan untuk melindungi integritas akun dan sistem."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                LiquidGlassActionButton(
                    onClick = onRetry,
                    enabled = true,
                    modifier = Modifier.testTag("security_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = ObsidianVoid,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Verifikasi Ulang",
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsidianVoid,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (showSignOut) {
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_signout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }
        }
    }
}

