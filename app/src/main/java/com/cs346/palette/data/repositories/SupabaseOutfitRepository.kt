package com.cs346.palette.data.repositories

import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.Outfit
import com.cs346.palette.domain.OutfitRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

@Serializable
private data class OutfitRow(
    val id: String,
    @SerialName("profile_id")
    val profileId: String,
    @SerialName("palette_id")
    val paletteId: String? = null,
    @SerialName("is_public")
    val isPublic: Boolean = false,
    @SerialName("tags")
    val tags: List<String> = emptyList(),
    @SerialName("is_favourite")
    val isFavourite: Boolean = false,
    @SerialName("updated_at")
    val updatedAt: String? = null,
    val metadata: Map<String, String> = emptyMap(),
)

@Serializable
private data class OutfitItemRow(
    @SerialName("outfit_id")
    val outfitId: String,
    @SerialName("clothing_item_id")
    val clothingItemId: String,
    val metadata: Map<String, String> = emptyMap()
)

@Serializable
private data class ClothingCategoryRow(
    val id: String,
    val category: String
)

class SupabaseOutfitRepository(
    private val supabase: SupabaseClient,
    private val profileId: UUID
) : OutfitRepository {

    // raw outfit row
    private suspend fun getOutfitRow(id: UUID): OutfitRow? {
        return supabase
            .from("outfits")
            .select {
                filter {
                    eq("id", id.toString())
                    eq("profile_id", profileId.toString())
                }
            }
            .decodeList<OutfitRow>()
            .firstOrNull()
    }

    private suspend fun mapRowToOutfit(row: OutfitRow): Outfit {
        val outfitId = UUID.fromString(row.id)

        return Outfit(
            id = outfitId,
            clothingItemIds = getClothingItems(outfitId),
            paletteId = row.paletteId?.let(UUID::fromString),
            tags = row.tags,
            metadata = row.metadata
        )
    }

    override suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: OutfitRepository.SortableAttribute?,
        ascending: Boolean
    ): List<Outfit> {
        return try {
            val rows = supabase
                .from("outfits")
                .select {
                    filter {
                        eq("profile_id", profileId.toString())
                    }
                }
                .decodeList<OutfitRow>()

            val sortedRows = when (sortBy) {
                OutfitRepository.SortableAttribute.META_NAME -> {
                    rows.sortedBy { it.metadata["name"] ?: "" }
                }
                OutfitRepository.SortableAttribute.META_OCCASION -> {
                    rows.sortedBy { it.metadata["occasion"] ?: "" }
                }
                null -> rows
            }.let { if (ascending) it else it.reversed() }

            val pagedRows = sortedRows.drop(start).take(size)

            val result = mutableListOf<Outfit>()
            for (row in pagedRows) {
                result += mapRowToOutfit(row)
            }
            result
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    override suspend fun getOutfit(id: UUID): Outfit? {
        return try {
            val row = getOutfitRow(id) ?: return null
            mapRowToOutfit(row)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun getClothingItems(outfitId: UUID): List<UUID> {
        return try {
            val clothingIds = supabase
                .from("outfit_items")
                .select {
                    filter {
                        eq("outfit_id", outfitId.toString())
                    }
                }
                .decodeList<OutfitItemRow>()
                .map { UUID.fromString(it.clothingItemId) }

            var hatId: UUID? = null
            var shirtId: UUID? = null
            var pantsId: UUID? = null
            var shoesId: UUID? = null

            for (clothingId in clothingIds) {
                val clothingRow = supabase
                    .from("clothing_items")
                    .select {
                        filter {
                            eq("id", clothingId.toString())
                        }
                    }
                    .decodeList<ClothingCategoryRow>()
                    .firstOrNull()

                when (clothingRow?.category?.uppercase()) {
                    ClothingItemCategory.HAT.name -> hatId = clothingId
                    ClothingItemCategory.SHIRT.name -> shirtId = clothingId
                    ClothingItemCategory.PANTS.name -> pantsId = clothingId
                    ClothingItemCategory.SHOES.name -> shoesId = clothingId
                }
            }

            listOfNotNull(hatId, shirtId, pantsId, shoesId)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    override suspend fun deleteOutfit(outfitId: UUID): Boolean {
        return try {
            supabase
                .from("outfit_items")
                .delete {
                    filter {
                        eq("outfit_id", outfitId.toString())
                    }
                }

            supabase
                .from("outfits")
                .delete {
                    filter {
                        eq("id", outfitId.toString())
                        eq("profile_id", profileId.toString())
                    }
                }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun createOutfit(
        clothingItems: List<UUID>,
        paletteId: UUID,
        tags: List<String>
    ): UUID {
        return try {
            val newOutfitId = UUID.randomUUID()

            val outfitRow = OutfitRow(
                id = newOutfitId.toString(),
                profileId = profileId.toString(),
                paletteId = paletteId.toString(),
                tags = tags,
                isPublic = false,
                isFavourite = false,
                updatedAt = Instant.now().toString(),
                metadata = emptyMap()
            )

            println("=== createOutfit: inserting into outfits ===")
            println("profileId=$profileId")
            println("paletteId=$paletteId")
            println("clothingItems=$clothingItems")
            println("outfitRow=$outfitRow")

            supabase
                .from("outfits")
                .insert(outfitRow)

            val joinRows = clothingItems.map { clothingItemId ->
                OutfitItemRow(
                    outfitId = newOutfitId.toString(),
                    clothingItemId = clothingItemId.toString(),
                    metadata = emptyMap()
                )
            }

            println("=== createOutfit: inserting into outfit_items ===")
            println("joinRows=$joinRows")

            supabase
                .from("outfit_items")
                .insert(joinRows)

            newOutfitId
        } catch (e: Exception) {
            println("=== createOutfit FAILED ===")
            e.printStackTrace()
            throw e
        }
    }

    override suspend fun updateOutfit(
        id: UUID,
        clothingItems: List<UUID>,
        paletteId: UUID,
        tags: List<String>
    ) {
        try {
            val current = getOutfitRow(id) ?: return

            val updatedRow = OutfitRow(
                id = current.id,
                profileId = current.profileId,
                paletteId = paletteId.toString(),
                tags = tags,
                isPublic = current.isPublic,
                isFavourite = current.isFavourite,
                updatedAt = Instant.now().toString(),
                metadata = current.metadata
            )

            println("=== updateOutfit: deleting old outfit_items ===")
            println("outfitId=$id")

            supabase
                .from("outfit_items")
                .delete {
                    filter {
                        eq("outfit_id", id.toString())
                    }
                }

            println("=== updateOutfit: updating outfits row ===")
            println("updatedRow=$updatedRow")

            supabase
                .from("outfits")
                .update(updatedRow) {
                    filter {
                        eq("id", id.toString())
                        eq("profile_id", profileId.toString())
                    }
                }

            val joinRows = clothingItems.map { clothingItemId ->
                OutfitItemRow(
                    outfitId = id.toString(),
                    clothingItemId = clothingItemId.toString(),
                    metadata = emptyMap()
                )
            }

            println("=== updateOutfit: reinserting outfit_items ===")
            println("joinRows=$joinRows")

            supabase
                .from("outfit_items")
                .insert(joinRows)
        } catch (e: Exception) {
            println("=== updateOutfit FAILED ===")
            e.printStackTrace()
            throw e
        }
    }

    override suspend fun setOutfitMeta(
        id: UUID,
        metadata: Map<String, String>?
    ) {
        if (metadata == null) return

        val current = getOutfitRow(id) ?: return

        val updatedRow = OutfitRow(
            id = current.id,
            profileId = current.profileId,
            paletteId = current.paletteId,
            tags = current.tags,
            isPublic = current.isPublic,
            isFavourite = current.isFavourite,
            updatedAt = Instant.now().toString(),
            metadata = current.metadata + metadata
        )

        supabase
            .from("outfits")
            .update(updatedRow) {
                filter {
                    eq("id", id.toString())
                    eq("profile_id", profileId.toString())
                }
            }
    }

    override suspend fun getPalette(id: UUID): UUID? {
        return try {
            getOutfitRow(id)?.paletteId?.let(UUID::fromString)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}