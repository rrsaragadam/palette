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
import com.cs346.palette.domain.ClothingItem
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.PaletteColors
import com.cs346.palette.domain.toCarouselItem
import java.util.UUID
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton



// We save UUIDs as String, then convert them back only when we need the real UUID object.
fun parseUuidOrNull(value: String?): UUID? =
    value?.let {
        try {
            UUID.fromString(it)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

fun parseOutfitSlotOrNull(value: String?): OutfitSlot? =
    value?.let {
        try {
            OutfitSlot.valueOf(it)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

private data class PendingPaletteMismatchSelection(
    val slot: OutfitSlot,
    val item: ClothingItem
)

private fun colorDistanceSquared(colorA: Long, colorB: Long): Int {
    val aR = ((colorA shr 16) and 0xFF).toInt()
    val aG = ((colorA shr 8) and 0xFF).toInt()
    val aB = (colorA and 0xFF).toInt()

    val bR = ((colorB shr 16) and 0xFF).toInt()
    val bG = ((colorB shr 8) and 0xFF).toInt()
    val bB = (colorB and 0xFF).toInt()

    val dR = aR - bR
    val dG = aG - bG
    val dB = aB - bB

    return dR * dR + dG * dG + dB * dB
}

private fun paletteContainsColorWithinThreshold(
    paletteColors: PaletteColors?,
    slotColor: Long,
    threshold: Int
): Boolean {
    val allPaletteColors = buildList {
        addAll(paletteColors?.primary.orEmpty())
        addAll(paletteColors?.secondary.orEmpty())
    }.distinct()

    if (allPaletteColors.isEmpty()) return false

    return allPaletteColors.any { paletteColor ->
        colorDistanceSquared(paletteColor, slotColor) <= threshold
    }
}

private fun expectedCategoryForSlot(slot: OutfitSlot): String =
    when (slot) {
        OutfitSlot.Head -> ClothingItemCategory.HAT.name
        OutfitSlot.Body -> ClothingItemCategory.SHIRT.name
        OutfitSlot.LowerBody -> ClothingItemCategory.PANTS.name
        OutfitSlot.Shoes -> ClothingItemCategory.SHOES.name
    }

private fun itemMatchesSlotCategory(slot: OutfitSlot, item: ClothingItem): Boolean {
    val itemCategory = item.metadata["category"]?.uppercase() ?: return false
    return itemCategory == expectedCategoryForSlot(slot)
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

    // prevent multiple route init triggering reload
    var hasInitializedRoute by rememberSaveable(uuidString) { mutableStateOf(false) }

    val availableTags = listOf("Casual", "Formal", "Work", "Date", "Gym")

    val scope = rememberCoroutineScope()

    val creatorHandle = navController.currentBackStackEntry?.savedStateHandle

    val createdClothingItemUuidFlow =
        creatorHandle?.getStateFlow<String?>("created_clothing_item_uuid", null)
    val createdClothingItemUuidString by createdClothingItemUuidFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf<String?>(null) }

    val createdClothingSlotFlow =
        creatorHandle?.getStateFlow<String?>("created_clothing_item_slot", null)
    val createdClothingSlotString by createdClothingSlotFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf<String?>(null) }

    // Controls the threshold for swatch matching with palette (both way)
    // Color based clothing filtering
    val paletteAutoMatchThreshold = 35000

    val selectedPaletteUuidFlow =
        creatorHandle?.getStateFlow<UUID?>("selected_palette_uuid", null)
    val selectedPaletteUuid by selectedPaletteUuidFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf<UUID?>(null) }

    var selectedPaletteColors by remember { mutableStateOf<PaletteColors?>(null) }
    var pendingPaletteMismatchSelection by remember {
        mutableStateOf<PendingPaletteMismatchSelection?>(null)
    }

    LaunchedEffect(selectedPaletteUuid) {
        selectedPaletteColors =
            selectedPaletteUuid?.let { palettesRepo.getColors(it) }
    }

    fun resetCreatorSelections() {
        creatorModalSlot = null
        pendingPaletteMismatchSelection = null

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

        editingOutfitIdString = null
        initialTags = emptyList()
        hasInitializedRoute = false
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

    fun clearAllClothingSelections() {
        creatorModalSlot = null

        headSlotImage = null
        bodySlotImage = null
        lowerSlotImage = null
        shoesSlotImage = null

        headSlotItemIdString = null
        bodySlotItemIdString = null
        lowerSlotItemIdString = null
        shoesSlotItemIdString = null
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

    fun setSlotSelection(slot: OutfitSlot, selectedItem: ClothingItem?) {
        when (slot) {
            OutfitSlot.Head -> {
                headSlotImage = selectedItem?.toCarouselItem(appContext)
                headSlotItemIdString = selectedItem?.id?.toString()
                headSlotColor = selectedItem?.primaryColor
            }
            OutfitSlot.Body -> {
                bodySlotImage = selectedItem?.toCarouselItem(appContext)
                bodySlotItemIdString = selectedItem?.id?.toString()
                bodySlotColor = selectedItem?.primaryColor
            }
            OutfitSlot.LowerBody -> {
                lowerSlotImage = selectedItem?.toCarouselItem(appContext)
                lowerSlotItemIdString = selectedItem?.id?.toString()
                lowerSlotColor = selectedItem?.primaryColor
            }
            OutfitSlot.Shoes -> {
                shoesSlotImage = selectedItem?.toCarouselItem(appContext)
                shoesSlotItemIdString = selectedItem?.id?.toString()
                shoesSlotColor = selectedItem?.primaryColor
            }
        }
    }

    fun applySlotSelection(
        slot: OutfitSlot,
        item: ClothingItem,
        deselectPaletteAfterApply: Boolean
    ) {
        setSlotSelection(slot, item)

        if (deselectPaletteAfterApply) {
            creatorHandle?.set<UUID?>("selected_palette_uuid", null)
        }

        creatorModalSlot = null
    }

    fun itemWouldContradictSelectedPalette(item: ClothingItem): Boolean {
        val currentPaletteColors = selectedPaletteColors ?: return false
        val itemColor = item.primaryColor ?: return false

        return !paletteContainsColorWithinThreshold(
            paletteColors = currentPaletteColors,
            slotColor = itemColor,
            threshold = paletteAutoMatchThreshold
        )
    }

    fun requestSlotSelection(slot: OutfitSlot, item: ClothingItem) {
        if (!itemMatchesSlotCategory(slot, item)) {
            println(
                "=== OutfitCreatorRoute blocked mismatched slot selection === " +
                        "slot=$slot itemId=${item.id} itemCategory=${item.metadata["category"]}"
            )
            return
        }

        if (itemWouldContradictSelectedPalette(item)) {
            pendingPaletteMismatchSelection = PendingPaletteMismatchSelection(
                slot = slot,
                item = item
            )
        } else {
            applySlotSelection(
                slot = slot,
                item = item,
                deselectPaletteAfterApply = false
            )
        }
    }

    fun openCameraForSlot(slot: OutfitSlot) {
        creatorHandle?.remove<String>("created_clothing_item_uuid")
        creatorHandle?.remove<String>("created_clothing_item_slot")
        creatorHandle?.set("camera_return_mode", "outfit_creator")
        creatorHandle?.set("camera_outfit_slot", slot.name)
        creatorModalSlot = null
        navController.navigate(Screen.Camera.route)
    }

    suspend fun autoSelectRandomColorMatchedItem(
        slot: OutfitSlot,
        targetColor: Long?,
        threshold: Int = paletteAutoMatchThreshold
    ) {
        if (targetColor == null) {
            return
        }

        // first: show the intended fallback/default color for this slot
        // so even if no clothing item is found, the swatch is not empty
        setSlotColor(slot, targetColor)

        val category = when (slot) {
            OutfitSlot.Head -> ClothingItemCategory.HAT.name
            OutfitSlot.Body -> ClothingItemCategory.SHIRT.name
            OutfitSlot.LowerBody -> ClothingItemCategory.PANTS.name
            OutfitSlot.Shoes -> ClothingItemCategory.SHOES.name
        }

        val matchedItems = clothingRepo.getRangeByColorTarget(
            start = 0,
            size = 10,
            category = category,
            targetColor = targetColor,
            threshold_color_item = threshold
        )

        val randomMatch = matchedItems.randomOrNull()

        if (randomMatch != null) {
            // if found, the real clothing item becomes source of truth
            // this overwrites swatch color with selectedItem.primaryColor
            setSlotSelection(slot, randomMatch)
        } else {
            // no match:
            // keep fallback swatch color
            // clear slot image + slot item id only
            when (slot) {
                OutfitSlot.Head -> {
                    headSlotImage = null
                    headSlotItemIdString = null
                }
                OutfitSlot.Body -> {
                    bodySlotImage = null
                    bodySlotItemIdString = null
                }
                OutfitSlot.LowerBody -> {
                    lowerSlotImage = null
                    lowerSlotItemIdString = null
                }
                OutfitSlot.Shoes -> {
                    shoesSlotImage = null
                    shoesSlotItemIdString = null
                }
            }
        }
    }


    LaunchedEffect(createdClothingItemUuidString, createdClothingSlotString) {
        val itemId = parseUuidOrNull(createdClothingItemUuidString) ?: return@LaunchedEffect
        val slot = parseOutfitSlotOrNull(createdClothingSlotString) ?: return@LaunchedEffect
        val createdItem = clothingRepo.getClothingItem(itemId) ?: return@LaunchedEffect

        requestSlotSelection(slot, createdItem)

        creatorHandle?.remove<String>("created_clothing_item_uuid")
        creatorHandle?.remove<String>("created_clothing_item_slot")
        creatorHandle?.remove<String>("camera_return_mode")
        creatorHandle?.remove<String>("camera_outfit_slot")
        creatorHandle?.remove<String>("pending_outfit_creator_slot")
    }

    LaunchedEffect(headSlotItemIdString) {
        val item = parseUuidOrNull(headSlotItemIdString)
            ?.let { clothingRepo.getClothingItem(it) }

        headSlotImage = item?.toCarouselItem(appContext)

        if (item != null) {
            headSlotColor = item.primaryColor
        }
    }

    LaunchedEffect(bodySlotItemIdString) {
        val item = parseUuidOrNull(bodySlotItemIdString)
            ?.let { clothingRepo.getClothingItem(it) }

        bodySlotImage = item?.toCarouselItem(appContext)

        if (item != null) {
            bodySlotColor = item.primaryColor
        }
    }

    LaunchedEffect(lowerSlotItemIdString) {
        val item = parseUuidOrNull(lowerSlotItemIdString)
            ?.let { clothingRepo.getClothingItem(it) }

        lowerSlotImage = item?.toCarouselItem(appContext)

        if (item != null) {
            lowerSlotColor = item.primaryColor
        }
    }

    LaunchedEffect(shoesSlotItemIdString) {
        val item = parseUuidOrNull(shoesSlotItemIdString)
            ?.let { clothingRepo.getClothingItem(it) }

        shoesSlotImage = item?.toCarouselItem(appContext)

        if (item != null) {
            shoesSlotColor = item.primaryColor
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

        val handle = navController.currentBackStackEntry?.savedStateHandle
        val alreadySelected = handle?.get<UUID>("selected_palette_uuid")

        if (alreadySelected == null) {
            outfit.paletteId?.let { existingPaletteId ->
                handle?.set("selected_palette_uuid", existingPaletteId)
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
        onPickSlot = { slot ->
            creatorModalSlot = slot
        },
        onDeselectSlot = { slot ->
            clearSlotSelection(slot)
        },
        onDeselectAllClothingItems = {
            clearAllClothingSelections()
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
            scope.launch {
                autoSelectRandomColorMatchedItem(OutfitSlot.Head, head)
                autoSelectRandomColorMatchedItem(OutfitSlot.Body, body)
                autoSelectRandomColorMatchedItem(OutfitSlot.LowerBody, lower)
                autoSelectRandomColorMatchedItem(OutfitSlot.Shoes, shoes)
            }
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
            val paletteFilterColors = listOfNotNull(
                headSlotColor,
                bodySlotColor,
                lowerSlotColor,
                shoesSlotColor
            ).distinct()

            navController.currentBackStackEntry
                ?.savedStateHandle
                ?.set("palette_filter_colors", paletteFilterColors.toLongArray())

            navController.navigate(Screen.PaletteSelector.route)
        },
        onSave = { draft ->
            scope.launch {
                val headId = parseUuidOrNull(headSlotItemIdString)
                val bodyId = parseUuidOrNull(bodySlotItemIdString)
                val lowerId = parseUuidOrNull(lowerSlotItemIdString)
                val shoesId = parseUuidOrNull(shoesSlotItemIdString)

                val selectedPaletteId =
                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.get<UUID>("selected_palette_uuid")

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
                                id = editingOutfitId,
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
                    println("=== OutfitCreatorRoute save blocked: missing slot item or selected palette ===")
                    println(
                        "headId=$headId bodyId=$bodyId lowerId=$lowerId shoesId=$shoesId selectedPaletteId=$selectedPaletteId"
                    )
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
                    requestSlotSelection(slot, selectedItem)
                },
                onOpenCamera = {
                    openCameraForSlot(slot)
                }
            )
        }
    }

    pendingPaletteMismatchSelection?.let { pending ->
        AlertDialog(
            onDismissRequest = {
                pendingPaletteMismatchSelection = null
            },
            title = {
                Text("Palette will be deselected")
            },
            text = {
                Text(
                    "Adding this item does not match the selected palette within the current threshold. " +
                            "If you continue, the current palette will be deselected. Continue?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        applySlotSelection(
                            slot = pending.slot,
                            item = pending.item,
                            deselectPaletteAfterApply = true
                        )
                        pendingPaletteMismatchSelection = null
                    }
                ) {
                    Text("Yes")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingPaletteMismatchSelection = null
                    }
                ) {
                    Text("No")
                }
            }
        )
    }
}