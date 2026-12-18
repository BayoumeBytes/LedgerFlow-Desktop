package org.bayoumebytes.ledgerflow.features.colors.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class ColorDto(
    val id: String,
    val code: String,
    val codeKey: String? = null,
    val name: String,
    val hex: String? = null,
    val isActive: Boolean,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class ColorPageDto(val data: List<ColorDto>, val pagination: PaginationDto)

@Serializable
data class CreateColorRequest(val code: String, val name: String, val hex: String? = null)

/** No defaults: a null [hex] must be sent so the server clears the swatch. */
@Serializable
data class UpdateColorRequest(val code: String, val name: String, val hex: String?)

@Serializable
data class ColorActiveRequest(val isActive: Boolean)

/** POST /colors answers 200 with created=false when the code already exists. */
@Serializable
data class ColorCreateResult(val created: Boolean, val color: ColorDto)

@Serializable
data class ColorBulkRequest(val colors: List<CreateColorRequest>)

@Serializable
data class ColorImportRequest(val csv: String)

@Serializable
data class ColorFileDuplicateDto(val row: Int, val code: String, val mergedIntoRow: Int)

@Serializable
data class ColorBulkRowDto(val created: Boolean, val color: ColorDto, val row: Int = 0)

@Serializable
data class ColorBulkResult(
    val created: Int,
    val existing: Int,
    val duplicatesInFile: List<ColorFileDuplicateDto> = emptyList(),
    val results: List<ColorBulkRowDto> = emptyList(),
)
