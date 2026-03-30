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
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavBackStackEntry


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

    var headSlotColor by rememberSaveable { mutableStateOf<Long?>(null) }
    var bodySlotColor by rememberSaveable { mutableStateOf<Long?>(null) }
    var lowerSlotColor by rememberSaveable { mutableStateOf<Long?>(null) }
    var shoesSlotColor by rememberSaveable { mutableStateOf<Long?>(null) }

    var editingOutfitIdString by rememberSaveable { mutableStateOf<String?>(null) }
    var initialTags by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }

    var selectedPaletteColors by remember { mutableStateOf<com.cs346.palette.domain.PaletteColors?>(null) }
    var selectedPaletteName by rememberSaveable { mutableStateOf("Palette Not Selected") }

    // prevent multiple route init triggering reload
    var hasInitializedRoute by rememberSaveable(uuidString) { mutableStateOf(false) }

    val availableTags = listOf("Casual", "Formal", "Work", "Date", "Gym")

    val scope = rememberCoroutineScope()

    val creatorBackStackEntry = remember(navController) {
        navController.getBackStackEntry("${Screen.OutfitCreator.route}?uuid={uuid}")
    }
    val creatorHandle = creatorBackStackEntry.savedStateHandle
    val selectedPaletteUuidFlow = creatorHandle.getStateFlow<String?>("selected_palette_uuid", null)
    val selectedPaletteUuidString by selectedPaletteUuidFlow.collectAsState(initial = null)
    val selectedPaletteSelectionNonceFlow =
        creatorHandle.getStateFlow("selected_palette_selection_nonce", 0)
    val selectedPaletteSelectionNonce by selectedPaletteSelectionNonceFlow.collectAsState(initial = 0)

    var lastAppliedPaletteSelectionNonce by rememberSaveable { mutableStateOf(-1) }

    val paletteAutoMatchThreshold = 35000

    fun resetCreatorSelections() {
        creatorModalSlot = null

        headSlotImage = null
        bodySlotImage = null
        lowerSlotImage = null
        shoesSlotImage = null

        headSlotItemIdString = null
        bodySlotItemIdString = null
        lowerSlotItemIdString = null
        shoesSlotItemIdString = null

        headSlotColor = null
        bodySlotColor = null
        lowerSlotColor = null
        shoesSlotColor = null

        selectedPaletteColors = null
        selectedPaletteName = "Palette Not Selected"
        creatorHandle.remove<String>("selected_palette_uuid")
        creatorHandle.remove<Int>("selected_palette_selection_nonce")

        editingOutfitIdString = null
        initialTags = emptyList()
        hasInitializedRoute = false
        lastAppliedPaletteSelectionNonce = -1
    }

    fun clearSlotSelection(slot: OutfitSlot) {
        when (slot) {
            OutfitSlot.Head -> {
                headSlotImage = null
                headSlotItemIdString = null
                headSlotColor = null
            }
            OutfitSlot.Body -> {
                bodySlotImage = null
                bodySlotItemIdString = null
                bodySlotColor = null
            }
            OutfitSlot.LowerBody -> {
                lowerSlotImage = null
                lowerSlotItemIdString = null
                lowerSlotColor = null
            }
            OutfitSlot.Shoes -> {
                shoesSlotImage = null
                shoesSlotItemIdString = null
                shoesSlotColor = null
            }
        }

        if (creatorModalSlot == slot) {
            creatorModalSlot = null
        }
    }

    fun clearAllSlotSelections() {
        creatorModalSlot = null

        headSlotImage = null
        bodySlotImage = null
        lowerSlotImage = null
        shoesSlotImage = null

        headSlotItemIdString = null
        bodySlotItemIdString = null
        lowerSlotItemIdString = null
        shoesSlotItemIdString = null

        headSlotColor = null
        bodySlotColor = null
        lowerSlotColor = null
        shoesSlotColor = null
    }

    fun setSlotColor(slot: OutfitSlot, color: Long?) {
        when (slot) {
            OutfitSlot.Head -> headSlotColor = color
            OutfitSlot.Body -> bodySlotColor = color
            OutfitSlot.LowerBody -> lowerSlotColor = color
            OutfitSlot.Shoes -> shoesSlotColor = color
        }
    }

    fun setSlotSelection(slot: OutfitSlot, selectedItem: com.cs346.palette.domain.ClothingItem?) {
        when (slot) {
            OutfitSlot.Head -> {
                headSlotImage = selectedItem?.toCarouselItem(appContext)
                headSlotItemIdString = selectedItem?.id?.toString()
                if (selectedItem != null) headSlotColor = selectedItem.primaryColor
            }
            OutfitSlot.Body -> {
                bodySlotImage = selectedItem?.toCarouselItem(appContext)
                bodySlotItemIdString = selectedItem?.id?.toString()
                if (selectedItem != null) bodySlotColor = selectedItem.primaryColor
            }
            OutfitSlot.LowerBody -> {
                lowerSlotImage = selectedItem?.toCarouselItem(appContext)
                lowerSlotItemIdString = selectedItem?.id?.toString()
                if (selectedItem != null) lowerSlotColor = selectedItem.primaryColor
            }
            OutfitSlot.Shoes -> {
                shoesSlotImage = selectedItem?.toCarouselItem(appContext)
                shoesSlotItemIdString = selectedItem?.id?.toString()
                if (selectedItem != null) shoesSlotColor = selectedItem.primaryColor
            }
        }
    }

    suspend fun autoSelectFirstColorMatchedItem(
        slot: OutfitSlot,
        targetColor: Long?,
        threshold: Int = paletteAutoMatchThreshold
    ) {
        if (targetColor == null) {
            setSlotSelection(slot, null)
            return
        }

        val category = when (slot) {
            OutfitSlot.Head -> ClothingItemCategory.HAT.name
            OutfitSlot.Body -> ClothingItemCategory.SHIRT.name
            OutfitSlot.LowerBody -> ClothingItemCategory.PANTS.name
            OutfitSlot.Shoes -> ClothingItemCategory.SHOES.name
        }

        val firstMatch = clothingRepo.getRangeByColorTarget(
            start = 0,
            size = 1,
            category = category,
            targetColor = targetColor,
            threshold_color_item = threshold
        ).firstOrNull()

        // if there is no match:
        // - clear the slot item
        // - keep the swatch color that was just applied from palette defaults
        setSlotSelection(slot, firstMatch)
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

    LaunchedEffect(selectedPaletteUuidString, selectedPaletteSelectionNonce) {
        val paletteId = parseUuidOrNull(selectedPaletteUuidString)

        if (paletteId == null) {
            selectedPaletteColors = null
            selectedPaletteName = "Palette Not Selected"

            if (editingOutfitIdString == null) {
                headSlotColor = null
                bodySlotColor = null
                lowerSlotColor = null
                shoesSlotColor = null
            }

            return@LaunchedEffect
        }

        val palette = palettesRepo.getPalette(paletteId)
        val paletteColors = palettesRepo.getColors(paletteId)

        selectedPaletteColors = paletteColors
        selectedPaletteName = palette?.metadata?.get("name") ?: "Palette Not Selected"

        val shouldApplyPaletteDefaults =
            editingOutfitIdString == null ||
                    selectedPaletteSelectionNonce > lastAppliedPaletteSelectionNonce

        if (shouldApplyPaletteDefaults) {
            val defaults = resolvePaletteSlotDefaults(paletteColors)
            headSlotColor = defaults.head
            bodySlotColor = defaults.body
            lowerSlotColor = defaults.lower
            shoesSlotColor = defaults.shoes
            lastAppliedPaletteSelectionNonce = selectedPaletteSelectionNonce
        }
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

        val alreadySelected = creatorHandle.get<String>("selected_palette_uuid")

        if (alreadySelected == null) {
            outfit.paletteId?.let { existingPaletteId ->
                creatorHandle.set("selected_palette_uuid", existingPaletteId.toString())
            }
        }

        val itemIds = outfitRepo.getClothingItems(outfitId)

        // clear current slot ids first
        headSlotItemIdString = null
        bodySlotItemIdString = null
        lowerSlotItemIdString = null
        shoesSlotItemIdString = null

        // clear current slot colors first
        headSlotColor = null
        bodySlotColor = null
        lowerSlotColor = null
        shoesSlotColor = null

        // Loading all items back
        for (itemId in itemIds) {
            val clothingItem = clothingRepo.getClothingItem(itemId) ?: continue

            when (clothingItem.metadata["category"]?.uppercase()) {
                ClothingItemCategory.HAT.name -> {
                    headSlotItemIdString = itemId.toString()
                    headSlotColor = clothingItem.primaryColor
                }
                ClothingItemCategory.SHIRT.name -> {
                    bodySlotItemIdString = itemId.toString()
                    bodySlotColor = clothingItem.primaryColor
                }
                ClothingItemCategory.PANTS.name -> {
                    lowerSlotItemIdString = itemId.toString()
                    lowerSlotColor = clothingItem.primaryColor
                }
                ClothingItemCategory.SHOES.name -> {
                    shoesSlotItemIdString = itemId.toString()
                    shoesSlotColor = clothingItem.primaryColor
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
        headSlotColor = headSlotColor,
        bodySlotColor = bodySlotColor,
        lowerSlotColor = lowerSlotColor,
        shoesSlotColor = shoesSlotColor,
        selectedPaletteColors = selectedPaletteColors,
        selectedPaletteName = selectedPaletteName,
        onPickSlot = { slot ->
            scope.launch {
                val (category, slotColor) = when (slot) {
                    OutfitSlot.Head -> ClothingItemCategory.HAT.name to headSlotColor
                    OutfitSlot.Body -> ClothingItemCategory.SHIRT.name to bodySlotColor
                    OutfitSlot.LowerBody -> ClothingItemCategory.PANTS.name to lowerSlotColor
                    OutfitSlot.Shoes -> ClothingItemCategory.SHOES.name to shoesSlotColor
                }

                val pulledItems =
                    if (slotColor != null) {
                        clothingRepo.getRangeByColorTarget(
                            start = 0,
                            size = 1,
                            category = category,
                            targetColor = slotColor,
                            threshold_color_item = 35000
                        )
                    } else {
                        clothingRepo.getRange(
                            start = 0,
                            size = 1,
                            sortBy = null,
                            ascending = false,
                            category = category
                        )
                    }

                if (pulledItems.isEmpty()) {
                    navController.navigate(Screen.Camera.route)
                } else {
                    creatorModalSlot = slot
                }
            }
        },
        onDeselectSlot = { slot ->
            clearSlotSelection(slot)
        },
        onDeselectAllSlots = {
            clearAllSlotSelections()
        },
        onSlotColorChange = { slot, color ->
            setSlotColor(slot, color)
        },
        onApplyPaletteDefaults = { head, body, lower, shoes ->
            headSlotColor = head
            bodySlotColor = body
            lowerSlotColor = lower
            shoesSlotColor = shoes
        },
        onApplyPaletteDefaultsAndAutoSelect = { head, body, lower, shoes ->
            headSlotColor = head
            bodySlotColor = body
            lowerSlotColor = lower
            shoesSlotColor = shoes

            scope.launch {
                autoSelectFirstColorMatchedItem(OutfitSlot.Head, head)
                autoSelectFirstColorMatchedItem(OutfitSlot.Body, body)
                autoSelectFirstColorMatchedItem(OutfitSlot.LowerBody, lower)
                autoSelectFirstColorMatchedItem(OutfitSlot.Shoes, shoes)
            }
        },
        enablePaletteAutoFill = editingOutfitIdString == null,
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
                    parseUuidOrNull(
                        creatorHandle.get<String>("selected_palette_uuid")
                    ) ?: palettesRepo.getRange(0, 1, null, null).firstOrNull()?.uuid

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
        val (title, category, slotColor) = when (slot) {
            OutfitSlot.Head -> Triple("Hats", ClothingItemCategory.HAT.name, headSlotColor)
            OutfitSlot.Body -> Triple("Shirts", ClothingItemCategory.SHIRT.name, bodySlotColor)
            OutfitSlot.LowerBody -> Triple("Pants", ClothingItemCategory.PANTS.name, lowerSlotColor)
            OutfitSlot.Shoes -> Triple("Shoes", ClothingItemCategory.SHOES.name, shoesSlotColor)
        }

        key(slot, slotColor) {
            val (items, loadMore) = rememberPagedItemsSuspend(4) { offset, size ->
                val colorMatchedItems =
                    slotColor?.let { targetColor ->
                        clothingRepo.getRangeByColorTarget(
                            start = offset,
                            size = size,
                            category = category,
                            targetColor = targetColor,
                            // color threshold change
                            threshold_color_item = paletteAutoMatchThreshold
                        )
                    }.orEmpty()

                if (slotColor != null) {
                    colorMatchedItems
                } else {
                    clothingRepo.getRange(offset, size, null, false, category)
                }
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
                            headSlotColor = selectedItem.primaryColor
                        }
                        OutfitSlot.Body -> {
                            bodySlotImage = selectedPreview
                            bodySlotItemIdString = selectedItem.id.toString()
                            bodySlotColor = selectedItem.primaryColor
                        }
                        OutfitSlot.LowerBody -> {
                            lowerSlotImage = selectedPreview
                            lowerSlotItemIdString = selectedItem.id.toString()
                            lowerSlotColor = selectedItem.primaryColor
                        }
                        OutfitSlot.Shoes -> {
                            shoesSlotImage = selectedPreview
                            shoesSlotItemIdString = selectedItem.id.toString()
                            shoesSlotColor = selectedItem.primaryColor
                        }
                    }

                    creatorModalSlot = null
                },
                onOpenCamera = {
                    navController.navigate(Screen.Camera.route)
                }
            )
        }
    }
}