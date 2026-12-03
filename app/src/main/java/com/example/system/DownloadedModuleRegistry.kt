package com.example.system

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class DownloadedModuleEntry(
    val moduleId: String,
    val title: String,
    val formatTag: String,
    val fileSizeBytes: Long,
    val localFilePath: String,
    val downloadedAtMs: Long,
    val active: Boolean = true,
    val dpiEnabled: Boolean = false,
    val dpiValue: Int = 411,
    val refreshRateHz: Int = 120,
    val animationScale: Float = 0.5f,
    val pointerSpeed: Int = 4
)

class DownloadedModuleRegistry(
    context: Context,
    uid: String = ""
) {
    private val appCtx = context.applicationContext
    private val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    private val prefsName = if (safeUid.isNotBlank()) "${PREFS_NAME}_$safeUid" else PREFS_NAME
    private val prefs = appCtx.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val _entries = MutableStateFlow(loadAll())
    val entries: StateFlow<List<DownloadedModuleEntry>> = _entries.asStateFlow()

    init {
        if (safeUid.isNotBlank()) {
            // Hapus cache global lama agar tidak terbaca lintas akun
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }

    fun saveDownloaded(entry: DownloadedModuleEntry) {
        val next = (_entries.value.filterNot { it.moduleId == entry.moduleId } + entry)
            .sortedByDescending { it.downloadedAtMs }
        persist(next)
    }

    fun setModuleActive(moduleId: String, active: Boolean) {
        val next = _entries.value.map {
            if (it.moduleId == moduleId) it.copy(active = active) else it
        }
        persist(next)
    }

    fun removeModule(moduleId: String) {
        val next = _entries.value.filterNot { it.moduleId == moduleId }
        persist(next)
    }

    fun clearAllForCurrentUser() {
        _entries.value = emptyList()
        prefs.edit().clear().apply()
    }

    private fun persist(list: List<DownloadedModuleEntry>) {
        _entries.value = list
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("moduleId", item.moduleId)
                    put("title", item.title)
                    put("formatTag", item.formatTag)
                    put("fileSizeBytes", item.fileSizeBytes)
                    put("localFilePath", item.localFilePath)
                    put("downloadedAtMs", item.downloadedAtMs)
                    put("active", item.active)
                    put("dpiEnabled", item.dpiEnabled)
                    put("dpiValue", item.dpiValue)
                    put("refreshRateHz", item.refreshRateHz)
                    put("animationScale", item.animationScale.toDouble())
                    put("pointerSpeed", item.pointerSpeed)
                }
            )
        }
        prefs.edit().putString(KEY_JSON, arr.toString()).apply()
    }

    private fun loadAll(): List<DownloadedModuleEntry> {
        val raw = prefs.getString(KEY_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("moduleId", "")
                    if (id.isBlank()) continue
                    add(
                        DownloadedModuleEntry(
                            moduleId = id,
                            title = o.optString("title", "Module"),
                            formatTag = o.optString("formatTag", "ZIP"),
                            fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                            localFilePath = o.optString("localFilePath", ""),
                            downloadedAtMs = o.optLong("downloadedAtMs", 0L),
                            active = o.optBoolean("active", true),
                            dpiEnabled = o.optBoolean("dpiEnabled", false),
                            dpiValue = o.optInt("dpiValue", 411),
                            refreshRateHz = o.optInt("refreshRateHz", 120),
                            animationScale = o.optDouble("animationScale", 0.5).toFloat(),
                            pointerSpeed = o.optInt("pointerSpeed", 4)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val PREFS_NAME = "dilzz_downloaded_modules"
        const val KEY_JSON = "entries_json"
    }
}
