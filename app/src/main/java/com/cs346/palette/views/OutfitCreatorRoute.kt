package com.cs346.palette.views

import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.views.CreatorModal
import com.cs346.palette.components.Screen
import com.cs346.palette.components.rememberPagedItems
import com.cs346.palette.domain.OutfitRepository
import com.cs346.palette.domain.ClothingItemRepository
import com.cs346.palette.domain.PaletteRepository
import com.cs346.palette.components.rememberPagedItemsSuspend
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.toCarouselItem
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun OutfitCreatorRoute(
    navController: NavHostController,
    clothingRepo: ClothingItemRepository,
    outfitRepo: OutfitRepository,
    palettesRepo: PaletteRepository,
    uuidString: String
) {
    val appContext = LocalContext.current.applicationContext

    var creatorModalSlot by remember { mutableStateOf<OutfitSlot?>(null) }

    var headSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    var bodySlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    var lowerSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    var shoesSlotImage by remember { mutableStateOf<CarouselItem?>(null) }

    var headSlotItemId by remember { mutableStateOf<UUID?>(null) }
    var bodySlotItemId by remember { mutableStateOf<UUID?>(null) }
    var lowerSlotItemId by remember { mutableStateOf<UUID?>(null) }
    var shoesSlotItemId by remember { mutableStateOf<UUID?>(null) }
    var editingOutfitId by remember { mutableStateOf<UUID?>(null) }
    var initialTags by remember { mutableStateOf<List<String>>(emptyList()) }

    val availableTags = listOf("Casual", "Formal", "Work", "Date", "Gym")

    val scope = rememberCoroutineScope()

    fun resetCreatorSelections() {
        creatorModalSlot = null

        headSlotImage = null
        bodySlotImage = null
        lowerSlotImage = null
        shoesSlotImage = null

        headSlotItemId = null
        bodySlotItemId = null
        lowerSlotItemId = null
        shoesSlotItemId = null

        editingOutfitId = null
        initialTags = emptyList()

        navController.currentBackStackEntry
            ?.savedStateHandle
            ?.remove<UUID>("selected_palette_uuid")
    }

    LaunchedEffect(uuidString) {
        if (uuidString.isBlank()) {
            // If no uuid in the first place
            // THen its create outfit
            resetCreatorSelections()
        } else {
            val outfitId = try {
                UUID.fromString(uuidString)
            } catch (e: IllegalArgumentException) {
                null
            }

            if (outfitId == null) {
                // If uuid converting fail
                resetCreatorSelections()
            } else {
                val outfit = outfitRepo.getOutfit(outfitId)

                if (outfit == null) {
                    // No outfit with given UUID found
                    resetCreatorSelections()

                } else {
                    editingOutfitId = outfit.id
                    initialTags = outfit.tags

                    val handle = navController.currentBackStackEntry?.savedStateHandle
                    val alreadySelected = handle?.get<UUID>("selected_palette_uuid")

                    if (alreadySelected == null) {
                        outfit.paletteId?.let { existingPaletteId ->
                            handle?.set("selected_palette_uuid", existingPaletteId)
                        }
                    }

                    val itemIds = outfitRepo.getClothingItems(outfitId)


                    if (itemIds.size >= 4) {
                        val headItem = clothingRepo.getClothingItem(itemIds[0])
                        val bodyItem = clothingRepo.getClothingItem(itemIds[1])
                        val lowerItem = clothingRepo.getClothingItem(itemIds[2])
                        val shoesItem = clothingRepo.getClothingItem(itemIds[3])

                        headSlotItemId = headItem?.id
                        bodySlotItemId = bodyItem?.id
                        lowerSlotItemId = lowerItem?.id
                        shoesSlotItemId = shoesItem?.id

                        headSlotImage = headItem?.toCarouselItem(appContext)
                        bodySlotImage = bodyItem?.toCarouselItem(appContext)
                        lowerSlotImage = lowerItem?.toCarouselItem(appContext)
                        shoesSlotImage = shoesItem?.toCarouselItem(appContext)
                    } else {
                        resetCreatorSelections()
                    }
                }
            }
        }
    }

    WardrobeCreatorScreen(
        palettesRepo = palettesRepo,
        navController = navController,
        allTags = availableTags,
        initialTags = initialTags,
        headImage = headSlotImage,
        bodyImage = bodySlotImage,
        lowerImage = lowerSlotImage,
        shoesImage = shoesSlotImage,
        onPickSlot = { slot ->
            creatorModalSlot = slot
        },
        onBack = {
            resetCreatorSelections()
            navController.navigate(Screen.Outfits.route) {
                popUpTo(Screen.Outfits.route) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        },
        onOpenPalette = {
            navController.navigate(Screen.PaletteSelector.route)
        },
        onSave = { draft ->
            scope.launch {
                val headId = headSlotItemId
                val bodyId = bodySlotItemId
                val lowerId = lowerSlotItemId
                val shoesId = shoesSlotItemId

                // todo: can be null as well no need for first palette always
                val selectedPaletteId =
                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.get<UUID>("selected_palette_uuid")
                        ?: palettesRepo.getRange(0, 1, null, null).firstOrNull()?.uuid

                if (
                    headId != null &&
                    bodyId != null &&
                    lowerId != null &&
                    shoesId != null &&
                    selectedPaletteId != null
                ) {
                    val clothingIds = listOf(headId, bodyId, lowerId, shoesId)

                    try {
                        if (editingOutfitId == null) {
                            outfitRepo.createOutfit(
                                clothingItems = clothingIds,
                                paletteId = selectedPaletteId,
                                tags = draft.tags
                            )
                        } else {
                            outfitRepo.updateOutfit(
                                id = editingOutfitId!!,
                                clothingItems = clothingIds,
                                paletteId = selectedPaletteId,
                                tags = draft.tags
                            )
                        }

                        resetCreatorSelections()

                        navController.navigate(Screen.Outfits.route) {
                            popUpTo(Screen.Outfits.route) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    } catch (e: Exception) {
                        println("=== OutfitCreatorRoute save FAILED ===")
                        e.printStackTrace()
                    }
                } else {
                    println("=== OutfitCreatorRoute save blocked: missing slot item or palette ===")
                    println("headId=$headId bodyId=$bodyId lowerId=$lowerId shoesId=$shoesId selectedPaletteId=$selectedPaletteId")
                }
            }
        }
    )

    creatorModalSlot?.let { slot ->
        val (title, category) = when (slot) {
            OutfitSlot.Head -> "Hats" to ClothingItemCategory.HAT.name
            OutfitSlot.Body -> "Shirts" to ClothingItemCategory.SHIRT.name
            OutfitSlot.LowerBody -> "Pants" to ClothingItemCategory.PANTS.name
            OutfitSlot.Shoes -> "Shoes" to ClothingItemCategory.SHOES.name
        }

        val (items, loadMore) = rememberPagedItemsSuspend(4) { offset, size ->
            clothingRepo.getRange(offset, size, null, false, category)
        }

        CreatorModal(
            clothingItemName = title,
            items = items.value,
            loadMore = loadMore,
            onClose = { creatorModalSlot = null },
            onSelectItem = { selectedItem ->
                val selectedPreview = selectedItem.toCarouselItem(appContext)

                when (slot) {
                    OutfitSlot.Head -> {
                        headSlotImage = selectedPreview
                        headSlotItemId = selectedItem.id
                    }
                    OutfitSlot.Body -> {
                        bodySlotImage = selectedPreview
                        bodySlotItemId = selectedItem.id
                    }
                    OutfitSlot.LowerBody -> {
                        lowerSlotImage = selectedPreview
                        lowerSlotItemId = selectedItem.id
                    }
                    OutfitSlot.Shoes -> {
                        shoesSlotImage = selectedPreview
                        shoesSlotItemId = selectedItem.id
                    }
                }

                creatorModalSlot = null
            }
        )
    }
}