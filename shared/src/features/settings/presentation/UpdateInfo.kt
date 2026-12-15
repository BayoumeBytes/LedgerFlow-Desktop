package org.bayoumebytes.ledgerflow.features.settings.presentation

import kotlinx.serialization.Serializable

@Serializable
data class UpdateInfo(
    val version: String,
    val downloadUrl: String,
    val releaseNotes: String? = null
)
