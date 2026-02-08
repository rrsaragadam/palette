// THIS IS CREATORPAGE WITH THE PREDEFINED CLOTHES FOR DEMO


//package com.cs346.palette.page_b
//
//import androidx.compose.foundation.BorderStroke
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.horizontalScroll
//import androidx.compose.foundation.layout.*
//import androidx.compose.foundation.rememberScrollState
//import androidx.compose.foundation.shape.CircleShape
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.foundation.verticalScroll
//import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.outlined.Add
//import androidx.compose.material.icons.outlined.Close
//import androidx.compose.material.icons.outlined.KeyboardArrowDown
//import androidx.compose.material.icons.outlined.Palette
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.runtime.saveable.rememberSaveable
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.tooling.preview.Preview
//import androidx.compose.ui.unit.Dp
//import androidx.compose.ui.unit.dp
//
//enum class OutfitSlot { Head, Body, LowerBody, Shoes }
//
//data class OutfitDraft(
//    val tags: Set<String>,
//    val headItemId: String? = null,
//    val bodyItemId: String? = null,
//    val lowerItemId: String? = null,
//    val shoesItemId: String? = null
//)
//
//data class SlotSize(val width: Dp, val height: Dp)
//
//data class CreatorLayoutSpec(
//    val head: SlotSize,
//    val body: SlotSize,
//    val lower: SlotSize,
//    val shoes: SlotSize
//)
//
//@Composable
//fun WardrobeCreatorScreen(
//    modifier: Modifier = Modifier,
//    allTags: List<String> = listOf("Casual", "Formal", "Work", "Date", "Gym"),
//    onPickSlot: (OutfitSlot) -> Unit = {},
//    onOpenPalette: () -> Unit = {},
//    onSave: (OutfitDraft) -> Unit = {}
//) {
//    var selectedTags by rememberSaveable { mutableStateOf(setOf<String>()) }
//
//    // Proportion control lives here
//    val layoutSpec = CreatorLayoutSpec(
//        head = SlotSize(90.dp, 90.dp),
//        body = SlotSize(210.dp, 210.dp),
//        lower = SlotSize(170.dp, 220.dp),
//        shoes = SlotSize(120.dp, 70.dp)
//    )
//
//    val pageScroll = rememberScrollState()
//
//    Scaffold { innerPadding ->
//        // ✅ Overlay container: content scrolls, floating buttons "levitate"
//        Box(
//            modifier = modifier
//                .fillMaxSize()
//                .padding(innerPadding)
//        ) {
//            // ===== Scrollable content =====
//            Column(
//                modifier = Modifier
//                    .fillMaxSize()
//                    .padding(horizontal = 16.dp)
//                    .verticalScroll(pageScroll)
//                    // ✅ leave space so floating buttons don't cover last content
//                    .padding(bottom = 120.dp)
//            ) {
//                Spacer(Modifier.height(10.dp))
//
//                CreatorHeaderSection(
//                    title = "Creator",
//                    subtitle = "Build an outfit fast — pick items and save."
//                )
//
//                Spacer(Modifier.height(12.dp))
//
//                TagsDropdownSection(
//                    allTags = allTags,
//                    selectedTags = selectedTags,
//                    onAddTag = { tag -> selectedTags = selectedTags + tag },
//                    onRemoveTag = { tag -> selectedTags = selectedTags - tag }
//                )
//
//                Spacer(Modifier.height(16.dp))
//
//                // Slots (compact: no labels below each box, tighter spacing)
//                Column(
//                    modifier = Modifier.fillMaxWidth(),
//                    horizontalAlignment = Alignment.CenterHorizontally,
//                    verticalArrangement = Arrangement.spacedBy(8.dp)
//                ) {
//                    OutfitSlotCard("Head", layoutSpec.head) { onPickSlot(OutfitSlot.Head) }
//                    OutfitSlotCard("Body", layoutSpec.body) { onPickSlot(OutfitSlot.Body) }
//                    OutfitSlotCard("Lower", layoutSpec.lower) { onPickSlot(OutfitSlot.LowerBody) }
//                    OutfitSlotCard("Shoes", layoutSpec.shoes) { onPickSlot(OutfitSlot.Shoes) }
//                }
//
//                Spacer(Modifier.height(16.dp))
//            }
//
//            // ===== Floating buttons (no frame, no bar) =====
//            CreatorFloatingActions(
//                saveEnabled = selectedTags.isNotEmpty(),
//                onSaveClick = { onSave(OutfitDraft(tags = selectedTags)) },
//                onPaletteClick = onOpenPalette
//            )
//        }
//    }
//}
//
//@Composable
//private fun CreatorHeaderSection(title: String, subtitle: String) {
//    Surface(
//        modifier = Modifier.fillMaxWidth(),
//        shape = RoundedCornerShape(16.dp),
//        tonalElevation = 2.dp,
//        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
//    ) {
//        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
//            Text(
//                text = title,
//                style = MaterialTheme.typography.titleLarge,
//                fontWeight = FontWeight.SemiBold
//            )
//            Spacer(Modifier.height(2.dp))
//            Text(
//                text = subtitle,
//                style = MaterialTheme.typography.bodySmall,
//                color = MaterialTheme.colorScheme.onSurfaceVariant
//            )
//        }
//    }
//}
//
//@Composable
//private fun TagsDropdownSection(
//    allTags: List<String>,
//    selectedTags: Set<String>,
//    onAddTag: (String) -> Unit,
//    onRemoveTag: (String) -> Unit
//) {
//    var expanded by remember { mutableStateOf(false) }
//    val availableTags = remember(selectedTags, allTags) { allTags.filter { it !in selectedTags } }
//    val chipScroll = rememberScrollState()
//
//    Surface(
//        modifier = Modifier.fillMaxWidth(),
//        shape = RoundedCornerShape(16.dp),
//        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
//    ) {
//        Column(Modifier.padding(12.dp)) {
//            Text("Tags", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
//            Spacer(Modifier.height(8.dp))
//
//            // Selected tags row (scrollable if long)
//            if (selectedTags.isEmpty()) {
//                Text(
//                    "No tags selected.",
//                    style = MaterialTheme.typography.bodySmall,
//                    color = MaterialTheme.colorScheme.onSurfaceVariant
//                )
//            } else {
//                Row(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .horizontalScroll(chipScroll),
//                    horizontalArrangement = Arrangement.spacedBy(8.dp),
//                    verticalAlignment = Alignment.CenterVertically
//                ) {
//                    selectedTags.forEach { tag ->
//                        InputChip(
//                            selected = true,
//                            onClick = { /* no-op */ },
//                            label = { Text(tag) },
//                            trailingIcon = {
//                                Icon(
//                                    imageVector = Icons.Outlined.Close,
//                                    contentDescription = "Remove tag",
//                                    modifier = Modifier
//                                        .size(18.dp)
//                                        .clickable { onRemoveTag(tag) }
//                                )
//                            }
//                        )
//                    }
//                }
//            }
//
//            Spacer(Modifier.height(10.dp))
//
//            // Custom dropdown “Add tag”
//            Box {
//                OutlinedButton(
//                    onClick = { expanded = true },
//                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
//                ) {
//                    Text("Add tag", style = MaterialTheme.typography.labelLarge)
//                    Spacer(Modifier.width(6.dp))
//                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Open tag menu")
//                }
//
//                DropdownMenu(
//                    expanded = expanded,
//                    onDismissRequest = { expanded = false },
//                    modifier = Modifier.heightIn(max = 240.dp)
//                ) {
//                    if (availableTags.isEmpty()) {
//                        DropdownMenuItem(
//                            text = { Text("No more tags") },
//                            onClick = { expanded = false }
//                        )
//                    } else {
//                        availableTags.forEach { tag ->
//                            DropdownMenuItem(
//                                text = { Text(tag) },
//                                onClick = {
//                                    onAddTag(tag)
//                                    expanded = false
//                                }
//                            )
//                        }
//                    }
//                }
//            }
//
//            Spacer(Modifier.height(8.dp))
//            Text(
//                "Select multiple tags to categorize the outfit.",
//                style = MaterialTheme.typography.bodySmall,
//                color = MaterialTheme.colorScheme.onSurfaceVariant
//            )
//        }
//    }
//}
//
//@Composable
//private fun OutfitSlotCard(
//    label: String,
//    size: SlotSize,
//    onClick: () -> Unit
//) {
//    // Compact: no label text below to save vertical space
//    Surface(
//        modifier = Modifier
//            .width(size.width)
//            .height(size.height)
//            .clickable(onClick = onClick),
//        shape = RoundedCornerShape(10.dp),
//        color = MaterialTheme.colorScheme.surface,
//        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
//    ) {
//        Box(contentAlignment = Alignment.Center) {
//            Icon(Icons.Outlined.Add, contentDescription = "Add $label item")
//        }
//    }
//}
//
//@Composable
//private fun CreatorFloatingActions(
//    saveEnabled: Boolean,
//    onSaveClick: () -> Unit,
//    onPaletteClick: () -> Unit
//) {
//    // ✅ This padding controls how far from screen edges the floating buttons sit.
//    // If you later add a bottom navbar, increase bottom padding here.
//    val bottomPad = 22.dp
//
//    // Save (bottom-left)
//    Box(
//        modifier = Modifier
//            .fillMaxSize()
//            .padding(start = 16.dp, end = 16.dp, bottom = bottomPad)
//    ) {
//        Button(
//            onClick = onSaveClick,
//            enabled = saveEnabled,
//            shape = RoundedCornerShape(12.dp),
//            modifier = Modifier.align(Alignment.BottomStart)
//        ) {
//            Text("Save")
//        }
//
//        // Palette (bottom-right)
//        Surface(
//            modifier = Modifier
//                .size(52.dp)
//                .align(Alignment.BottomEnd)
//                .clip(CircleShape)
//                .clickable(onClick = onPaletteClick),
//            shape = CircleShape,
//            color = MaterialTheme.colorScheme.surface,
//            tonalElevation = 3.dp, // ✅ "levitate" effect
//            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
//        ) {
//            Box(contentAlignment = Alignment.Center) {
//                Icon(Icons.Outlined.Palette, contentDescription = "Select Palette")
//            }
//        }
//    }
//}
//
//@Preview(showBackground = true, widthDp = 380, heightDp = 820)
//@Composable
//private fun WardrobeCreatorPreview() {
//    MaterialTheme {
//        WardrobeCreatorScreen()
//    }
//}
