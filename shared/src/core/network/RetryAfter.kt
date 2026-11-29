package org.bayoumebytes.ledgerflow.core.network

import io.ktor.http.fromHttpToGmtDate
import io.ktor.util.date.getTimeMillis

internal fun retryAfterMillis(value: String?, now: Long = getTimeMillis()): Long? {
    val text = value?.trim() ?: return null
    text.toLongOrNull()?.let { return it.coerceAtLeast(0).coerceAtMost(Long.MAX_VALUE / 1_000) * 1_000 }
    return runCatching { (text.fromHttpToGmtDate().timestamp - now).coerceAtLeast(0) }.getOrNull()
}
