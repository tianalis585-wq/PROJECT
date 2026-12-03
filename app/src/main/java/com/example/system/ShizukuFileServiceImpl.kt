package com.example.system

import android.util.Log
import com.example.IShizukuFileService
import java.io.File
import kotlin.system.exitProcess

/**
 * Runs inside the elevated Shizuku process (shell/root UID) when bound via UserService.
 */
class ShizukuFileServiceImpl : IShizukuFileService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun copyFolderToAndroidData(
        sourceDirPath: String?,
        targetFolderName: String?
    ): Boolean {
        return copyFolderToTargetDir(
            sourceDirPath = sourceDirPath,
            targetDirPath = "/storage/emulated/0/Android/data",
            targetFolderName = targetFolderName,
            overwrite = true
        )
    }

    override fun copyFolderToTargetDir(
        sourceDirPath: String?,
        targetDirPath: String?,
        targetFolderName: String?,
        overwrite: Boolean
    ): Boolean {
        if (sourceDirPath.isNullOrBlank() || targetFolderName.isNullOrBlank()) return false
        val safeTargetName = targetFolderName.trim().trim('/').replace("..", "")
        if (safeTargetName.isBlank() || safeTargetName.contains('/')) return false

        val normalizedRoot = (targetDirPath?.trim().orEmpty().ifBlank { "/storage/emulated/0/Android/data" })
            .replace("/sdcard/", "/storage/emulated/0/")
            .trimEnd('/')
        if (!normalizedRoot.startsWith("/storage/emulated/0/")) return false

        return try {
            val sourceDir = File(sourceDirPath)
            if (!sourceDir.exists()) return false

            val destRoot = File(normalizedRoot)
            val destDir = File(destRoot, safeTargetName)
            if (!destDir.exists()) {
                destDir.mkdirs()
            }

            if (sourceDir.isDirectory) {
                safeCopyDirectory(sourceDir, destDir, overwrite)
            } else {
                val targetFile = File(destDir, sourceDir.name)
                safeCopySingleFile(sourceDir, targetFile, overwrite)
            }
        } catch (e: Exception) {
            Log.e("ShizukuFileService", "Failed to copy $sourceDirPath to $normalizedRoot/$safeTargetName", e)
            false
        }
    }

    private fun safeCopyDirectory(sourceRoot: File, destRoot: File, overwrite: Boolean): Boolean {
        if (!destRoot.exists() && !destRoot.mkdirs()) return false
        sourceRoot.walkTopDown().forEach { entry ->
            val rel = entry.relativeTo(sourceRoot).path
            if (rel.isBlank()) return@forEach
            val destEntry = File(destRoot, rel)
            if (entry.isDirectory) {
                if (!destEntry.exists()) destEntry.mkdirs()
            } else {
                if (!safeCopySingleFile(entry, destEntry, overwrite)) return false
            }
        }
        return true
    }

    private fun safeCopySingleFile(src: File, dest: File, overwrite: Boolean): Boolean {
        if (dest.exists() && !overwrite) return true
        dest.parentFile?.let { if (!it.exists()) it.mkdirs() }
        val tmp = File(dest.parentFile, ".${dest.name}.dilzz_tmp")
        return try {
            src.inputStream().use { input ->
                tmp.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.flush()
                }
            }
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
            true
        } catch (e: Exception) {
            tmp.delete()
            Log.e("ShizukuFileService", "Safe file copy failed for ${dest.absolutePath}", e)
            false
        }
    }

    override fun trimAppCaches(targetPackage: String?): Boolean {
        return try {
            val command = if (!targetPackage.isNullOrBlank()) {
                val safePkg = targetPackage.replace(Regex("[^a-zA-Z0-9._]"), "")
                arrayOf("sh", "-c", "rm -rf /storage/emulated/0/Android/data/$safePkg/cache/* 2>/dev/null || true")
            } else {
                arrayOf("sh", "-c", "pm trim-caches 1024M")
            }
            val process = Runtime.getRuntime().exec(command)
            process.waitFor() == 0
        } catch (e: Exception) {
            Log.e("ShizukuFileService", "Failed to trim caches", e)
            false
        }
    }

    override fun executeSystemTweak(command: String?): Boolean {
        if (command.isNullOrBlank()) return false
        val clean = command.trim()
        val allowed = clean.startsWith("wm density") ||
            clean.startsWith("settings put global") ||
            clean.startsWith("settings put system") ||
            clean.startsWith("am kill-all") ||
            clean.startsWith("pm trim-caches")
        if (!allowed) return false

        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", clean))
            process.waitFor() == 0
        } catch (e: Exception) {
            Log.e("ShizukuFileService", "Failed tweak cmd: $clean", e)
            false
        }
    }
}
