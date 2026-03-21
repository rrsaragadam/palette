package com.cs346.palette.domain

import android.content.Context
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.OutfitComponent
import java.util.UUID

data class Outfit(
    val id: UUID,
    val clothingItemIds: List<UUID>,
    val paletteId: UUID?,
    val tags: List<String> = emptyList(),
    val metadata: Map<String, String> = emptyMap(),
    val isPublic: Boolean = false,
    val profileId: UUID? = null
)

suspend fun Outfit.toCarouselItem(
    context: Context,
    clothingItemRepo: ClothingItemRepository
): CarouselItem {
    val clothingItems = clothingItemIds
        .mapNotNull { clothingItemRepo.getClothingItem(it) }
        .map { it.toCarouselItem(context) }

    return CarouselItem.OutfitItem(
        {
            OutfitComponent(clothingItems)
        },
        id
    )
}
