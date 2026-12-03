package com.dilzzxyxit.control.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import com.dilzzxyxit.control.data.AppConfig
import com.dilzzxyxit.control.data.BannerItem
import com.dilzzxyxit.control.data.FeatureItem
import com.dilzzxyxit.control.data.ModuleItem
import com.dilzzxyxit.control.data.SystemTweakConfig
import com.dilzzxyxit.control.data.ZipFolderSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class LocalZipStageResult(
    val filePath: String,
    val fileName: String,
    val totalBytes: Long,
    val folders: List<ZipFolderSummary>
)

/**
 * Real-time zero-login Local Bridge between Control Panel and DilzzXyXit Client
 * stored in /sdcard/Download/DILZZXYXIT/control_bridge.json.
 */
object LocalBridgeSync {
    const val CLIENT_PACKAGE = "panel.dilzzxyxit.com"
    const val ACTION_BRIDGE_UPDATED = "panel.dilzzxyxit.com.ACTION_SYNC_BRIDGE"
    const val FOLDER_NAME = "DILZZXYXIT"
    const val BRIDGE_FILE_NAME = "control_bridge.json"
    const val DEFAULT_ZIP_NAME = "file.zip"

    private const val BRIDGE_SIG_VERSION = 2
    private const val BRIDGE_DOMAIN = "panel.dilzzxyxit.com|dilzz_bridge_v2|hmac_guard_9f4c"

    fun getBridgeFolder(): File {
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(downloads, FOLDER_NAME)
    }

    fun getBridgeFile(): File = File(getBridgeFolder(), BRIDGE_FILE_NAME)

    fun getDefaultZipFile(): File = File(getBridgeFolder(), DEFAULT_ZIP_NAME)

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

    fun readState(): BridgeSnapshot {
        val file = getBridgeFile()
        if (!file.exists() || !file.isFile) return BridgeSnapshot()
        return try {
            val envelope = JSONObject(file.readText())
            val root = if (envelope.optInt("bridgeVersion", 0) == BRIDGE_SIG_VERSION) {
                val payloadRaw = envelope.optString("payloadRaw", "")
                val sig = envelope.optString("bridgeSig", "")
                if (payloadRaw.isBlank() || sig.isBlank() ||
                    !constantTimeEquals(computeBridgeHmac(payloadRaw), sig)
                ) {
                    return BridgeSnapshot()
                }
                JSONObject(payloadRaw)
            } else {
                // Reject legacy/tampered unsigned file
                return BridgeSnapshot()
            }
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

            BridgeSnapshot(
                appConfig = appConfig,
                banners = banners,
                features = features,
                modules = modules,
                systemTweak = tweak
            )
        } catch (_: Exception) {
            BridgeSnapshot()
        }
    }

    suspend fun writeState(
        context: Context,
        appConfig: AppConfig,
        banners: List<BannerItem>,
        features: List<FeatureItem>,
        modules: List<ModuleItem>,
        systemTweak: SystemTweakConfig
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val folder = getBridgeFolder()
            if (!folder.exists()) folder.mkdirs()

            val root = JSONObject().apply {
                put("updatedAtMs", System.currentTimeMillis())
                put(
                    "appConfig",
                    JSONObject().apply {
                        put("appTitle", appConfig.appTitle)
                        put("betaTag", appConfig.betaTag)
                        put("targetPackage", appConfig.targetPackage)
                        put("targetAppName", appConfig.targetAppName)
                        put("bgmUrl", appConfig.bgmUrl)
                        put("bgmTitle", appConfig.bgmTitle)
                        put("bgmEnabled", appConfig.bgmEnabled)
                        put("appLogoUrl", appConfig.appLogoUrl)
                        put("controlLogoUrl", appConfig.controlLogoUrl)
                        put("accentColorKey", appConfig.accentColorKey)
                        put("featureSectionTitle", appConfig.featureSectionTitle)
                        put("launchButtonText", appConfig.launchButtonText)
                        put("footerNote", appConfig.footerNote)
                        put("bannerIntervalSec", appConfig.bannerIntervalSec)
                        put("latestVersionCode", appConfig.latestVersionCode)
                        put("latestVersionName", appConfig.latestVersionName)
                        put("minSupportedVersionCode", appConfig.minSupportedVersionCode)
                        put("forceUpdate", appConfig.forceUpdate)
                        put("updateTitle", appConfig.updateTitle)
                        put("updateMessage", appConfig.updateMessage)
                        put("updateUrl", appConfig.updateUrl)
                        put("bottomNavEnabled", appConfig.bottomNavEnabled)
                        put("navHomeLabel", appConfig.navHomeLabel)
                        put("navModulesLabel", appConfig.navModulesLabel)
                        put("navHistoryLabel", appConfig.navHistoryLabel)
                        put("navProfileLabel", appConfig.navProfileLabel)
                        put("showModulesTab", appConfig.showModulesTab)
                        put("showHistoryTab", appConfig.showHistoryTab)
                        put("showProfileTab", appConfig.showProfileTab)
                        put("modulesInfoTitle", appConfig.modulesInfoTitle)
                        put("modulesInfoBody", appConfig.modulesInfoBody)
                        put("introVideoEnabled", appConfig.introVideoEnabled)
                        put("introVideoUrl", appConfig.introVideoUrl)
                        put("introDurationSec", appConfig.introDurationSec.coerceIn(2L, 20L))
                    }
                )
                put(
                    "systemTweak",
                    JSONObject().apply {
                        put("dpiEnabled", systemTweak.dpiEnabled)
                        put("dpiValue", systemTweak.dpiValue)
                        put("animationScale", systemTweak.animationScale.toDouble())
                        put("gestureSensitivity", systemTweak.gestureSensitivity)
                        put("pointerSpeed", systemTweak.pointerSpeed)
                        put("refreshRateHz", systemTweak.refreshRateHz)
                        put("touchGlidePreset", systemTweak.touchGlidePreset)
                        put("disableTouchDelay", systemTweak.disableTouchDelay)
                        put("gpuRenderBoost", systemTweak.gpuRenderBoost)
                    }
                )
                put(
                    "banners",
                    JSONArray().apply {
                        banners.forEach { b ->
                            put(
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
                    }
                )
                put(
                    "features",
                    JSONArray().apply {
                        features.forEach { f ->
                            put(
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
                    }
                )
                put(
                    "modules",
                    JSONArray().apply {
                        modules.forEach { m ->
                            put(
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
                    }
                )
            }

            val payloadRaw = root.toString()
            val envelope = JSONObject().apply {
                put("bridgeVersion", BRIDGE_SIG_VERSION)
                put("payloadRaw", payloadRaw)
                put("bridgeSig", computeBridgeHmac(payloadRaw))
            }

            val targetFile = getBridgeFile()
            val tempFile = File(folder, "$BRIDGE_FILE_NAME.tmp")
            tempFile.writeText(envelope.toString(2))
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            val broadcast = Intent(ACTION_BRIDGE_UPDATED).apply {
                setPackage(CLIENT_PACKAGE)
            }
            context.sendBroadcast(broadcast)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun copyPickedZipToLocalBridge(context: Context, uri: Uri): Result<LocalZipStageResult> =
        withContext(Dispatchers.IO) {
            try {
                val folder = getBridgeFolder()
                if (!folder.exists()) folder.mkdirs()

                val resolver = context.contentResolver
                var pickedName = DEFAULT_ZIP_NAME
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) pickedName = c.getString(idx) ?: DEFAULT_ZIP_NAME
                    }
                }

                val targetZip = getDefaultZipFile()
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetZip).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Tidak dapat membuka file ZIP."))

                val folders = inspectZipFile(targetZip)
                Result.success(
                    LocalZipStageResult(
                        filePath = "/sdcard/Download/DILZZXYXIT/file.zip",
                        fileName = pickedName,
                        totalBytes = targetZip.length(),
                        folders = folders
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun copyPickedMediaToLocalBridge(
        context: Context,
        uri: Uri,
        prefix: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val mediaDir = File(getBridgeFolder(), "media").apply { mkdirs() }
            val resolver = context.contentResolver
            var name = "${prefix}_${System.currentTimeMillis()}"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = "${prefix}_${c.getString(idx)?.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
                }
            }
            val dest = File(mediaDir, name)
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Gagal membaca file media."))
            Result.success(dest.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun inspectZipFile(zipFile: File): List<ZipFolderSummary> {
        val counts = linkedMapOf<String, Int>()
        val sizes = linkedMapOf<String, Long>()
        return try {
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val clean = entry.name.trimStart('/')
                    if (clean.isNotBlank() && !clean.contains("..")) {
                        val top = clean.substringBefore('/')
                        if (top.isNotBlank() && !top.startsWith("__MACOSX")) {
                            if (!entry.isDirectory) {
                                counts[top] = (counts[top] ?: 0) + 1
                                val sz = if (entry.size > 0) entry.size else 0L
                                sizes[top] = (sizes[top] ?: 0L) + sz
                            } else if (!counts.containsKey(top)) {
                                counts[top] = 0
                                sizes[top] = 0L
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            counts.entries.map { (name, count) ->
                ZipFolderSummary(name, count, sizes[name] ?: 0L)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun copyPickedModuleToLocalBridge(context: Context, uri: Uri): Result<LocalZipStageResult> =
        withContext(Dispatchers.IO) {
            try {
                val modulesDir = File(getBridgeFolder(), "modules").apply { mkdirs() }
                val resolver = context.contentResolver
                var pickedName = "module_${System.currentTimeMillis()}.zip"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            pickedName = c.getString(idx)
                                ?.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                ?: pickedName
                        }
                    }
                }
                val dest = File(modulesDir, pickedName)
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Tidak dapat membuka file module."))
                val folders = if (pickedName.endsWith(".zip", ignoreCase = true)) {
                    inspectZipFile(dest)
                } else emptyList()
                Result.success(
                    LocalZipStageResult(
                        filePath = dest.absolutePath,
                        fileName = pickedName,
                        totalBytes = dest.length(),
                        folders = folders
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun openDilzzClientApp(context: Context): Result<Unit> {
        if (context.packageName == CLIENT_PACKAGE) {
            return runCatching {
                val clazz = Class.forName("com.example.MainActivity")
                val intent = Intent(context, clazz).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                context.startActivity(intent)
            }
        }
        val intent = context.packageManager.getLaunchIntentForPackage(CLIENT_PACKAGE)
            ?: return Result.failure(
                IllegalStateException("Aplikasi DilzzXy XIT ($CLIENT_PACKAGE) belum terpasang di perangkat ini.")
            )
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return Result.success(Unit)
    }
}

data class BridgeSnapshot(
    val appConfig: AppConfig = AppConfig(),
    val banners: List<BannerItem> = emptyList(),
    val features: List<FeatureItem> = emptyList(),
    val modules: List<ModuleItem> = emptyList(),
    val systemTweak: SystemTweakConfig = SystemTweakConfig()
)
