package org.bayoumebytes.ledgerflow.features.settings.presentation

expect interface UpdateChecker {
    suspend fun checkForUpdates(): UpdateInfo?
    fun openBrowser(url: String)
}

expect fun createUpdateChecker(checkUrl: String, currentVersion: String): UpdateChecker
