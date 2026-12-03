package com.dilzzxyxit.control.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dilzzxyxit.control.data.AppConfig
import com.dilzzxyxit.control.data.BannerItem
import com.dilzzxyxit.control.data.BannerMediaType
import com.dilzzxyxit.control.data.FeatureItem
import com.dilzzxyxit.control.data.FeatureType
import com.dilzzxyxit.control.data.SystemTweakConfig
import com.dilzzxyxit.control.ui.theme.AmberPending
import com.dilzzxyxit.control.ui.theme.CyanElectric
import com.dilzzxyxit.control.ui.theme.EmeraldLive
import com.dilzzxyxit.control.ui.theme.LiquidGlassActionButton
import com.dilzzxyxit.control.ui.theme.LiquidGlassBadge
import com.dilzzxyxit.control.ui.theme.LiquidGlassCard
import com.dilzzxyxit.control.ui.theme.ObsidianSurface
import com.dilzzxyxit.control.ui.theme.ObsidianSurfaceElevated
import com.dilzzxyxit.control.ui.theme.ObsidianVoid
import com.dilzzxyxit.control.ui.theme.RoseBlocked
import com.dilzzxyxit.control.ui.theme.TextMuted
import com.dilzzxyxit.control.ui.theme.TextPrimary
import com.dilzzxyxit.control.ui.theme.TextSecondary
import com.dilzzxyxit.control.ui.theme.VioletVivid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientLivePreviewSheet(
    appConfig: AppConfig,
    banners: List<BannerItem>,
    features: List<FeatureItem>,
    systemTweak: SystemTweakConfig,
    resolvePreviewMedia: suspend (String) -> String? = { it },
    onOpenRealClientApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val publishedBanners = banners.filter { it.published }
    val publishedFeatures = features.filter { it.published }
    val canLaunch = appConfig.targetPackage.isNotBlank()
    val brandAccent = when (appConfig.accentColorKey.lowercase()) {
        "violet" -> VioletVivid
        "emerald" -> EmeraldLive
        "amber" -> AmberPending
        "rose" -> RoseBlocked
        else -> CyanElectric
    }
    val resolvedAppLogo by produceState<String?>(initialValue = null, appConfig.appLogoUrl) {
        value = if (appConfig.appLogoUrl.isBlank()) null else resolvePreviewMedia(appConfig.appLogoUrl)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = CyanElectric)
                    Column {
                        Text(
                            text = "Mode Preview DilzzXy XIT",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tampilan langsung sesuai setting saat ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                LiquidGlassBadge(borderColor = EmeraldLive.copy(0.55f)) {
                    Text("LIVE", style = MaterialTheme.typography.labelSmall, color = EmeraldLive)
                }
            }

            // Simulated Client Phone Frame
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(ObsidianVoid)
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(CyanElectric.copy(0.6f), VioletVivid.copy(0.6f))),
                        RoundedCornerShape(26.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Simulated Top-Right Brand Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (appConfig.bgmEnabled && appConfig.bgmUrl.isNotBlank()) {
                            LiquidGlassBadge(borderColor = brandAccent.copy(0.5f)) {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = brandAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = appConfig.bgmTitle.ifBlank { "BGM ON" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }
                        if (appConfig.forceUpdate || appConfig.minSupportedVersionCode > 1L) {
                            LiquidGlassBadge(borderColor = AmberPending.copy(0.6f)) {
                                Text(
                                    text = "UPDATE v${appConfig.latestVersionName.ifBlank { appConfig.latestVersionCode.toString() }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberPending
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.graphicsLayer { rotationZ = -3.5f }
                        ) {
                            Text(
                                text = appConfig.appTitle.ifBlank { "DilzzXy XIT" },
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.ExtraBold
                            )
                            LiquidGlassBadge(borderColor = brandAccent.copy(0.65f)) {
                                Text(
                                    text = appConfig.betaTag.ifBlank { "PATCH" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brandAccent,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        if (!resolvedAppLogo.isNullOrBlank()) {
                            AsyncImage(
                                model = resolvedAppLogo,
                                contentDescription = "Logo Client",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, brandAccent, RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }

                // Simulated 16:9 Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianSurfaceElevated)
                        .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(18.dp))
                ) {
                    val firstBanner = publishedBanners.firstOrNull()
                    if (firstBanner == null) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, tint = CyanElectric, modifier = Modifier.size(32.dp))
                            Text(
                                text = "Banner Bawaan 16:9 (3 Slide)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    } else {
                        val resolvedThumb by androidx.compose.runtime.produceState<String?>(
                            initialValue = null,
                            firstBanner.imageUrl
                        ) {
                            value = resolvePreviewMedia(firstBanner.imageUrl)
                        }
                        if (!resolvedThumb.isNullOrBlank()) {
                            AsyncImage(
                                model = resolvedThumb,
                                contentDescription = firstBanner.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        LiquidGlassBadge(
                            borderColor = CyanElectric.copy(0.5f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = if (firstBanner.resolvedMediaType() == BannerMediaType.VIDEO) "VIDEO 16:9" else "GAMBAR 16:9",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .background(ObsidianVoid.copy(alpha = 0.72f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${firstBanner.title} (${publishedBanners.size} Banner)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Active Tweaks Strip
                if (systemTweak.dpiEnabled || systemTweak.animationScale < 1f || systemTweak.refreshRateHz >= 90) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (systemTweak.dpiEnabled) {
                            LiquidGlassBadge { Text("DPI ${systemTweak.dpiValue}", style = MaterialTheme.typography.labelSmall, color = CyanElectric) }
                        }
                        LiquidGlassBadge { Text("${systemTweak.refreshRateHz}Hz", style = MaterialTheme.typography.labelSmall, color = EmeraldLive) }
                        LiquidGlassBadge { Text("Anim ${systemTweak.animationScale}x", style = MaterialTheme.typography.labelSmall, color = VioletVivid) }
                    }
                }

                // Simulated Menu Fitur
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Extension, contentDescription = null, tint = brandAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${appConfig.featureSectionTitle.ifBlank { "Menu Fitur" }} (${publishedFeatures.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (publishedFeatures.isEmpty()) {
                    LiquidGlassCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.FolderSpecial, contentDescription = null, tint = VioletVivid)
                            Text("Fitur Belum Tersedia", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Tambahkan fitur di Control Panel agar tampil di sini.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                } else {
                    publishedFeatures.forEach { feature ->
                        val previewActionText = if (feature.actionLabel.isBlank() || feature.actionLabel == "Download Assets Files") {
                            "Download Package Files"
                        } else {
                            feature.actionLabel
                        }
                        val previewBadge = feature.badgeLabel.ifBlank { "VIP" }
                        LiquidGlassCard(accentGlow = CyanElectric) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CyanElectric.copy(alpha = 0.18f))
                                            .border(1.dp, CyanElectric.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = CyanElectric)
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            LiquidGlassBadge(borderColor = CyanElectric.copy(0.5f)) {
                                                Text(previewBadge, style = MaterialTheme.typography.labelSmall, color = CyanElectric)
                                            }
                                            val isPrem = feature.isPremiumTier()
                                            LiquidGlassBadge(borderColor = (if (isPrem) AmberPending else EmeraldLive).copy(0.55f)) {
                                                Text(
                                                    text = if (isPrem) "PREMIUM" else "FREE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isPrem) AmberPending else EmeraldLive
                                                )
                                            }
                                        }
                                        Text(
                                            text = feature.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFFEF4444), Color(0xFFDC2626), Color(0xFFB91C1C))
                                            )
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Download,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = previewActionText,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (appConfig.footerNote.isNotBlank()) {
                    Text(
                        text = appConfig.footerNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                // Simulated Launch App Footer
                val launchBaseText = appConfig.launchButtonText.ifBlank { "Launch App" }
                LiquidGlassActionButton(
                    onClick = {},
                    enabled = canLaunch
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RocketLaunch,
                        contentDescription = null,
                        tint = if (canLaunch) ObsidianVoid else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (canLaunch) {
                            "$launchBaseText • ${appConfig.targetAppName.ifBlank { appConfig.targetPackage }}"
                        } else {
                            "$launchBaseText (Belum Tersedia)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (canLaunch) ObsidianVoid else TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (appConfig.bottomNavEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianSurfaceElevated.copy(alpha = 0.8f))
                            .border(1.dp, brandAccent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Home, contentDescription = null, tint = brandAccent, modifier = Modifier.size(18.dp))
                            Text(appConfig.navHomeLabel.ifBlank { "Home" }, style = MaterialTheme.typography.labelSmall, color = brandAccent)
                        }
                        if (appConfig.showModulesTab) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                Text(appConfig.navModulesLabel.ifBlank { "Modules" }, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        if (appConfig.showHistoryTab) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                Text(appConfig.navHistoryLabel.ifBlank { "History" }, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        if (appConfig.showProfileTab) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                Text(appConfig.navProfileLabel.ifBlank { "Profile" }, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Direct Button to Open Real DilzzXyXit APK
            LiquidGlassActionButton(
                onClick = {
                    onDismiss()
                    onOpenRealClientApp()
                },
                enabled = true
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = ObsidianVoid)
                Text(
                    text = "Buka Langsung Apk DilzzXy XIT",
                    style = MaterialTheme.typography.labelLarge,
                    color = ObsidianVoid,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.size(16.dp))
        }
    }
}
