package com.example.system

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.Debug
import android.provider.Settings
import com.example.BuildConfig
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.security.MessageDigest

data class IntegrityReport(
    val isTrusted: Boolean,
    val checkCode: String = "OK",
    val reasonTitle: String = "",
    val reasonDetail: String = ""
)

/**
 * Runtime Anti-Mod, Anti-Hook & Device-Binding Helper.
 * Menjaga integritas aplikasi tanpa mengganggu emulator resmi maupun Shizuku.
 */
object SecurityIntegrityGuard {
    private const val PREFS_NAME = "dilzz_integrity_guard"
    private const val KEY_CERT_BASELINE = "cert_baseline_v1"

    private val hookClassNames = listOf(
        "de.robv.android.xposed.XposedBridge",
        "de.robv.android.xposed.XC_MethodHook",
        "io.github.lsposed.lspd.core.Startup",
        "com.saurik.substrate.MS"
    )

    private val suspiciousNativeTokens = listOf(
        "frida-agent",
        "frida-gadget",
        "libfrida",
        "libxposed",
        "liblspd",
        "libsubstrate",
        "libedxp"
    )

    fun evaluateIntegrity(
        context: Context,
        configuredProxyHost: String = "",
        configuredProxyPort: Int = 0
    ): IntegrityReport {
        val appCtx = context.applicationContext

        // 1. Verifikasi Package Name (Anti-Clone / Anti-Repackage)
        if (appCtx.packageName != BuildConfig.APPLICATION_ID) {
            return IntegrityReport(
                isTrusted = false,
                checkCode = "PACKAGE_MISMATCH",
                reasonTitle = "Integritas Paket Tidak Sah",
                reasonDetail = "Identitas paket aplikasi telah dimodifikasi atau dikloning secara tidak resmi."
            )
        }

        // 2. Verifikasi Baseline Sertifikat APK (Mendeteksi Repackaging / Mod APK pasca-instalasi)
        val certHash = readSigningCertSha256(appCtx)
        if (certHash.isBlank()) {
            return IntegrityReport(
                isTrusted = false,
                checkCode = "CERT_UNREADABLE",
                reasonTitle = "Sertifikat Aplikasi Tidak Valid",
                reasonDetail = "Tanda tangan digital aplikasi tidak dapat diverifikasi oleh sistem."
            )
        }
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedCert = prefs.getString(KEY_CERT_BASELINE, null)
        if (savedCert.isNullOrBlank()) {
            prefs.edit().putString(KEY_CERT_BASELINE, certHash).apply()
        } else if (!constantTimeEquals(savedCert, certHash)) {
            return IntegrityReport(
                isTrusted = false,
                checkCode = "CERT_MODIFIED",
                reasonTitle = "Modifikasi APK Terdeteksi",
                reasonDetail = "Tanda tangan aplikasi berbeda dari instalasi awal. Gunakan aplikasi resmi DilzzXy XIT."
            )
        }

        // 3. Verifikasi Anti-Debugger (pada build rilis)
        if (!BuildConfig.DEBUG && (Debug.isDebuggerConnected() || Debug.waitingForDebugger())) {
            return IntegrityReport(
                isTrusted = false,
                checkCode = "DEBUGGER_ATTACHED",
                reasonTitle = "Debugger Terdeteksi",
                reasonDetail = "Akses ditolak karena alat debugging terhubung ke proses aplikasi."
            )
        }

        // 4. Deteksi Framework Hook (Frida / Xposed / LSPosed / Substrate)
        if (detectHookClasses()) {
            return IntegrityReport(
                isTrusted = false,
                checkCode = "HOOK_FRAMEWORK",
                reasonTitle = "Lingkungan Hook Terdeteksi",
                reasonDetail = "Modul injeksi sistem (Xposed/LSPosed/Substrate) aktif dan tidak diizinkan."
            )
        }
        if (detectSuspiciousMaps()) {
            return IntegrityReport(
                isTrusted = false,
                checkCode = "NATIVE_INJECTION",
                reasonTitle = "Injeksi Memori Terdeteksi",
                reasonDetail = "Terdeteksi pustaka inspeksi memori (Frida/Hook) di dalam proses aplikasi."
            )
        }

        // 5. Deteksi Proxy Intersepsi Lokal (HTTP Sniffer / Anti-HB)
        val activeProxy = detectActiveUntrustedProxy(appCtx, configuredProxyHost, configuredProxyPort)
        if (activeProxy != null) {
            return IntegrityReport(
                isTrusted = false,
                checkCode = "UNTRUSTED_PROXY",
                reasonTitle = "Proxy Intersepsi Terdeteksi",
                reasonDetail = "Matikan alat capture/proxy lokal ($activeProxy) sebelum melanjutkan."
            )
        }

        return IntegrityReport(isTrusted = true)
    }

    /**
     * Menghasilkan ID perangkat deterministik (64 hex lowercase) untuk Single-Device Binding di Firestore.
     */
    fun getDeviceBindingId(context: Context): String {
        val appCtx = context.applicationContext
        val androidId = runCatching {
            Settings.Secure.getString(appCtx.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        }.getOrDefault("")
        val raw = "${androidId}|${Build.MANUFACTURER}|${Build.MODEL}|${Build.BOARD}|${BuildConfig.APPLICATION_ID}"
        return sha256Hex(raw).take(64)
    }

    private fun readSigningCertSha256(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val bytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return ""
                val sigs = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray() ?: return ""
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray() ?: return ""
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            digest.joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
    }

    private fun detectHookClasses(): Boolean {
        val loader = SecurityIntegrityGuard::class.java.classLoader
        for (name in hookClassNames) {
            val found = runCatching {
                Class.forName(name, false, loader)
                true
            }.getOrDefault(false)
            if (found) return true
        }
        return false
    }

    private fun detectSuspiciousMaps(): Boolean {
        val mapsFile = File("/proc/self/maps")
        if (!mapsFile.exists() || !mapsFile.canRead()) return false
        return runCatching {
            BufferedReader(FileReader(mapsFile)).use { reader ->
                var lineCount = 0
                var line: String? = reader.readLine()
                while (line != null && lineCount < 4500) {
                    val lower = line.lowercase()
                    if (suspiciousNativeTokens.any { token -> lower.contains(token) }) {
                        return@runCatching true
                    }
                    lineCount++
                    line = reader.readLine()
                }
            }
            false
        }.getOrDefault(false)
    }

    private fun detectActiveUntrustedProxy(
        context: Context,
        configuredHost: String,
        configuredPort: Int
    ): String? {
        val sysHost = System.getProperty("http.proxyHost")?.trim().orEmpty()
        val sysPort = System.getProperty("http.proxyPort")?.trim()?.toIntOrNull() ?: 0
        val sysHttpsHost = System.getProperty("https.proxyHost")?.trim().orEmpty()
        val sysHttpsPort = System.getProperty("https.proxyPort")?.trim()?.toIntOrNull() ?: 0

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val cmProxy = runCatching { cm?.defaultProxy }.getOrNull()
        val netHost = cmProxy?.host?.trim().orEmpty()
        val netPort = cmProxy?.port ?: 0

        val candidates = listOf(
            sysHost to sysPort,
            sysHttpsHost to sysHttpsPort,
            netHost to netPort
        ).filter { it.first.isNotBlank() }

        val knownSnifferPorts = setOf(8888, 8889, 8000, 8081, 8866, 9000, 9090, 9999)
        for ((host, port) in candidates) {
            if (configuredHost.isNotBlank() && host.equals(configuredHost, ignoreCase = true) && port == configuredPort) {
                continue
            }
            val isLoopback = host == "127.0.0.1" || host.equals("localhost", ignoreCase = true)
            if (isLoopback || port in knownSnifferPorts) {
                return "$host:$port"
            }
        }
        return null
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
