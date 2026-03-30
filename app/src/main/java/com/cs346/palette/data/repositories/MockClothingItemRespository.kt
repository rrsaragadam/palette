package com.cs346.palette.data.repositories

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.cs346.palette.domain.ClothingItem
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.ClothingItemRepository
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

// distance
private fun colorDistanceSq(a: Long, b: Long): Int {
    val ar = (a.toInt() shr 16) and 0xFF
    val ag = (a.toInt() shr 8) and 0xFF
    val ab = a.toInt() and 0xFF

    val br = (b.toInt() shr 16) and 0xFF
    val bg = (b.toInt() shr 8) and 0xFF
    val bb = b.toInt() and 0xFF

    val dr = ar - br
    val dg = ag - bg
    val db = ab - bb

    return (dr * dr) + (dg * dg) + (db * db)
}

class MockClothingItemRepository(private val context: Context) : ClothingItemRepository {
    private val items = mutableListOf<ClothingItem>()

    init {
        items.addAll(
            listOf(
                ClothingItem(UUID.randomUUID(), "hat1.webp", 0xFFFF0000L, mapOf("favourite" to "true", "category" to ClothingItemCategory.HAT.name)),
                ClothingItem(UUID.randomUUID(), "hat2.jpg", 0xFF0000FFL, mapOf("favourite" to "false", "category" to ClothingItemCategory.HAT.name)),
                ClothingItem(UUID.randomUUID(), "hat3.jpg", 0xFF00FF00L, mapOf("favourite" to "true", "category" to ClothingItemCategory.HAT.name)),
                ClothingItem(UUID.randomUUID(), "hat4.jpg", 0xFFFFFF00L, mapOf("favourite" to "false", "category" to ClothingItemCategory.HAT.name)),
                ClothingItem(UUID.randomUUID(), "hat5.webp", 0xFF0000FFL, mapOf("favourite" to "true", "category" to ClothingItemCategory.HAT.name)),
                ClothingItem(UUID.randomUUID(), "hat6.webp", 0xFF000000L, mapOf("favourite" to "false", "category" to ClothingItemCategory.HAT.name)),

                ClothingItem(UUID.randomUUID(), "jean.png", 0xFF0000FFL, mapOf("favourite" to "true", "category" to ClothingItemCategory.PANTS.name)),
                ClothingItem(UUID.randomUUID(), "pants1.png", 0xFF0000FFL, mapOf("favourite" to "true", "category" to ClothingItemCategory.PANTS.name)),
                ClothingItem(UUID.randomUUID(), "pants2.png", 0xFF000000L, mapOf("favourite" to "false", "category" to ClothingItemCategory.PANTS.name)),
                ClothingItem(UUID.randomUUID(), "pants3.jpg", 0xFFFF0000L, mapOf("favourite" to "true", "category" to ClothingItemCategory.PANTS.name)),
                ClothingItem(UUID.randomUUID(), "pants4.png", 0xFF00FF00L, mapOf("favourite" to "false", "category" to ClothingItemCategory.PANTS.name)),
                ClothingItem(UUID.randomUUID(), "pants5.jpg", 0xFF0000FFL, mapOf("favourite" to "true", "category" to ClothingItemCategory.PANTS.name)),

                ClothingItem(UUID.randomUUID(), "shirt.png", 0xFFFFFFFFL, mapOf("favourite" to "true", "category" to ClothingItemCategory.SHIRT.name)),
                ClothingItem(UUID.randomUUID(), "shirt1.png", 0xFF0000FFL, mapOf("favourite" to "false", "category" to ClothingItemCategory.SHIRT.name)),
                ClothingItem(UUID.randomUUID(), "shirt2.png", 0xFFFF0000L, mapOf("favourite" to "true", "category" to ClothingItemCategory.SHIRT.name)),
                ClothingItem(UUID.randomUUID(), "shirt3.png", 0xFF00FF00L, mapOf("favourite" to "false", "category" to ClothingItemCategory.SHIRT.name)),
                ClothingItem(UUID.randomUUID(), "shirt4.png", 0xFFFFFF00L, mapOf("favourite" to "true", "category" to ClothingItemCategory.SHIRT.name)),
                ClothingItem(UUID.randomUUID(), "shirt5.jpg", 0xFF000000L, mapOf("favourite" to "false", "category" to ClothingItemCategory.SHIRT.name)),
                ClothingItem(UUID.randomUUID(), "shirt6.jpg", 0xFF0000FFL, mapOf("favourite" to "true", "category" to ClothingItemCategory.SHIRT.name)),

                ClothingItem(UUID.randomUUID(), "shoes.png", 0xFFFFFFFFL, mapOf("favourite" to "true", "category" to ClothingItemCategory.SHOES.name)),
                ClothingItem(UUID.randomUUID(), "shoes1.png", 0xFF000000L, mapOf("favourite" to "false", "category" to ClothingItemCategory.SHOES.name)),
                ClothingItem(UUID.randomUUID(), "shoes2.png", 0xFFFF0000L, mapOf("favourite" to "true", "category" to ClothingItemCategory.SHOES.name)),
                ClothingItem(UUID.randomUUID(), "shoes3.jpg", 0xFF0000FFL, mapOf("favourite" to "false", "category" to ClothingItemCategory.SHOES.name)),
                ClothingItem(UUID.randomUUID(), "shoes4.webp", 0xFF00FF00L, mapOf("favourite" to "true", "category" to ClothingItemCategory.SHOES.name)),
            )
        )
    }

//    todo: might need something like this later
//            imageURL.startsWith("http") -> loadFromNetwork(imageURL)
//            File(imageURL).exists() -> BitmapFactory.decodeFile(imageURL)
//            else -> { // assume drawable
//                val resId = context.resources.getIdentifier(
//                    imageURL.substringBeforeLast("."),
//                    "drawable",
//                    context.packageName
//                )
//                BitmapFactory.decodeResource(context.resources, resId)
//            }

    override suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: String?,
        ascending: Boolean,
        category: String?,
        isFavourite: Boolean,
    ): List<ClothingItem> {
        val filtered = if (category != null) {
            items.filter { it.metadata["category"] == category }
        } else {
            items
        }

        val sorted = if (sortBy != null) {
            val sortedList = filtered.sortedWith(compareBy { clothingItem ->
                when (sortBy.uppercase()) {
                    "PRIMARYCOLOR", "PRIMARY_COLOR" -> clothingItem.primaryColor
                    "META_CATEGORY", "CATEGORY" -> clothingItem.metadata["category"] ?: ""
                    "UPDATEDAT", "UPDATED_AT" -> clothingItem.metadata["updated_at"] ?: ""
                    else -> clothingItem.metadata["updated_at"] ?: ""
                }
            })

            if (ascending) sortedList else sortedList.reversed()
        } else {
            filtered
        }

        if (start >= sorted.size) return emptyList()

        return sorted
            .slice(start until min(start + size, sorted.size))
            .map { item ->
                item.copy(
                    isFavourite = item.metadata["favourite"] == "true" || item.isFavourite
                )
            }
    }

    override suspend fun getRangeByColorTarget(
        start: Int,
        size: Int,
        category: String,
        targetColor: Long,
        threshold: Int
    ): List<ClothingItem> {
        val candidates = items
            .filter { it.metadata["category"] == category }
            .mapNotNull { item ->
                val itemColor = item.primaryColor ?: return@mapNotNull null
                val distance = colorDistanceSq(itemColor, targetColor)
                if (distance <= threshold) item to distance else null
            }
            .sortedBy { it.second }
            .drop(start)
            .take(size)
            .map { it.first }

        return candidates.map { item ->
            item.copy(
                isFavourite = item.metadata["favourite"] == "true" || item.isFavourite
            )
        }
    }

    override suspend fun getClothingItem(id: UUID): ClothingItem? {        return items.find { it.id == id }?.copy(
            isFavourite = items.find { it.id == id }?.metadata?.get("favourite") == "true"
                    || items.find { it.id == id }?.isFavourite == true
        )
    }

    override suspend fun createClothingItem(image: Bitmap): UUID {
        val id = UUID.randomUUID();

        val filename = "clothing_${id}.png"
        // Store into app cache
        val file = File(context.cacheDir, filename)

        FileOutputStream(file).use { out ->
            image.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val newItem = ClothingItem(
            id = id,
            imageURL = file.absolutePath,
            primaryColor = null,
            metadata = mapOf(),
            isFavourite = false
        )

        items.add(0, newItem)
        return id
    }

    override suspend fun setClothingItemMeta(
        id: UUID,
        primaryColor: Long?,
        metadata: Map<String, String>?
    ) {
        val index = items.indexOfFirst { it.id == id }
        if (index == -1) return

        val current = items[index]
        val newItem = current.copy(
            primaryColor = primaryColor ?: current.primaryColor,
            metadata = if (metadata != null) current.metadata + metadata else current.metadata
        )

        items[index] = newItem
    }

    override suspend fun toggleClothingItemFavourite(id: UUID): Boolean {
        val index = items.indexOfFirst { it.id == id }
        if (index == -1) return false

        val current = items[index]
        val newFavourite = !(current.metadata["favourite"] == "true" || current.isFavourite)

        items[index] = current.copy(
            metadata = current.metadata + ("favourite" to newFavourite.toString()),
            isFavourite = newFavourite
        )

        return true
    }

    override suspend fun deleteClothingItem(id: UUID): Boolean {
        val index = items.indexOfFirst { it.id == id }
        if (index == -1) return false
        items.removeAt(index)
        return true
    }
}