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
    fun getRange(
        start: Int,
        size: Int,
        sortBy: String? = null,
        filterBy: PaletteColors? = null
    ): List<Palette>

    /**
     * Retrieves a specific palette by its UUID.
     */
    fun getPalette(uuid: UUID): Palette?

    fun deletePalette(uuid: UUID): Boolean

    /**
     * Retrieves the colors of a specific palette by its UUID.
     */
    fun getColors(uuid: UUID): PaletteColors?

    /**
     * Updates the colors of an existing palette.
     */
    fun setColors(uuid: UUID, colors: PaletteColors)

    /**
     * Creates a new palette and returns its UUID.
     */
    fun createPalette(paletteObject: PaletteColors): UUID

    /**
     * Updates the metadata for an existing palette.
     */
    fun setPaletteMeta(uuid: UUID, metadata: Map<String, String>)
}
