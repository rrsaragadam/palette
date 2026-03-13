package com.cs346.palette.domain

import android.content.Context
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.OutfitComponent
import java.util.UUID

data class Outfit(
    val id: UUID,
    val clothingItemIds: List<UUID>,
    val paletteId: UUID,
    val tags: List<String> = emptyList(),
    val metadata: Map<String, String> = emptyMap(),
)

fun Outfit.toCarouselItem(context: Context, clothingItemRepo: ClothingItemRepository): CarouselItem {
    return CarouselItem.OutfitItem({
        val clothingItems = clothingItemIds
            .mapNotNull { clothingItemRepo.getClothingItem(it) }
            .map { it.toCarouselItem(context) }

        OutfitComponent(clothingItems)
    }, id)
}
