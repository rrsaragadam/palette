package com.cs346.palette.views

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.cs346.palette.R
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.PaletteCarouselSection


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorModal(
    clothingItemName: String,
    items: List<Int>,
    onSelectItem: (Int) -> Unit,
    onClose: () -> Unit
) {
    val modalState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val palettes = listOf(
        CarouselItem.ImageItem(R.drawable.palette1),
        CarouselItem.ImageItem(R.drawable.palette2),
        CarouselItem.ImageItem(R.drawable.palette3),
        CarouselItem.ImageItem(R.drawable.palette4),
        CarouselItem.ImageItem(R.drawable.palette5),
    )

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = modalState,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(0.7f)
        ) {
            PaletteCarouselSection(
                title = clothingItemName,
                items = items.map { CarouselItem.ImageItem(it) },
                clickableOptions = listOf(),
                onItemClick = { item ->
                    if (item is CarouselItem.ImageItem) {
                        onSelectItem(item.resId)
                        onClose()
                    }
                }
            )
//            PaletteCarouselSection("Palettes", palettes, listOf())
        }
    }
}
