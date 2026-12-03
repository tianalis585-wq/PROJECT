package com.dilzzxyxit.control.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.dilzzxyxit.control.IShizukuControlService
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

object ControlShizukuBridge {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val SHIZUKU_PERMISSION_REQUEST_CODE = 2201
    private const val TAG = "ControlShizuku"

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

    suspend fun applyDisplayAndTouchTweaks(
        context: Context,
        dpiValue: Int?,
        animationScale: Float?,
        pointerSpeed: Int?,
        refreshRateHz: Int?
    ): Result<String> = withContext(Dispatchers.IO) {
        val commands = mutableListOf<String>()
        if (dpiValue != null && dpiValue in 200..900) {
            commands.add("wm density $dpiValue")
        }
        if (animationScale != null && animationScale in 0f..2f) {
            val scaleStr = String.format(Locale.US, "%.2f", animationScale)
            commands.add("settings put global window_animation_scale $scaleStr")
            commands.add("settings put global transition_animation_scale $scaleStr")
            commands.add("settings put global animator_duration_scale $scaleStr")
        }
        if (pointerSpeed != null && pointerSpeed in -7..7) {
            commands.add("settings put system pointer_speed $pointerSpeed")
        }
        if (refreshRateHz != null && refreshRateHz >= 60) {
            val hz = refreshRateHz.toFloat()
            commands.add("settings put system min_refresh_rate $hz")
            commands.add("settings put system peak_refresh_rate $hz")
        }
        if (commands.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Tidak ada parameter tweak aktif."))
        }

        val combined = commands.joinToString(" && ")
        val output = executeWithUserService(context) { service ->
            service.executeSystemTweak(combined)
        }
        if (output == null) {
            Result.failure(IllegalStateException("Layanan Shizuku belum terhubung atau izin belum aktif."))
        } else if (output.startsWith("ERROR:") || output.startsWith("EXIT(") || output.startsWith("DENIED:")) {
            Result.failure(IllegalStateException(output))
        } else {
            Result.success("Tweak perangkat diterapkan via Shizuku.")
        }
    }

    suspend fun resetDisplayDpi(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val output = executeWithUserService(context) { service ->
            service.executeSystemTweak(
                "wm density reset && settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0 && settings put system pointer_speed 0"
            )
        }
        if (output == null) {
            Result.failure(IllegalStateException("Layanan Shizuku belum aktif."))
        } else {
            Result.success("DPI, animasi, dan pointer layar dikembalikan ke default.")
        }
    }

    suspend fun trimCaches(context: Context, targetPackage: String?): Boolean = withContext(Dispatchers.IO) {
        executeWithUserService(context) { service ->
            service.trimAppCaches(targetPackage)
        } ?: false
    }

    private suspend fun <T> executeWithUserService(
        context: Context,
        block: (IShizukuControlService) -> T
    ): T? {
        val binderAlive = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        if (!binderAlive) return null
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return null

        val isDebug = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val serviceDeferred = CompletableDeferred<IShizukuControlService?>()
        val args = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuControlServiceImpl::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("control_bridge")
            .debuggable(isDebug)
            .version(1)

        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val iface = binder?.let { IShizukuControlService.Stub.asInterface(it) }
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
