package com.cs346.palette.data.repositories

import android.R.attr.maxHeight
import android.R.attr.maxWidth
import android.content.Context
import android.graphics.Bitmap
import com.cs346.palette.domain.ClothingItem
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.ClothingItemInsert
import com.cs346.palette.domain.ClothingItemRepository
import com.cs346.palette.domain.toClothingItem
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import android.graphics.BitmapFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.util.UUID
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.format
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

class DatabaseClothingItemRepository(
    private val context: Context,
    private val supabase: SupabaseClient,
    private val profileId: UUID
) : ClothingItemRepository {
    init {
        seedDatabaseIfNeeded()
    }

    private fun seedDatabaseIfNeeded() {

        val seedItems = listOf(
            Triple("hat1", 0xFFFF0000L, ClothingItemCategory.HAT),
            Triple("hat2", 0xFF0000FFL, ClothingItemCategory.HAT),
            Triple("hat3", 0xFF00FF00L, ClothingItemCategory.HAT),
            Triple("hat4", 0xFFFFFF00L, ClothingItemCategory.HAT),
            Triple("hat5", 0xFF0000FFL, ClothingItemCategory.HAT),
            Triple("hat6", 0xFF000000L, ClothingItemCategory.HAT),

            Triple("jean", 0xFF0000FFL, ClothingItemCategory.PANTS),
            Triple("pants1", 0xFF0000FFL, ClothingItemCategory.PANTS),
            Triple("pants2", 0xFF000000L, ClothingItemCategory.PANTS),
            Triple("pants3", 0xFFFF0000L, ClothingItemCategory.PANTS),
            Triple("pants4", 0xFF00FF00L, ClothingItemCategory.PANTS),
            Triple("pants5", 0xFF0000FFL, ClothingItemCategory.PANTS),

            Triple("shirt", 0xFFFFFFFFL, ClothingItemCategory.SHIRT),
            Triple("shirt1", 0xFF0000FFL, ClothingItemCategory.SHIRT),
            Triple("shirt2", 0xFFFF0000L, ClothingItemCategory.SHIRT),
            Triple("shirt3", 0xFF00FF00L, ClothingItemCategory.SHIRT),
            Triple("shirt4", 0xFFFFFF00L, ClothingItemCategory.SHIRT),
            Triple("shirt5", 0xFF000000L, ClothingItemCategory.SHIRT),
            Triple("shirt6", 0xFF0000FFL, ClothingItemCategory.SHIRT),

            Triple("shoes", 0xFFFFFFFFL, ClothingItemCategory.SHOES),
            Triple("shoes1", 0xFF000000L, ClothingItemCategory.SHOES),
            Triple("shoes2", 0xFFFF0000L, ClothingItemCategory.SHOES),
            Triple("shoes3", 0xFF0000FFL, ClothingItemCategory.SHOES),
            Triple("shoes4", 0xFF00FF00L, ClothingItemCategory.SHOES),
        )

        val fillDatabase = false

        if (!fillDatabase) return

        CoroutineScope(Dispatchers.IO).launch {

            seedItems.forEachIndexed { index, (drawableName, color, category) ->
                println("Adding seed item $index")

                val resId = context.resources.getIdentifier(
                    drawableName,
                    "drawable",
                    context.packageName
                )

                if (resId == 0) {
                    println("Missing drawable: $drawableName")
                    return@forEachIndexed
                }

                val bitmap = BitmapFactory.decodeResource(context.resources, resId)

                val id = createClothingItem(bitmap)

                setClothingItemMeta(
                    id = id,
                    primaryColor = color,
                    metadata = mapOf(
                        "favourite" to if (index % 2 == 0) "true" else "false",
                        "category" to category.name
                    )
                )
                println("Seeded item $index")
            }
            println("Done seeding")
        }
    }

    private val bucket = "Clothing Articles"

    override suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: ClothingItemRepository.SortableAttribute?,
        ascending: Boolean,
        category: String?
    ): List<ClothingItem> {

        val orderColumn = when (sortBy) {
            ClothingItemRepository.SortableAttribute.UPDATEDAT -> "updated_at"
            ClothingItemRepository.SortableAttribute.PRIMARYCOLOR -> "prim_colour_hex"
            else -> "updated_at"
        }

        val orderDirection = if (ascending) Order.ASCENDING else Order.DESCENDING

        val response = supabase
            .from("clothing_items")
            .select {
                range(start.toLong()..(start + size - 1).toLong())
                order(orderColumn, orderDirection)

                if (category != null) {
                    filter {
                        eq("category", category)
                    }
                }

                filter {
                    eq("profile_id", profileId.toString())
                }
            }

        // xx log for debug
        val rows = try {
            response.decodeList<ClothingItemInsert>()
        } catch (e: Exception) {
            android.util.Log.e("ClothingRepo", "decodeList failed in getRange: ${e.message}", e)
            emptyList()
        }

        return rows.map {
            val url = supabase.storage
                .from(bucket)
                .publicUrl(it.img_url)

            it.toClothingItem(url)
        }
    }

    override suspend fun getRangeByColorTarget(
        start: Int,
        size: Int,
        category: String,
        targetColor: Long
    ): List<ClothingItem> {
        val candidatePoolSize = maxOf(start + size, 120)
        val candidates = getRange(
            start = 0,
            size = candidatePoolSize,
            sortBy = null,
            ascending = false,
            category = category
        )

        return rankClothingItemsByTargetColor(candidates, targetColor)
            .drop(start)
            .take(size)
    }

    override suspend fun getClothingItem(id: UUID): ClothingItem? {
        val response = supabase
            .from("clothing_items")
            .select {
                filter {
                    eq("profile_id", profileId.toString())
                }
                filter {
                    eq("id", id.toString())
                }
                limit(1)
            }

        // log for debug xx
        val row = try {
            response.decodeSingleOrNull<ClothingItemInsert>()
        } catch (e: Exception) {
            android.util.Log.e("ClothingRepo", "decodeSingleOrNull failed in getClothingItem: ${e.message}", e)
            null
        } ?: return null

        val url = supabase.storage
            .from(bucket)
            .publicUrl(row.img_url)

        return row.toClothingItem(url)
    }

    override suspend fun createClothingItem(image: Bitmap): UUID {
        val id = UUID.randomUUID()
        val filename = "clothing_$id.png"

        val tempFile = File(context.cacheDir, "temp_$filename")

        FileOutputStream(tempFile).use { out ->
            image.compress(Bitmap.CompressFormat.JPEG, 100, out)
        }

        val compressedFile = Compressor.compress(context, tempFile) {
            format(Bitmap.CompressFormat.JPEG)
            size(50 * 1024)
        }

        val bytes = compressedFile.readBytes()
        supabase.storage
            .from(bucket)
            .upload(
                path = filename,
                data = bytes
            )

        val dbItem = ClothingItemInsert(
            id = id.toString(),
            img_url = filename,
            profile_id = profileId.toString()
        )

        supabase.from("clothing_items").insert(dbItem)

        return id
    }

    override suspend fun setClothingItemMeta(
        id: UUID,
        primaryColor: Long?,
        metadata: Map<String, String>?
    ) {
        supabase.from("clothing_items")
            .update({
                if (primaryColor != null) {
                    val hex = "#%08X".format(primaryColor)
                    set("prim_colour_hex", hex)
                    set("color_cube", paletteColorsToColorCube(primaryColor))
                }

                if (metadata != null) {
                    set("metadata", metadata)
                }

                if (metadata?.containsKey("category") == true) {
                    set("category", metadata["category"])
                }
            }) {
                filter {
                    eq("profile_id", profileId.toString())
                }
                filter {
                    eq("id", id.toString())
                }
            }
    }

    override suspend fun toggleClothingItemFavourite(id: UUID): Boolean {
        return try {
            val response = supabase
                .from("clothing_items")
                .select {
                    filter {
                        eq("profile_id", profileId.toString())
                    }
                    filter {
                        eq("id", id.toString())
                    }
                    limit(1)
                }

            val current = response.decodeSingleOrNull<ClothingItemInsert>() ?: return false

            supabase
                .from("clothing_items")
                .update({
                    set("is_favourite", !current.is_favourite)
                    set("updated_at", java.time.Instant.now().toString())
                }) {
                    filter {
                        eq("profile_id", profileId.toString())
                    }
                    filter {
                        eq("id", id.toString())
                    }
                }

            true
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun deleteClothingItem(id: UUID): Boolean {

        val item = getClothingItem(id) ?: return false

        val filename = item.imageURL.substringAfterLast("/")

        supabase.storage
            .from(bucket)
            .delete(filename)

        supabase
            .from("clothing_items")
            .delete {
                filter {
                    eq("profile_id", profileId.toString())
                }
                filter {
                    eq("id", id.toString())
                }
            }

        return true
    }
}