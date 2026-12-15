package org.bayoumebytes.ledgerflow

import java.net.URI
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Checks a JSON endpoint for a newer desktop version and opens the download URL in the browser.
 *
 * Expected JSON shape from the endpoint:
 * {
 *   "version": "1.1.0",
 *   "downloadUrl": "https://downloads.example.com/LedgerFlow-1.1.0.msi",
 *   "releaseNotes": "Bug fixes and performance improvements"
 * }
 */
data class UpdateInfo(
    val version: String,
    val downloadUrl: String,
    val releaseNotes: String? = null,
)

class UpdateChecker(
    private val checkUrl: String,
    private val currentVersion: String = "1.0.0"
) {
    /**
     * Returns [UpdateInfo] if a newer version is available, otherwise null.
     * Failures (network, parse, etc.) are swallowed and return null so the app never crashes on update check.
     */
    suspend fun checkForUpdates(): UpdateInfo? = withContext(Dispatchers.Default) {
        try {
            val url = URL(checkUrl)
            val json = url.openStream().bufferedReader().use { it.readText() }
            val info = parseUpdateJson(json)
            if (isNewer(info.version, currentVersion)) info else null
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Opens [url] in the system's default browser using a platform command.
     * Avoids java.awt.Desktop so no extra JRE modules are required.
     */
    fun openBrowser(url: String) {
        try {
            val os = System.getProperty("os.name").lowercase()
            val command = when {
                os.contains("win") -> arrayOf("rundll32", "url.dll,FileProtocolHandler", url)
                os.contains("mac") -> arrayOf("open", url)
                else -> arrayOf("xdg-open", url)
            }
            Runtime.getRuntime().exec(command)
        } catch (e: Exception) {
            // Best effort; ignore if browser can't be launched
        }
    }

    private fun parseUpdateJson(json: String): UpdateInfo {
        val version = extractJsonValue(json, "version")
        val downloadUrl = extractJsonValue(json, "downloadUrl")
        val releaseNotes = extractJsonValue(json, "releaseNotes")
        return UpdateInfo(
            version = version,
            downloadUrl = downloadUrl,
            releaseNotes = if (releaseNotes.isEmpty()) null else releaseNotes,
        )
    }

    private fun extractJsonValue(json: String, key: String): String {
        val marker = "\"$key\":\""
        val start = json.indexOf(marker)
        if (start == -1) return ""
        val valueStart = start + marker.length
        val end = json.indexOf('"', valueStart)
        return if (end == -1) json.substring(valueStart) else json.substring(valueStart, end)
    }

    private fun isNewer(latest: String, current: String): Boolean {
        val lp = latest.split(".").map { it.toIntOrNull() ?: 0 }
        val cp = current.split(".").map { it.toIntOrNull() ?: 0 }
        val size = maxOf(lp.size, cp.size)
        for (i in 0 until size) {
            val l = lp.getOrElse(i) { 0 }
            val c = cp.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }
}
