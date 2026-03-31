package com.cs346.palette.views

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cs346.palette.components.AddPageTemplate
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.Screen
import com.cs346.palette.domain.PaletteRepository
import com.cs346.palette.domain.toCarouselItem
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import java.util.UUID

@Composable
fun PaletteSelectorScreen(
    navController: NavHostController,
    palettesRepo: PaletteRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pageSize = 4

    val filterColors = navController.previousBackStackEntry
        ?.savedStateHandle
        ?.get<LongArray>("palette_filter_colors")
        ?.toList()
        ?.distinct()
        .orEmpty()

    val createdPaletteUuidFlow = navController.currentBackStackEntry
        ?.savedStateHandle
        ?.getStateFlow<String?>("created_palette_uuid", null)

    val createdPaletteUuidString by createdPaletteUuidFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf<String?>(null) }

    LaunchedEffect(createdPaletteUuidString) {
        val newUuidString = createdPaletteUuidString ?: return@LaunchedEffect

        navController.previousBackStackEntry
            ?.savedStateHandle
            ?.set("selected_palette_uuid", UUID.fromString(newUuidString))

        navController.currentBackStackEntry
            ?.savedStateHandle
            ?.remove<String>("created_palette_uuid")

        navController.currentBackStackEntry
            ?.savedStateHandle
            ?.remove<Boolean>("return_to_outfit_creator_after_palette_create")

        navController.popBackStack()
    }

    var paletteItems by remember(filterColors) { mutableStateOf<List<CarouselItem>>(emptyList()) }
    var nextOffset by remember(filterColors) { mutableIntStateOf(0) }
    var initialLoadFinished by remember(filterColors) { mutableStateOf(false) }
    var isLoading by remember(filterColors) { mutableStateOf(false) }
    var reachedEnd by remember(filterColors) { mutableStateOf(false) }

    suspend fun loadNextPage(reset: Boolean = false) {
        if (isLoading) return
        if (!reset && reachedEnd) return

        isLoading = true

        try {
            val requestOffset = if (reset) 0 else nextOffset

            val palettes = if (filterColors.isEmpty()) {
                palettesRepo.getRange(requestOffset, pageSize, null, "User")
            } else {
                palettesRepo.getRangeByTargetColors(
                    start = requestOffset,
                    size = pageSize,
                    targetColors = filterColors,
                    threshold_palette_component = 25000,
                    filterBy = "User"
                )
            }

            val newItems = palettes.map { it.toCarouselItem(context) }

            paletteItems = if (reset) {
                newItems
            } else {
                paletteItems + newItems
            }

            nextOffset = requestOffset + newItems.size
            reachedEnd = newItems.size < pageSize
        } finally {
            initialLoadFinished = true
            isLoading = false
        }
    }

    LaunchedEffect(filterColors) {
        loadNextPage(reset = true)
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

                when {
                    !initialLoadFinished && isLoading -> {
                        CircularProgressIndicator()
                    }

                    filterColors.isNotEmpty() && initialLoadFinished && paletteItems.isEmpty() -> {
                        Text("No palettes matched the current selected swatch color(s).")

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                navController.currentBackStackEntry
                                    ?.savedStateHandle
                                    ?.set(
                                        "palette_creator_prefill_colors",
                                        filterColors.toLongArray()
                                    )

                                navController.currentBackStackEntry
                                    ?.savedStateHandle
                                    ?.set(
                                        "return_to_outfit_creator_after_palette_create",
                                        true
                                    )

                                navController.navigate("${Screen.PaletteCreator.route}?uuid=")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Autocreate based on the current selected color")
                        }
                    }

                    else -> {
                        PaletteCarouselSection(
                            "",
                            paletteItems,
                            onLoadMore = {
                                scope.launch {
                                    loadNextPage()
                                }
                            },
                            onItemClick = { item ->
                                navController.previousBackStackEntry
                                    ?.savedStateHandle
                                    ?.set("selected_palette_uuid", item.uuid)

                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    )
}