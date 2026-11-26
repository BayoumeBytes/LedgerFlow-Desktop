package org.example.ktckmp.core.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.L
import org.example.ktckmp.core.model.*

@Composable
fun CountLabel(count: Int, label: String) {
    Row(
        Modifier.padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(L(label), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Badge(count.toString())
    }
}
