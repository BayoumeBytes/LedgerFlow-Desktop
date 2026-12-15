package org.bayoumebytes.ledgerflow.features.settings.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

actual interface UpdateChecker {
    actual suspend fun checkForUpdates(): UpdateInfo?
    actual fun openBrowser(url: String)
}

actual fun createUpdateChecker(checkUrl: String, currentVersion: String): UpdateChecker =
    object : UpdateChecker {
        private val client = java.net.http.HttpClient.newHttpClient()

        override suspend fun checkForUpdates(): UpdateInfo? = withContext(Dispatchers.Default) {
            try {
                val request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI(checkUrl))
                    .timeout(java.time.Duration.ofSeconds(10))
                    .GET()
                    .build()
                val response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString())
                if (response.statusCode() == 200) {
                    val info = parseUpdateJson(response.body())
                    if (isNewer(info.version, currentVersion)) info else null
                } else null
            } catch (e: Exception) {
                null
            }
        }

        override fun openBrowser(url: String) {
            if (java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.BROWSE)) {
                java.awt.Desktop.getDesktop().browse(java.net.URI(url))
            }
        }

        private fun parseUpdateJson(json: String): UpdateInfo {
            return Json.decodeFromString(json)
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
