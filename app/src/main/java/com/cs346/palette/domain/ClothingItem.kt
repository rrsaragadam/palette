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
    val name = imageURL.substringBeforeLast(".")
    val resId = context.resources.getIdentifier(name, "drawable", context.packageName)

    return if (resId != 0) {
        CarouselItem.ImageItem(resId)
    } else {
        val file = java.io.File(context.cacheDir, imageURL)
        CarouselItem.FileItem(file)
    }
}

