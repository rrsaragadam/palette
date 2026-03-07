package com.cs346.palette.domain

import android.graphics.Bitmap
import java.util.UUID

/**
 * Interface for the Palette repository.
 * Handles persistence and retrieval of Palette domain models.
 * LLC -> Lazy Load Capable.
 */
interface ClothingItemRepository {
    enum class SortableAttribute {
        PRIMARYCOLOR, META_CATEGORY
    }

    /**
     * Retrieves a range of clothing items with optional sorting and filtering.
     * @param start The starting index for the range.
     * @param size The number of palettes to retrieve.
     * @param sortBy Optional Field to sort by
     * @param ascending Optional Sort returns ascending or descending
     * @param category Optional Filter by category
     */
    fun getRange(
        start: Int,
        size: Int,
        sortBy: SortableAttribute? = null,
        ascending: Boolean = true,
        category: String? = null,
    ): List<ClothingItem>

    fun getClothingItem(id: UUID): ClothingItem?

    fun deleteClothingItem(id: UUID): Boolean

    fun createClothingItem(image: Bitmap): UUID

    fun setClothingItemMeta(
        id: UUID,
        primaryColor: Long? = null,
        metadata: Map<String, String>? = null
    )
}
