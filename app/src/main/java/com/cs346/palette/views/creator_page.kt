package com.cs346.palette.views

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cs346.palette.R
import com.cs346.palette.components.AddPageTemplate
import com.cs346.palette.components.Screen
import kotlinx.coroutines.flow.StateFlow
import coil.compose.rememberAsyncImagePainter
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.CarouselItemView
import java.util.UUID
import com.cs346.palette.domain.PaletteRepository
import androidx.compose.ui.text.style.TextAlign
import com.cs346.palette.domain.PaletteColors
import androidx.navigation.compose.currentBackStackEntryAsState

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

@Composable
// main controller for each comp
fun WardrobeCreatorScreen(
    palettesRepo: PaletteRepository,
    navController: NavHostController,
    modifier: Modifier = Modifier,
    allTags: List<String>,
    initialTags: List<String> = emptyList(),
    onPickSlot: (OutfitSlot) -> Unit = {},
    onOpenPalette: () -> Unit = {}, // xxx This is the palette function currently does nothing
    onBack: () -> Unit,
    onSave: (OutfitDraft) -> Unit = {},
    headImage: CarouselItem? = null,
    bodyImage: CarouselItem? = null,
    lowerImage: CarouselItem? = null,
    shoesImage: CarouselItem? = null,
) {
    var selectedTags by rememberSaveable(initialTags) { mutableStateOf(initialTags.toSet()) }
    // Handle back button
    val handleBack = {
        selectedTags = emptySet()
        onBack()
    }

    val handleSave = {
        val draft = OutfitDraft(tags = selectedTags.toList())
        selectedTags = emptySet()
        onSave(draft)
    }

    val canSave =
        selectedTags.isNotEmpty() &&
                headImage != null &&
                bodyImage != null &&
                lowerImage != null &&
                shoesImage != null


    // Proportion control lives here
    val layoutSpec = CreatorLayoutSpec(
        head = SlotSize(150.dp, 120.dp),
        body = SlotSize(210.dp, 210.dp),
        lower = SlotSize(170.dp, 220.dp),
        shoes = SlotSize(120.dp, 70.dp)
    )

    val pageScroll = rememberScrollState()

    // To get the selected palette from PaletteSelector Screen...
    val backStackEntry by navController.currentBackStackEntryAsState()
    val handle = backStackEntry?.savedStateHandle

    val selectedUuidFlow =
        handle?.getStateFlow<UUID?>("selected_palette_uuid", null)

    val selectedUuid by selectedUuidFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf<UUID?>(null) }

    var selectedPaletteColors by remember { mutableStateOf<PaletteColors?>(null) }
    var selectedPaletteName by remember { mutableStateOf("Palette Not Selected") }

    LaunchedEffect(selectedUuid) {
        if (selectedUuid == null) {
            selectedPaletteColors = null
            selectedPaletteName = "Palette Not Selected"
        } else {
            val palette = palettesRepo.getPalette(selectedUuid!!)
            selectedPaletteColors = palettesRepo.getColors(selectedUuid!!)
            selectedPaletteName = palette?.metadata?.get("name") ?: "Palette Not Selected"
        }
    }

    AddPageTemplate(
        title = "Outfit Creator",
        onBack = handleBack,
        onSave = handleSave,
        saveText = "Save",
        content = {
            // Overlay container: content scrolls, floating buttons "levitate"
            Box(
                modifier = modifier
                    .fillMaxSize()
            ) {
                // ===== Scrollable content =====
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(pageScroll)
                        // leave space so floating buttons don't cover last content
                        .padding(bottom = 120.dp)
                )	trigger@{

                    TagsDropdownSection(
                        paletteColors = selectedPaletteColors,
                        paletteName = selectedPaletteName,
                        allTags = allTags,
                        selectedTags = selectedTags,
                        onAddTag = { tag -> selectedTags = selectedTags + tag },
                        onRemoveTag = { tag -> selectedTags = selectedTags - tag }
                    )

                    Spacer(Modifier.height(16.dp))

                    // Slots (compact: no labels below each box, tighter spacing)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutfitSlotCard("Head", layoutSpec.head, headImage) { onPickSlot(OutfitSlot.Head) }
                        OutfitSlotCard("Body", layoutSpec.body, bodyImage) { onPickSlot(OutfitSlot.Body) }
                        OutfitSlotCard("Lower", layoutSpec.lower, lowerImage) { onPickSlot(OutfitSlot.LowerBody) }
                        OutfitSlotCard("Shoes", layoutSpec.shoes, shoesImage) { onPickSlot(OutfitSlot.Shoes) }
                    }

                    Spacer(Modifier.height(16.dp))
                }

                val handleBack = {
                    selectedTags = emptySet()
                    onBack()
                }

                val handleSave = {
                    val draft = OutfitDraft(tags = selectedTags.toList())
                    selectedTags = emptySet()
                    onSave(draft)
                }

                // Floating buttons
                CreatorFloatingActions(
                    saveEnabled = canSave,
                    onSaveClick = handleSave,
                    onPaletteClick = onOpenPalette
                )
            }
        }
    )
}

@Composable
// dropdown menu ui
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
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text("Tags", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))

                // Selected tags row (scrollable if long)
                if (selectedTags.isEmpty()) {
                    Text(
                        "No tags selected.",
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
                                onClick = { /* no-op */ },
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

                // Custom dropdown “Add tag”
                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("Add tag", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.background)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Open tag menu", tint = MaterialTheme.colorScheme.background)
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

            // Palette section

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
// each of the [+] slot for clothes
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

            // Label pill inside the box (bottom-left)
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
// the floating save button and the palette button
private fun CreatorFloatingActions(
    saveEnabled: Boolean,
    onSaveClick: () -> Unit,
    onPaletteClick: () -> Unit
) {
    val bottomPad = 22.dp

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

        // palette button
        Surface(
            modifier = Modifier
                .size(52.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .clickable(onClick = onPaletteClick),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Palette, contentDescription = "Select Palette")
            }
        }
    }
}

/*
@Preview(showBackground = true, widthDp = 380, heightDp = 820)
@Composable
private fun WardrobeCreatorPreview() {
    MaterialTheme {
        WardrobeCreatorScreen()
    }
}
*/