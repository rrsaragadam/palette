package com.cs346.palette.domain

import android.graphics.Bitmap
import java.util.UUID

/**
 * Interface for the Palette repository.
 * Handles persistence and retrieval of Palette domain models.
 * LLC -> Lazy Load Capable.
 */

interface OutfitRepository {
    /**
     * Retrieves a range of outfits with optional sorting and filtering.
     *
     * sortBy examples:
     * - "updated_at"
     * - "updated_at_asc"
     * - "updated_at_desc"
     * - "tags"
     * - "tags_asc"
     * - "tags_desc"
     *
     * filterBy examples:
     * - null
     * - "favourite"
     * - "public"
     */
    suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: String? = null,
        filterBy: String? = null
    ): List<Outfit>
    suspend fun getOutfit(id: UUID): Outfit?

    suspend fun getClothingItems(outfitId: UUID): List<UUID>
    suspend fun deleteOutfit(outfitId: UUID): Boolean

    suspend fun toggleOutfitFavourite(outfitId: UUID): Boolean

    suspend fun toggleOutfitPublic(outfitId: UUID): Boolean

    suspend fun createOutfit(clothingItems: List<UUID>, paletteId: UUID, tags: List<String> = emptyList()): UUID
    suspend fun updateOutfit(id: UUID, clothingItems: List<UUID>, paletteId: UUID, tags: List<String> = emptyList())
    suspend fun setOutfitMeta(
        id: UUID,
        metadata: Map<String, String>? = null
    )

    suspend fun getPalette(id: UUID): UUID?

    suspend fun getPublicOutfitforUser(profileId: UUID, offset: Int, size: Int): List<Outfit>
}
