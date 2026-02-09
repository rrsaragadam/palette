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
import androidx.navigation.NavHostController
import com.cs346.palette.R
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.DisplayPage
import com.cs346.palette.components.FloatingTransitionButton
import com.cs346.palette.components.Outfit
import com.cs346.palette.components.PaletteCarousel
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.Screen


@Composable
fun Outfits(navController: NavHostController) {
    val outfits = listOf(
        CarouselItem.OutfitItem {
            Outfit(
                listOf(
                    R.drawable.hat1,
                    R.drawable.shirt1,
                    R.drawable.pants1,
                    R.drawable.shoes1,
                )
            )
        },
        CarouselItem.OutfitItem {
            Outfit(
                listOf(
                    R.drawable.hat2,
                    R.drawable.shirt2,
                    R.drawable.pants2,
                    R.drawable.shoes2,
                )
            )
        },
        CarouselItem.OutfitItem {
            Outfit(
                listOf(
                    R.drawable.hat6,
                    R.drawable.shirt3,
                    R.drawable.pants3,
                    R.drawable.shoes3,
                )
            )
        },
        CarouselItem.OutfitItem {
            Outfit(
                listOf(
                    R.drawable.hat4,
                    R.drawable.shirt4,
                    R.drawable.pants4,
                    R.drawable.shoes4,
                )
            )
        },
    )

    DisplayPage("Outfits") {
        PaletteCarouselSection(
            "Your Outfits",
            outfits,
            listOf("Wear", "Favourite", "Edit", "Delete"))
    }
    FloatingTransitionButton(Icons.Filled.Add) {
        navController.navigate(Screen.OutfitCreator.route)
    }
}
