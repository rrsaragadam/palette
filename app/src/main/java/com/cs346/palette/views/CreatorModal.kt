package com.cs346.palette.views

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import com.cs346.palette.R
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.PaletteCarouselSection


@Composable
fun CreatorModal(clothingItemName: String, items: List<Int>) {
    val palettes = listOf(
        CarouselItem.ImageItem(R.drawable.palette1),
        CarouselItem.ImageItem(R.drawable.palette2),
        CarouselItem.ImageItem(R.drawable.palette3),
        CarouselItem.ImageItem(R.drawable.palette4),
        CarouselItem.ImageItem(R.drawable.palette5),
    )

    Column {
        PaletteCarouselSection(clothingItemName, items.map { item -> CarouselItem.ImageItem(item) }, listOf())
        PaletteCarouselSection("Palettes", palettes, listOf())
    }
}
