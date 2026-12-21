package org.bayoumebytes.ledgerflow.features.settings.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

actual interface UpdateChecker {
    actual suspend fun checkForUpdates(): UpdateInfo?
    actual fun openBrowser(url: String)
}

private val updateJson = Json { ignoreUnknownKeys = true }

internal fun parseUpdateJson(json: String): UpdateInfo {
    val info = updateJson.decodeFromString<UpdateInfo>(json)
    return info.copy(releaseNotes = info.releaseNotes?.ifEmpty { null })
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
