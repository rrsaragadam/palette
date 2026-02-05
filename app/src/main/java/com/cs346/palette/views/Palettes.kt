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
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cs346.palette.R
import com.cs346.palette.components.DisplayPage
import com.cs346.palette.components.PaletteCarousel
import com.cs346.palette.components.PaletteCarouselSection


@Composable
@Preview(showBackground = true)
fun Palettes() {
    val yourPalettes = listOf(
        R.drawable.palette5,
        R.drawable.palette6,
        R.drawable.palette7,
        R.drawable.palette8,
        R.drawable.palette9,
    )

    val ourPalettes = listOf(
        R.drawable.palette1,
        R.drawable.palette2,
        R.drawable.palette3,
        R.drawable.palette4,
    )

    DisplayPage("Palettes") {
        PaletteCarouselSection("Your Palettes", yourPalettes)
        PaletteCarouselSection("Our Palettes", ourPalettes)
    }
}
