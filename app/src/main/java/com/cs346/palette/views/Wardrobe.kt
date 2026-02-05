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
import com.cs346.palette.components.PaletteCarousel

@Composable
fun WardrobeSection(
    title: String,
    images: List<Int>
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(title, style = MaterialTheme.typography.h5)
        PaletteCarousel(
            images = images,
            modifier = Modifier
                .fillMaxWidth()
        )
    }
}

@Composable
@Preview(showBackground = true)
fun Wardrobe() {
    val hats = listOf(
        R.drawable.hat1,
        R.drawable.hat2,
        R.drawable.hat3,
        R.drawable.hat4,
        R.drawable.hat5,
        R.drawable.hat6,
    )

    val shirts = listOf(
        R.drawable.shirt1,
        R.drawable.shirt2,
        R.drawable.shirt3,
        R.drawable.shirt4,
        R.drawable.shirt5,
        R.drawable.shirt6,
    )

    val pants = listOf(
        R.drawable.pants1,
        R.drawable.pants2,
        R.drawable.pants3,
        R.drawable.pants4,
        R.drawable.pants5,
    )

    val shoes = listOf(
        R.drawable.shoes1,
        R.drawable.shoes2,
        R.drawable.shoes3,
        R.drawable.shoes4,
    )

    Column(
        modifier = Modifier
            .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {

        Text("Wardrobe", style = MaterialTheme.typography.h4)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
        ) {
            WardrobeSection("Hats", hats)
            WardrobeSection("Shirts", shirts)
            WardrobeSection("Pants", pants)
            WardrobeSection("Shoes", shoes)
        }
    }
}
