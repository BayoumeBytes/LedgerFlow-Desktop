package org.bayoumebytes.ledgerflow.core.network

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

private const val DEVELOPMENT_BASE_URL = "https://ledger-flow-tan-three.vercel.app/api/v1"

@OptIn(ExperimentalNativeApi::class)
internal actual fun configuredApiBaseUrl(default: String): String =
    if (Platform.isDebugBinary) DEVELOPMENT_BASE_URL else default
