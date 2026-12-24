package org.bayoumebytes.ledgerflow.features.settings.presentation

import dev.nucleusframework.nativehttp.NativeHttpClient
import dev.nucleusframework.updater.NucleusUpdater
import dev.nucleusframework.updater.UpdateResult
import dev.nucleusframework.updater.provider.GenericProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual interface UpdateChecker {
    actual suspend fun checkForUpdates(): UpdateInfo?
    actual suspend fun installUpdate(onProgress: (percent: Int) -> Unit)
}

actual fun createUpdateChecker(feedUrl: String): UpdateChecker =
    object : UpdateChecker {
        private val updater by lazy {
            NucleusUpdater {
                provider = GenericProvider(feedUrl)
                httpClient = NativeHttpClient.create()
            }
        }
        private var available: UpdateResult.Available? = null

        override suspend fun checkForUpdates(): UpdateInfo? = withContext(Dispatchers.IO) {
            when (val result = updater.checkForUpdates()) {
                is UpdateResult.Available -> {
                    available = result
                    UpdateInfo(result.info.version)
                }
                is UpdateResult.Error -> throw result.exception
                UpdateResult.NotAvailable -> null
            }
        }

        override suspend fun installUpdate(onProgress: (percent: Int) -> Unit) = withContext(Dispatchers.IO) {
            val update = checkNotNull(available) { "No update to install" }
            var installer: File? = null
            updater.downloadUpdate(update.info).collect { progress ->
                onProgress(progress.percent.toInt())
                progress.file?.let { installer = it }
            }
            updater.installAndRestart(checkNotNull(installer) { "The download did not finish" })
        }
    }
