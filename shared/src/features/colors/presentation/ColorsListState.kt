package org.bayoumebytes.ledgerflow.features.colors.presentation

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.bayoumebytes.ledgerflow.core.ui.swatchArgb
import org.bayoumebytes.ledgerflow.features.colors.data.dto.*

data class ColorsListState(
    val query: String = "",
    val includeArchived: Boolean = false,
    val page: Int = 1,
    val loading: Boolean = false,
    val result: ColorPageDto? = null,
    val error: String? = null,
    val saving: Boolean = false,
    /** Error of the open editor or import dialog. */
    val formError: String? = null,
    /** Set when POST /colors returned an existing color instead of creating one. */
    val existing: ColorDto? = null,
    val importResult: ColorBulkResult? = null,
)

/** The session only carries the role; a MEMBER without COLOR_CREATE gets the server's 403. */
data class ColorAccess(val canCreate: Boolean, val canManage: Boolean)

fun colorAccess(role: String?): ColorAccess {
    val manage = role == "OWNER" || role == "ADMIN"
    return ColorAccess(canCreate = manage || role == "MEMBER", canManage = manage)
}

fun colorFormError(code: String, name: String, hex: String): String? = when {
    code.isBlank() -> "Enter a color code."
    code.trim().length > 64 -> "Color code must be 64 characters or fewer."
    name.isBlank() -> "Enter a color name."
    name.trim().length > 255 -> "Color name must be 255 characters or fewer."
    hex.isNotBlank() && swatchArgb(hex.trim()) == null -> "Enter the swatch as #RRGGBB."
    else -> null
}

sealed interface ColorImport {
    data class Rows(val request: ColorBulkRequest) : ColorImport
    data class Csv(val request: ColorImportRequest) : ColorImport
    data object Invalid : ColorImport
}

/** Text starting with "[" or "{" is read as JSON rows; anything else is sent to the server as CSV. */
fun parseColorImport(text: String): ColorImport {
    val input = text.trim()
    if (input.isEmpty()) return ColorImport.Invalid
    if (!input.startsWith("[") && !input.startsWith("{")) return ColorImport.Csv(ColorImportRequest(input))
    return try {
        val root = Json.parseToJsonElement(input)
        val array = (root as? JsonObject)?.get("colors") ?: root
        val rows = (array as JsonArray).map { element ->
            val row = element as JsonObject
            fun text(key: String) = (row[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
            CreateColorRequest(text("code")!!, text("name")!!, text("hex"))
        }
        if (rows.size in 1..1000) ColorImport.Rows(ColorBulkRequest(rows)) else ColorImport.Invalid
    } catch (_: Exception) {
        ColorImport.Invalid
    }
}
