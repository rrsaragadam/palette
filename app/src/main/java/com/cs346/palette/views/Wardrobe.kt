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
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.ClothingItemRepository
import com.cs346.palette.domain.toCarouselItems
@Composable
fun Wardrobe(
    navController: NavHostController,
    clothingItemRepo: ClothingItemRepository
) {
    val context = LocalContext.current

    fun loadPageForCategoryFactory(
        category: String
    ): (Int, Int) -> List<CarouselItem> {

        return { offset: Int, size: Int ->
            clothingItemRepo
                .getRange(offset, size, null, true, category)
                .toCarouselItems(context)
        }
    }

    val pageSize = 4;
    val (hats, loadMoreHats) = rememberPagedItems(pageSize, loadPageForCategoryFactory(ClothingItemCategory.HAT.name))
    val (shirts, loadMoreShirts) = rememberPagedItems(pageSize, loadPageForCategoryFactory(ClothingItemCategory.SHIRT.name))
    val (pants, loadMorePants) = rememberPagedItems(pageSize, loadPageForCategoryFactory(ClothingItemCategory.PANTS.name))
    val (shoes, loadMoreShoes) = rememberPagedItems(pageSize, loadPageForCategoryFactory(ClothingItemCategory.SHOES.name))

    DisplayPage("Wardrobe") {
        PaletteCarouselSection(
            "Hats",
            hats,
            clickableOptions = mapOf(
                "Edit" to {},
                "Delete" to {}
            ),
            onLoadMore = loadMoreHats

        )
        PaletteCarouselSection("Shirts", shirts, onLoadMore = loadMoreShirts)
        PaletteCarouselSection("Pants", pants, onLoadMore = loadMorePants)
        PaletteCarouselSection("Shoes", shoes, onLoadMore = loadMoreShoes)
    }

    FloatingTransitionButton(Icons.Outlined.Add) {
        navController.navigate(Screen.Camera.route)
    }
}
