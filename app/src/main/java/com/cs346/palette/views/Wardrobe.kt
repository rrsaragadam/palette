package com.cs346.palette.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cs346.palette.R
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.DisplayPage
import com.cs346.palette.components.FloatingTransitionButton
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.Screen
import com.cs346.palette.components.rememberPagedItems
import com.cs346.palette.components.rememberPagedItemsSuspend
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.ClothingItemRepository
import com.cs346.palette.domain.toCarouselItems
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun Wardrobe(
    navController: NavHostController,
    clothingItemRepo: ClothingItemRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val favouriteState = remember { mutableStateMapOf<UUID, Boolean>() }

    fun loadPageForCategoryFactory(
        category: String
    ): suspend (Int, Int) -> List<CarouselItem> {

        return { offset: Int, size: Int ->
            val clothingItems = clothingItemRepo.getRange(offset, size, null, false, category)

            clothingItems.forEach { clothingItem ->
                favouriteState[clothingItem.id] = clothingItem.isFavourite
            }

            clothingItems.toCarouselItems(context)
        }
    }

    val pageSize = 4
    val (hats, loadMoreHats) =
        rememberPagedItemsSuspend(pageSize, loadPageForCategoryFactory(ClothingItemCategory.HAT.name))
    val (shirts, loadMoreShirts) =
        rememberPagedItemsSuspend(pageSize, loadPageForCategoryFactory(ClothingItemCategory.SHIRT.name))
    val (pants, loadMorePants) =
        rememberPagedItemsSuspend(pageSize, loadPageForCategoryFactory(ClothingItemCategory.PANTS.name))
    val (shoes, loadMoreShoes) =
        rememberPagedItemsSuspend(pageSize, loadPageForCategoryFactory(ClothingItemCategory.SHOES.name))

    fun createItemClickableOptions(
        items: MutableState<List<CarouselItem>>,
        item: CarouselItem
    ): Map<String, (UUID) -> Unit> {
        val isFavourite = favouriteState[item.uuid] ?: false

        return mapOf(
            "Edit" to { uuid ->
                navController.navigate("${Screen.AddItem.route}?&uuid=${uuid}")
            },
            (if (isFavourite) "Set Unfavourite" else "Set Favourite") to { uuid ->
                scope.launch {
                    val success = clothingItemRepo.toggleClothingItemFavourite(uuid)
                    if (success) {
                        favouriteState[uuid] = !(favouriteState[uuid] ?: false)
                    }
                }
            },
            "Delete" to { uuid ->
                scope.launch {
                    val success = clothingItemRepo.deleteClothingItem(uuid)
                    if (success) {
                        items.value = items.value.filter { it.uuid != uuid }
                        favouriteState.remove(uuid)
                    }
                }
            }
        )
    }

    DisplayPage("Wardrobe") {
        PaletteCarouselSection(
            "Hats",
            hats.value,
            onLoadMore = loadMoreHats,
            onTitleClick = { navController.navigate("category/clothing/HAT") },
            itemClickableOptionsProvider = { item ->
                createItemClickableOptions(hats, item)
            }
        )

        PaletteCarouselSection(
            "Shirts",
            shirts.value,
            onLoadMore = loadMoreShirts,
            onTitleClick = { navController.navigate("category/clothing/SHIRT") },
            itemClickableOptionsProvider = { item ->
                createItemClickableOptions(shirts, item)
            }
        )

        PaletteCarouselSection(
            "Pants",
            pants.value,
            onLoadMore = loadMorePants,
            onTitleClick = { navController.navigate("category/clothing/PANTS") },
            itemClickableOptionsProvider = { item ->
                createItemClickableOptions(pants, item)
            }
        )

        PaletteCarouselSection(
            "Shoes",
            shoes.value,
            onLoadMore = loadMoreShoes,
            onTitleClick = { navController.navigate("category/clothing/SHOES") },
            itemClickableOptionsProvider = { item ->
                createItemClickableOptions(shoes, item)
            }
        )
    }

    FloatingTransitionButton(Icons.Outlined.Add) {
        navController.navigate(Screen.Camera.route)
    }
}
