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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cs346.palette.R
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.DisplayPage
import com.cs346.palette.components.FloatingTransitionButton
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.Screen

@Composable
fun Wardrobe(navController: NavHostController) {
    val hats = listOf(
        CarouselItem.ImageItem(R.drawable.hat1),
        CarouselItem.ImageItem(R.drawable.hat2),
        CarouselItem.ImageItem(R.drawable.hat3),
        CarouselItem.ImageItem(R.drawable.hat4),
        CarouselItem.ImageItem(R.drawable.hat5),
        CarouselItem.ImageItem(R.drawable.hat6),
    )

    val shirts = listOf(
        CarouselItem.ImageItem(R.drawable.shirt1),
        CarouselItem.ImageItem(R.drawable.shirt2),
        CarouselItem.ImageItem(R.drawable.shirt3),
        CarouselItem.ImageItem(R.drawable.shirt4),
        CarouselItem.ImageItem(R.drawable.shirt5),
        CarouselItem.ImageItem(R.drawable.shirt6),
    )

    val pants = listOf(
        CarouselItem.ImageItem(R.drawable.pants1),
        CarouselItem.ImageItem(R.drawable.pants2),
        CarouselItem.ImageItem(R.drawable.pants3),
        CarouselItem.ImageItem(R.drawable.pants4),
        CarouselItem.ImageItem(R.drawable.pants5),
    )

    val shoes = listOf(
        CarouselItem.ImageItem(R.drawable.shoes1),
        CarouselItem.ImageItem(R.drawable.shoes2),
        CarouselItem.ImageItem(R.drawable.shoes3),
        CarouselItem.ImageItem(R.drawable.shoes4),
    )

    DisplayPage("Wardrobe") {
        PaletteCarouselSection("Hats", hats)
        PaletteCarouselSection("Shirts", shirts)
        PaletteCarouselSection("Pants", pants)
        PaletteCarouselSection("Shoes", shoes)
    }

    FloatingTransitionButton(Icons.Outlined.Add) {
        navController.navigate(Screen.AddItem.route)
    }



}
