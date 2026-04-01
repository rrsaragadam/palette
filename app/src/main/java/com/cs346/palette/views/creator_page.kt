package com.cs346.palette.views

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.rememberAsyncImagePainter
import com.cs346.palette.components.AddPageTemplate
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.domain.PaletteColors
import com.cs346.palette.domain.PaletteRepository
import java.util.UUID
import androidx.compose.material.icons.outlined.Refresh
import com.github.skydoves.colorpicker.compose.AlphaSlider
import com.github.skydoves.colorpicker.compose.BrightnessSlider
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController

enum class OutfitSlot { Head, Body, LowerBody, Shoes }

data class OutfitDraft(
    val tags: List<String>
)

data class SlotSize(val width: Dp, val height: Dp)

data class CreatorLayoutSpec(
    val head: SlotSize,
    val body: SlotSize,
    val lower: SlotSize,
    val shoes: SlotSize
)

private data class ResolvedPaletteSlotColors(
    val head: Long?,
    val body: Long?,
    val lower: Long?,
    val shoes: Long?
)

// deciding color in mini displayer
private fun resolvePaletteSlotDefaults(
    paletteColors: PaletteColors?
): ResolvedPaletteSlotColors {
    val primaryColors = paletteColors?.primary.orEmpty().distinct()
    val secondaryColors = paletteColors?.secondary.orEmpty().distinct()

    if (primaryColors.isEmpty() && secondaryColors.isEmpty()) {
        return ResolvedPaletteSlotColors(
            head = null,
            body = null,
            lower = null,
            shoes = null
        )
    }

    val chosenColors = mutableListOf<Long>()

    // 1) Primaries have priority
    chosenColors += primaryColors.shuffled().take(4)

    // 2) Use secondaries only if we still need more colors
    if (chosenColors.size < 4) {
        val secondaryFillers = secondaryColors
            .filterNot { it in chosenColors }
            .shuffled()
            .take(4 - chosenColors.size)

        chosenColors += secondaryFillers
    }

    // 3) If we still have fewer than 4 colors, allow duplicates
    //    by reusing already chosen colors at random
    while (chosenColors.size < 4 && chosenColors.isNotEmpty()) {
        chosenColors += chosenColors.random()
    }

    // 4) Final slot suggestion order should feel random
    val randomized = chosenColors.shuffled()

    return ResolvedPaletteSlotColors(
        head = randomized[0],
        body = randomized[1],
        lower = randomized[2],
        shoes = randomized[3]
    )
}

@Composable
fun WardrobeCreatorScreen(
    palettesRepo: PaletteRepository,
    navController: NavHostController,
    modifier: Modifier = Modifier,
    allTags: List<String>,
    initialTags: List<String> = emptyList(),
    onPickSlot: (OutfitSlot) -> Unit = {},
    onDeselectSlot: (OutfitSlot) -> Unit = {},
    onDeselectAllClothingItems: () -> Unit = {},
    onOpenPalette: () -> Unit = {},
    onBack: () -> Unit,
    onSave: (OutfitDraft) -> Unit = {},
    headImage: CarouselItem? = null,
    bodyImage: CarouselItem? = null,
    lowerImage: CarouselItem? = null,
    shoesImage: CarouselItem? = null,
    headSlotColor: Long? = null,
    bodySlotColor: Long? = null,
    lowerSlotColor: Long? = null,
    shoesSlotColor: Long? = null,
    onSlotColorChange: (OutfitSlot, Long?) -> Unit = { _, _ -> },
    onApplyPaletteDefaults: (Long?, Long?, Long?, Long?) -> Unit = { _, _, _, _ -> },
    onApplyPaletteDefaultsAndAutoSelect: (Long?, Long?, Long?, Long?) -> Unit = { _, _, _, _ -> },
) {
    var selectedTags by rememberSaveable(initialTags) { mutableStateOf(initialTags.toSet()) }
    val pageScroll = rememberScrollState()

    val handleBack = {
        selectedTags = emptySet()
        onBack()
    }

    val handleSave = {
        val draft = OutfitDraft(tags = selectedTags.toList())
        selectedTags = emptySet()
        onSave(draft)
    }

    val hasAnySelectedItem =
        headImage != null ||
                bodyImage != null ||
                lowerImage != null ||
                shoesImage != null

    val hasAnySelectedSwatch =
        headSlotColor != null ||
                bodySlotColor != null ||
                lowerSlotColor != null ||
                shoesSlotColor != null

    val layoutSpec = CreatorLayoutSpec(
        head = SlotSize(150.dp, 120.dp),
        body = SlotSize(210.dp, 210.dp),
        lower = SlotSize(170.dp, 220.dp),
        shoes = SlotSize(120.dp, 70.dp)
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val handle = backStackEntry?.savedStateHandle
    val selectedUuidFlow = handle?.getStateFlow<UUID?>("selected_palette_uuid", null)
    val selectedUuid by selectedUuidFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf<UUID?>(null) }

    var selectedPaletteColors by remember { mutableStateOf<PaletteColors?>(null) }
    var selectedPaletteName by remember { mutableStateOf("Palette Not Selected") }
    var activeSwatchSlot by rememberSaveable { mutableStateOf<OutfitSlot?>(null) }

    val paletteSwatchOptions = remember(selectedPaletteColors) {
        buildList {
            addAll(selectedPaletteColors?.primary.orEmpty())
            addAll(selectedPaletteColors?.secondary.orEmpty())
        }.distinct()
    }

    val canSave =
        selectedTags.isNotEmpty() &&
                (headImage != null &&
                        bodyImage != null &&
                        lowerImage != null &&
                        shoesImage != null) &&
                selectedPaletteName != "Palette Not Selected"

    LaunchedEffect(selectedUuid) {
        val currentUuid = selectedUuid

        if (currentUuid == null) {
            // Do NOT clear current slot swatches or selections when switching away.
            // Just stop here if no palette is currently selected.
            selectedPaletteColors = null
            selectedPaletteName = "Palette Not Selected"
            return@LaunchedEffect
        }

        val palette = palettesRepo.getPalette(currentUuid)
        val paletteColors = palettesRepo.getColors(currentUuid)

        selectedPaletteColors = paletteColors
        selectedPaletteName = palette?.metadata?.get("name") ?: "Palette Not Selected"
    }

    AddPageTemplate(
        title = "Outfit Creator",
        onBack = handleBack,
        onSave = handleSave,
        saveText = "Save",
        content = {
            Box(
                modifier = modifier
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(pageScroll)
                        .padding(bottom = 120.dp)
                ) {
                    TagsDropdownSection(
                        paletteColors = selectedPaletteColors,
                        paletteName = selectedPaletteName,
                        allTags = allTags,
                        selectedTags = selectedTags,
                        onAddTag = { tag -> selectedTags = selectedTags + tag },
                        onRemoveTag = { tag -> selectedTags = selectedTags - tag }
                    )

                    Spacer(Modifier.height(16.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SlotPickerRow(
                            label = "Head",
                            size = layoutSpec.head,
                            selectedImage = headImage,
                            slotColor = headSlotColor,
                            hasSelectedItem = headImage != null,
                            isPickerOpen = activeSwatchSlot == OutfitSlot.Head,
                            availableColors = paletteSwatchOptions,
                            onCardClick = { onPickSlot(OutfitSlot.Head) },
                            onDeselectClick = {
                                onDeselectSlot(OutfitSlot.Head)
                                if (activeSwatchSlot == OutfitSlot.Head) {
                                    activeSwatchSlot = null
                                }
                            },
                            onSwatchClick = {
                                activeSwatchSlot =
                                    if (activeSwatchSlot == OutfitSlot.Head) null else OutfitSlot.Head
                            },
                            onColorSelected = { color ->
                                onSlotColorChange(OutfitSlot.Head, color)
                                activeSwatchSlot = null
                            },
                            onClearColor = {
                                onSlotColorChange(OutfitSlot.Head, null)
                                activeSwatchSlot = null
                            }
                        )


                        SlotPickerRow(
                            label = "Body",
                            size = layoutSpec.body,
                            selectedImage = bodyImage,
                            slotColor = bodySlotColor,
                            hasSelectedItem = bodyImage != null,
                            isPickerOpen = activeSwatchSlot == OutfitSlot.Body,
                            availableColors = paletteSwatchOptions,
                            onCardClick = { onPickSlot(OutfitSlot.Body) },
                            onDeselectClick = {
                                onDeselectSlot(OutfitSlot.Body)
                                if (activeSwatchSlot == OutfitSlot.Body) {
                                    activeSwatchSlot = null
                                }
                            },
                            onSwatchClick = {
                                activeSwatchSlot =
                                    if (activeSwatchSlot == OutfitSlot.Body) null else OutfitSlot.Body
                            },
                            onColorSelected = { color ->
                                onSlotColorChange(OutfitSlot.Body, color)
                                activeSwatchSlot = null
                            },
                            onClearColor = {
                                onSlotColorChange(OutfitSlot.Body, null)
                                activeSwatchSlot = null
                            }
                        )

                        SlotPickerRow(
                            label = "Lower",
                            size = layoutSpec.lower,
                            selectedImage = lowerImage,
                            slotColor = lowerSlotColor,
                            hasSelectedItem = lowerImage != null,
                            isPickerOpen = activeSwatchSlot == OutfitSlot.LowerBody,
                            availableColors = paletteSwatchOptions,
                            onCardClick = { onPickSlot(OutfitSlot.LowerBody) },
                            onDeselectClick = {
                                onDeselectSlot(OutfitSlot.LowerBody)
                                if (activeSwatchSlot == OutfitSlot.LowerBody) {
                                    activeSwatchSlot = null
                                }
                            },
                            onSwatchClick = {
                                activeSwatchSlot =
                                    if (activeSwatchSlot == OutfitSlot.LowerBody) null else OutfitSlot.LowerBody
                            },
                            onColorSelected = { color ->
                                onSlotColorChange(OutfitSlot.LowerBody, color)
                                activeSwatchSlot = null
                            },
                            onClearColor = {
                                onSlotColorChange(OutfitSlot.LowerBody, null)
                                activeSwatchSlot = null
                            }
                        )

                        SlotPickerRow(
                            label = "Shoes",
                            size = layoutSpec.shoes,
                            selectedImage = shoesImage,
                            slotColor = shoesSlotColor,
                            hasSelectedItem = shoesImage != null,
                            isPickerOpen = activeSwatchSlot == OutfitSlot.Shoes,
                            availableColors = paletteSwatchOptions,
                            onCardClick = { onPickSlot(OutfitSlot.Shoes) },
                            onDeselectClick = {
                                onDeselectSlot(OutfitSlot.Shoes)
                                if (activeSwatchSlot == OutfitSlot.Shoes) {
                                    activeSwatchSlot = null
                                }
                            },
                            onSwatchClick = {
                                activeSwatchSlot =
                                    if (activeSwatchSlot == OutfitSlot.Shoes) null else OutfitSlot.Shoes
                            },
                            onColorSelected = { color ->
                                onSlotColorChange(OutfitSlot.Shoes, color)
                                activeSwatchSlot = null
                            },
                            onClearColor = {
                                onSlotColorChange(OutfitSlot.Shoes, null)
                                activeSwatchSlot = null
                            }
                        )

                        Spacer(Modifier.height(5.dp))

                        OutlinedButton(
                            onClick = {
                                onDeselectAllClothingItems()
                                activeSwatchSlot = null
                            },
                            enabled = hasAnySelectedItem,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Deselect All Clothing Items")
                        }

                        Spacer(Modifier.height(5.dp))

                        OutlinedButton(
                            onClick = {
                                onSlotColorChange(OutfitSlot.Head, null)
                                onSlotColorChange(OutfitSlot.Body, null)
                                onSlotColorChange(OutfitSlot.LowerBody, null)
                                onSlotColorChange(OutfitSlot.Shoes, null)
                                activeSwatchSlot = null
                            },
                            enabled = hasAnySelectedSwatch,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Deselect All Swatches")
                        }

                        Spacer(Modifier.height(16.dp))
                    }
                }

                CreatorFloatingActions(
                    saveEnabled = canSave,
                    onSaveClick = handleSave,
                    randomizeEnabled = selectedPaletteColors != null,
                    onRandomizeClick = {
                        val defaults = resolvePaletteSlotDefaults(selectedPaletteColors)
                        onApplyPaletteDefaultsAndAutoSelect(
                            defaults.head,
                            defaults.body,
                            defaults.lower,
                            defaults.shoes
                        )
                    },
                    onPaletteClick = onOpenPalette
                )
            }
        }
    )
}

@Composable
private fun SlotPickerRow(
    label: String,
    size: SlotSize,
    selectedImage: CarouselItem?,
    slotColor: Long?,
    hasSelectedItem: Boolean,
    isPickerOpen: Boolean,
    availableColors: List<Long>,
    onCardClick: () -> Unit,
    onDeselectClick: () -> Unit,
    onSwatchClick: () -> Unit,
    onColorSelected: (Long) -> Unit,
    onClearColor: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            OutlinedButton(
                onClick = onDeselectClick,
                enabled = hasSelectedItem,
                modifier = Modifier.size(42.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Deselect $label item"
                )
            }

            Spacer(Modifier.width(12.dp))

            OutfitSlotCard(
                label = label,
                size = size,
                selectedImageResId = selectedImage,
                onClick = onCardClick
            )

            Spacer(Modifier.width(12.dp))

            SlotSwatchButton(
                slotColor = slotColor,
                onClick = onSwatchClick
            )
        }

        if (isPickerOpen) {
            SlotSwatchPicker(
                currentColor = slotColor,
                availableColors = availableColors,
                onColorSelected = onColorSelected,
                onClear = onClearColor,
                onDismiss = onSwatchClick
            )
        }
    }
}

@Composable
private fun SlotSwatchButton(
    slotColor: Long?,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (slotColor == null) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(slotColor))
                )
            }
        }
    }
}

@Composable
private fun SlotSwatchPicker(
    currentColor: Long?,
    availableColors: List<Long>,
    onColorSelected: (Long) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val controller = rememberColorPickerController()
    var showCustomPicker by remember { mutableStateOf(false) }

    LaunchedEffect(showCustomPicker, currentColor) {
        if (showCustomPicker) {
            controller.selectByColor(
                color = currentColor?.let { Color(it) } ?: Color.White,
                fromUser = false
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (showCustomPicker) "Pick custom color" else "Choose slot color"
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!showCustomPicker) {
                    if (availableColors.isEmpty()) {
                        Text(
                            text = "No palette colors available yet. You can still use the custom color picker.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            text = "Palette colors",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableColors.forEach { colorValue ->
                                Surface(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { onColorSelected(colorValue) },
                                    shape = CircleShape,
                                    color = Color(colorValue),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {}
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showCustomPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Color Roulette")
                    }

                    OutlinedButton(
                        onClick = onClear,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Swatch")
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(
                                controller.selectedColor.value,
                                RoundedCornerShape(10.dp)
                            )
                            .border(
                                1.dp,
                                Color.Black.copy(alpha = 0.2f),
                                RoundedCornerShape(10.dp)
                            )
                    )

                    HsvColorPicker(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        controller = controller
                    )

                    BrightnessSlider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp),
                        controller = controller
                    )

                    AlphaSlider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp),
                        controller = controller
                    )
                }
            }
        },
        confirmButton = {
            if (showCustomPicker) {
                TextButton(
                    onClick = {
                        onColorSelected(controller.selectedColor.value.toArgb().toLong())
                    }
                ) {
                    Text("Apply")
                }
            }
        },
        dismissButton = {
            if (showCustomPicker) {
                TextButton(
                    onClick = { showCustomPicker = false }
                ) {
                    Text("Back")
                }
            } else {
                TextButton(
                    onClick = onDismiss
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
private fun TagsDropdownSection(
    paletteColors: PaletteColors?,
    paletteName: String,
    allTags: List<String>,
    selectedTags: Set<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val availableTags = remember(selectedTags, allTags) { allTags.filter { it !in selectedTags } }
    val chipScroll = rememberScrollState()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground),
        color = MaterialTheme.colorScheme.secondary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Tags",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.height(8.dp))

                if (selectedTags.isEmpty()) {
                    Text(
                        "No tags selected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.background
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(chipScroll),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        selectedTags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { },
                                label = { Text(tag) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove tag",
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { onRemoveTag(tag) }
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            "Add tag",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.background
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Open tag menu",
                            tint = MaterialTheme.colorScheme.background
                        )
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.heightIn(max = 240.dp)
                    ) {
                        if (availableTags.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No more tags") },
                                onClick = { expanded = false }
                            )
                        } else {
                            availableTags.forEach { tag ->
                                DropdownMenuItem(
                                    text = { Text(tag) },
                                    onClick = {
                                        onAddTag(tag)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    "Select multiple tags to categorize the outfit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.background
                )
            }

            Column(
                modifier = Modifier.width(96.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Current Palette",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.height(8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color.LightGray)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            paletteColors?.primary?.forEach {
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(Color(it))
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            paletteColors?.secondary?.forEach {
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(Color(it))
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = paletteName,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun OutfitSlotCard(
    label: String,
    size: SlotSize,
    selectedImageResId: CarouselItem? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(size.width)
            .height(size.height)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedImageResId) {
                is CarouselItem.ImageItem -> {
                    Image(
                        painter = painterResource(id = selectedImageResId.resId),
                        contentDescription = "$label item",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
                is CarouselItem.UrlItem -> {
                    Image(
                        painter = rememberAsyncImagePainter(selectedImageResId.url),
                        contentDescription = "$label item",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
                is CarouselItem.FileItem -> {
                    Image(
                        painter = rememberAsyncImagePainter(selectedImageResId.file),
                        contentDescription = "$label item",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
                else -> {
                    Text(
                        text = "[+]",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun CreatorFloatingActions(
    saveEnabled: Boolean,
    onSaveClick: () -> Unit,
    randomizeEnabled: Boolean,
    onRandomizeClick: () -> Unit,
    onPaletteClick: () -> Unit
) {
    val bottomPad = 22.dp
    val fabSize = 52.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, bottom = bottomPad)
    ) {
        Button(
            onClick = onSaveClick,
            enabled = saveEnabled,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.align(Alignment.BottomStart)
        ) {
            Text("Save")
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier
                    .size(fabSize)
                    .clip(CircleShape)
                    .clickable(
                        enabled = randomizeEnabled,
                        onClick = onRandomizeClick
                    ),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = "Randomize Palette Layout",
                        tint = if (randomizeEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(fabSize)
                    .clip(CircleShape)
                    .clickable(onClick = onPaletteClick),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Palette,
                        contentDescription = "Select Palette"
                    )
                }
            }
        }
    }
}
