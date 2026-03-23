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
import com.cs346.palette.components.rememberPagedItemsSuspend
import com.cs346.palette.domain.ClothingItemRepository
import com.cs346.palette.domain.OutfitRepository
import com.cs346.palette.domain.toCarouselItem
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun Outfits(
    navController: NavHostController,
    outfitRepo: OutfitRepository,
    clothingItemRepo: ClothingItemRepository
) {
    val context = LocalContext.current
    val pageSize = 4

    val (outfits, loadMoreOutfits) = rememberPagedItemsSuspend(pageSize) { offset, size ->
        outfitRepo
            .getRange(offset, size, ascending=false)
            .map { it.toCarouselItem(context, clothingItemRepo) }
    }
    val scope = rememberCoroutineScope()

    val createClickableOptions: (MutableState<List<CarouselItem>>) -> Map<String, (UUID) -> Unit> = { items ->
        mapOf(
            "Edit" to { uuid ->
                navController.navigate("${Screen.OutfitCreator.route}?uuid=$uuid")
            },
            "Toggle Favourite" to { uuid ->
                scope.launch {
                    outfitRepo.toggleOutfitFavourite(uuid)
                }
            },
            "Toggle Public" to { uuid ->
                scope.launch {
                    outfitRepo.toggleOutfitPublic(uuid)
                }
            },
            "Delete" to { uuid ->
                scope.launch {
                    val success = outfitRepo.deleteOutfit(uuid)
                    if (success) {
                        items.value = items.value.filter { it.uuid != uuid }
                    }
                }
            }
        )
    }

    DisplayPage("Outfits") {
        PaletteCarouselSection(
            "Your Outfits",
            outfits.value,
            clickableOptions = createClickableOptions(outfits),
            onLoadMore = loadMoreOutfits,
            onTitleClick = {
                navController.navigate("category/outfit/YOURS")
            }
        )
    }

    FloatingTransitionButton(Icons.Filled.Add) {
        navController.navigate(Screen.OutfitCreator.route)
    }
}
