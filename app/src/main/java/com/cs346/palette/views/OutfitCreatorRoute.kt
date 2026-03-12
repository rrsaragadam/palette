package com.cs346.palette.views

import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.views.CreatorModal
import com.cs346.palette.components.Screen
import com.cs346.palette.components.rememberPagedItems
import com.cs346.palette.data.repositories.MockClothingItemRepository
import com.cs346.palette.data.repositories.MockOutfitRepository
import com.cs346.palette.data.repositories.MockPaletteRepository
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.toCarouselItem
import com.cs346.palette.domain.PaletteColors
import java.util.UUID


private fun buildPaletteFromSlotColors(
    headColor: Long?,
    bodyColor: Long?,
    lowerColor: Long?,
    shoesColor: Long?
): PaletteColors? {
    val orderedColors = listOfNotNull(
        headColor,
        bodyColor,
        lowerColor,
        shoesColor
    )

    if (orderedColors.isEmpty()) return null

    return PaletteColors(
        primary = orderedColors.take(2),
        secondary = orderedColors.drop(2).take(3)
    )
}

@Composable
fun OutfitCreatorRoute(
    navController: NavHostController,
    clothingRepo: MockClothingItemRepository,
    outfitRepo: MockOutfitRepository,
    palettesRepo: MockPaletteRepository,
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

    val headItem = remember(headSlotItemId) {
        headSlotItemId?.let { clothingRepo.getClothingItem(it) }
    }
    val bodyItem = remember(bodySlotItemId) {
        bodySlotItemId?.let { clothingRepo.getClothingItem(it) }
    }
    val lowerItem = remember(lowerSlotItemId) {
        lowerSlotItemId?.let { clothingRepo.getClothingItem(it) }
    }
    val shoesItem = remember(shoesSlotItemId) {
        shoesSlotItemId?.let { clothingRepo.getClothingItem(it) }
    }

    // palette
    val autoPalette = remember(
        headItem?.id,
        bodyItem?.id,
        lowerItem?.id,
        shoesItem?.id,
        headItem?.primaryColor,
        bodyItem?.primaryColor,
        lowerItem?.primaryColor,
        shoesItem?.primaryColor
    ) {
        buildPaletteFromSlotColors(
            headColor = headItem?.primaryColor,
            bodyColor = bodyItem?.primaryColor,
            lowerColor = lowerItem?.primaryColor,
            shoesColor = shoesItem?.primaryColor
        )
    }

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

                    val ids = outfit.clothingItemIds

                    if (ids.size >= 4) {
                        val headItem = clothingRepo.getClothingItem(ids[0])
                        val bodyItem = clothingRepo.getClothingItem(ids[1])
                        val lowerItem = clothingRepo.getClothingItem(ids[2])
                        val shoesItem = clothingRepo.getClothingItem(ids[3])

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
        allTags = availableTags,
        initialTags = initialTags,
        headImage = headSlotImage,
        bodyImage = bodySlotImage,
        lowerImage = lowerSlotImage,
        shoesImage = shoesSlotImage,
        autoPalette = autoPalette,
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
            val headId = headSlotItemId
            val bodyId = bodySlotItemId
            val lowerId = lowerSlotItemId
            val shoesId = shoesSlotItemId

            val defaultPaletteId =
                palettesRepo.getRange(0, 1, null, null).firstOrNull()?.uuid

            if (
                headId != null &&
                bodyId != null &&
                lowerId != null &&
                shoesId != null &&
                defaultPaletteId != null
            ) {
                val clothingIds = listOf(headId, bodyId, lowerId, shoesId)

                if (editingOutfitId == null) {
                    outfitRepo.createOutfit(
                        clothingItems = clothingIds,
                        paletteId = defaultPaletteId,
                        tags = draft.tags
                    )
                } else {
                    outfitRepo.updateOutfit(
                        id = editingOutfitId!!,
                        clothingItems = clothingIds,
                        paletteId = defaultPaletteId,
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

        val (items, loadMore) = rememberPagedItems(4) { offset, size ->
            clothingRepo.getRange(offset, size, null, true, category)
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