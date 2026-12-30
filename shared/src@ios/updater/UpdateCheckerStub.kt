package org.bayoumebytes.ledgerflow.features.settings.presentation

actual interface UpdateChecker {
    actual suspend fun checkForUpdates(): UpdateInfo?
    actual suspend fun installUpdate(onProgress: (percent: Int) -> Unit)
}

actual fun createUpdateChecker(feedUrl: String): UpdateChecker =
    object : UpdateChecker {
        override suspend fun checkForUpdates(): UpdateInfo? = null
        override suspend fun installUpdate(onProgress: (percent: Int) -> Unit) {}
    }
