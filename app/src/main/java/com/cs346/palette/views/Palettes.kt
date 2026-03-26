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
import androidx.compose.ui.platform.LocalContext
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
import com.cs346.palette.components.rememberPagedItems
import com.cs346.palette.components.rememberPagedItemsSuspend
import com.cs346.palette.domain.PaletteRepository
import com.cs346.palette.domain.toCarouselItem
import java.util.UUID
import kotlinx.coroutines.launch


@Composable
fun Palettes(navController: NavController, palettesRepo: PaletteRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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

    val createClickableOptions: (MutableState<List<CarouselItem>>) -> Map<String, (UUID) -> Unit> = { items ->
        mapOf(
            "Edit" to { uuid ->
                navController.navigate("${Screen.PaletteCreator.route}?uuid=$uuid")
            },
            "Delete" to { uuid ->
                scope.launch {
                    palettesRepo.deletePalette(uuid)
                    items.value = items.value.filter { it.uuid != uuid }
                }
            },
            "Convert To Our" to { uuid ->
                scope.launch {
                    palettesRepo.setPaletteMeta(uuid,
                        mapOf(
                            "name" to palettesRepo.getPalette(uuid)?.metadata["name"]!!,
                            "favorite" to palettesRepo.getPalette(uuid)?.metadata["favorite"]!!,
                            "owner" to "Palette"
                        )
                    )
                }
            }
        )
    }

    DisplayPage("Palettes") {
        PaletteCarouselSection(
            "Your Palettes",
            yourPalettes.value,
            createClickableOptions(yourPalettes),
            onLoadMore = loadMoreYourPalettes,
            onTitleClick = {
                navController.navigate("category/palette/YOURS")
            }
        )

        PaletteCarouselSection(
            "Our Palettes",
            ourPalettes.value,
            createClickableOptions(ourPalettes),
            onLoadMore = loadMoreOurPalettes,
            onTitleClick = {
                navController.navigate("category/palette/OURS")
            }
        )
    }

    FloatingTransitionButton(Icons.Filled.Add) {
        navController.navigate(Screen.PaletteCreator.route)
    }
}
