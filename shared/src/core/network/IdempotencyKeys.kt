package org.bayoumebytes.ledgerflow.core.network

import kotlin.random.Random

/** One key per logical submission; retain it unchanged while retrying an uncertain response. */
internal fun newIdempotencyKey(): String = List(32) { Random.nextInt(16).toString(16) }.joinToString("")
