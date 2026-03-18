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
import androidx.compose.runtime.saveable.rememberSaveable


// We save UUIDs as String, then convert them back only when we need the real UUID object.
fun parseUuidOrNull(value: String?): UUID? =
    value?.let {
        try {
            UUID.fromString(it)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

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

    var headSlotItemIdString by rememberSaveable { mutableStateOf<String?>(null) }
    var bodySlotItemIdString by rememberSaveable { mutableStateOf<String?>(null) }
    var lowerSlotItemIdString by rememberSaveable { mutableStateOf<String?>(null) }
    var shoesSlotItemIdString by rememberSaveable { mutableStateOf<String?>(null) }

    var editingOutfitIdString by rememberSaveable { mutableStateOf<String?>(null) }
    var initialTags by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }

    // prevent multiple route init triggering reload
    var hasInitializedRoute by rememberSaveable(uuidString) { mutableStateOf(false) }

    val availableTags = listOf("Casual", "Formal", "Work", "Date", "Gym")

    val scope = rememberCoroutineScope()

    fun clearClothingSlots() {
        // Only clear the four clothing slots.
        // Do NOT wipe editingOutfitId / tags / route init state.
        headSlotImage = null
        bodySlotImage = null
        lowerSlotImage = null
        shoesSlotImage = null

        headSlotItemIdString = null
        bodySlotItemIdString = null
        lowerSlotItemIdString = null
        shoesSlotItemIdString = null
    }

    fun resetCreatorSelections() {
        creatorModalSlot = null

        clearClothingSlots()

        editingOutfitIdString = null
        initialTags = emptyList()
        hasInitializedRoute = false
    }

    LaunchedEffect(headSlotItemIdString) {
        headSlotImage = parseUuidOrNull(headSlotItemIdString)
            ?.let { clothingRepo.getClothingItem(it) }
            ?.toCarouselItem(appContext)
    }

    LaunchedEffect(bodySlotItemIdString) {
        bodySlotImage = parseUuidOrNull(bodySlotItemIdString)
            ?.let { clothingRepo.getClothingItem(it) }
            ?.toCarouselItem(appContext)
    }

    LaunchedEffect(lowerSlotItemIdString) {
        lowerSlotImage = parseUuidOrNull(lowerSlotItemIdString)
            ?.let { clothingRepo.getClothingItem(it) }
            ?.toCarouselItem(appContext)
    }

    LaunchedEffect(shoesSlotItemIdString) {
        shoesSlotImage = parseUuidOrNull(shoesSlotItemIdString)
            ?.let { clothingRepo.getClothingItem(it) }
            ?.toCarouselItem(appContext)
    }

    LaunchedEffect(uuidString) {
        if (hasInitializedRoute) return@LaunchedEffect
        hasInitializedRoute = true

        if (uuidString.isBlank()) {
            // if uuidstring is empty, its on create mode
            // do NOT reset here, because returning from palette selector
            // would wipe current user selections
            return@LaunchedEffect
        }

        val outfitId = try {
            UUID.fromString(uuidString)
        } catch (e: IllegalArgumentException) {
            null
        }

        if (outfitId == null) {
            resetCreatorSelections()
            return@LaunchedEffect
        }

        val outfit = outfitRepo.getOutfit(outfitId)

        if (outfit == null) {
            resetCreatorSelections()
            return@LaunchedEffect
        }

        editingOutfitIdString = outfit.id.toString()
        initialTags = outfit.tags

        val handle = navController.currentBackStackEntry?.savedStateHandle
        val alreadySelected = handle?.get<UUID>("selected_palette_uuid")

        if (alreadySelected == null) {
            outfit.paletteId?.let { existingPaletteId ->
                handle?.set("selected_palette_uuid", existingPaletteId)
            }
        }

        val itemIds = outfitRepo.getClothingItems(outfitId)

        // Clear old slot state first so stale IDs from a previous outfit
        // do not remain visible if this outfit is missing one piece.
        clearClothingSlots()

        itemIds.forEach { clothingId ->
            val clothingItem = clothingRepo.getClothingItem(clothingId) ?: return@forEach
            val category = clothingItem.metadata["category"]?.uppercase()

            when (category) {
                ClothingItemCategory.HAT.name -> {
                    headSlotItemIdString = clothingId.toString()
                }
                ClothingItemCategory.SHIRT.name -> {
                    bodySlotItemIdString = clothingId.toString()
                }
                ClothingItemCategory.PANTS.name -> {
                    lowerSlotItemIdString = clothingId.toString()
                }
                ClothingItemCategory.SHOES.name -> {
                    shoesSlotItemIdString = clothingId.toString()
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
                val headId = parseUuidOrNull(headSlotItemIdString)
                val bodyId = parseUuidOrNull(bodySlotItemIdString)
                val lowerId = parseUuidOrNull(lowerSlotItemIdString)
                val shoesId = parseUuidOrNull(shoesSlotItemIdString)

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

                    val editingOutfitId = parseUuidOrNull(editingOutfitIdString)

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
                        headSlotItemIdString = selectedItem.id.toString()
                    }
                    OutfitSlot.Body -> {
                        bodySlotImage = selectedPreview
                        bodySlotItemIdString = selectedItem.id.toString()
                    }
                    OutfitSlot.LowerBody -> {
                        lowerSlotImage = selectedPreview
                        lowerSlotItemIdString = selectedItem.id.toString()
                    }
                    OutfitSlot.Shoes -> {
                        shoesSlotImage = selectedPreview
                        shoesSlotItemIdString = selectedItem.id.toString()
                    }
                }

                creatorModalSlot = null
            }
        )
    }
}