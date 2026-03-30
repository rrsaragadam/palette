package com.cs346.palette.domain

import android.content.Context
import com.cs346.palette.components.CarouselItem
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable
import java.util.UUID

enum class ClothingItemCategory(val value: String) {
    HAT("hat"),
    SHIRT("shirt"),
    PANTS("pants"),
    SHOES("shoes"),
    NULL("null");
}


data class ClothingItem(
    val id: UUID,
    val imageURL: String,
    val primaryColor: Long?,
    val metadata: Map<String, String> = emptyMap(),
    val isFavourite: Boolean = false,
)

fun ClothingItemInsert.toClothingItem(url: String): ClothingItem {
    return ClothingItem(
        id = UUID.fromString(id),
        imageURL = url,
        primaryColor = prim_colour_hex?.removePrefix("#")?.toLong(16),
        metadata = metadata,
        isFavourite = is_favourite
    )
}

@Serializable
data class ClothingItemInsert(
    val id: String,
    val profile_id: String? = null,
    val category: String? = null,
    val img_url: String,
    val prim_colour_hex: String? = null,
    val color_cube: String? = null,
    val is_favourite: Boolean = false,
    val updated_at: Instant? = null,
    val metadata: Map<String, String> = emptyMap()
)

fun ClothingItem.toCarouselItem(context: Context): CarouselItem {
    val raw = imageURL

    if (raw.startsWith("http://") || raw.startsWith("https://")) {
        return CarouselItem.UrlItem(raw, id)
    }

    val absoluteFile = java.io.File(raw)
    if (absoluteFile.isAbsolute && absoluteFile.exists()) {
        return CarouselItem.FileItem(absoluteFile, id)
    }

    val drawableName = raw.substringBeforeLast(".")
    val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
    if (resId != 0) {
        return CarouselItem.ImageItem(resId, id)
    }

    val cacheFile = java.io.File(context.cacheDir, raw)
    return CarouselItem.FileItem(cacheFile, id)
}

fun List<ClothingItem>.toCarouselItems(context: Context): List<CarouselItem> =
    map { it.toCarouselItem(context) }

