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
            println("=== UPDATE CHECK START ===")
            println("URL: $checkUrl")
            println("Current version: $currentVersion")
            try {
                val url = java.net.URL(checkUrl)
                val json = url.openStream().bufferedReader().use { it.readText() }
                println("Response body: $json")
                val info = parseUpdateJson(json)
                println("Parsed: version=${info.version}, downloadUrl=${info.downloadUrl}, releaseNotes=${info.releaseNotes}")
                val newer = isNewer(info.version, currentVersion)
                println("Is newer? $newer (${info.version} > $currentVersion)")
                if (newer) info else null
            } catch (e: Exception) {
                println("=== UPDATE CHECK ERROR ===")
                e.printStackTrace()
                null
            }
        }

        override fun openBrowser(url: String) {
            println("=== OPEN BROWSER ===")
            println("URL: $url")
            try {
                val os = System.getProperty("os.name").lowercase()
                val command = when {
                    os.contains("win") -> arrayOf("rundll32", "url.dll,FileProtocolHandler", url)
                    os.contains("mac") -> arrayOf("open", url)
                    else -> arrayOf("xdg-open", url)
                }
                println("Executing: ${command.joinToString(" ")}")
                Runtime.getRuntime().exec(command)
            } catch (e: Exception) {
                println("=== OPEN BROWSER ERROR ===")
                e.printStackTrace()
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
            val keyMarker = "\"$key\""
            val keyStart = json.indexOf(keyMarker)
            if (keyStart == -1) return ""

            // Find the colon after the key
            val colonStart = json.indexOf(':', keyStart + keyMarker.length)
            if (colonStart == -1) return ""

            // Skip whitespace and find the opening quote of the value
            var valueStart = colonStart + 1
            while (valueStart < json.length && json[valueStart].isWhitespace()) {
                valueStart++
            }

            if (valueStart >= json.length || json[valueStart] != '"') return ""
            valueStart++ // skip opening quote

            // Find the closing quote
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
