package org.bayoumebytes.ledgerflow.app.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.navigation.compose.*
import org.jetbrains.compose.resources.painterResource
import org.bayoumebytes.ledgerflow.app.*
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.LoginResponse
import org.bayoumebytes.ledgerflow.resources.*

@Composable
internal fun Sidebar(
    page: String,
    pages: List<String>,
    navigate: (String) -> Unit,
    session: LoginResponse
) {
    Column(
        Modifier
            .width(232.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
            .padding(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 12.dp),
        ) {
            androidx.compose.foundation.Image(
                painter = painterResource(Res.drawable.app_logo),
                contentDescription = AppName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
            Text(
                AppName,
                Modifier.padding(start = 9.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .padding(top = 8.dp, bottom = 12.dp)
                .fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    session.activeCompany?.companyName ?: L("need to create company"),
                    style = RecordTextStyle,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    L("Business workspace") + " · USD",
                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                    color = Muted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                L("WORKSPACE"),
                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                color = Muted,
                modifier = Modifier.padding(10.dp),
            )
            pages.forEach { p ->
                if (p == "Expenses") {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        L("MANAGEMENT"),
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        color = Muted,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Surface(
                    onClick = { navigate(p) },
                    shape = RoundedCornerShape(7.dp),
                    color = if (page == p) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Glyph(
                            p,
                            color = if (page == p) MaterialTheme.colorScheme.onPrimaryContainer else Muted,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            L(p),
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            color = if (page == p) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (page == p) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
