package com.cs346.palette.data.repositories

import com.cs346.palette.domain.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.min

class MockOutfitRepository(
    private val clothingRepo: ClothingItemRepository,
    private val paletteRepo: PaletteRepository
) : OutfitRepository {

    private val outfits = mutableListOf<Outfit>()

    init {
        CoroutineScope(Dispatchers.Default).launch {
            val hats = clothingRepo.getRange(0, 100, null, true, ClothingItemCategory.HAT.name)
            val shirts = clothingRepo.getRange(0, 100, null, true, ClothingItemCategory.SHIRT.name)
            val pants = clothingRepo.getRange(0, 100, null, true, ClothingItemCategory.PANTS.name)
            val shoes = clothingRepo.getRange(0, 100, null, true, ClothingItemCategory.SHOES.name)
            val palettes = paletteRepo.getRange(0, 100, null, null)

            if (
                hats.isEmpty() ||
                shirts.isEmpty() ||
                pants.isEmpty() ||
                shoes.isEmpty() ||
                palettes.isEmpty()
            ) {
                return@launch
            }

            repeat(16) { i ->
                outfits.add(
                    Outfit(
                        id = UUID.randomUUID(),
                        clothingItemIds = listOf(
                            hats.random().id,
                            shirts.random().id,
                            pants.random().id,
                            shoes.random().id
                        ),
                        paletteId = palettes.random().uuid,
                        tags = listOf(
                            listOf("Casual", "Formal", "Work", "Date", "Gym").random()
                        ),
                        isPublic = false,
                        isFavourite = false,
                        metadata = mapOf(
                            "name" to "Outfit ${i + 1}",
                            "occasion" to listOf("Everyday", "Outdoor", "Street", "Formal").random()
                        )
                    )
                )
            }
        }
    }

    override suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: String?,
        filterBy: String?
    ): List<Outfit> {

        val normalizedSort = sortBy?.trim()?.lowercase()
        val normalizedFilter = filterBy?.trim()?.lowercase()

        val filtered = outfits.filter { outfit ->
            when (normalizedFilter) {
                "favourite", "favorite" -> outfit.isFavourite
                "public" -> outfit.isPublic
                else -> true
            }
        }

        val sorted = when (normalizedSort) {
            "tags", "tags_asc" -> filtered.sortedBy { it.tags.joinToString(",") }
            "tags_desc" -> filtered.sortedByDescending { it.tags.joinToString(",") }
            "updated_at_asc" -> filtered
            "updated_at", "updated_at_desc", null -> filtered
            else -> filtered
        }

        if (start >= sorted.size) return emptyList()

        val end = min(start + size, sorted.size)
        return sorted.slice(start until end)
    }

    override suspend fun getOutfit(id: UUID): Outfit? {
        return outfits.find { it.id == id }
    }

    override suspend fun getClothingItems(outfitId: UUID): List<UUID> {
        val outfit = getOutfit(outfitId) ?: return emptyList()
        return outfit.clothingItemIds;
    }

    override suspend fun createOutfit(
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
                isPublic = false,
                isFavourite = false,
                metadata = emptyMap()
            )
        )

        return id
    }

    // Parsing each new elements into a outfit
    override suspend fun updateOutfit(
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

    override suspend fun setOutfitMeta(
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

    override suspend fun getPalette(id: UUID): UUID? {
        return getOutfit(id)?.paletteId
    }

    override suspend fun toggleOutfitFavourite(outfitId: UUID): Boolean {
        val index = outfits.indexOfFirst { it.id == outfitId }
        if (index == -1) return false

        val current = outfits[index]
        outfits[index] = current.copy(
            isFavourite = !current.isFavourite
        )
        return true
    }

    override suspend fun toggleOutfitPublic(outfitId: UUID): Boolean {
        val index = outfits.indexOfFirst { it.id == outfitId }
        if (index == -1) return false

        val current = outfits[index]
        outfits[index] = current.copy(
            isPublic = !current.isPublic
        )
        return true
    }

    fun setPalette(id: UUID, paletteId: UUID) {
        val index = outfits.indexOfFirst { it.id == id }
        if (index == -1) return

        val current = outfits[index]

        outfits[index] = current.copy(
            paletteId = paletteId
        )
    }


    override suspend fun deleteOutfit(outfitId: UUID): Boolean {
        val index = outfits.indexOfFirst { it.id == outfitId }
        if (index == -1) return false
        outfits.removeAt(index)
        return true
    }

    override suspend fun getPublicOutfitforUser(profileId: UUID, offset: Int, size: Int): List<Outfit> {
        return outfits
            .filter { it.profileId == profileId && it.isPublic }
            .drop(offset)
            .take(size)
    }
}