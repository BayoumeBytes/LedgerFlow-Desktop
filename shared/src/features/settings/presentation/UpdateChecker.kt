package org.bayoumebytes.ledgerflow.features.settings.presentation

expect interface UpdateChecker {
    suspend fun checkForUpdates(): UpdateInfo?

    /** Downloads the update found by the last check, installs it, and relaunches the app. */
    suspend fun installUpdate(onProgress: (percent: Int) -> Unit)
}

expect fun createUpdateChecker(feedUrl: String): UpdateChecker
