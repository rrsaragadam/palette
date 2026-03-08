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
        // init each clothing item with a repo
        val hats = clothingRepo.getRange(0, 100, null, true, ClothingItemCategory.HAT.name)
        val shirts = clothingRepo.getRange(0, 100, null, true, ClothingItemCategory.SHIRT.name)
        val pants = clothingRepo.getRange(0, 100, null, true, ClothingItemCategory.PANTS.name)
        val shoes = clothingRepo.getRange(0, 100, null, true, ClothingItemCategory.SHOES.name)

        val palettes = paletteRepo.getRange(0, 100, null, null)

        val random = kotlin.random.Random
        val outfitCount = 16
        val tagPool = listOf("Casual", "Formal", "Work", "Date", "Gym")

        // Gets random outfits and create in outfit
        // need some algo to take over later (Maybe)
        for (i in 0 until outfitCount) {
            val clothingIds = listOf(
                hats[random.nextInt(hats.size)].id,
                shirts[random.nextInt(shirts.size)].id,
                pants[random.nextInt(pants.size)].id,
                shoes[random.nextInt(shoes.size)].id
            )

            val palette = palettes[random.nextInt(palettes.size)]
            val randomTags = tagPool.shuffled(random).take(random.nextInt(1, 4))


            outfits.add(
                Outfit(
                    id = UUID.randomUUID(),
                    clothingItemIds = clothingIds,
                    paletteId = palette.uuid,
                    // Setting tags
                    tags = randomTags,
                    metadata = mapOf(
                        "name" to "Outfit ${i + 1}",
                        // I'm not sure what this does tbh
                        "occasion" to listOf("Casual", "Formal", "Work", "Date", "Gym")[random.nextInt(4)],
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

    override fun getOutfit(id: UUID): Outfit? {
        return outfits.find { it.id == id }
    }

    override fun getClothingItems(outfitId: UUID): List<UUID> {
        val outfit = getOutfit(outfitId) ?: return emptyList()
        return outfit.clothingItemIds;
    }

    override fun createOutfit(
        clothingItems: List<UUID>,
        paletteId: UUID,
        tags: List<String>
    ): UUID {
        val id = UUID.randomUUID()

        outfits.add(
            0,
            Outfit(
                id = id,
                clothingItemIds = clothingItems,
                paletteId = paletteId,
                tags = tags,
                metadata = emptyMap()
            )
        )

        return id
    }

    // Parsing each new elements into a outfit
    override fun updateOutfit(
        id: UUID,
        clothingItems: List<UUID>,
        paletteId: UUID,
        tags: List<String>
    ) {
        val index = outfits.indexOfFirst { it.id == id }
        if (index == -1) return

        val current = outfits[index]
        outfits[index] = current.copy(
            clothingItemIds = clothingItems,
            paletteId = paletteId,
            tags = tags
        )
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


    override fun deleteOutfit(outfitId: UUID): Boolean {
        val index = outfits.indexOfFirst { it.id == outfitId }
        if (index == -1) return false
        outfits.removeAt(index)
        return true
    }
}