package com.cs346.palette.data.repositories

import com.cs346.palette.domain.Outfit
import com.cs346.palette.domain.OutfitRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID
import com.cs346.palette.domain.ClothingItemCategory


// DB keyword translation to local variables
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

// DB keyword translation to local variables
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

private data class SeedOutfit(
    val clothingItems: List<UUID>,
    val paletteId: UUID,
    val tags: List<String>,
    val metadata: Map<String, String>
)

class SupabaseOutfitRepository(
    private val supabase: SupabaseClient,
    private val profileId: UUID
) : OutfitRepository {

    init {
        seedDatabaseIfNeeded()
    }

    private fun seedDatabaseIfNeeded() {

        val seedOutfits = listOf(
            SeedOutfit(
                clothingItems = listOf(
                    UUID.fromString("1b69367b-ff37-4250-9188-addd1dcf39f9"), // HAT
                    UUID.fromString("254e509b-5df1-498c-8451-ba3fa9d2c9ac"), // SHIRT
                    UUID.fromString("302a3f19-ad57-4449-aeb7-ef380fe37f78"), // PANTS
                    UUID.fromString("231c9c57-3cd6-43ca-8758-3f1af3140772")  // SHOES
                ),
                paletteId = UUID.fromString("56052dea-c357-49f2-9a7a-78143e59c7ee"), // Red Black White
                tags = listOf("Casual"),
                metadata = mapOf(
                    "name" to "Outfit 1",
                    "occasion" to "Everyday"
                )
            ),
            SeedOutfit(
                clothingItems = listOf(
                    UUID.fromString("1b69367b-ff37-4250-9188-addd1dcf39f9"), // HAT
                    UUID.fromString("254e509b-5df1-498c-8451-ba3fa9d2c9ac"), // SHIRT
                    UUID.fromString("302a3f19-ad57-4449-aeb7-ef380fe37f78"), // PANTS
                    UUID.fromString("6a559b3c-4ce4-46c5-a61b-d6a3958580ac")  // SHOES
                ),
                paletteId = UUID.fromString("042ed2b8-fd96-4672-9feb-4607c7aeb056"), // White Black Red
                tags = listOf("Formal"),
                metadata = mapOf(
                    "name" to "Outfit 2",
                    "occasion" to "Formal"
                )
            ),
            SeedOutfit(
                clothingItems = listOf(
                    UUID.fromString("1b69367b-ff37-4250-9188-addd1dcf39f9"), // HAT
                    UUID.fromString("254e509b-5df1-498c-8451-ba3fa9d2c9ac"), // SHIRT
                    UUID.fromString("682612ba-4444-4919-a241-003938632c12"), // PANTS
                    UUID.fromString("6a559b3c-4ce4-46c5-a61b-d6a3958580ac")  // SHOES
                ),
                paletteId = UUID.fromString("a3fbece9-aa58-42c9-8276-5737b2811799"), // Blue White Black
                tags = listOf("Date"),
                metadata = mapOf(
                    "name" to "Outfit 3",
                    "occasion" to "Outdoor"
                )
            ),
            SeedOutfit(
                clothingItems = listOf(
                    UUID.fromString("1b69367b-ff37-4250-9188-addd1dcf39f9"), // HAT
                    UUID.fromString("254e509b-5df1-498c-8451-ba3fa9d2c9ac"), // SHIRT
                    UUID.fromString("42b243eb-0b69-42a3-9835-dd6d6d57ee8b"), // PANTS
                    UUID.fromString("6a559b3c-4ce4-46c5-a61b-d6a3958580ac")  // SHOES
                ),
                paletteId = UUID.fromString("c236c715-7193-41ff-8ebf-0f99a87ccee9"), // Green Black Yellow
                tags = listOf("Gym"),
                metadata = mapOf(
                    "name" to "Outfit 4",
                    "occasion" to "Street"
                )
            ),
            SeedOutfit(
                clothingItems = listOf(
                    UUID.fromString("1b69367b-ff37-4250-9188-addd1dcf39f9"), // HAT
                    UUID.fromString("254e509b-5df1-498c-8451-ba3fa9d2c9ac"), // SHIRT
                    UUID.fromString("302a3f19-ad57-4449-aeb7-ef380fe37f78"), // PANTS
                    UUID.fromString("6a559b3c-4ce4-46c5-a61b-d6a3958580ac")  // SHOES
                ),
                paletteId = UUID.fromString("0263692e-f5c8-40a8-a9b5-bd86e14d500a"), // Warm
                tags = listOf("Casual", "Date"),
                metadata = mapOf(
                    "name" to "Outfit 5",
                    "occasion" to "Everyday"
                )
            )
        )

        val fillDatabase = false

        if (!fillDatabase) return

        CoroutineScope(Dispatchers.IO).launch {
            seedOutfits.forEachIndexed { index, seed ->
                try {
                    println("Adding seed outfit $index")

                    val outfitId = createOutfit(
                        clothingItems = seed.clothingItems,
                        paletteId = seed.paletteId,
                        tags = seed.tags
                    )

                    setOutfitMeta(
                        id = outfitId,
                        metadata = seed.metadata
                    )

                    println("Seeded outfit $index")
                } catch (e: Exception) {
                    println("Failed to seed outfit $index")
                    e.printStackTrace()
                }
            }

            println("Done seeding outfits")
        }
    }

    override fun getRange(
        start: Int,
        size: Int,
        sortBy: OutfitRepository.SortableAttribute?,
        ascending: Boolean
    ): List<Outfit> = runBlocking {
        try {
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
                        .let { if (ascending) it else it.reversed() }
                }
                OutfitRepository.SortableAttribute.META_OCCASION -> {
                    rows.sortedBy { it.metadata["occasion"] ?: "" }
                        .let { if (ascending) it else it.reversed() }
                }
                null -> {
                    rows.sortedByDescending { row ->
                        row.updatedAt ?: ""
                    }
                }
            }

            val pagedRows = sortedRows.drop(start).take(size)

            pagedRows.mapNotNull { row ->
                val paletteUuid = row.paletteId?.let(UUID::fromString)

                Outfit(
                    id = UUID.fromString(row.id),
                    clothingItemIds = getClothingItems(UUID.fromString(row.id)),
                    paletteId = paletteUuid,
                    tags = row.tags,
                    metadata = row.metadata
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    override fun getOutfit(id: UUID): Outfit? = runBlocking {
        try {
            val rows = supabase
                .from("outfits")
                .select {
                    filter {
                        eq("id", id.toString())
                        eq("profile_id", profileId.toString())
                    }
                }
                .decodeList<OutfitRow>()

            val row = rows.firstOrNull() ?: return@runBlocking null

            Outfit(
                id = UUID.fromString(row.id),
                clothingItemIds = getClothingItems(id),
                paletteId = row.paletteId?.let(UUID::fromString),
                tags = row.tags,
                metadata = row.metadata
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // Based on outfit fetch all associated clothing items
    override fun getClothingItems(outfitId: UUID): List<UUID> = runBlocking {
        try {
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


    override fun deleteOutfit(outfitId: UUID): Boolean = runBlocking {
        try {
            // delete the entire row at outfit_items
            supabase
                .from("outfit_items")
                .delete {
                    filter {
                        eq("outfit_id", outfitId.toString())
                    }
                }

            // delete the entire row at outfits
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
            false
        }
    }

    override fun createOutfit(
        clothingItems: List<UUID>,
        paletteId: UUID,
        tags: List<String>
    ): UUID = runBlocking {
        try {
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


    override fun updateOutfit(
        id: UUID,
        clothingItems: List<UUID>,
        paletteId: UUID,
        tags: List<String>
    ) = runBlocking {
        try {
            val current = getOutfit(id) ?: return@runBlocking

            val updatedRow = OutfitRow(
                id = current.id.toString(),
                profileId = profileId.toString(),
                paletteId = paletteId.toString(),
                tags = tags,
                isPublic = false,
                isFavourite = false,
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

    override fun setOutfitMeta(
        id: UUID,
        metadata: Map<String, String>?
    ) = runBlocking {
        if (metadata == null) return@runBlocking

        val current = getOutfit(id) ?: return@runBlocking

        val updatedRow = OutfitRow(
            id = current.id.toString(),
            profileId = profileId.toString(),
            paletteId = current.paletteId.toString(),
            tags = current.tags,
            isPublic = false,
            isFavourite = false,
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

    override fun getPalette(id: UUID): UUID? {
        return getOutfit(id)?.paletteId
    }
}