package com.cs346.palette.views

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cs346.palette.components.AddPageTemplate
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.rememberPagedItemsSuspend
import com.cs346.palette.domain.PaletteRepository
import com.cs346.palette.domain.toCarouselItem

@Composable
fun PaletteSelectorScreen(
    navController: NavHostController,
    palettesRepo: PaletteRepository
) {
    val context = LocalContext.current

    val filterColors = navController.previousBackStackEntry
        ?.savedStateHandle
        ?.get<LongArray>("palette_filter_colors")
        ?.toList()
        ?.distinct()
        .orEmpty()

    val (yourPalettes, loadMoreYourPalettes) = rememberPagedItemsSuspend(4) { offset, size ->
        val palettes = if (filterColors.isEmpty()) {
            palettesRepo.getRange(offset, size, null, "User")
        } else {
            palettesRepo.getRangeByTargetColors(
                start = offset,
                size = size,
                targetColors = filterColors,
                threshold_palette_component = 25000,
                filterBy = "User"
            )
        }

        palettes.map { it.toCarouselItem(context) }
    }

    AddPageTemplate(
        title = "Palette Selector",
        onBack = { navController.popBackStack() },
        onSave = {},
        saveText = "",
        content = {
            Column {
                Text(
                    text = if (filterColors.isEmpty()) {
                        "Showing all of your palettes."
                    } else {
                        "Showing palettes that match all ${filterColors.size} current swatch color(s)."
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                PaletteCarouselSection(
                    "",
                    yourPalettes.value,
                    onLoadMore = loadMoreYourPalettes,
                    onItemClick = { item ->
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("selected_palette_uuid", item.uuid)

                        navController.popBackStack()
                    }
                )
            }
        }
    )
}