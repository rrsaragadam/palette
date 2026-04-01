package com.cs346.palette.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cs346.palette.R
import com.cs346.palette.components.AddPageTemplate
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.Screen
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.cs346.palette.components.rememberPagedItems
import com.cs346.palette.components.rememberPagedItemsSuspend
import com.cs346.palette.domain.toCarouselItem
import java.util.UUID
import com.cs346.palette.domain.PaletteRepository

@Composable
fun PaletteSelectorScreen(
    navController: NavHostController,
    palettesRepo: PaletteRepository
) {
    // TODO later: load/filter by current working palette

    val context = LocalContext.current

    // todo : these are the same right now but we will need to add some brains
    val (yourPalettes, loadMoreYourPalettes) = rememberPagedItemsSuspend(4) { offset, size ->
        palettesRepo
            .getRange(offset, size, null, "User")
            .map { it.toCarouselItem(context) }
    }

    val (ourPalettes, loadMoreOurPalettes) = rememberPagedItemsSuspend(4) { offset, size ->
        palettesRepo
            .getRange(offset, size, null, "Palette")
            .map { it.toCarouselItem(context) }
    }

    AddPageTemplate(
        title = "Palette Selector",
        onBack = { navController.popBackStack() },
        onSave = {},
        saveText = "",
        content = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                ) {
                    PaletteCarouselSection(
                        "Your Palettes",
                        yourPalettes.value,
                        onLoadMore = loadMoreYourPalettes,
                        onItemClick = { item ->

                            // Return the selected palette's uuid to the previous page, the creator_page
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set("selected_palette_uuid", item.uuid)

                            navController.popBackStack()
                        }
                    )

                    PaletteCarouselSection(
                        "Our Palettes",
                        ourPalettes.value,
                        onLoadMore = loadMoreOurPalettes,
                        onItemClick = { item ->

                            // Return the selected palette's uuid to the previous page, the creator_page
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set("selected_palette_uuid", item.uuid)

                            navController.popBackStack()
                        }
                    )
                }
            }
        }
    )
}