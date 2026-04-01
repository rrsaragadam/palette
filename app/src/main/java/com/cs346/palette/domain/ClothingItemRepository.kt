package com.cs346.palette.domain

import android.graphics.Bitmap
import io.github.jan.supabase.network.SupabaseApi
import java.util.UUID

/**
 * Interface for the Palette repository.
 * Handles persistence and retrieval of Palette domain models.
 * LLC -> Lazy Load Capable.
 */
interface ClothingItemRepository {
    enum class SortableAttribute {
        PRIMARYCOLOR, META_CATEGORY, UPDATEDAT
    }

    /**
     * Retrieves a range of clothing items with optional sorting and filtering.
     * @param start The starting index for the range.
     * @param size The number of palettes to retrieve.
     * @param sortBy Optional Field to sort by
     * @param ascending Optional Sort returns ascending or descending
     * @param category Optional Filter by category
     */
    suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: String? = null,
        ascending: Boolean = false,
        category: String? = null,
        isFavourite: Boolean = false,
    ): List<ClothingItem>

    suspend fun getRangeByColorTarget(
        start: Int,
        size: Int,
        category: String,
        targetColor: Long,
        threshold_color_item: Int = 9000
    ): List<ClothingItem>


    suspend fun getClothingItem(id: UUID): ClothingItem?

    suspend fun deleteClothingItem(id: UUID): Boolean

    suspend fun createClothingItem(image: Bitmap): UUID

    suspend fun setClothingItemMeta(
        id: UUID,
        primaryColor: Long? = null,
        metadata: Map<String, String>? = null
    )

    suspend fun toggleClothingItemFavourite(id: UUID): Boolean
}