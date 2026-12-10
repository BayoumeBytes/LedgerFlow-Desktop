package org.bayoumebytes.ledgerflow.core.model

import kotlin.time.Clock

internal fun currentDateUtc(): String = Clock.System.now().toString().substringBefore('T')

internal fun isValidDate(value: String): Boolean = validDateRange(value, value)
