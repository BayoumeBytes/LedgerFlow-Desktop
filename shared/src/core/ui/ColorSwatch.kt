package org.bayoumebytes.ledgerflow.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** ARGB value of a "#RRGGBB" swatch, or null when [hex] is missing or malformed. */
internal fun swatchArgb(hex: String?): Long? =
    hex?.takeIf { Regex("#[0-9a-fA-F]{6}").matches(it) }?.let { 0xFF000000L or it.drop(1).toLong(16) }

/** An empty ring stands for a color without a swatch. */
@Composable
fun ColorSwatch(hex: String?, modifier: Modifier = Modifier) {
    val fill = swatchArgb(hex)?.let { Color(it) } ?: Color.Transparent
    Box(modifier.size(14.dp).background(fill, CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
}
