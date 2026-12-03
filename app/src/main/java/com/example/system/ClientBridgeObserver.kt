package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Environment
import android.os.FileObserver
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.AppConfig
import com.example.data.BannerItem
import com.example.data.FeatureItem
import com.example.data.ModuleItem
import com.example.data.SystemTweakConfig
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class ClientBridgeSnapshot(
    val updatedAtMs: Long = 0L,
    val appConfig: AppConfig = AppConfig(),
    val banners: List<BannerItem> = emptyList(),
    val features: List<FeatureItem> = emptyList(),
    val modules: List<ModuleItem> = emptyList(),
    val systemTweak: SystemTweakConfig = SystemTweakConfig()
)

object ClientBridgeObserver {
    const val ACTION_BRIDGE_UPDATED = "panel.dilzzxyxit.com.ACTION_SYNC_BRIDGE"
    private const val FOLDER_NAME = "DILZZXYXIT"
    private const val BRIDGE_FILE_NAME = "control_bridge.json"
    private const val TAG = "ClientBridgeObserver"

    private const val BRIDGE_SIG_VERSION = 2
    private const val BRIDGE_DOMAIN = "panel.dilzzxyxit.com|dilzz_bridge_v2|hmac_guard_9f4c"

    fun getBridgeFolder(): File {
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(downloads, FOLDER_NAME)
    }

    fun getBridgeFile(): File = File(getBridgeFolder(), BRIDGE_FILE_NAME)

    private fun computeBridgeHmac(payloadRaw: String): String {
        val keyBytes = MessageDigest.getInstance("SHA-256")
            .digest(BRIDGE_DOMAIN.toByteArray(Charsets.UTF_8))
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
        val raw = mac.doFinal(payloadRaw.toByteArray(Charsets.UTF_8))
        return raw.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    fun readSnapshot(): ClientBridgeSnapshot? {
        val file = getBridgeFile()
        if (!file.exists() || !file.isFile) return null
        return try {
            val envelope = JSONObject(file.readText())
            if (envelope.optInt("bridgeVersion", 0) != BRIDGE_SIG_VERSION) {
                Log.w(TAG, "Unsigned bridge payload rejected.")
                return null
            }
            val payloadRaw = envelope.optString("payloadRaw", "")
            val sig = envelope.optString("bridgeSig", "")
            if (payloadRaw.isBlank() || sig.isBlank()) {
                Log.w(TAG, "Empty signed bridge payload rejected.")
                return null
            }
            val expectedSig = computeBridgeHmac(payloadRaw)
            if (!constantTimeEquals(expectedSig, sig)) {
                Log.w(TAG, "Tampered control_bridge.json HMAC mismatch rejected.")
                return null
            }
            val root = JSONObject(payloadRaw)
            val updatedAtMs = root.optLong("updatedAtMs", 1L)
            val cfgObj = root.optJSONObject("appConfig")
            val appConfig = if (cfgObj != null) {
                AppConfig(
                    id = "global",
                    appTitle = cfgObj.optString("appTitle", "DilzzXy XIT"),
                    betaTag = cfgObj.optString("betaTag", "PATCH"),
                    targetPackage = cfgObj.optString("targetPackage", ""),
                    targetAppName = cfgObj.optString("targetAppName", ""),
                    bgmUrl = cfgObj.optString("bgmUrl", ""),
                    bgmTitle = cfgObj.optString("bgmTitle", ""),
                    bgmEnabled = cfgObj.optBoolean("bgmEnabled", false),
                    appLogoUrl = cfgObj.optString("appLogoUrl", ""),
                    controlLogoUrl = cfgObj.optString("controlLogoUrl", ""),
                    accentColorKey = cfgObj.optString("accentColorKey", "cyan"),
                    featureSectionTitle = cfgObj.optString("featureSectionTitle", "Menu Fitur"),
                    launchButtonText = cfgObj.optString("launchButtonText", "Launch App"),
                    footerNote = cfgObj.optString("footerNote", ""),
                    bannerIntervalSec = cfgObj.optLong("bannerIntervalSec", 5L),
                    latestVersionCode = cfgObj.optLong("latestVersionCode", 1L),
                    latestVersionName = cfgObj.optString("latestVersionName", "1.0"),
                    minSupportedVersionCode = cfgObj.optLong("minSupportedVersionCode", 1L),
                    forceUpdate = cfgObj.optBoolean("forceUpdate", false),
                    updateTitle = cfgObj.optString("updateTitle", "Update DilzzXy XIT Tersedia"),
                    updateMessage = cfgObj.optString("updateMessage", "Versi baru sudah tersedia di server. Silakan perbarui aplikasi untuk mendapatkan perubahan terbaru."),
                    updateUrl = cfgObj.optString("updateUrl", ""),
                    bottomNavEnabled = cfgObj.optBoolean("bottomNavEnabled", true),
                    navHomeLabel = cfgObj.optString("navHomeLabel", "Home"),
                    navModulesLabel = cfgObj.optString("navModulesLabel", "Modules"),
                    navHistoryLabel = cfgObj.optString("navHistoryLabel", "History"),
                    navProfileLabel = cfgObj.optString("navProfileLabel", "Profile"),
                    showModulesTab = cfgObj.optBoolean("showModulesTab", true),
                    showHistoryTab = cfgObj.optBoolean("showHistoryTab", true),
                    showProfileTab = cfgObj.optBoolean("showProfileTab", true),
                    modulesInfoTitle = cfgObj.optString("modulesInfoTitle", "Informasi Modules"),
                    modulesInfoBody = cfgObj.optString(
                        "modulesInfoBody",
                        "Unduh module tambahan sesuai kebutuhan perangkat Anda. Module aktif akan diterapkan otomatis dengan overlay ringan sebelum aplikasi diluncurkan."
                    ),
                    introVideoEnabled = cfgObj.optBoolean("introVideoEnabled", false),
                    introVideoUrl = cfgObj.optString("introVideoUrl", ""),
                    introDurationSec = cfgObj.optLong("introDurationSec", 4L).coerceIn(2L, 20L)
                )
            } else {
                AppConfig()
            }

            val bannersArr = root.optJSONArray("banners") ?: JSONArray()
            val banners = buildList {
                for (i in 0 until bannersArr.length()) {
                    val o = bannersArr.optJSONObject(i) ?: continue
                    add(
                        BannerItem(
                            id = o.optString("id", "local_banner_$i"),
                            title = o.optString("title", ""),
                            imageUrl = o.optString("imageUrl", ""),
                            mediaType = o.optString("mediaType", "image"),
                            videoUrl = o.optString("videoUrl", ""),
                            orderIndex = o.optLong("orderIndex", i.toLong()),
                            published = o.optBoolean("published", true)
                        )
                    )
                }
            }.sortedBy { it.orderIndex }

            val featuresArr = root.optJSONArray("features") ?: JSONArray()
            val features = buildList {
                for (i in 0 until featuresArr.length()) {
                    val o = featuresArr.optJSONObject(i) ?: continue
                    add(
                        FeatureItem(
                            id = o.optString("id", "local_feat_$i"),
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
                            uploadMethod = o.optString("uploadMethod", "local_bridge"),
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
            }.sortedBy { it.orderIndex }

            val modulesArr = root.optJSONArray("modules") ?: JSONArray()
            val modules = buildList {
                for (i in 0 until modulesArr.length()) {
                    val o = modulesArr.optJSONObject(i) ?: continue
                    add(
                        ModuleItem(
                            id = o.optString("id", "local_mod_$i"),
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
            }.sortedBy { it.orderIndex }

            val tweakObj = root.optJSONObject("systemTweak")
            val tweak = if (tweakObj != null) {
                SystemTweakConfig(
                    dpiEnabled = tweakObj.optBoolean("dpiEnabled", false),
                    dpiValue = tweakObj.optInt("dpiValue", 411),
                    animationScale = tweakObj.optDouble("animationScale", 0.5).toFloat(),
                    gestureSensitivity = tweakObj.optString("gestureSensitivity", "fast"),
                    pointerSpeed = tweakObj.optInt("pointerSpeed", 5),
                    refreshRateHz = tweakObj.optInt("refreshRateHz", 120),
                    touchGlidePreset = tweakObj.optString("touchGlidePreset", "ultra_smooth"),
                    disableTouchDelay = tweakObj.optBoolean("disableTouchDelay", true),
                    gpuRenderBoost = tweakObj.optBoolean("gpuRenderBoost", true)
                )
            } else {
                SystemTweakConfig()
            }

            ClientBridgeSnapshot(
                updatedAtMs = updatedAtMs,
                appConfig = appConfig,
                banners = banners,
                features = features,
                modules = modules,
                systemTweak = tweak
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading control_bridge.json: ${e.message}")
            null
        }
    }

    fun observeBridge(context: Context): Flow<ClientBridgeSnapshot?> = callbackFlow {
        val appCtx = context.applicationContext
        trySend(readSnapshot())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == ACTION_BRIDGE_UPDATED) {
                    trySend(readSnapshot())
                }
            }
        }

        val filter = IntentFilter(ACTION_BRIDGE_UPDATED)
        ContextCompat.registerReceiver(
            appCtx,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        val folder = getBridgeFolder().apply { mkdirs() }
        @Suppress("DEPRECATION")
        val fileObserver = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            object : FileObserver(folder, CLOSE_WRITE or MOVED_TO or CREATE) {
                override fun onEvent(event: Int, path: String?) {
                    if (path == null || path == BRIDGE_FILE_NAME) {
                        trySend(readSnapshot())
                    }
                }
            }
        } else {
            object : FileObserver(folder.absolutePath, CLOSE_WRITE or MOVED_TO or CREATE) {
                override fun onEvent(event: Int, path: String?) {
                    if (path == null || path == BRIDGE_FILE_NAME) {
                        trySend(readSnapshot())
                    }
                }
            }
        }

        try {
            fileObserver.startWatching()
        } catch (e: Exception) {
            Log.w(TAG, "FileObserver unavailable: ${e.message}")
        }

        awaitClose {
            try {
                appCtx.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            try {
                fileObserver.stopWatching()
            } catch (_: Exception) {
            }
        }
    }
}
