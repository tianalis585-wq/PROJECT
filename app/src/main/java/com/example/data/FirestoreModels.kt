package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FeatureType(val wireValue: String) {
    ASSET_ZIP("asset_zip"),
    SYSTEM_TWEAK("system_tweak"),
    FPS_LOCK("fps_lock"),
    RAM_BOOST("ram_boost"),
    DNS_OPTIMIZER("dns_optimizer"),
    BACKUP_DATA("backup_data"),
    LOADING("loading"),
    PROXY("proxy"),
    CLEAR_CACHE("clear_cache"),
    CUSTOM("custom");

    companion object {
        fun fromWire(raw: String?): FeatureType =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: CUSTOM
    }
}

enum class BannerMediaType(val wireValue: String) {
    IMAGE("image"),
    VIDEO("video");

    companion object {
        fun fromWire(raw: String?): BannerMediaType =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: IMAGE
    }
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val appTitle: String = "DilzzXy XIT",
    val betaTag: String = "PATCH",
    val targetPackage: String = "",
    val targetAppName: String = "",
    val bgmUrl: String = "",
    val bgmTitle: String = "",
    val bgmEnabled: Boolean = false,
    val appLogoUrl: String = "",
    val controlLogoUrl: String = "",
    val accentColorKey: String = "cyan",
    val featureSectionTitle: String = "Menu Fitur",
    val launchButtonText: String = "Launch App",
    val footerNote: String = "",
    val bannerIntervalSec: Long = 5L,
    val latestVersionCode: Long = 1L,
    val latestVersionName: String = "1.0",
    val minSupportedVersionCode: Long = 1L,
    val forceUpdate: Boolean = false,
    val updateTitle: String = "Update DilzzXy XIT Tersedia",
    val updateMessage: String = "Versi baru sudah tersedia di server. Silakan perbarui aplikasi untuk mendapatkan perubahan terbaru.",
    val updateUrl: String = "",
    val bottomNavEnabled: Boolean = true,
    val navHomeLabel: String = "Home",
    val navModulesLabel: String = "Modules",
    val navHistoryLabel: String = "History",
    val navProfileLabel: String = "Profile",
    val showModulesTab: Boolean = true,
    val showHistoryTab: Boolean = true,
    val showProfileTab: Boolean = true,
    val modulesInfoTitle: String = "Informasi Modules",
    val modulesInfoBody: String = "Unduh module tambahan sesuai kebutuhan perangkat Anda. Module aktif akan diterapkan otomatis dengan overlay ringan sebelum aplikasi diluncurkan.",
    val introVideoEnabled: Boolean = false,
    val introVideoUrl: String = "",
    val introDurationSec: Long = 4L,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BannerItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val imageUrl: String = "",
    val mediaType: String = BannerMediaType.IMAGE.wireValue,
    val videoUrl: String = "",
    val orderIndex: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMediaType(): BannerMediaType = BannerMediaType.fromWire(mediaType)
}

@Keep
@IgnoreExtraProperties
data class FeatureItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val iconKey: String = "bolt",
    val featureType: String = FeatureType.CUSTOM.wireValue,
    val actionLabel: String = "Download Package Files",
    val assetZipUrl: String = "",
    val targetSubfolder: String = "",
    val proxyHost: String = "",
    val proxyPort: Long = 0L,
    val orderIndex: Long = 0L,
    val published: Boolean = true,
    // Extended pipeline & performance fields synced from Control Panel
    val uploadMethod: String = "local_bridge",
    val zipSourcePath: String = "/sdcard/Download/DILZZXYXIT/file.zip",
    val copyTargetDir: String = "/sdcard/Android/data",
    val copyFlowMode: String = "auto_all",
    val overwriteExisting: Boolean = true,
    val useShizukuCopy: Boolean = true,
    val autoLaunchEnabled: Boolean = false,
    val autoLaunchPackage: String = "",
    val autoLaunchDelayMs: Long = 600L,
    val dpiEnabled: Boolean = false,
    val dpiValue: Int = 411,
    val animationScale: Float = 0.5f,
    val pointerSpeed: Int = 4,
    val refreshRateHz: Int = 120,
    val touchGlidePreset: String = "ultra_smooth",
    val loadingDurationMs: Long = 1500L,
    val fpsTarget: Int = 120,
    val dnsHost: String = "dns.google",
    val badgeLabel: String = "",
    val accentColorKey: String = "cyan",
    val confirmBeforeRun: Boolean = false,
    val hapticFeedback: Boolean = true,
    val templateTitle: String = "",
    val templateSubtitle: String = "",
    val templatePresetsJson: String = "",
    val featureTier: String = "free",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): FeatureType = FeatureType.fromWire(featureType)
    fun isPremiumTier(): Boolean = featureTier.equals("premium", ignoreCase = true)

    fun resolvedTemplateOptions(): List<FeatureTemplateOption> {
        val parsed = FeatureTemplateCodec.decode(templatePresetsJson)
        if (parsed.isNotEmpty()) return parsed
        return listOf(
            FeatureTemplateOption(
                id = "default_active",
                label = "Mode Optimal • ${refreshRateHz}Hz",
                description = "Kecepatan gestur ${animationScale}x, respons layar licin.",
                dpiEnabled = dpiEnabled,
                dpiValue = dpiValue,
                animationScale = animationScale,
                pointerSpeed = pointerSpeed,
                refreshRateHz = refreshRateHz,
                touchGlidePreset = touchGlidePreset,
                dnsHost = if (resolvedType() == FeatureType.DNS_OPTIMIZER) dnsHost else ""
            ),
            FeatureTemplateOption(
                id = "default_gaming",
                label = "Sensitivitas Tinggi • 120 FPS",
                description = "Maksimalkan kelicinan layar dan stabilitas frame.",
                dpiEnabled = dpiEnabled,
                dpiValue = dpiValue.coerceAtLeast(450),
                animationScale = 0.25f,
                pointerSpeed = 6,
                refreshRateHz = 120,
                touchGlidePreset = "ultra_smooth",
                dnsHost = ""
            ),
            FeatureTemplateOption(
                id = "default_safe",
                label = "Mode Seimbang • 60 FPS",
                description = "Pengaturan ringan dengan sentuhan responsif.",
                dpiEnabled = false,
                dpiValue = 411,
                animationScale = 0.5f,
                pointerSpeed = 3,
                refreshRateHz = 60,
                touchGlidePreset = "standard",
                dnsHost = ""
            )
        )
    }
}

data class FeatureTemplateOption(
    val id: String,
    val label: String,
    val description: String = "",
    val dpiEnabled: Boolean = false,
    val dpiValue: Int = 411,
    val animationScale: Float = 0.5f,
    val pointerSpeed: Int = 4,
    val refreshRateHz: Int = 120,
    val touchGlidePreset: String = "ultra_smooth",
    val dnsHost: String = ""
)

object FeatureTemplateCodec {
    fun decode(json: String): List<FeatureTemplateOption> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val label = o.optString("label", "").trim()
                    if (label.isBlank()) continue
                    add(
                        FeatureTemplateOption(
                            id = o.optString("id", "opt_$i"),
                            label = label,
                            description = o.optString("description", ""),
                            dpiEnabled = o.optBoolean("dpiEnabled", false),
                            dpiValue = o.optInt("dpiValue", 411),
                            animationScale = o.optDouble("animationScale", 0.5).toFloat(),
                            pointerSpeed = o.optInt("pointerSpeed", 4),
                            refreshRateHz = o.optInt("refreshRateHz", 120),
                            touchGlidePreset = o.optString("touchGlidePreset", "ultra_smooth"),
                            dnsHost = o.optString("dnsHost", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class SystemTweakConfig(
    @DocumentId val id: String = "",
    val dpiEnabled: Boolean = false,
    val dpiValue: Int = 411,
    val animationScale: Float = 0.5f,
    val gestureSensitivity: String = "fast",
    val pointerSpeed: Int = 5,
    val refreshRateHz: Int = 120,
    val touchGlidePreset: String = "ultra_smooth",
    val disableTouchDelay: Boolean = true,
    val gpuRenderBoost: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlacklistEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val blocked: Boolean = false,
    val reason: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModuleItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val infoText: String = "",
    val category: String = "Umum",
    val formatTag: String = "ZIP",
    val fileSizeBytes: Long = 0L,
    val uploadedDateText: String = "",
    val downloadUrl: String = "",
    val zipSourcePath: String = "/sdcard/Download/DILZZXYXIT/file.zip",
    val copyTargetDir: String = "/sdcard/Android/data",
    val targetPackage: String = "",
    val tier: String = "free",
    val dpiEnabled: Boolean = false,
    val dpiValue: Int = 411,
    val refreshRateHz: Int = 120,
    val animationScale: Float = 0.5f,
    val pointerSpeed: Int = 4,
    val orderIndex: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isPremiumTier(): Boolean = tier.equals("premium", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class ActivityHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actionType: String = "feature",
    val title: String = "",
    val detail: String = "",
    val sizeBytes: Long = 0L,
    val status: String = "success",
    val timestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val membershipTier: String = "free",
    val premiumExpiresAtMs: Long = 0L,
    val bio: String = "",
    val avatarUrl: String = "",
    val customCardsJson: String = "[]",
    val lockedDeviceId: String = "",
    val boundDeviceIds: List<String> = emptyList(),
    val maxAllowedDevices: Int = 3,
    val accountLocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isPremiumActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!membershipTier.equals("premium", ignoreCase = true)) return false
        return premiumExpiresAtMs == 0L || premiumExpiresAtMs > nowMs
    }

    fun effectiveMaxDevices(): Int = maxAllowedDevices.coerceIn(1, 20)

    fun resolvedBoundDevices(): List<String> {
        val combined = linkedSetOf<String>()
        if (lockedDeviceId.isNotBlank()) combined.add(lockedDeviceId.trim())
        boundDeviceIds.forEach { raw ->
            val clean = raw.trim()
            if (clean.isNotBlank()) combined.add(clean)
        }
        return combined.toList()
    }
}

data class ProfileCardItem(
    val id: String,
    val title: String,
    val value: String,
    val accentColorKey: String = "cyan"
)

object ProfileCardCodec {
    fun decode(json: String): List<ProfileCardItem> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "").trim()
                    val value = o.optString("value", "").trim()
                    if (title.isBlank() && value.isBlank()) continue
                    add(
                        ProfileCardItem(
                            id = o.optString("id", "card_$i"),
                            title = title,
                            value = value,
                            accentColorKey = o.optString("accentColorKey", "cyan")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encode(cards: List<ProfileCardItem>): String {
        val arr = org.json.JSONArray()
        cards.forEach { card ->
            if (card.title.isNotBlank() || card.value.isNotBlank()) {
                arr.put(
                    org.json.JSONObject().apply {
                        put("id", card.id)
                        put("title", card.title.trim().take(50))
                        put("value", card.value.trim().take(160))
                        put("accentColorKey", card.accentColorKey)
                    }
                )
            }
        }
        return arr.toString()
    }
}

@Keep
@IgnoreExtraProperties
data class LocalSetting(
    @DocumentId val id: String = "",
    val userId: String = "",
    val proxyHost: String = "127.0.0.1",
    val proxyPort: Long = 8080L,
    val proxyEnabled: Boolean = false,
    val loadingDurationMs: Long = 1800L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
