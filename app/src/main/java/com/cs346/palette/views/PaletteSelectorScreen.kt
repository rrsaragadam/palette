package com.cs346.palette.views

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cs346.palette.R
import com.cs346.palette.components.AddPageTemplate
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.Screen
import androidx.compose.runtime.*
import java.util.UUID

@Composable
fun PaletteSelectorScreen(navController: NavHostController) {
    // TODO later: load/filter by current working palette
    val palettes = listOf(
        CarouselItem.ImageItem(R.drawable.palette1, UUID.randomUUID()),
        CarouselItem.ImageItem(R.drawable.palette2, UUID.randomUUID()),
        CarouselItem.ImageItem(R.drawable.palette3, UUID.randomUUID()),
        CarouselItem.ImageItem(R.drawable.palette4, UUID.randomUUID()),
        CarouselItem.ImageItem(R.drawable.palette5, UUID.randomUUID()),
    )

    var selectedResId by remember { mutableStateOf<Int?>(null) }

    AddPageTemplate(
        title = "Palette Selector",
        onBack = { navController.popBackStack() },
        onSave = {
            // Return the selected palette's resID to the previous page, the creator_page
            navController.previousBackStackEntry
            ?.savedStateHandle
            ?.set("selected_palette_resId", selectedResId)
            navController.popBackStack()
                 },
        saveText = "Select Palette",
        content = {
            // Single palette carousel only
            PaletteCarouselSection(
                "",
                palettes,
                onItemClick = { item ->
                    if (item is CarouselItem.ImageItem) selectedResId = item.resId
                }
            )
        }
    )
}