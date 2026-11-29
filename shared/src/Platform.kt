package org.bayoumebytes.ledgerflow

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
