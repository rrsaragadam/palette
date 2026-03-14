package com.cs346.palette.domain

import android.content.Context
import com.cs346.palette.components.CarouselItem
import java.util.UUID

/**
 * primary: max 2 colors
 * secondary: max 3 colours
 * Colours are represented as ARGB Long values.
 */
data class PaletteColors(
    val primary: List<Long>,
    val secondary: List<Long>
)

data class Palette(
    val uuid: UUID,
    val colors: PaletteColors,
    val metadata: Map<String, String> = emptyMap()
)

fun Palette.toCarouselItem(context: Context): CarouselItem {
    return CarouselItem.Palette(colors, uuid, metadata["name"].toString())
}
