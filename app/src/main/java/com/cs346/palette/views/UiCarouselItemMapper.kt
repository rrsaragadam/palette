package com.cs346.palette.views

import android.content.Context
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.domain.ClothingItem

internal fun ClothingItem.toUiCarouselItem(context: Context): CarouselItem {
    val raw = imageURL

    // 1) Absolute file path (camera item)
    val absoluteFile = java.io.File(raw)
    if (absoluteFile.isAbsolute && absoluteFile.exists()) {
        return CarouselItem.FileItem(absoluteFile)
    }

    // 2) Drawable resource name (mock item), e.g. "shirt1.png" -> "shirt1"
    val drawableName = raw.substringBeforeLast(".")
    val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
    if (resId != 0) {
        return CarouselItem.ImageItem(resId)
    }

    // 3) Fallback: treat as cache-relative filename
    val cacheFile = java.io.File(context.cacheDir, raw)
    return CarouselItem.FileItem(cacheFile)
}

internal fun List<ClothingItem>.toUiCarouselItems(context: Context): List<CarouselItem> =
    map { it.toUiCarouselItem(context) }