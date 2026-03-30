package com.cs346.palette.domain

import java.util.UUID

/**
 * Interface for the Palette repository.
 * Handles persistence and retrieval of Palette domain models.
 * LLC -> Lazy Load Capable.
 */
interface PaletteRepository {
    /**
     * Retrieves a range of palettes with optional sorting and filtering.
     * @param start The starting index for the range.
     * @param size The number of palettes to retrieve.
     * @param sortBy Optional field name to sort by.
     * @param filterBy Optional paletteObject to filter by.
     */
     suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: String? = null,
        filterBy: String? = null
    ): List<Palette>


    suspend fun getRangeByTargetColors(
        start: Int,
        size: Int,
        targetColors: List<Long>,
        threshold_palette_component: Int = 25000,
        filterBy: String? = "User"
    ): List<Palette>

    /**
     * Retrieves a specific palette by its UUID.
     */
    suspend fun getPalette(uuid: UUID): Palette?

    suspend fun deletePalette(uuid: UUID): Boolean

    /**
     * Retrieves the colors of a specific palette by its UUID.
     */
    suspend fun getColors(uuid: UUID): PaletteColors?

    /**
     * Updates the colors of an existing palette.
     */
    suspend fun setColors(uuid: UUID, colors: PaletteColors)

    /**
     * Creates a new palette and returns its UUID.
     */
    suspend fun createPalette(paletteObject: PaletteColors): UUID

    /**
     * Updates the metadata for an existing palette.
     */
    suspend fun setPaletteMeta(uuid: UUID, metadata: Map<String, String>)
}
