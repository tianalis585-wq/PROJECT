package com.example.system

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream

object AssetPackDownloader {

    const val SCHEME_PREFIX = "firestore://asset_packs/"
    private val PACK_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,120}$")

    fun isFirestorePackUri(url: String): Boolean = url.startsWith(SCHEME_PREFIX)

    fun extractPackId(url: String): String = url.removePrefix(SCHEME_PREFIX).trim()

    suspend fun downloadPackToFile(
        context: Context,
        packUri: String,
        destinationFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val packId = extractPackId(packUri)
            require(PACK_ID_REGEX.matches(packId)) { "ID paket aset tidak valid." }
            onProgress(0.06f)

            val db = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            val metaSnap = withTimeout(25_000L) {
                db.collection("asset_packs").document(packId).get().await()
            }
            if (!metaSnap.exists()) {
                return@withContext Result.failure(
                    IllegalStateException("Paket aset '$packId' tidak ditemukan di Cloud.")
                )
            }
            onProgress(0.14f)

            val chunksSnap = withTimeout(30_000L) {
                db.collection("asset_packs")
                    .document(packId)
                    .collection("chunks")
                    .get()
                    .await()
            }

            val orderedChunks = chunksSnap.documents
                .mapNotNull { doc ->
                    val index = doc.getLong("index")?.toInt() ?: return@mapNotNull null
                    val data = doc.getString("dataBase64") ?: return@mapNotNull null
                    index to data
                }
                .sortedBy { it.first }

            if (orderedChunks.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("Data chunk untuk paket '$packId' kosong.")
                )
            }

            destinationFile.parentFile?.mkdirs()
            val tempFile = File(
                destinationFile.parentFile,
                "${destinationFile.name}.${System.currentTimeMillis()}.tmp"
            )
            FileOutputStream(tempFile).use { fos ->
                orderedChunks.forEachIndexed { idx, (_, base64Chunk) ->
                    val bytes = Base64.decode(base64Chunk, Base64.DEFAULT)
                    fos.write(bytes)
                    onProgress(0.2f + 0.78f * ((idx + 1).toFloat() / orderedChunks.size.toFloat()))
                }
                fos.flush()
            }
            if (destinationFile.exists()) {
                destinationFile.delete()
            }
            if (!tempFile.renameTo(destinationFile)) {
                tempFile.copyTo(destinationFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            Result.success(destinationFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveMediaUri(context: Context, rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("/")) {
            val normalized = trimmed.replace("/sdcard/", "/storage/emulated/0/")
            if (normalized.contains("..")) return null
            val allowedLocal = normalized.startsWith("/storage/emulated/0/Download/DILZZXYXIT/") ||
                normalized.startsWith(context.cacheDir.absolutePath) ||
                normalized.startsWith(context.filesDir.absolutePath)
            if (!allowedLocal) return null
            val localFile = File(normalized)
            return if (localFile.exists() && localFile.isFile) {
                Uri.fromFile(localFile).toString()
            } else {
                null
            }
        }
        if (!isFirestorePackUri(trimmed)) {
            return if (trimmed.startsWith("https://", ignoreCase = true)) trimmed else null
        }

        val packId = extractPackId(trimmed)
        if (!PACK_ID_REGEX.matches(packId)) return null
        val cacheDir = File(context.cacheDir, "media_packs").apply { mkdirs() }
        val cachedFile = File(cacheDir, packId)
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            return Uri.fromFile(cachedFile).toString()
        }
        val res = downloadPackToFile(context, trimmed, cachedFile)
        return res.getOrNull()?.let { Uri.fromFile(it).toString() }
    }
}
