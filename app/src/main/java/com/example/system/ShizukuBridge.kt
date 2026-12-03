package com.example.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.example.BuildConfig
import com.example.IShizukuFileService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.util.Locale

data class ShizukuStatus(
    val isRequired: Boolean,
    val isAppInstalled: Boolean,
    val isBinderAlive: Boolean,
    val isPermissionGranted: Boolean
)

object ShizukuBridge {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val SHIZUKU_PERMISSION_REQUEST_CODE = 1201
    private const val TAG = "ShizukuBridge"

    fun isShizukuRequired(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun isShizukuAppInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    SHIZUKU_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun getStatus(context: Context): ShizukuStatus {
        val installed = isShizukuAppInstalled(context)
        val binderAlive = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        val granted = if (binderAlive) {
            try {
                !Shizuku.isPreV11() &&
                    Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            } catch (_: Throwable) {
                false
            }
        } else {
            false
        }
        return ShizukuStatus(
            isRequired = isShizukuRequired(),
            isAppInstalled = installed,
            isBinderAlive = binderAlive,
            isPermissionGranted = granted
        )
    }

    fun requestShizukuPermission(): Boolean {
        return try {
            if (!Shizuku.pingBinder() || Shizuku.isPreV11()) {
                false
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                true
            } else {
                Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
                false
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to request Shizuku permission: ${e.message}")
            false
        }
    }

    fun openShizukuApp(context: Context): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return true
    }

    suspend fun copyFolderWithShizuku(
        sourceDirPath: String,
        targetFolderName: String,
        targetDirPath: String = "/storage/emulated/0/Android/data",
        overwrite: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        executeWithUserService { service ->
            service.copyFolderToTargetDir(sourceDirPath, targetDirPath, targetFolderName, overwrite)
        } ?: false
    }

    suspend fun trimCachesWithShizuku(targetPackage: String?): Boolean = withContext(Dispatchers.IO) {
        executeWithUserService { service ->
            service.trimAppCaches(targetPackage)
        } ?: false
    }

    suspend fun applyDisplayAndTouchTweaks(
        dpiValue: Int?,
        animationScale: Float,
        pointerSpeed: Int,
        refreshRateHz: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        val commands = mutableListOf<String>()
        if (dpiValue != null && dpiValue in 240..720) {
            commands.add("wm density $dpiValue")
        }
        val safeScale = String.format(Locale.US, "%.2f", animationScale.coerceIn(0f, 1.5f))
        commands.add("settings put global window_animation_scale $safeScale")
        commands.add("settings put global transition_animation_scale $safeScale")
        commands.add("settings put global animator_duration_scale $safeScale")

        val safePointer = pointerSpeed.coerceIn(-7, 7)
        commands.add("settings put system pointer_speed $safePointer")

        val safeHz = refreshRateHz.coerceIn(60, 144).toFloat()
        commands.add("settings put system peak_refresh_rate $safeHz")
        commands.add("settings put system min_refresh_rate $safeHz")

        var appliedCount = 0
        val ok = executeWithUserService { service ->
            commands.forEach { cmd ->
                if (service.executeSystemTweak(cmd)) appliedCount++
            }
            appliedCount > 0
        } ?: false

        if (ok) {
            Result.success("Tweak DPI/Gestur/Layar ($appliedCount perintah) aktif via Shizuku.")
        } else {
            Result.failure(IllegalStateException("Shizuku tidak aktif untuk menerapkan tweak sistem."))
        }
    }

    suspend fun runRamBoostWithShizuku(): Result<String> = withContext(Dispatchers.IO) {
        val ok = executeWithUserService { service ->
            val trimmed = service.executeSystemTweak("pm trim-caches 1024M")
            val killed = service.executeSystemTweak("am kill-all")
            trimmed || killed
        } ?: false
        if (ok) {
            Result.success("RAM & background process dibersihkan via Shizuku.")
        } else {
            Result.failure(IllegalStateException("Shizuku tidak aktif untuk RAM Booster."))
        }
    }

    suspend fun applyDnsWithShizuku(dnsHost: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanHost = dnsHost.trim().replace(Regex("[^a-zA-Z0-9.-]"), "")
        if (cleanHost.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Host DNS tidak valid."))
        }
        val ok = executeWithUserService { service ->
            if (cleanHost.equals("off", ignoreCase = true) || cleanHost.equals("auto", ignoreCase = true)) {
                service.executeSystemTweak("settings put global private_dns_mode off")
            } else {
                val m = service.executeSystemTweak("settings put global private_dns_mode hostname")
                val s = service.executeSystemTweak("settings put global private_dns_specifier $cleanHost")
                m && s
            }
        } ?: false

        if (ok) {
            Result.success("Private DNS diatur ke $cleanHost via Shizuku.")
        } else {
            Result.failure(IllegalStateException("Shizuku tidak aktif untuk mengubah Private DNS."))
        }
    }

    private suspend fun <T> executeWithUserService(block: (IShizukuFileService) -> T): T? {
        val binderAlive = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        if (!binderAlive) return null
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return null

        val serviceDeferred = CompletableDeferred<IShizukuFileService?>()
        val args = Shizuku.UserServiceArgs(
            ComponentName(BuildConfig.APPLICATION_ID, ShizukuFileServiceImpl::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("file_bridge")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val iface = binder?.let { IShizukuFileService.Stub.asInterface(it) }
                if (!serviceDeferred.isCompleted) {
                    serviceDeferred.complete(iface)
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                if (!serviceDeferred.isCompleted) {
                    serviceDeferred.complete(null)
                }
            }
        }

        return try {
            Shizuku.bindUserService(args, connection)
            val service = withTimeoutOrNull(6000L) { serviceDeferred.await() }
            if (service != null) {
                block(service)
            } else {
                null
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Shizuku UserService execution failed", e)
            null
        } finally {
            try {
                Shizuku.unbindUserService(args, connection, true)
            } catch (_: Throwable) {
            }
        }
    }
}
