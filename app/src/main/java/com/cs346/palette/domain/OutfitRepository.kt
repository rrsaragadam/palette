package com.cs346.palette.domain

import android.graphics.Bitmap
import java.util.UUID

/**
 * Interface for the Palette repository.
 * Handles persistence and retrieval of Palette domain models.
 * LLC -> Lazy Load Capable.
 */
interface OutfitRepository {
    enum class SortableAttribute { META_NAME, META_OCCASION }

    /**
     * Retrieves a range of clothing items with optional sorting and filtering.
     * @param start The starting index for the range.
     * @param size The number of palettes to retrieve.
     * @param sortBy Optional Field to sort by
     * @param ascending Optional sort returns ascending or descending
     * @param filterBy Optional Boolean function for filter function
     */
    suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: SortableAttribute? = null,
        ascending: Boolean = true,
        // filterBy: ,// todo: figure out an implementation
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
