package com.cs346.palette.views

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cs346.palette.R
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.PaletteCarouselSection

@Composable
fun PaletteSelectorScreen(navController: NavHostController) {
    // TODO later: load/filter by current working palette
    val palettes = listOf(
        CarouselItem.ImageItem(R.drawable.palette1),
        CarouselItem.ImageItem(R.drawable.palette2),
        CarouselItem.ImageItem(R.drawable.palette3),
        CarouselItem.ImageItem(R.drawable.palette4),
        CarouselItem.ImageItem(R.drawable.palette5),
    )

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        // Go back to outfit creator page
                        navController.popBackStack()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close palette selector"
                    )
                }

                Text(
                    text = "Select Palette",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        // TODO later: save selected palette as working palette
                        // navigate back to outfit creator page
                        navController.popBackStack()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Select working palette")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Single palette carousel only
            PaletteCarouselSection(
                "Palettes",
                palettes,
                listOf()
            )
        }
    }
}