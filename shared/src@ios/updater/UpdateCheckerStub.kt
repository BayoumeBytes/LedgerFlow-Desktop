package org.bayoumebytes.ledgerflow.features.settings.presentation

actual interface UpdateChecker {
    actual suspend fun checkForUpdates(): UpdateInfo? = null
    actual fun openBrowser(url: String) {}
}

actual fun createUpdateChecker(checkUrl: String, currentVersion: String): UpdateChecker =
    object : UpdateChecker {
        override suspend fun checkForUpdates(): UpdateInfo? = null
        override fun openBrowser(url: String) {}
    }
