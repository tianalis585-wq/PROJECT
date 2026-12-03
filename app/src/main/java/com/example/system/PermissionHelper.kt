package com.example.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat

data class PermissionGateState(
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val androidReleaseLabel: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val isStorageGranted: Boolean = false,
    val isOverlayGranted: Boolean = false,
    val shizukuStatus: ShizukuStatus = ShizukuStatus(
        isRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        isAppInstalled = false,
        isBinderAlive = false,
        isPermissionGranted = false
    )
) {
    val isShizukuRequired: Boolean get() = shizukuStatus.isRequired
    val isShizukuGranted: Boolean get() = shizukuStatus.isPermissionGranted
    val canContinue: Boolean
        get() = isStorageGranted && (!isShizukuRequired || isShizukuGranted)
}

object PermissionHelper {

    fun inspectPermissions(context: Context): PermissionGateState {
        val storageGranted = isAllFilesAccessGranted(context)
        val overlayGranted = isOverlayPermissionGranted(context)
        val shizuku = ShizukuBridge.getStatus(context)
        return PermissionGateState(
            sdkInt = Build.VERSION.SDK_INT,
            androidReleaseLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            isStorageGranted = storageGranted,
            isOverlayGranted = overlayGranted,
            shizukuStatus = shizuku
        )
    }

    fun isOverlayPermissionGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun createOverlayPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun isAllFilesAccessGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val readOk = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val writeOk = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            readOk && writeOk
        }
    }

    fun legacyRuntimeStoragePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun createAllFilesAccessIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        }
    }
}
