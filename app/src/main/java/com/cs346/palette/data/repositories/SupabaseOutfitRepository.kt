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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator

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
    val metadata: Map<String, String> = emptyMap(),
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
        private const val ENABLE_STARTUP_OUTFIT_SEEDING = false

        // developer manually changes this to control how many outfits get seeded
        private const val STARTUP_OUTFIT_SEED_COUNT = 8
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
            isPublic = row.isPublic,
            isFavourite = row.isFavourite,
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
        println("Fetching seed clothing rows")
        println(profileId.toString())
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

        if (!ENABLE_STARTUP_OUTFIT_SEEDING) {
            return
        }

        if (startupSeedFinished) {
            return
        }

        startupSeedMutex.withLock {

            if (startupSeedFinished) {
                return
            }

            val seededOrAlreadyPresent = seedOutfitsIfNeeded(STARTUP_OUTFIT_SEED_COUNT)

            if (seededOrAlreadyPresent) {
                startupSeedFinished = true
            }
        }
    }

    suspend fun seedOutfitsIfNeeded(seedCount: Int = STARTUP_OUTFIT_SEED_COUNT): Boolean {
        return try {
            println("--------------Seeding outfits if needed!---------------")

            // seed if there is not outfits at all
            val alreadyHasOutfits = hasAnyOutfits()

            if (alreadyHasOutfits) {
                println("There are already outfits aborting outfit creation")
                true
            } else {
                val availableTags = listOf("Casual", "Formal", "Work", "Date", "Gym")

                val clothingRows = fetchSeedClothingRows()
                val paletteRows = fetchSeedPaletteRows()

                if (clothingRows.isEmpty()) {
                    println("Aborting outfit seeding: Clothing rows was empty")
                    return false
                }

                if (paletteRows.isEmpty()) {
                    println("Aborting outfit seeding: Palette rows were")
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

                if (hatIds.isEmpty() || shirtIds.isEmpty() || pantsIds.isEmpty() || shoesIds.isEmpty()) {
                    println("Aborting outfit seeding: Didn't find a given clothing item")
                    return false
                }

                val paletteIds = paletteRows.map { UUID.fromString(it.id) }

                repeat(seedCount) { index ->
                    println("Seeing outfit $index")
                    val hatId = pickRandomOrNull(hatIds) ?: return@repeat
                    val shirtId = pickRandomOrNull(shirtIds) ?: return@repeat
                    val pantsId = pickRandomOrNull(pantsIds) ?: return@repeat
                    val shoesId = pickRandomOrNull(shoesIds) ?: return@repeat
                    val paletteId = pickRandomOrNull(paletteIds) ?: return@repeat
                    val randomTag = availableTags.random()

                    val clothingItems = listOf(hatId, shirtId, pantsId, shoesId)

                    createOutfit(
                        clothingItems = clothingItems,
                        paletteId = paletteId,
                        tags = listOf(randomTag)
                    )
                }

                true
            }
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: String?,
        filterBy: String?
    ): List<Outfit> {
        if (size <= 0) return emptyList()

        return try {
            ensureStartupSeedIfNeeded()

            val rawFilter = filterBy?.trim()
            val normalizedSort = sortBy?.trim()?.lowercase()
            val normalizedFilter = rawFilter?.lowercase()

            val orderColumn = when (normalizedSort) {
                "tags", "tags_asc", "tags_desc" -> "tags"
                "updated_at", "updated_at_asc", "updated_at_desc", null -> "updated_at"
                else -> "updated_at"
            }

            val orderDirection = when (normalizedSort) {
                "updated_at_asc", "tags_asc" -> Order.ASCENDING
                "updated_at_desc", "tags_desc", "updated_at", "tags", null -> Order.DESCENDING
                else -> Order.DESCENDING
            }

            val rows = supabase
                .from("outfits")
                .select {
                    range(start.toLong()..(start + size - 1).toLong())
                    order(orderColumn, orderDirection)

                    filter {
                        eq("profile_id", profileId.toString())

                        when {
                            normalizedFilter == "favourite" || normalizedFilter == "favorite" -> {
                                eq("is_favourite", true)
                            }

                            normalizedFilter == "public" -> {
                                eq("is_public", true)
                            }

                            normalizedFilter == "private" -> {
                                eq("is_public", false)
                            }

                            !normalizedFilter.isNullOrEmpty() && normalizedFilter.startsWith("tag-") -> {
                                val tagNameRaw = rawFilter!!.removePrefix("tag-")

                                filter("tags", FilterOperator.CS, "{${tagNameRaw}}")
                            }
                        }
                    }
                }
                .decodeList<OutfitRow>()

            val outfitIds = rows.map { UUID.fromString(it.id) }
            val outfitItems = supabase
                .from("outfit_items")
                .select {
                    filter {
                        filter("outfit_id", FilterOperator.IN, "(${outfitIds.joinToString(",") { "'$it'" }})")
                    }
                }
                .decodeList<OutfitItemRow>()

            val clothingIds = outfitItems.map { it.clothingItemId }.distinct()
            val clothingRows = supabase
                .from("clothing_items")
                .select {
                    filter {
                        filter("id", FilterOperator.IN, "(${clothingIds.joinToString(",") { "'$it'" }})")
                    }
                }
                .decodeList<ClothingCategoryRow>()

            val clothingCategoryMap = clothingRows.associateBy(
                { it.id },
                { it.category.uppercase() }
            )
            val outfitToItems = outfitItems.groupBy { it.outfitId }

            return rows.map { row ->
                val outfitId = UUID.fromString(row.id)

                val items = outfitToItems[row.id] ?: emptyList()

                var hat: UUID? = null
                var shirt: UUID? = null
                var pants: UUID? = null
                var shoes: UUID? = null

                for (item in items) {
                    val category = clothingCategoryMap[item.clothingItemId]?.uppercase()

                    val uuid = UUID.fromString(item.clothingItemId)

                    when (category) {
                        "HAT" -> hat = uuid
                        "SHIRT" -> shirt = uuid
                        "PANTS" -> pants = uuid
                        "SHOES" -> shoes = uuid
                    }
                }

                Outfit(
                    id = outfitId,
                    clothingItemIds = listOfNotNull(hat, shirt, pants, shoes),
                    paletteId = row.paletteId?.let(UUID::fromString),
                    tags = row.tags,
                    isPublic = row.isPublic,
                    isFavourite = row.isFavourite,
                    metadata = row.metadata
                )
            }
        } catch (e: Exception) {
            throw e
        }
    }

    override suspend fun getOutfit(id: UUID): Outfit? {
        return try {
            ensureStartupSeedIfNeeded()

            val row = getOutfitRow(id) ?: return null
            mapRowToOutfit(row)
        } catch (e: Exception) {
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
            emptyList()
        }
    }
    override suspend fun getPublicOutfitforUser(profileId: UUID, offset: Int, size: Int): List<Outfit> {
        return try {
            val rows = supabase
                .from("outfits")
                .select {
                    filter {
                        eq("profile_id", profileId.toString())
                        eq("is_public", true)
                    }
                    range(offset.toLong(), (offset + size - 1).toLong())
                }
                .decodeList<OutfitRow>()

            coroutineScope {
                rows.map { row ->
                    async {
                        val outfitId = UUID.fromString(row.id)
                        Outfit(
                            id = outfitId,
                            clothingItemIds = getClothingItems(outfitId),
                            paletteId = row.paletteId?.let(UUID::fromString),
                            tags = row.tags,
                            metadata = row.metadata
                        )
                    }
                }.awaitAll()
            }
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
            false
        }
    }

    override suspend fun toggleOutfitFavourite(outfitId: UUID): Boolean {
        return try {
            val current = getOutfitRow(outfitId) ?: return false

            supabase
                .from("outfits")
                .update({
                    set("is_favourite", !current.isFavourite)
                    set("updated_at", Instant.now().toString())
                }) {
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

    override suspend fun toggleOutfitPublic(outfitId: UUID): Boolean {
        return try {
            val current = getOutfitRow(outfitId) ?: return false

            supabase
                .from("outfits")
                .update({
                    set("is_public", !current.isPublic)
                    set("updated_at", Instant.now().toString())
                }) {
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

            supabase
                .from("outfits")
                .insert(outfitRow)

            val joinRows = clothingItems.map { clothingItemId ->
                OutfitItemRow(
                    outfitId = newOutfitId.toString(),
                    clothingItemId = clothingItemId.toString(),
                    metadata = emptyMap(),
                )
            }

            supabase
                .from("outfit_items")
                .insert(joinRows)

            newOutfitId
        } catch (e: Exception) {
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


            supabase
                .from("outfit_items")
                .delete {
                    filter {
                        eq("outfit_id", id.toString())
                    }
                }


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
                    metadata = emptyMap(),
                )
            }

            supabase
                .from("outfit_items")
                .insert(joinRows)
        } catch (e: Exception) {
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
            null
        }
    }
}