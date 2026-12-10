@file:OptIn(InternalResourceApi::class)

package org.bayoumebytes.ledgerflow.resources

import kotlin.OptIn
import kotlin.String
import kotlin.collections.MutableMap
import org.jetbrains.compose.resources.FontResource
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.ResourceContentHash
import org.jetbrains.compose.resources.ResourceItem

private const val MD: String = "composeResources/org.bayoumebytes.ledgerflow.resources/"

@delegate:ResourceContentHash(-1_806_504_794)
public val Res.font.ledger_sans: FontResource by lazy {
      FontResource("font:ledger_sans", setOf(
        ResourceItem(setOf(), "${MD}font/ledger_sans.ttf", -1, -1),
      ))
    }

@InternalResourceApi
internal fun _collectCommonMainFont0Resources(map: MutableMap<String, FontResource>) {
  map.put("ledger_sans", Res.font.ledger_sans)
}
