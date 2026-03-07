package com.cs346.palette.domain

import android.content.Context
import com.cs346.palette.components.CarouselItem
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
)


fun ClothingItem.toCarouselItem(context: Context): CarouselItem {
    val raw = imageURL

    // 1) Camera item: absolute file path already stored in imageURL
    val absoluteFile = java.io.File(raw)
    if (absoluteFile.isAbsolute && absoluteFile.exists()) {
        return CarouselItem.FileItem(absoluteFile, id)
    }

    // 2) Mock/demo item: drawable filename like "shirt1.png" -> "shirt1"
    val drawableName = raw.substringBeforeLast(".")
    val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
    if (resId != 0) {
        return CarouselItem.ImageItem(resId, id)
    }

    // 3) Fallback: repo may store only filename, assume cache-relative
    val cacheFile = java.io.File(context.cacheDir, raw)
    return CarouselItem.FileItem(cacheFile, id)
}

fun List<ClothingItem>.toCarouselItems(context: Context): List<CarouselItem> =
    map { it.toCarouselItem(context) }

