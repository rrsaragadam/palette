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
            .getRange(offset, size, null, null)
            .map { it.toCarouselItem(context) }
    }

    AddPageTemplate(
        title = "Palette Selector",
        onBack = { navController.popBackStack() },
        onSave = {},
        saveText = "",
        content = {
            // Single palette carousel only
            PaletteCarouselSection(
                "",
                yourPalettes.value,
                onLoadMore = loadMoreYourPalettes,
                onItemClick = { item ->

                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.apply {
                            set("selected_palette_uuid", item.uuid.toString())
                            val currentNonce = get<Int>("selected_palette_selection_nonce") ?: 0
                            set("selected_palette_selection_nonce", currentNonce + 1)
                        }
                    navController.popBackStack()
                }
            )
        }
    )
}