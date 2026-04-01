package com.cs346.palette.views

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.DisplayPage
import com.cs346.palette.components.FloatingTransitionButton
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.Screen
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
    val scope = rememberCoroutineScope()

    val (outfits, loadMoreOutfits) = rememberPagedItemsSuspend(pageSize) { offset, size ->
        outfitRepo
            .getRange(offset, size, "updated_at_desc", null)
            .map { outfit -> outfit.toCarouselItem(context, clothingItemRepo) }
    }

    val favouriteOutfits = outfits.value.filterIsInstance<CarouselItem.OutfitItem>()
        .filter { it.isFavourite }

    fun updateOutfitItemState(
        items: MutableState<List<CarouselItem>>,
        uuid: UUID,
        transform: (CarouselItem.OutfitItem) -> CarouselItem.OutfitItem
    ) {
        items.value = items.value.map { item ->
            if (item is CarouselItem.OutfitItem && item.uuid == uuid) {
                transform(item)
            } else {
                item
            }
        }
    }

    fun createClickableOptions(
        items: MutableState<List<CarouselItem>>,
        outfitItem: CarouselItem.OutfitItem
    ): Map<String, (UUID) -> Unit> {
        return mapOf(
            "Edit" to { uuid ->
                navController.navigate("${Screen.OutfitCreator.route}?uuid=$uuid")
            },
            (if (outfitItem.isFavourite) "Set Unfavourite" else "Set Favourite") to { uuid ->
                scope.launch {
                    val success = outfitRepo.toggleOutfitFavourite(uuid)
                    if (success) {
                        updateOutfitItemState(items, uuid) { current ->
                            current.copy(isFavourite = !current.isFavourite)
                        }
                    }
                }
            },
            (if (outfitItem.isPublic) "Set Private" else "Set Public") to { uuid ->
                scope.launch {
                    val success = outfitRepo.toggleOutfitPublic(uuid)
                    if (success) {
                        updateOutfitItemState(items, uuid) { current ->
                            current.copy(isPublic = !current.isPublic)
                        }
                    }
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
            title = "Your Outfits",
            items = outfits.value,
            onLoadMore = loadMoreOutfits,
            onTitleClick = {
                navController.navigate("category/outfit/YOURS")
            },
            itemClickableOptionsProvider = { item ->
                if (item is CarouselItem.OutfitItem) {
                    createClickableOptions(outfits, item)
                } else {
                    emptyMap<String, (UUID) -> Unit>()
                }
            }
        )

        PaletteCarouselSection(
            title = "Favourite Outfits",
            items = favouriteOutfits,
            onTitleClick = {
                navController.navigate("category/outfit/Favourite")
            },
            onLoadMore = loadMoreOutfits,
            itemClickableOptionsProvider = { item ->
                if (item is CarouselItem.OutfitItem) {
                    createClickableOptions(outfits, item)
                } else {
                    emptyMap<String, (UUID) -> Unit>()
                }
            }
        )
    }

    FloatingTransitionButton(Icons.Filled.Add) {
        navController.navigate(Screen.OutfitCreator.route)
    }
}