package com.cs346.palette.views

import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cs346.palette.R
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.DisplayPage
import com.cs346.palette.components.FloatingTransitionButton
import com.cs346.palette.components.PaletteCarousel
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.Screen


@Composable
fun Palettes(navController: NavController) {
    val yourPalettes = listOf(
        CarouselItem.ImageItem(R.drawable.palette5),
        CarouselItem.ImageItem(R.drawable.palette6),
        CarouselItem.ImageItem(R.drawable.palette7),
        CarouselItem.ImageItem(R.drawable.palette8),
        CarouselItem.ImageItem(R.drawable.palette9),
    )

    val ourPalettes = listOf(
        CarouselItem.ImageItem(R.drawable.palette1),
        CarouselItem.ImageItem(R.drawable.palette2),
        CarouselItem.ImageItem(R.drawable.palette3),
        CarouselItem.ImageItem(R.drawable.palette4),
    )

    val clickableOptions = listOf("Blacklist", "Favourite")

    DisplayPage("Palettes") {
        PaletteCarouselSection("Your Palettes", yourPalettes, clickableOptions)
        PaletteCarouselSection("Our Palettes", ourPalettes, clickableOptions)
    }

    FloatingTransitionButton(Icons.Filled.Add) {
        navController.navigate(Screen.PaletteCreator.route)
    }
}
