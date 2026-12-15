package org.bayoumebytes.ledgerflow.updater

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

data class UpdateInfo(
    val version:String,
    val downloadUrl:String,
    val releaseNotes:String?=null
)
class UpdateChecker (private val checkUrl: String,
                     private val currentVersion: String = "1.0.0"){

    private val client = HttpClient.newHttpClient()

    suspend fun checkForUpdates(): UpdateInfo? = withContext(Dispatchers.Default) {
        try {
            val request = HttpRequest.newBuilder()
                .uri(URI(checkUrl))
                .timeout(java.time.Duration.ofSeconds(10))
                .GET()
                .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() == 200) {
                val info = parseUpdateJson(response.body())
                if (isNewer(info.version, currentVersion)) info else null
            } else null
        } catch (e: Exception) {
            null
        }
    }

    fun openBrowser(url: String) {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(URI(url))
        }
    }

    private fun parseUpdateJson(json: String): UpdateInfo {
        // Minimal JSON parsing — or use kotlinx.serialization if already on classpath
        // For a quick start you can use a lightweight regex or add org.jetbrains.kotlinx:serialization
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
