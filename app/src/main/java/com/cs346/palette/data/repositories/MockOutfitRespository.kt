package com.cs346.palette.data.repositories

import com.cs346.palette.domain.*
import java.util.UUID
import kotlin.math.min

class MockOutfitRepository(
    private val clothingRepo: ClothingItemRepository,
    private val paletteRepo: PaletteRepository
) : OutfitRepository {

    private val outfits = mutableListOf<Outfit>()

    init {
        val allItems = clothingRepo.getRange(0, 100)
        val allPalettes = paletteRepo.getRange(0, 100, null, null)

        if (allItems.size >= 3 && allPalettes.isNotEmpty()) {
            outfits.add(
                Outfit(
                    id = UUID.randomUUID(),
                    clothingItemIds = allItems.take(3).map { it.id },
                    paletteId = allPalettes[0].uuid,
                    metadata = mapOf(
                        "name" to "Casual Fit",
                        "occasion" to "Everyday"
                    )
                )
            )
        }

        if (allItems.size >= 6 && allPalettes.size > 1) {
            outfits.add(
                Outfit(
                    id = UUID.randomUUID(),
                    clothingItemIds = allItems.subList(3, 6).map { it.id },
                    paletteId = allPalettes[1].uuid,
                    metadata = mapOf(
                        "name" to "Street Style",
                        "occasion" to "Outdoor"
                    )
                )
            )
        }
    }

    override fun getRange(
        start: Int,
        size: Int,
        sortBy: OutfitRepository.SortableAttribute?,
        ascending: Boolean
    ): List<Outfit> {

        val sorted = if (sortBy != null) {
            val sortedList = outfits.sortedWith(compareBy { outfit ->
                when (sortBy) {
                    OutfitRepository.SortableAttribute.META_NAME ->
                        outfit.metadata["name"] ?: ""

                    OutfitRepository.SortableAttribute.META_OCCASION ->
                        outfit.metadata["occasion"] ?: ""
                }
            })

            if (ascending) sortedList else sortedList.reversed()
        } else {
            outfits
        }

        if (start >= sorted.size) return emptyList()

        val end = min(start + size, sorted.size)
        return sorted.slice(start until end)
    }

    fun getOutfit(id: UUID): Outfit? {
        return outfits.find { it.id == id }
    }

    override fun getClothingItems(outfitId: UUID): List<UUID> {
        val outfit = getOutfit(outfitId) ?: return emptyList()
        return outfit.clothingItemIds;
    }

    override fun createOutfit(
        clothingItems: List<UUID>,
        paletteId: UUID
    ): UUID {
        val id = UUID.randomUUID()

        outfits.add(
            Outfit(
                id = id,
                clothingItemIds = clothingItems,
                paletteId = paletteId,
                metadata = emptyMap()
            )
        )

        return id
    }

    override fun setOutfitMeta(
        id: UUID,
        metadata: Map<String, String>?
    ) {
        if (metadata == null) return

        val index = outfits.indexOfFirst { it.id == id }
        if (index == -1) return

        val current = outfits[index]

        outfits[index] = current.copy(
            metadata = current.metadata + metadata
        )
    }

    override fun getPalette(id: UUID): UUID? {
        return getOutfit(id)?.paletteId
    }

    fun setPalette(id: UUID, paletteId: UUID) {
        val index = outfits.indexOfFirst { it.id == id }
        if (index == -1) return

        val current = outfits[index]

        outfits[index] = current.copy(
            paletteId = paletteId
        )
    }
}