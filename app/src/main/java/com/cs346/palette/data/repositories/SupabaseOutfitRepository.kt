package com.cs346.palette.data.repositories

import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.Outfit
import com.cs346.palette.domain.OutfitRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID
import android.util.Log
import com.cs346.palette.data.repositories.SupabaseOutfitRepository.Companion.TAG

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

@Serializable
private data class SeedClothingRow(
    val id: String,
    @SerialName("profile_id")
    val profileId: String,
    val category: String
)

@Serializable
private data class SeedPaletteRow(
    val id: String,
    @SerialName("profile_id")
    val profileId: String
)

class SupabaseOutfitRepository(
    private val supabase: SupabaseClient,
    private val profileId: UUID
) : OutfitRepository {

    companion object {
        // developer manually flips this to true when they want startup seeding
        private const val ENABLE_STARTUP_OUTFIT_SEEDING = true

        // developer manually changes this to control how many outfits get seeded
        private const val STARTUP_OUTFIT_SEED_COUNT = 3
        private const val TAG = "OutfitSeed"
    }

    private val startupSeedMutex = Mutex()
    private var startupSeedFinished = false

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

    private suspend fun hasAnyOutfits(): Boolean {
        return supabase
            .from("outfits")
            .select {
                filter {
                    eq("profile_id", profileId.toString())
                }
                limit(1)
            }
            .decodeList<OutfitRow>()
            .isNotEmpty()
    }

    private suspend fun fetchSeedClothingRows(): List<SeedClothingRow> {
        return supabase
            .from("clothing_items")
            .select {
                filter {
                    eq("profile_id", profileId.toString())
                }
            }
            .decodeList<SeedClothingRow>()
    }

    private suspend fun fetchSeedPaletteRows(): List<SeedPaletteRow> {
        return supabase
            .from("palettes")
            .select {
                filter {
                    eq("profile_id", profileId.toString())
                }
            }
            .decodeList<SeedPaletteRow>()
    }

    private fun pickRandomOrNull(ids: List<UUID>): UUID? {
        return if (ids.isEmpty()) null else ids.random()
    }

    private suspend fun ensureStartupSeedIfNeeded() {
        Log.d(
            TAG,
            "ensureStartupSeedIfNeeded(): enabled=$ENABLE_STARTUP_OUTFIT_SEEDING startupSeedFinished=$startupSeedFinished profileId=$profileId"
        )

        if (!ENABLE_STARTUP_OUTFIT_SEEDING) {
            Log.d(TAG, "ensureStartupSeedIfNeeded(): skipped because seeding disabled")
            return
        }

        if (startupSeedFinished) {
            Log.d(TAG, "ensureStartupSeedIfNeeded(): skipped because startupSeedFinished=true")
            return
        }

        startupSeedMutex.withLock {
            Log.d(TAG, "ensureStartupSeedIfNeeded(): entered mutex")

            if (startupSeedFinished) {
                Log.d(TAG, "ensureStartupSeedIfNeeded(): skipped inside mutex because startupSeedFinished=true")
                return
            }

            val seededOrAlreadyPresent = seedOutfitsIfNeeded(STARTUP_OUTFIT_SEED_COUNT)
            Log.d(TAG, "ensureStartupSeedIfNeeded(): seedOutfitsIfNeeded returned $seededOrAlreadyPresent")

            if (seededOrAlreadyPresent) {
                startupSeedFinished = true
                Log.d(TAG, "ensureStartupSeedIfNeeded(): startupSeedFinished set to true")
            }
        }
    }

    suspend fun seedOutfitsIfNeeded(seedCount: Int = STARTUP_OUTFIT_SEED_COUNT): Boolean {
        return try {
            Log.d(TAG, "seedOutfitsIfNeeded(): started with seedCount=$seedCount profileId=$profileId")

            val alreadyHasOutfits = hasAnyOutfits()
            Log.d(TAG, "seedOutfitsIfNeeded(): hasAnyOutfits()=$alreadyHasOutfits")

            if (alreadyHasOutfits) {
                Log.d(TAG, "seedOutfitsIfNeeded(): outfits already exist, skipping seed")
                true
            } else {
                val availableTags = listOf("Casual", "Formal", "Work", "Date", "Gym")

                val clothingRows = fetchSeedClothingRows()
                val paletteRows = fetchSeedPaletteRows()

                Log.d(TAG, "seedOutfitsIfNeeded(): clothingRows.size=${clothingRows.size}")
                Log.d(TAG, "seedOutfitsIfNeeded(): paletteRows.size=${paletteRows.size}")
                Log.d(TAG, "seedOutfitsIfNeeded(): clothing categories=${clothingRows.map { it.category }.distinct()}")
                Log.d(TAG, "seedOutfitsIfNeeded(): palette ids=${paletteRows.map { it.id }}")

                if (clothingRows.isEmpty()) {
                    println("seedOutfitsIfNeeded: no clothing items found for profile $profileId")
                    return false
                }

                if (paletteRows.isEmpty()) {
                    println("seedOutfitsIfNeeded: no palettes found for profile $profileId")
                    return false
                }

                val clothingByCategory: Map<String, List<UUID>> =
                    clothingRows
                        .groupBy { it.category.uppercase() }
                        .mapValues { (_, rows) -> rows.map { UUID.fromString(it.id) } }

                val hatIds = clothingByCategory[ClothingItemCategory.HAT.name] ?: emptyList()
                val shirtIds = clothingByCategory[ClothingItemCategory.SHIRT.name] ?: emptyList()
                val pantsIds = clothingByCategory[ClothingItemCategory.PANTS.name] ?: emptyList()
                val shoesIds = clothingByCategory[ClothingItemCategory.SHOES.name] ?: emptyList()

                Log.d(
                    TAG,
                    "seedOutfitsIfNeeded(): bucket sizes -> HAT=${hatIds.size}, SHIRT=${shirtIds.size}, PANTS=${pantsIds.size}, SHOES=${shoesIds.size}"
                )

                if (hatIds.isEmpty() || shirtIds.isEmpty() || pantsIds.isEmpty() || shoesIds.isEmpty()) {
                    Log.e(TAG, "seedOutfitsIfNeeded(): missing at least one required category")
                    return false
                }

                val paletteIds = paletteRows.map { UUID.fromString(it.id) }

                repeat(seedCount) { index ->
                    val hatId = pickRandomOrNull(hatIds) ?: return@repeat
                    val shirtId = pickRandomOrNull(shirtIds) ?: return@repeat
                    val pantsId = pickRandomOrNull(pantsIds) ?: return@repeat
                    val shoesId = pickRandomOrNull(shoesIds) ?: return@repeat
                    val paletteId = pickRandomOrNull(paletteIds) ?: return@repeat
                    val randomTag = availableTags.random()

                    val clothingItems = listOf(hatId, shirtId, pantsId, shoesId)

                    Log.d(
                        TAG,
                        "seedOutfitsIfNeeded(): creating outfit ${index + 1}/$seedCount clothingItems=$clothingItems paletteId=$paletteId tag=$randomTag"
                    )

                    createOutfit(
                        clothingItems = clothingItems,
                        paletteId = paletteId,
                        tags = listOf(randomTag)
                    )
                }

                println("seedOutfitsIfNeeded: finished seeding $seedCount outfits")
                true
            }
        } catch (e: Exception) {
            println("seedOutfitsIfNeeded FAILED")
            e.printStackTrace()
            false
        }
    }

    override suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: OutfitRepository.SortableAttribute?,
        ascending: Boolean
    ): List<Outfit> {
        return try {
            Log.d(TAG, "getRange() called for profileId=$profileId start=$start size=$size")
            ensureStartupSeedIfNeeded()
            Log.d(TAG, "getRange(): returned from ensureStartupSeedIfNeeded()")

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

            val result = mutableListOf<Outfit>()
            for (row in pagedRows) {
                result += mapRowToOutfit(row)
            }
            result
        } catch (e: Exception) {
            Log.e(TAG, "getRange() FAILED", e)
            throw e

        }
    }

    override suspend fun getOutfit(id: UUID): Outfit? {
        return try {
            ensureStartupSeedIfNeeded()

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

            Log.d(TAG, "createOutfit(): inserting into outfits")
            Log.d(TAG, "createOutfit(): profileId=$profileId")
            Log.d(TAG, "createOutfit(): paletteId=$paletteId")
            Log.d(TAG, "createOutfit(): clothingItems=$clothingItems")
            Log.d(TAG, "createOutfit(): outfitRow=$outfitRow")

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

            Log.d(TAG, "createOutfit(): inserting into outfit_items")
            Log.d(TAG, "createOutfit(): joinRows=$joinRows")

            supabase
                .from("outfit_items")
                .insert(joinRows)

            newOutfitId
        } catch (e: Exception) {
            Log.e(TAG, "createOutfit(): FAILED", e)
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