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

    fun loadPageForCategoryFactory(
        category: String
    ): suspend (Int, Int) -> List<CarouselItem> {

        return { offset: Int, size: Int ->
            clothingItemRepo
                .getRange(offset, size, null, false, category)
                .toCarouselItems(context)
        }
    }

    val pageSize = 4;
    val (hats, loadMoreHats) = rememberPagedItemsSuspend(pageSize, loadPageForCategoryFactory(ClothingItemCategory.HAT.name))
    val (shirts, loadMoreShirts) = rememberPagedItemsSuspend(pageSize, loadPageForCategoryFactory(ClothingItemCategory.SHIRT.name))
    val (pants, loadMorePants) = rememberPagedItemsSuspend(pageSize, loadPageForCategoryFactory(ClothingItemCategory.PANTS.name))
    val (shoes, loadMoreShoes) = rememberPagedItemsSuspend(pageSize, loadPageForCategoryFactory(ClothingItemCategory.SHOES.name))
    val scope = rememberCoroutineScope()


    val createClickableOptions: (MutableState<List<CarouselItem>>) -> Map<String, (UUID) -> Unit> = { items ->
        mapOf(
            "Edit" to { uuid ->
                // Route to open the picturecolorpicker
                navController.navigate("${Screen.AddItem.route}?tempImagePath=&uuid=${uuid}")
            },
            "Delete" to { uuid ->
                scope.launch {
                    clothingItemRepo.deleteClothingItem(uuid)
                    items.value = items.value.filter { it.uuid != uuid }
                }
            }
        )
    }

    DisplayPage("Wardrobe") {
        PaletteCarouselSection(
            "Hats",
            hats.value,
            clickableOptions = createClickableOptions(hats),
            onLoadMore = loadMoreHats,
            onTitleClick = { navController.navigate("category/clothing/HAT") }
        )

        PaletteCarouselSection(
            "Shirts",
            shirts.value,
            clickableOptions = createClickableOptions(shirts),
            onLoadMore = loadMoreShirts,
            onTitleClick = { navController.navigate("category/clothing/SHIRT") }
        )

        PaletteCarouselSection(
            "Pants",
            pants.value,
            clickableOptions = createClickableOptions(pants),
            onLoadMore = loadMorePants,
            onTitleClick = { navController.navigate("category/clothing/PANTS") }
        )

        PaletteCarouselSection(
            "Shoes",
            shoes.value,
            clickableOptions = createClickableOptions(shoes),
            onLoadMore = loadMoreShoes,
            onTitleClick = { navController.navigate("category/clothing/SHOES") }
        )
    }

    FloatingTransitionButton(Icons.Outlined.Add) {
        navController.navigate(Screen.Camera.route)
    }
}
