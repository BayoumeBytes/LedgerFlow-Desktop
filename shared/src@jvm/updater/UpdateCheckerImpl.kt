package org.bayoumebytes.ledgerflow.features.settings.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual interface UpdateChecker {
    actual suspend fun checkForUpdates(): UpdateInfo?
    actual fun openBrowser(url: String)
}

actual fun createUpdateChecker(checkUrl: String, currentVersion: String): UpdateChecker =
    object : UpdateChecker {

        override suspend fun checkForUpdates(): UpdateInfo? = withContext(Dispatchers.Default) {
            try {
                val url = java.net.URL(checkUrl)
                val json = url.openStream().bufferedReader().use { it.readText() }
                val info = parseUpdateJson(json)
                if (isNewer(info.version, currentVersion)) info else null
            } catch (e: Exception) {
                null
            }
        }

        override fun openBrowser(url: String) {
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
            val latestParts = latest.split(".").map { it.toIntOrNull() ?: 0 }
            val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
            val size = maxOf(latestParts.size, currentParts.size)
            for (i in 0 until size) {
                val l = latestParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (l != c) return l > c
            }
            return false
        }
    }
