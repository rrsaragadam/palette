package com.cs346.palette.views

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.DisplayPage
import com.cs346.palette.components.FloatingTransitionButton
import com.cs346.palette.components.OutfitComponent
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.Screen
import com.cs346.palette.components.rememberPagedItems
import com.cs346.palette.domain.ClothingItemRepository
import com.cs346.palette.domain.OutfitRepository
import com.cs346.palette.domain.toCarouselItem

@Composable
fun Outfits(
    navController: NavHostController,
    outfitRepo: OutfitRepository,
    clothingItemRepo: ClothingItemRepository
) {
    val context = LocalContext.current
    val pageSize = 4

    val (outfits, loadMoreOutfits) = rememberPagedItems(pageSize) { offset, size ->
        outfitRepo
            .getRange(offset, size)
            .map { it.toCarouselItem(context, clothingItemRepo) }
    }

    DisplayPage("Outfits") {
        PaletteCarouselSection(
            "Your Outfits",
            outfits.value,
            mapOf(
                "Wear" to {},
                "Favourite" to {},
                "Edit" to {},
                "Delete" to {}
            ),
            null,
            loadMoreOutfits
        )
    }

    FloatingTransitionButton(Icons.Filled.Add) {
        navController.navigate(Screen.OutfitCreator.route)
    }
}
