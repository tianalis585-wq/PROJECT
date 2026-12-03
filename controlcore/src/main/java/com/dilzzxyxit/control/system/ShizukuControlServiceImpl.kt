package com.dilzzxyxit.control.system

import com.dilzzxyxit.control.IShizukuControlService
import kotlin.system.exitProcess

class ShizukuControlServiceImpl : IShizukuControlService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun executeSystemTweak(command: String?): String {
        val raw = command?.trim() ?: return "ERROR: empty command"
        val allowedPrefix = raw.startsWith("wm ") ||
            raw.startsWith("settings ") ||
            raw.startsWith("pm trim-caches")
        if (!allowedPrefix) {
            return "DENIED: unsupported command"
        }
        return try {
            val process = ProcessBuilder("sh", "-c", raw)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val code = process.waitFor()
            if (code == 0) {
                output.ifBlank { "OK" }
            } else {
                "EXIT($code): $output"
            }
        } catch (e: Exception) {
            "ERROR: ${e.message}"
        }
    }

    override fun trimAppCaches(targetPackage: String?): Boolean {
        return try {
            val cmd = if (!targetPackage.isNullOrBlank()) {
                val safePkg = targetPackage.replace(Regex("[^a-zA-Z0-9._]"), "")
                "rm -rf /sdcard/Android/data/$safePkg/cache/* && pm trim-caches 999999999999"
            } else {
                "pm trim-caches 999999999999"
            }
            val process = ProcessBuilder("sh", "-c", cmd).start()
            process.waitFor() == 0
        } catch (_: Throwable) {
            false
        }
    }
}
