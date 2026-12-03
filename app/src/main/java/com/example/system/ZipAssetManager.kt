package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

data class ZipPackageEntry(
    val folderName: String,
    val fileCount: Int,
    val totalBytes: Long
)

data class ZipInspectionResult(
    val zipDisplayPath: String,
    val exists: Boolean,
    val folders: List<ZipPackageEntry>,
    val errorMessage: String? = null
)

data class ZipCopyProgress(
    val currentFolder: String = "",
    val completedCount: Int = 0,
    val totalCount: Int = 0
)

object ZipAssetManager {

    const val DEFAULT_DOWNLOAD_FOLDER_NAME = "DILZZXYXIT"
    const val DEFAULT_ZIP_FILE_NAME = "file.zip"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun getDefaultZipFile(): File {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val folder = File(downloadsDir, DEFAULT_DOWNLOAD_FOLDER_NAME)
        return File(folder, DEFAULT_ZIP_FILE_NAME)
    }

    fun getDefaultZipDisplayPath(): String = "/sdcard/Download/DILZZXYXIT/file.zip"

    fun resolveZipFile(customPath: String): File {
        val clean = customPath.trim()
        if (clean.isBlank() || clean == getDefaultZipDisplayPath()) {
            return getDefaultZipFile()
        }
        val normalized = clean.replace("/sdcard/", "/storage/emulated/0/")
        return File(normalized)
    }

    private val PACKAGE_SEGMENT_REGEX = Regex("^(com|dts|org|net|id|gg|io|jp|kr|me|tv|co)\\.[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)*$|^[a-zA-Z0-9_]+\\.[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$")

    private const val MAX_ZIP_BYTES = 512L * 1024L * 1024L

    suspend fun downloadZipToDefaultLocation(
        url: String,
        customZipPath: String = "",
        onProgress: (Float) -> Unit = {}
    ): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val cleanUrl = url.trim()
                if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Unduhan ditolak: URL wajib menggunakan HTTPS yang aman.")
                    )
                }
                val targetFile = resolveZipFile(customZipPath)
                targetFile.parentFile?.mkdirs()
                val tempFile = File(targetFile.parentFile, "${targetFile.name}.${System.currentTimeMillis()}.tmp")
                onProgress(0.05f)
                val request = Request.Builder().url(cleanUrl).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Gagal mengunduh ZIP (HTTP ${response.code})")
                        )
                    }
                    val body = response.body ?: return@withContext Result.failure(
                        IllegalStateException("Respons unduhan kosong.")
                    )
                    val totalBytes = body.contentLength()
                    if (totalBytes > MAX_ZIP_BYTES) {
                        return@withContext Result.failure(
                            IllegalStateException("Ukuran file melebihi batas keamanan 512 MB.")
                        )
                    }
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(32 * 1024)
                            var downloaded = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                downloaded += read
                                if (downloaded > MAX_ZIP_BYTES) {
                                    throw SecurityException("Ukuran unduhan melebihi batas maksimum 512 MB.")
                                }
                                output.write(buffer, 0, read)
                                if (totalBytes > 0L) {
                                    onProgress((0.08f + 0.90f * (downloaded.toFloat() / totalBytes.toFloat())).coerceIn(0.08f, 0.98f))
                                } else {
                                    onProgress((0.15f + ((downloaded / (1024f * 256f)) % 0.75f)).coerceIn(0.15f, 0.92f))
                                }
                            }
                            output.flush()
                        }
                    }
                }
                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                onProgress(1f)
                Result.success(targetFile)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun copyPickedUriToDefaultZip(context: Context, uri: Uri): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val targetFile = getDefaultZipFile()
                targetFile.parentFile?.mkdirs()
                val tempFile = File(targetFile.parentFile, "${targetFile.name}.${System.currentTimeMillis()}.tmp")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                        output.flush()
                    }
                } ?: return@withContext Result.failure(
                    IllegalStateException("Tidak dapat membuka file ZIP yang dipilih.")
                )
                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                Result.success(targetFile)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun inspectZip(customZipPath: String = ""): ZipInspectionResult = withContext(Dispatchers.IO) {
        val file = resolveZipFile(customZipPath)
        val displayPath = customZipPath.trim().ifBlank { getDefaultZipDisplayPath() }
        if (!file.exists() || !file.isFile) {
            return@withContext ZipInspectionResult(
                zipDisplayPath = displayPath,
                exists = false,
                folders = emptyList()
            )
        }
        try {
            FileInputStream(file).use { fis ->
                inspectZipStream(fis, displayPath)
            }
        } catch (e: Exception) {
            ZipInspectionResult(
                zipDisplayPath = displayPath,
                exists = true,
                folders = emptyList(),
                errorMessage = e.localizedMessage ?: "Gagal membaca file.zip"
            )
        }
    }

    suspend fun inspectDefaultZip(): ZipInspectionResult = inspectZip("")

    private fun isPackageFolderSegment(segment: String): Boolean {
        val clean = segment.trim()
        if (clean.isBlank() || clean.startsWith("__MACOSX") || clean.startsWith(".")) return false
        return PACKAGE_SEGMENT_REGEX.matches(clean)
    }

    private fun detectSmartPackagePrefixes(zipFile: File): LinkedHashMap<String, String> {
        val packageToZipPrefix = linkedMapOf<String, String>()
        val topFallback = linkedMapOf<String, String>()
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val cleanName = entry.name.trimStart('/')
                if (cleanName.isNotBlank() && !cleanName.contains("..")) {
                    val segments = cleanName.split('/').filter { it.isNotBlank() }
                    if (segments.isNotEmpty() && !segments.first().startsWith("__MACOSX")) {
                        val pkgIdx = segments.indexOfFirst { isPackageFolderSegment(it) }
                        if (pkgIdx >= 0) {
                            val pkgName = segments[pkgIdx]
                            val prefix = segments.take(pkgIdx + 1).joinToString("/")
                            packageToZipPrefix.putIfAbsent(pkgName, prefix)
                        } else if (segments.size >= 2 || entry.isDirectory) {
                            val top = segments.first()
                            topFallback.putIfAbsent(top, top)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return if (packageToZipPrefix.isNotEmpty()) packageToZipPrefix else topFallback
    }

    suspend fun extractAndInstallPackagesAuto(
        context: Context,
        zipPath: String = "",
        preferredSubfolder: String = "",
        targetDirPath: String = "/sdcard/Android/data",
        overwrite: Boolean = true,
        preferShizuku: Boolean = true,
        onProgress: (ZipCopyProgress) -> Unit
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val zipFile = resolveZipFile(zipPath)
        val displayZip = zipPath.trim().ifBlank { getDefaultZipDisplayPath() }
        if (!zipFile.exists() || !zipFile.isFile) {
            return@withContext Result.failure(
                IllegalStateException("File $displayZip tidak ditemukan.")
            )
        }

        val detectedMap = detectSmartPackagePrefixes(zipFile)
        if (detectedMap.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Tidak ditemukan folder package (com.* / dts.* / folder game) di dalam ZIP.")
            )
        }

        val targetPackages: Map<String, String> = if (preferredSubfolder.isNotBlank()) {
            val matched = detectedMap.filterKeys { it.equals(preferredSubfolder.trim(), ignoreCase = true) }
            matched.ifEmpty { detectedMap }
        } else {
            detectedMap
        }

        val cleanTargetDisplay = targetDirPath.trim().ifBlank { "/sdcard/Android/data" }.trimEnd('/')
        val cleanTargetReal = cleanTargetDisplay.replace("/sdcard/", "/storage/emulated/0/")
        val stagingRoot = File(context.cacheDir, "dilzz_pkg_stage_${System.currentTimeMillis()}")
        try {
            stagingRoot.mkdirs()
            val extractedPackages = linkedSetOf<String>()
            var totalExtracted = 0L

            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val cleanName = entry.name.trimStart('/')
                    if (cleanName.isNotBlank() && !cleanName.contains("..")) {
                        val matchedEntry = targetPackages.entries.firstOrNull { (_, zipPrefix) ->
                            cleanName == zipPrefix || cleanName.startsWith("$zipPrefix/")
                        }
                        if (matchedEntry != null) {
                            val (pkgName, zipPrefix) = matchedEntry
                            val relInsidePkg = cleanName.removePrefix(zipPrefix).trimStart('/')
                            val targetPkgRoot = File(stagingRoot, pkgName)
                            val outFile = if (relInsidePkg.isBlank()) targetPkgRoot else File(targetPkgRoot, relInsidePkg)
                            val canonicalStage = stagingRoot.canonicalPath
                            val canonicalOut = outFile.canonicalPath
                            if (!canonicalOut.startsWith(canonicalStage)) {
                                throw SecurityException("Unsafe zip entry: $cleanName")
                            }
                            if (entry.isDirectory || relInsidePkg.isBlank()) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                totalExtracted = copyStreamWithQuota(zis, outFile, totalExtracted)
                            }
                            extractedPackages.add(pkgName)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (extractedPackages.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("Folder package di dalam ZIP tidak memiliki berkas.")
                )
            }

            val total = extractedPackages.size
            var completed = 0
            val needsShizuku = preferShizuku && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

            for (pkgName in extractedPackages) {
                onProgress(
                    ZipCopyProgress(
                        currentFolder = pkgName,
                        completedCount = completed,
                        totalCount = total
                    )
                )
                val stagedSource = File(stagingRoot, pkgName)
                val copied = if (needsShizuku && ShizukuBridge.getStatus(context).isPermissionGranted) {
                    ShizukuBridge.copyFolderWithShizuku(
                        sourceDirPath = stagedSource.absolutePath,
                        targetFolderName = pkgName,
                        targetDirPath = cleanTargetReal,
                        overwrite = overwrite
                    )
                } else {
                    copyDirectToTargetDir(stagedSource, cleanTargetReal, pkgName, overwrite)
                }

                if (!copied) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Gagal memasang $pkgName ke $cleanTargetDisplay. Pastikan izin All Files dan Shizuku aktif."
                        )
                    )
                }
                completed++
                onProgress(
                    ZipCopyProgress(
                        currentFolder = pkgName,
                        completedCount = completed,
                        totalCount = total
                    )
                )
            }

            Result.success(extractedPackages.toList())
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            stagingRoot.deleteRecursively()
        }
    }

    private fun inspectZipStream(inputStream: InputStream, displayPath: String): ZipInspectionResult {
        val counts = linkedMapOf<String, Int>()
        val sizes = linkedMapOf<String, Long>()
        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val cleanName = entry.name.trimStart('/')
                if (cleanName.isNotBlank() && !cleanName.contains("..")) {
                    val topSegment = cleanName.substringBefore('/')
                    if (topSegment.isNotBlank() && !topSegment.startsWith("__MACOSX")) {
                        if (!entry.isDirectory) {
                            counts[topSegment] = (counts[topSegment] ?: 0) + 1
                            val entrySize = if (entry.size > 0) entry.size else 0L
                            sizes[topSegment] = (sizes[topSegment] ?: 0L) + entrySize
                        } else if (!counts.containsKey(topSegment)) {
                            counts[topSegment] = 0
                            sizes[topSegment] = 0L
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val folders = counts.entries.map { (name, count) ->
            ZipPackageEntry(
                folderName = name,
                fileCount = count,
                totalBytes = sizes[name] ?: 0L
            )
        }
        return ZipInspectionResult(
            zipDisplayPath = displayPath,
            exists = true,
            folders = folders
        )
    }

    suspend fun extractAndCopyToTarget(
        context: Context,
        selectedFolders: Set<String>,
        zipPath: String = "",
        targetDirPath: String = "/sdcard/Android/data",
        overwrite: Boolean = true,
        preferShizuku: Boolean = true,
        onProgress: (ZipCopyProgress) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val zipFile = resolveZipFile(zipPath)
        val displayZip = zipPath.trim().ifBlank { getDefaultZipDisplayPath() }
        if (!zipFile.exists()) {
            return@withContext Result.failure(
                IllegalStateException("File $displayZip tidak ditemukan.")
            )
        }
        if (selectedFolders.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Pilih minimal satu folder untuk disalin.")
            )
        }

        val cleanTargetDisplay = targetDirPath.trim().ifBlank { "/sdcard/Android/data" }.trimEnd('/')
        val cleanTargetReal = cleanTargetDisplay.replace("/sdcard/", "/storage/emulated/0/")
        val stagingRoot = File(context.cacheDir, "dilzz_zip_stage_${System.currentTimeMillis()}")
        try {
            stagingRoot.mkdirs()
            val extractedRoots = mutableSetOf<String>()
            var totalExtracted = 0L

            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val cleanName = entry.name.trimStart('/')
                    if (cleanName.isNotBlank() && !cleanName.contains("..")) {
                        val topSegment = cleanName.substringBefore('/')
                        if (topSegment in selectedFolders) {
                            val outFile = File(stagingRoot, cleanName)
                            val canonicalStage = stagingRoot.canonicalPath
                            val canonicalOut = outFile.canonicalPath
                            if (!canonicalOut.startsWith(canonicalStage)) {
                                throw SecurityException("Unsafe zip entry: $cleanName")
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                totalExtracted = copyStreamWithQuota(zis, outFile, totalExtracted)
                            }
                            extractedRoots.add(topSegment)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (extractedRoots.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("Folder yang dipilih tidak memiliki berkas di dalam ZIP.")
                )
            }

            val total = extractedRoots.size
            var completed = 0
            val needsShizuku = preferShizuku && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

            for (folderName in extractedRoots) {
                onProgress(
                    ZipCopyProgress(
                        currentFolder = folderName,
                        completedCount = completed,
                        totalCount = total
                    )
                )
                val stagedSource = File(stagingRoot, folderName)
                val copied = if (needsShizuku && ShizukuBridge.getStatus(context).isPermissionGranted) {
                    ShizukuBridge.copyFolderWithShizuku(
                        sourceDirPath = stagedSource.absolutePath,
                        targetFolderName = folderName,
                        targetDirPath = cleanTargetReal,
                        overwrite = overwrite
                    )
                } else {
                    copyDirectToTargetDir(stagedSource, cleanTargetReal, folderName, overwrite)
                }

                if (!copied) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Gagal menempel $folderName ke $cleanTargetDisplay. Pastikan izin All Files dan Shizuku aktif."
                        )
                    )
                }
                completed++
                onProgress(
                    ZipCopyProgress(
                        currentFolder = folderName,
                        completedCount = completed,
                        totalCount = total
                    )
                )
            }

            Result.success(
                "Berhasil menyalin ${extractedRoots.joinToString(", ")} ke $cleanTargetDisplay/"
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            stagingRoot.deleteRecursively()
        }
    }

    private fun copyStreamWithQuota(
        input: InputStream,
        destFile: File,
        currentTotalBytes: Long
    ): Long {
        var total = currentTotalBytes
        val buf = ByteArray(64 * 1024)
        FileOutputStream(destFile).use { fos ->
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                total += read
                if (total > MAX_ZIP_BYTES) {
                    throw SecurityException("Ekstraksi melebihi batas keamanan 512 MB.")
                }
                fos.write(buf, 0, read)
            }
            fos.flush()
        }
        return total
    }

    private fun copyDirectToTargetDir(
        source: File,
        targetDirReal: String,
        targetFolderName: String,
        overwrite: Boolean
    ): Boolean {
        return try {
            val cleanFolder = targetFolderName.trim().replace("..", "").trim('/')
            if (cleanFolder.isBlank()) return false
            val baseTarget = File(targetDirReal).canonicalFile
            val destDir = File(baseTarget, cleanFolder).canonicalFile
            if (!destDir.canonicalPath.startsWith(baseTarget.canonicalPath)) {
                return false
            }
            if (!destDir.exists()) {
                destDir.mkdirs()
            }
            if (source.isDirectory) {
                val destCanonicalPrefix = destDir.canonicalPath
                source.walkTopDown().forEach { entry ->
                    val rel = entry.relativeTo(source).path
                    if (rel.isBlank()) return@forEach
                    val destEntry = File(destDir, rel)
                    if (!destEntry.canonicalPath.startsWith(destCanonicalPrefix)) {
                        throw SecurityException("Unsafe destination traversal: $rel")
                    }
                    if (entry.isDirectory) {
                        if (!destEntry.exists()) destEntry.mkdirs()
                    } else if (!destEntry.exists() || overwrite) {
                        safeCopyFileAtomic(entry, destEntry)
                    }
                }
                true
            } else {
                val destFile = File(destDir, source.name)
                if (!destFile.canonicalPath.startsWith(destDir.canonicalPath)) return false
                if (!destFile.exists() || overwrite) {
                    safeCopyFileAtomic(source, destFile)
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun safeCopyFileAtomic(src: File, dest: File) {
        dest.parentFile?.let { if (!it.exists()) it.mkdirs() }
        val tmp = File(dest.parentFile, ".${dest.name}.dilzz_tmp")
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
    }

    suspend fun backupAndroidDataFolder(targetFolder: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanFolder = targetFolder.trim().trim('/').replace("..", "")
        if (cleanFolder.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Subfolder / package backup kosong."))
        }
        val sourceDir = File(Environment.getExternalStorageDirectory(), "Android/data/$cleanFolder")
        if (!sourceDir.exists()) {
            return@withContext Result.failure(IllegalStateException("Folder /sdcard/Android/data/$cleanFolder tidak ditemukan."))
        }
        val downloadsFolder = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            DEFAULT_DOWNLOAD_FOLDER_NAME
        ).apply { mkdirs() }
        val outZip = File(downloadsFolder, "backup_${cleanFolder.replace('/', '_')}.zip")
        try {
            java.util.zip.ZipOutputStream(FileOutputStream(outZip)).use { zos ->
                sourceDir.walkTopDown().forEach { file ->
                    if (file.isFile) {
                        val relPath = "$cleanFolder/${file.relativeTo(sourceDir).path}"
                        zos.putNextEntry(java.util.zip.ZipEntry(relPath))
                        FileInputStream(file).use { fis -> fis.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            Result.success("Backup tersimpan ke /sdcard/Download/DILZZXYXIT/${outZip.name}")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchTargetPackage(context: Context, packageName: String): Result<Unit> {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isBlank()) {
            return Result.failure(IllegalStateException("Target aplikasi belum diatur dari Control Panel."))
        }
        val intent = context.packageManager.getLaunchIntentForPackage(cleanPkg)
            ?: return Result.failure(
                IllegalStateException("Aplikasi '$cleanPkg' tidak terpasang di perangkat ini.")
            )
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return Result.success(Unit)
    }
}
