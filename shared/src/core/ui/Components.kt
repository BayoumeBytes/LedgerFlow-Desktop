package org.bayoumebytes.ledgerflow.core.ui

import androidx.compose.material3.MaterialTheme
import org.bayoumebytes.ledgerflow.app.LocalArabic
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.bayoumebytes.ledgerflow.app.L

val Muted: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

// Resolve each value independently of the surrounding RTL or LTR layout.
val RecordTextStyle: TextStyle
    @Composable get() = recordTextStyle(TextDirection.ContentOrLtr)
val LtrRecordTextStyle: TextStyle
    @Composable get() = recordTextStyle(TextDirection.Ltr)

/** A `style` argument replaces the theme's text style, so the Arabic font is carried over here. */
@Composable
private fun recordTextStyle(direction: TextDirection) =
    TextStyle(
        textDirection = direction,
        fontFamily = if (LocalArabic.current) LocalTextStyle.current.fontFamily else null,
    )
val LocalCompact = staticCompositionLocalOf { false }

/** The signed-in user's role in the active company; only OWNER and ADMIN may send manual and new-item lines. */
val LocalCompanyRole = staticCompositionLocalOf<String?> { null }

fun canCreateCatalogItems(role: String?): Boolean = role == "OWNER" || role == "ADMIN"

@Composable
fun Glyph(
    name: String,
    modifier: Modifier = Modifier.size(20.dp),
    color: Color = LocalContentColor.current,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(a: Float, b: Float, c: Float, d: Float) =
            drawLine(
                color,
                androidx.compose.ui.geometry.Offset(w * a, h * b),
                androidx.compose.ui.geometry.Offset(w * c, h * d),
                1.7.dp.toPx(),
                StrokeCap.Round,
            )
        when (name) {
            "Dashboard" -> {
                for (x in listOf(.12f, .57f)) for (y in listOf(.12f, .57f)) drawRoundRect(
                    color,
                    androidx.compose.ui.geometry.Offset(w * x, h * y),
                    androidx.compose.ui.geometry.Size(w * .3f, h * .3f),
                    androidx.compose.ui.geometry.CornerRadius(2f),
                    style = stroke,
                )
            }

            "Customers" -> {
                drawCircle(
                    color,
                    w * .17f,
                    androidx.compose.ui.geometry.Offset(w * .42f, h * .3f),
                    style = stroke,
                )
                drawArc(
                    color,
                    180f,
                    180f,
                    false,
                    androidx.compose.ui.geometry.Offset(w * .12f, h * .57f),
                    androidx.compose.ui.geometry.Size(w * .6f, h * .4f),
                    style = stroke,
                )
                line(.77f, .25f, .87f, .45f)
                line(.78f, .62f, .9f, .84f)
            }

            "Credit notes" -> {
                drawRoundRect(color, androidx.compose.ui.geometry.Offset(w * .18f, h * .08f),
                    androidx.compose.ui.geometry.Size(w * .64f, h * .84f),
                    androidx.compose.ui.geometry.CornerRadius(2f), style = stroke)
                line(.32f, .34f, .68f, .34f)
                line(.32f, .52f, .68f, .52f)
                line(.4f, .72f, .6f, .72f)
            }
            "Refunds" -> {
                drawArc(color, 40f, 280f, false,
                    androidx.compose.ui.geometry.Offset(w * .15f, h * .15f),
                    androidx.compose.ui.geometry.Size(w * .7f, h * .7f), style = stroke)
                line(.15f, .1f, .15f, .4f)
                line(.15f, .4f, .43f, .4f)
            }

            "Reports" -> {
                line(.15f, .9f, .9f, .9f)
                line(.25f, .72f, .25f, .48f)
                line(.5f, .72f, .5f, .18f)
                line(.75f, .72f, .75f, .35f)
            }

            "Search" -> {
                drawCircle(
                    color,
                    w * .27f,
                    androidx.compose.ui.geometry.Offset(w * .4f, h * .4f),
                    style = stroke,
                )
                line(.61f, .61f, .9f, .9f)
            }

            "Plus" -> {
                line(.5f, .15f, .5f, .85f)
                line(.15f, .5f, .85f, .5f)
            }

            "Arrow" -> {
                line(.15f, .5f, .85f, .5f)
                line(.62f, .25f, .87f, .5f)
                line(.62f, .75f, .87f, .5f)
            }

            "More" -> {
                for (x in listOf(.2f, .5f, .8f)) drawCircle(
                    color,
                    w * .06f,
                    androidx.compose.ui.geometry.Offset(w * x, h * .5f),
                )
            }

            "Payments",
            "Expenses" -> {
                drawRoundRect(
                    color,
                    androidx.compose.ui.geometry.Offset(w * .1f, h * .22f),
                    androidx.compose.ui.geometry.Size(w * .8f, h * .6f),
                    androidx.compose.ui.geometry.CornerRadius(3f),
                    style = stroke,
                )
                line(.12f, .4f, .88f, .4f)
                line(.25f, .64f, .43f, .64f)
            }

            "Products" -> {
                line(.12f, .2f, .88f, .2f)
                line(.12f, .5f, .88f, .5f)
                line(.12f, .8f, .88f, .8f)
            }
            "Inventory" -> {
                line(.1f, .3f, .5f, .1f)
                line(.5f, .1f, .9f, .3f)
                line(.1f, .3f, .5f, .52f)
                line(.5f, .52f, .9f, .3f)
                line(.1f, .3f, .1f, .75f)
                line(.1f, .75f, .5f, .95f)
                line(.5f, .95f, .9f, .75f)
                line(.9f, .75f, .9f, .3f)
                line(.5f, .52f, .5f, .95f)
            }

            "Colors" -> {
                drawCircle(color, w * .22f, androidx.compose.ui.geometry.Offset(w * .5f, h * .3f), style = stroke)
                drawCircle(color, w * .22f, androidx.compose.ui.geometry.Offset(w * .3f, h * .66f), style = stroke)
                drawCircle(color, w * .22f, androidx.compose.ui.geometry.Offset(w * .7f, h * .66f), style = stroke)
            }

            "Settings" -> {
                drawCircle(color, w * .32f, center, style = stroke)
                drawCircle(color, w * .1f, center, style = stroke)
                for (x in listOf(.1f, .9f)) line(x, .5f, if (x < .5f) .2f else .8f, .5f)
            }

            "Upload" -> {
                line(.5f, .65f, .5f, .12f)
                line(.28f, .34f, .5f, .12f)
                line(.72f, .34f, .5f, .12f)
                line(.18f, .63f, .18f, .87f)
                line(.18f, .87f, .82f, .87f)
                line(.82f, .87f, .82f, .63f)
            }

            "Edit" -> {
                line(.2f, .8f, .3f, .55f)
                line(.3f, .55f, .7f, .15f)
                line(.7f, .15f, .85f, .3f)
                line(.85f, .3f, .45f, .7f)
                line(.45f, .7f, .2f, .8f)
                line(.15f, .88f, .52f, .88f)
            }

            else -> {
                drawRoundRect(
                    color,
                    androidx.compose.ui.geometry.Offset(w * .2f, h * .08f),
                    androidx.compose.ui.geometry.Size(w * .6f, h * .84f),
                    androidx.compose.ui.geometry.CornerRadius(2f),
                    style = stroke,
                )
                line(.34f, .35f, .66f, .35f)
                line(.34f, .53f, .66f, .53f)
                line(.34f, .7f, .55f, .7f)
            }
        }
    }
}

@Composable
fun Heading(text: String, subtitle: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                L(text),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (subtitle != null)
                Text(
                    L(subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
        }
        action?.invoke()
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(if (LocalCompact.current) 16.dp else 22.dp), content = content)
    }
}

@Composable
fun Badge(text: String) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < .35f
    val color =
        when (text) {
            "Paid",
            "Active",
            "In stock" -> if (dark) Color(0xFF87DBB2) else Color(0xFF17613E)
            "Posted", "ISSUED" -> if (dark) Color(0xFFA6C9FF) else Color(0xFF244C94)
            "Overdue", "VOIDED", "VOID" -> if (dark) Color(0xFFFFAAA6) else Color(0xFF9D272B)
            "Partially paid",
            "Unpaid",
            "Low stock" -> if (dark) Color(0xFFFFD08A) else Color(0xFF78490C)
            else -> Muted
        }
    Surface(color = color.copy(alpha = .10f), shape = RoundedCornerShape(5.dp)) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(Modifier.size(5.dp).background(color, CircleShape))
            Text(L(text), color = color, fontSize = MaterialTheme.typography.bodySmall.fontSize, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun Action(text: String, onClick: () -> Unit, primary: Boolean = true, enabled: Boolean = true) {
    if (primary)
        Button(
            onClick,
            enabled = enabled,
            shape = RoundedCornerShape(7.dp),
            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 11.dp),
        ) {
            Glyph("Plus", Modifier.size(15.dp))
            Spacer(Modifier.width(7.dp))
            Text(L(text), fontSize = MaterialTheme.typography.bodyMedium.fontSize)
        }
    else
        OutlinedButton(
            onClick,
            enabled = enabled,
            shape = RoundedCornerShape(7.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(L(text), fontSize = MaterialTheme.typography.bodyMedium.fontSize)
        }
}

@Composable
fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "Search records…",
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value,
        onChange,
        modifier.heightIn(min = 48.dp),
        singleLine = true,
        placeholder = { Text(L(placeholder), fontSize = MaterialTheme.typography.bodyMedium.fontSize) },
        leadingIcon = { Glyph("Search", color = Muted) },
        shape = RoundedCornerShape(8.dp),
        textStyle = MaterialTheme.typography.bodySmall,
        colors =
            OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
    )
}

@Composable
fun SelectField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            { expanded = true },
            shape = RoundedCornerShape(7.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.heightIn(min = 44.dp).fillMaxWidth(),
        ) {
            Text(
                L(selected),
                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("⌄", Modifier.padding(start = 8.dp))
        }
        DropdownMenu(expanded, { expanded = false }, modifier = Modifier.heightIn(max = 340.dp)) {
            Text(
                L(label),
                Modifier.padding(12.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
            )
            options.forEachIndexed { i, text ->
                DropdownMenuItem(
                    text = { Text(L(text), fontSize = MaterialTheme.typography.bodyMedium.fontSize) },
                    onClick = {
                        expanded = false
                        onSelect(i)
                    },
                )
            }
        }
    }
}

@Composable
fun Field(
    label: String,
    value: String,
    change: (String) -> Unit,
    modifier: Modifier = Modifier,
    single: Boolean = true,
) {
    OutlinedTextField(
        value,
        change,
        label = { Text(L(label), fontSize = MaterialTheme.typography.bodyMedium.fontSize) },
        modifier = modifier.fillMaxWidth(),
        singleLine = single,
        minLines = if (single) 1 else 3,
        shape = RoundedCornerShape(8.dp),
        textStyle = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
fun FormDialog(
    title: String,
    close: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    dismissEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog({ if (dismissEnabled) close() }, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight(if (LocalCompact.current) 1f else .90f)
                .imePadding(),
            shape = RoundedCornerShape(if (LocalCompact.current) 0.dp else 16.dp),
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        L(title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(close, enabled = dismissEnabled) { Text(L("Close")) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = content,
                )
                if (footer != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
                        footer()
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorText(error: String?) {
    if (error != null)
        Text(
            L(error),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
}

@Composable
fun EmptyState(title: String = "No matching records", hint: String = "Try another search or adjust your filters.") {
    Column(
        Modifier.fillMaxWidth().padding(36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Glyph("Search", Modifier.size(30.dp), Muted)
        Text(
            L(title),
            Modifier.padding(top = 12.dp),
            fontWeight = FontWeight.Medium,
        )
        Text(L(hint), color = Muted, fontSize = MaterialTheme.typography.bodyMedium.fontSize)
    }
}

private val NumericHeaders =
    setOf(
        "Amount", "Total", "Price", "Unit price", "Selling price", "Cost", "Current balance",
        "Debit", "Credit", "Running balance", "Applied to invoice", "Payments received",
        "Quantity", "Invoiced", "Credited", "Remaining", "Stock on hand", "Threshold", "Available",
    )

@Composable
fun DataTable(
    headers: List<String>,
    rows: List<List<String>>,
    onRow: ((Int) -> Unit)?,
    badges: Set<Int> = emptySet(),
    /** Drawn before the first cell of each row, for example a color swatch. */
    leading: (@Composable (Int) -> Unit)? = null,
    /** Drawn after the last cell of each row, for example a row action button. */
    trailing: (@Composable (Int) -> Unit)? = null,
    emptyTitle: String = "No matching records",
    emptyHint: String = "Try another search or adjust your filters.",
) {
    if (rows.isEmpty()) {
        EmptyState(emptyTitle, emptyHint)
        return
    }
    if (LocalCompact.current) {
        rows.forEachIndexed { i, row ->
            Column(
                Modifier.fillMaxWidth()
                    .then(if (onRow != null) Modifier.clickable { onRow(i) } else Modifier)
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEachIndexed { j, cell ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            L(headers[j]),
                            color = Muted,
                            fontSize = MaterialTheme.typography.bodySmall.fontSize,
                            modifier = Modifier.weight(.8f),
                        )
                        if (j in badges && cell != "—") Badge(cell)
                        else if (j == 0 && leading != null)
                            Row(
                                Modifier.weight(1.2f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                leading(i)
                                Text(L(cell), style = RecordTextStyle, fontSize = MaterialTheme.typography.bodyMedium.fontSize, fontWeight = FontWeight.SemiBold)
                            }
                        else
                            Text(
                                L(cell),
                                style = RecordTextStyle,
                                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                fontWeight = if (j == 0) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1.2f),
                            )
                    }
                }
                if (trailing != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { trailing(i) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    } else {
        Row(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .35f))
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            headers.forEach {
                Text(
                    L(it),
                    Modifier.weight(1f).padding(end = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                    textAlign = if (it in NumericHeaders) TextAlign.End else TextAlign.Start,
                )
            }
            if (trailing != null) Spacer(Modifier.weight(.8f))
        }
        rows.forEachIndexed { i, row ->
            Row(
                Modifier.fillMaxWidth()
                    .then(if (onRow != null) Modifier.clickable { onRow(i) } else Modifier)
                    .padding(horizontal = 12.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                row.forEachIndexed { j, cell ->
                    Box(
                        Modifier.weight(1f).padding(end = 8.dp),
                        contentAlignment =
                            if (headers[j] in NumericHeaders) Alignment.CenterEnd
                            else Alignment.CenterStart,
                    ) {
                        if (j in badges && cell != "—") Badge(cell)
                        else
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (j == 0) leading?.invoke(i)
                                Text(
                                    L(cell),
                                    style = RecordTextStyle.copy(fontFeatureSettings = "tnum"),
                                    fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                    fontWeight = if (j == 0) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                    }
                }
                if (trailing != null) Box(Modifier.weight(.8f), contentAlignment = Alignment.CenterEnd) { trailing(i) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f))
        }
    }
}

@Composable
fun InfoRow(label: String, value: String, strong: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(L(label), Modifier.weight(1f), fontSize = MaterialTheme.typography.bodyMedium.fontSize, color = Muted)
        Text(
            L(value),
            Modifier.weight(1f),
            style =
                if (label == "Phone" || label == "Email") LtrRecordTextStyle else RecordTextStyle,
            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
            fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

private const val PrivacyPolicyUrl = "https://tryledgerflow.com/privacy"

@Composable
fun PrivacyPolicyLink(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    TextButton({ uriHandler.openUri(PrivacyPolicyUrl) }, modifier) {
        Text(L("Privacy Policy"))
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        L(text),
        fontSize = MaterialTheme.typography.titleMedium.fontSize,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 14.dp),
    )
}
