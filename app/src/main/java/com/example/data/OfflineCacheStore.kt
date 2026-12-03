package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Penyimpanan cache privat MODE_PRIVATE untuk fallback saat jaringan terputus/offline.
 * Data akun (profil & status blacklist) dipisah per UID agar tidak terjadi kebocoran lintas akun.
 */
class OfflineCacheStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveAppConfig(config: AppConfig) {
        val json = JSONObject().apply {
            put("appTitle", config.appTitle)
            put("betaTag", config.betaTag)
            put("targetPackage", config.targetPackage)
            put("targetAppName", config.targetAppName)
            put("bgmUrl", config.bgmUrl)
            put("bgmTitle", config.bgmTitle)
            put("bgmEnabled", config.bgmEnabled)
            put("appLogoUrl", config.appLogoUrl)
            put("controlLogoUrl", config.controlLogoUrl)
            put("accentColorKey", config.accentColorKey)
            put("featureSectionTitle", config.featureSectionTitle)
            put("launchButtonText", config.launchButtonText)
            put("footerNote", config.footerNote)
            put("bannerIntervalSec", config.bannerIntervalSec)
            put("latestVersionCode", config.latestVersionCode)
            put("latestVersionName", config.latestVersionName)
            put("minSupportedVersionCode", config.minSupportedVersionCode)
            put("forceUpdate", config.forceUpdate)
            put("updateTitle", config.updateTitle)
            put("updateMessage", config.updateMessage)
            put("updateUrl", config.updateUrl)
            put("bottomNavEnabled", config.bottomNavEnabled)
            put("navHomeLabel", config.navHomeLabel)
            put("navModulesLabel", config.navModulesLabel)
            put("navHistoryLabel", config.navHistoryLabel)
            put("navProfileLabel", config.navProfileLabel)
            put("showModulesTab", config.showModulesTab)
            put("showHistoryTab", config.showHistoryTab)
            put("showProfileTab", config.showProfileTab)
            put("modulesInfoTitle", config.modulesInfoTitle)
            put("modulesInfoBody", config.modulesInfoBody)
            put("introVideoEnabled", config.introVideoEnabled)
            put("introVideoUrl", config.introVideoUrl)
            put("introDurationSec", config.introDurationSec)
        }
        prefs.edit().putString(KEY_APP_CONFIG, json.toString()).apply()
    }

    fun loadAppConfig(): AppConfig? {
        val raw = prefs.getString(KEY_APP_CONFIG, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            AppConfig(
                id = "global",
                appTitle = o.optString("appTitle", "DilzzXy XIT"),
                betaTag = o.optString("betaTag", "PATCH"),
                targetPackage = o.optString("targetPackage", ""),
                targetAppName = o.optString("targetAppName", ""),
                bgmUrl = o.optString("bgmUrl", ""),
                bgmTitle = o.optString("bgmTitle", ""),
                bgmEnabled = o.optBoolean("bgmEnabled", false),
                appLogoUrl = o.optString("appLogoUrl", ""),
                controlLogoUrl = o.optString("controlLogoUrl", ""),
                accentColorKey = o.optString("accentColorKey", "cyan"),
                featureSectionTitle = o.optString("featureSectionTitle", "Menu Fitur"),
                launchButtonText = o.optString("launchButtonText", "Launch App"),
                footerNote = o.optString("footerNote", ""),
                bannerIntervalSec = o.optLong("bannerIntervalSec", 5L),
                latestVersionCode = o.optLong("latestVersionCode", 1L),
                latestVersionName = o.optString("latestVersionName", "1.0"),
                minSupportedVersionCode = o.optLong("minSupportedVersionCode", 1L),
                forceUpdate = o.optBoolean("forceUpdate", false),
                updateTitle = o.optString("updateTitle", "Update DilzzXy XIT Tersedia"),
                updateMessage = o.optString("updateMessage", "Versi baru tersedia di server."),
                updateUrl = o.optString("updateUrl", ""),
                bottomNavEnabled = o.optBoolean("bottomNavEnabled", true),
                navHomeLabel = o.optString("navHomeLabel", "Home"),
                navModulesLabel = o.optString("navModulesLabel", "Modules"),
                navHistoryLabel = o.optString("navHistoryLabel", "History"),
                navProfileLabel = o.optString("navProfileLabel", "Profile"),
                showModulesTab = o.optBoolean("showModulesTab", true),
                showHistoryTab = o.optBoolean("showHistoryTab", true),
                showProfileTab = o.optBoolean("showProfileTab", true),
                modulesInfoTitle = o.optString("modulesInfoTitle", "Informasi Modules"),
                modulesInfoBody = o.optString("modulesInfoBody", ""),
                introVideoEnabled = o.optBoolean("introVideoEnabled", false),
                introVideoUrl = o.optString("introVideoUrl", ""),
                introDurationSec = o.optLong("introDurationSec", 4L).coerceIn(2L, 20L)
            )
        }.getOrNull()
    }

    fun saveSystemTweak(tweak: SystemTweakConfig) {
        val json = JSONObject().apply {
            put("dpiEnabled", tweak.dpiEnabled)
            put("dpiValue", tweak.dpiValue)
            put("animationScale", tweak.animationScale.toDouble())
            put("gestureSensitivity", tweak.gestureSensitivity)
            put("pointerSpeed", tweak.pointerSpeed)
            put("refreshRateHz", tweak.refreshRateHz)
            put("touchGlidePreset", tweak.touchGlidePreset)
            put("disableTouchDelay", tweak.disableTouchDelay)
            put("gpuRenderBoost", tweak.gpuRenderBoost)
        }
        prefs.edit().putString(KEY_TWEAK, json.toString()).apply()
    }

    fun loadSystemTweak(): SystemTweakConfig? {
        val raw = prefs.getString(KEY_TWEAK, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            SystemTweakConfig(
                dpiEnabled = o.optBoolean("dpiEnabled", false),
                dpiValue = o.optInt("dpiValue", 411),
                animationScale = o.optDouble("animationScale", 0.5).toFloat(),
                gestureSensitivity = o.optString("gestureSensitivity", "fast"),
                pointerSpeed = o.optInt("pointerSpeed", 5),
                refreshRateHz = o.optInt("refreshRateHz", 120),
                touchGlidePreset = o.optString("touchGlidePreset", "ultra_smooth"),
                disableTouchDelay = o.optBoolean("disableTouchDelay", true),
                gpuRenderBoost = o.optBoolean("gpuRenderBoost", true)
            )
        }.getOrNull()
    }

    fun saveBanners(list: List<BannerItem>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("imageUrl", b.imageUrl)
                    put("mediaType", b.mediaType)
                    put("videoUrl", b.videoUrl)
                    put("orderIndex", b.orderIndex)
                    put("published", b.published)
                }
            )
        }
        prefs.edit().putString(KEY_BANNERS, arr.toString()).apply()
    }

    fun loadBanners(): List<BannerItem>? {
        val raw = prefs.getString(KEY_BANNERS, null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        BannerItem(
                            id = o.optString("id", "cached_banner_$i"),
                            title = o.optString("title", ""),
                            imageUrl = o.optString("imageUrl", ""),
                            mediaType = o.optString("mediaType", "image"),
                            videoUrl = o.optString("videoUrl", ""),
                            orderIndex = o.optLong("orderIndex", i.toLong()),
                            published = o.optBoolean("published", true)
                        )
                    )
                }
            }
        }.getOrNull()
    }

    fun saveFeatures(list: List<FeatureItem>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("title", f.title)
                    put("subtitle", f.subtitle)
                    put("iconKey", f.iconKey)
                    put("featureType", f.featureType)
                    put("actionLabel", f.actionLabel)
                    put("assetZipUrl", f.assetZipUrl)
                    put("targetSubfolder", f.targetSubfolder)
                    put("proxyHost", f.proxyHost)
                    put("proxyPort", f.proxyPort)
                    put("orderIndex", f.orderIndex)
                    put("published", f.published)
                    put("uploadMethod", f.uploadMethod)
                    put("zipSourcePath", f.zipSourcePath)
                    put("copyTargetDir", f.copyTargetDir)
                    put("copyFlowMode", f.copyFlowMode)
                    put("overwriteExisting", f.overwriteExisting)
                    put("useShizukuCopy", f.useShizukuCopy)
                    put("autoLaunchEnabled", f.autoLaunchEnabled)
                    put("autoLaunchPackage", f.autoLaunchPackage)
                    put("autoLaunchDelayMs", f.autoLaunchDelayMs)
                    put("dpiEnabled", f.dpiEnabled)
                    put("dpiValue", f.dpiValue)
                    put("animationScale", f.animationScale.toDouble())
                    put("pointerSpeed", f.pointerSpeed)
                    put("refreshRateHz", f.refreshRateHz)
                    put("touchGlidePreset", f.touchGlidePreset)
                    put("loadingDurationMs", f.loadingDurationMs)
                    put("fpsTarget", f.fpsTarget)
                    put("dnsHost", f.dnsHost)
                    put("badgeLabel", f.badgeLabel)
                    put("accentColorKey", f.accentColorKey)
                    put("confirmBeforeRun", f.confirmBeforeRun)
                    put("hapticFeedback", f.hapticFeedback)
                    put("templateTitle", f.templateTitle)
                    put("templateSubtitle", f.templateSubtitle)
                    put("templatePresetsJson", f.templatePresetsJson)
                    put("featureTier", f.featureTier)
                }
            )
        }
        prefs.edit().putString(KEY_FEATURES, arr.toString()).apply()
    }

    fun loadFeatures(): List<FeatureItem>? {
        val raw = prefs.getString(KEY_FEATURES, null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        FeatureItem(
                            id = o.optString("id", "cached_feat_$i"),
                            title = o.optString("title", ""),
                            subtitle = o.optString("subtitle", ""),
                            iconKey = o.optString("iconKey", "bolt"),
                            featureType = o.optString("featureType", "custom"),
                            actionLabel = o.optString("actionLabel", "Download Package Files"),
                            assetZipUrl = o.optString("assetZipUrl", ""),
                            targetSubfolder = o.optString("targetSubfolder", ""),
                            proxyHost = o.optString("proxyHost", ""),
                            proxyPort = o.optLong("proxyPort", 0L),
                            orderIndex = o.optLong("orderIndex", i.toLong()),
                            published = o.optBoolean("published", true),
                            uploadMethod = o.optString("uploadMethod", "cloud_url"),
                            zipSourcePath = o.optString("zipSourcePath", "/sdcard/Download/DILZZXYXIT/file.zip"),
                            copyTargetDir = o.optString("copyTargetDir", "/sdcard/Android/data"),
                            copyFlowMode = o.optString("copyFlowMode", "auto_all"),
                            overwriteExisting = o.optBoolean("overwriteExisting", true),
                            useShizukuCopy = o.optBoolean("useShizukuCopy", true),
                            autoLaunchEnabled = o.optBoolean("autoLaunchEnabled", false),
                            autoLaunchPackage = o.optString("autoLaunchPackage", ""),
                            autoLaunchDelayMs = o.optLong("autoLaunchDelayMs", 600L),
                            dpiEnabled = o.optBoolean("dpiEnabled", false),
                            dpiValue = o.optInt("dpiValue", 411),
                            animationScale = o.optDouble("animationScale", 0.5).toFloat(),
                            pointerSpeed = o.optInt("pointerSpeed", 4),
                            refreshRateHz = o.optInt("refreshRateHz", 120),
                            touchGlidePreset = o.optString("touchGlidePreset", "ultra_smooth"),
                            loadingDurationMs = o.optLong("loadingDurationMs", 1500L),
                            fpsTarget = o.optInt("fpsTarget", 120),
                            dnsHost = o.optString("dnsHost", "dns.google"),
                            badgeLabel = o.optString("badgeLabel", ""),
                            accentColorKey = o.optString("accentColorKey", "cyan"),
                            confirmBeforeRun = o.optBoolean("confirmBeforeRun", false),
                            hapticFeedback = o.optBoolean("hapticFeedback", true),
                            templateTitle = o.optString("templateTitle", ""),
                            templateSubtitle = o.optString("templateSubtitle", ""),
                            templatePresetsJson = o.optString("templatePresetsJson", ""),
                            featureTier = o.optString("featureTier", "free")
                        )
                    )
                }
            }
        }.getOrNull()
    }

    fun saveModules(list: List<ModuleItem>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("description", m.description)
                    put("infoText", m.infoText)
                    put("category", m.category)
                    put("formatTag", m.formatTag)
                    put("fileSizeBytes", m.fileSizeBytes)
                    put("uploadedDateText", m.uploadedDateText)
                    put("downloadUrl", m.downloadUrl)
                    put("zipSourcePath", m.zipSourcePath)
                    put("copyTargetDir", m.copyTargetDir)
                    put("targetPackage", m.targetPackage)
                    put("tier", m.tier)
                    put("dpiEnabled", m.dpiEnabled)
                    put("dpiValue", m.dpiValue)
                    put("refreshRateHz", m.refreshRateHz)
                    put("animationScale", m.animationScale.toDouble())
                    put("pointerSpeed", m.pointerSpeed)
                    put("orderIndex", m.orderIndex)
                    put("published", m.published)
                }
            )
        }
        prefs.edit().putString(KEY_MODULES, arr.toString()).apply()
    }

    fun loadModules(): List<ModuleItem>? {
        val raw = prefs.getString(KEY_MODULES, null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ModuleItem(
                            id = o.optString("id", "cached_mod_$i"),
                            title = o.optString("title", ""),
                            description = o.optString("description", ""),
                            infoText = o.optString("infoText", ""),
                            category = o.optString("category", "Umum"),
                            formatTag = o.optString("formatTag", "ZIP"),
                            fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                            uploadedDateText = o.optString("uploadedDateText", ""),
                            downloadUrl = o.optString("downloadUrl", ""),
                            zipSourcePath = o.optString("zipSourcePath", "/sdcard/Download/DILZZXYXIT/file.zip"),
                            copyTargetDir = o.optString("copyTargetDir", "/sdcard/Android/data"),
                            targetPackage = o.optString("targetPackage", ""),
                            tier = o.optString("tier", "free"),
                            dpiEnabled = o.optBoolean("dpiEnabled", false),
                            dpiValue = o.optInt("dpiValue", 411),
                            refreshRateHz = o.optInt("refreshRateHz", 120),
                            animationScale = o.optDouble("animationScale", 0.5).toFloat(),
                            pointerSpeed = o.optInt("pointerSpeed", 4),
                            orderIndex = o.optLong("orderIndex", i.toLong()),
                            published = o.optBoolean("published", true)
                        )
                    )
                }
            }
        }.getOrNull()
    }

    fun saveUserProfile(uid: String, profile: UserProfile) {
        if (uid.isBlank()) return
        val json = JSONObject().apply {
            put("id", profile.id.ifBlank { uid })
            put("userId", profile.userId.ifBlank { uid })
            put("displayName", profile.displayName)
            put("email", profile.email)
            put("deviceModel", profile.deviceModel)
            put("androidVersion", profile.androidVersion)
            put("membershipTier", profile.membershipTier)
            put("premiumExpiresAtMs", profile.premiumExpiresAtMs)
            put("bio", profile.bio)
            put("avatarUrl", profile.avatarUrl)
            put("customCardsJson", profile.customCardsJson)
            put("lockedDeviceId", profile.lockedDeviceId)
            put("boundDeviceIds", JSONArray(profile.boundDeviceIds))
            put("maxAllowedDevices", profile.effectiveMaxDevices())
            put("accountLocked", profile.accountLocked)
        }
        prefs.edit().putString("${KEY_USER_PROFILE_PREFIX}$uid", json.toString()).apply()
    }

    fun loadUserProfile(uid: String): UserProfile? {
        if (uid.isBlank()) return null
        val raw = prefs.getString("${KEY_USER_PROFILE_PREFIX}$uid", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val boundArr = o.optJSONArray("boundDeviceIds")
            val boundList = buildList {
                if (boundArr != null) {
                    for (i in 0 until boundArr.length()) {
                        val entry = boundArr.optString(i, "").trim()
                        if (entry.isNotBlank()) add(entry)
                    }
                }
            }
            UserProfile(
                id = o.optString("id", uid),
                userId = o.optString("userId", uid),
                displayName = o.optString("displayName", "Member DilzzXyXit"),
                email = o.optString("email", ""),
                deviceModel = o.optString("deviceModel", ""),
                androidVersion = o.optString("androidVersion", ""),
                membershipTier = o.optString("membershipTier", "free"),
                premiumExpiresAtMs = o.optLong("premiumExpiresAtMs", 0L),
                bio = o.optString("bio", ""),
                avatarUrl = o.optString("avatarUrl", ""),
                customCardsJson = o.optString("customCardsJson", "[]"),
                lockedDeviceId = o.optString("lockedDeviceId", ""),
                boundDeviceIds = boundList,
                maxAllowedDevices = o.optInt("maxAllowedDevices", 3).coerceIn(1, 20),
                accountLocked = o.optBoolean("accountLocked", false)
            )
        }.getOrNull()
    }

    fun saveBlacklistStatus(uid: String, blocked: Boolean, reason: String) {
        if (uid.isBlank()) return
        prefs.edit()
            .putBoolean("${KEY_BLACKLIST_BLOCKED_PREFIX}$uid", blocked)
            .putString("${KEY_BLACKLIST_REASON_PREFIX}$uid", reason)
            .apply()
    }

    fun isCachedBlocked(uid: String): Pair<Boolean, String> {
        if (uid.isBlank()) return false to ""
        val blocked = prefs.getBoolean("${KEY_BLACKLIST_BLOCKED_PREFIX}$uid", false)
        val reason = prefs.getString("${KEY_BLACKLIST_REASON_PREFIX}$uid", "").orEmpty()
        return blocked to reason
    }

    fun clearUserSessionCaches(uid: String) {
        if (uid.isBlank()) return
        prefs.edit()
            .remove("${KEY_USER_PROFILE_PREFIX}$uid")
            // Sengaja biarkan status blacklist tercatat hanya sampai verifikasi ulang online sukses
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "dilzz_offline_cache_v2"
        const val KEY_APP_CONFIG = "app_config"
        const val KEY_TWEAK = "system_tweak"
        const val KEY_BANNERS = "banners"
        const val KEY_FEATURES = "features"
        const val KEY_MODULES = "modules"
        const val KEY_USER_PROFILE_PREFIX = "user_profile_"
        const val KEY_BLACKLIST_BLOCKED_PREFIX = "blacklist_blocked_"
        const val KEY_BLACKLIST_REASON_PREFIX = "blacklist_reason_"
    }
}
