package com.cs346.palette.views

import android.content.Context
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.domain.ClothingItem

// Converting ClothingItem to CarouselItem
internal fun ClothingItem.toUiCarouselItem(context: Context): CarouselItem {
    val raw = imageURL

    // If its absolute file path (camera item)
    val absoluteFile = java.io.File(raw)
    if (absoluteFile.isAbsolute && absoluteFile.exists()) {
        return CarouselItem.FileItem(absoluteFile)
    }

    // If hardcoded mock item (shirt1.png)
    val drawableName = raw.substringBeforeLast(".")
    val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
    if (resId != 0) {
        return CarouselItem.ImageItem(resId)
    }

    // Stores into cache to avoid repeated lookups
    val cacheFile = java.io.File(context.cacheDir, raw)
    return CarouselItem.FileItem(cacheFile)
}

internal fun List<ClothingItem>.toUiCarouselItems(context: Context): List<CarouselItem> =
    map { it.toUiCarouselItem(context) }