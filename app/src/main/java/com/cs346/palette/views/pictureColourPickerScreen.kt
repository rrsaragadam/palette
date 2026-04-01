package com.cs346.palette.views

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.ImageColorPicker
import com.github.skydoves.colorpicker.compose.PaletteContentScale
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import androidx.navigation.NavController
import com.cs346.palette.R
import com.cs346.palette.components.AddPageTemplate
import com.cs346.palette.components.Screen
// Camera workflow
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.exifinterface.media.ExifInterface
import com.cs346.palette.domain.ClothingItemRepository
import com.cs346.palette.domain.ClothingItemCategory
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.cs346.palette.domain.ClothingItem
import java.io.File
import java.util.UUID
import android.graphics.Canvas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

// To show current given uuid invalid
private val INVALID_UUID_SENTINEL = UUID(0L, 0L)

private fun outfitSlotToCategory(slotName: String?): String? =
    when (parseOutfitSlotOrNull(slotName)) {
        OutfitSlot.Head -> ClothingItemCategory.HAT.name
        OutfitSlot.Body -> ClothingItemCategory.SHIRT.name
        OutfitSlot.LowerBody -> ClothingItemCategory.PANTS.name
        OutfitSlot.Shoes -> ClothingItemCategory.SHOES.name
        null -> null
    }

@Composable
fun pictureColourPickerScreen(
    navController: NavController,
    clothingItemRepository: ClothingItemRepository?,
    tempImagePath: String = "",
    uuidString: String = "",
    returnTo: String = "wardrobe",
    targetSlot: String = ""
) {
    val context = LocalContext.current
    val controller = rememberColorPickerController()

    // Default UI state for true create mode.
    // For edit mode, these get overwritten from the existing clothing item.
    var selectedColor by remember { mutableStateOf(Color.White) }
    var selectedCategory by remember { mutableStateOf(ClothingItemCategory.SHIRT.name) }

    // If uuidString is non-blank, the user intended to edit an existing item.
    val hasUuidArg = uuidString.isNotBlank()

    // Parse UUID safely.
    // - blank UUID -> create mode, so editingItemId = null
    // - invalid UUID text -> sentinel UUID(0,0), so we can detect broken edit state
    val existingItemId = remember(uuidString) {
        try {
            if (uuidString.isBlank()) null else UUID.fromString(uuidString)
        } catch (e: IllegalArgumentException) {
            INVALID_UUID_SENTINEL
        }
    }

    // Decide if uuid is valid
    // given a uuid and sucessfully parse the uuid
    // such that it is not invalid UUID
    val hasInvalidUuid = hasUuidArg && (existingItemId == INVALID_UUID_SENTINEL)

    // Try to fetch the clothing item
    var existingItem by remember { mutableStateOf<ClothingItem?>(null) }

    LaunchedEffect(existingItemId, hasInvalidUuid) {
        existingItem =
            if (hasInvalidUuid || existingItemId == null) {
                null
            } else {
                clothingItemRepository?.getClothingItem(existingItemId)
            }
    }

    // Explicit screen states:
    // - isEditIntent: route says this should be edit flow
    // - hasBrokenEditState: user intended edit flow, but UUID/item is invalid or missing
    val isEditIntent = hasUuidArg
    val hasBrokenEditState = isEditIntent && (hasInvalidUuid || existingItem == null)

    val forcedCategoryForOutfitSlot = remember(returnTo, targetSlot, isEditIntent) {
        if (!isEditIntent && returnTo == "outfit_creator") {
            outfitSlotToCategory(targetSlot)
        } else {
            null
        }
    }

    // When taking photo, load captured image to bitmap from temp cache path
    val decodedBitmap = remember(tempImagePath) {
        loadCapturedBitmap(tempImagePath)
    }

    // When editing, load the already-stored clothing item image from imageURL
    val scope = rememberCoroutineScope()
    var existingBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(existingItem?.id) {
        scope.launch {
            existingBitmap = existingItem?.let { item ->
                loadBitmapFromClothingItem(item, context)
                    ?.let { normalizeBitmapForPicker(it) }
            }
        }
    }

    // Loads palette bitmap depending on if its creating or editing a item
    val paletteBitmap = (decodedBitmap ?: existingBitmap)?.asImageBitmap()

    // If in edit mode, load the existing item's metadata
    LaunchedEffect(existingItem?.id) {
        val item = existingItem ?: return@LaunchedEffect

        // Category can still safely fall back to SHIRT if metadata is missing.
        selectedCategory =
            item.metadata["category"] ?: ClothingItemCategory.SHIRT.name

        // For edit mode, only apply the real stored color if it exists.
        item.primaryColor?.let { colorLong ->
            selectedColor = Color(colorLong.toInt())
        }
    }

    LaunchedEffect(forcedCategoryForOutfitSlot) {
        if (forcedCategoryForOutfitSlot != null) {
            selectedCategory = forcedCategoryForOutfitSlot
        }
    }

    // Saving for both create and edit action
    suspend fun saveNewItem() {
        val repo = clothingItemRepository ?: return
        val sampledArgb = selectedColor.toArgb().toLong() and 0xFFFFFFFFL
        val effectiveCategory = forcedCategoryForOutfitSlot ?: selectedCategory
        var createdItemId: UUID? = null

        if (isEditIntent) {
            val item = existingItem ?: return

            repo.setClothingItemMeta(
                id = item.id,
                primaryColor = sampledArgb,
                metadata = item.metadata.toMutableMap().apply {
                    this["favourite"] = this["favourite"] ?: "false"
                    this["category"] = effectiveCategory
                    this["sampledColorHex"] = colorToHex(selectedColor)

                    if (tempImagePath.isNotBlank()) {
                        this["captureTempPath"] = tempImagePath
                    }
                }
            )
        } else {
            val bitmap = decodedBitmap ?: return

            val itemId = repo.createClothingItem(bitmap)
            createdItemId = itemId

            repo.setClothingItemMeta(
                id = itemId,
                primaryColor = sampledArgb,
                metadata = mapOf(
                    "favourite" to "false",
                    "category" to effectiveCategory,
                    "sampledColorHex" to colorToHex(selectedColor),
                    "captureTempPath" to tempImagePath
                )
            )
        }

        if (!isEditIntent && createdItemId != null && returnTo == "outfit_creator" && targetSlot.isNotBlank()) {
            navController.previousBackStackEntry
                ?.savedStateHandle
                ?.set("created_clothing_item_uuid", createdItemId.toString())

            navController.previousBackStackEntry
                ?.savedStateHandle
                ?.set("created_clothing_item_slot", targetSlot)

            navController.popBackStack()
        } else {
            navController.navigate(Screen.Wardrobe.route)
        }
    }

    AddPageTemplate(
        title = if (isEditIntent) "Edit Item" else "New Item",
        onBack = { navController.popBackStack() },
        onSave = {
            CoroutineScope(Dispatchers.Main).launch {
                saveNewItem()
            }
        },
        saveText = if (isEditIntent) "Save Changes" else "Save Selection",
        content = {
            // IMAGE PICKER CARD
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        // uuid was bad or item could not be found
                        hasBrokenEditState -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Could not load this clothing item",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Gray
                                )
                            }
                        }

                        // paletteBitmap exists, so render the picker normally
                        paletteBitmap != null -> {
                            ImageColorPicker(
                                modifier = Modifier.fillMaxSize(),
                                controller = controller,
                                paletteImageBitmap = paletteBitmap,
                                paletteContentScale = PaletteContentScale.FIT,
                                onColorChanged = { selectedColor = it.color }
                            )

                            Surface(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 24.dp)
                            ) {
                                Text(
                                    "Drag to sample color",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // image decode failed
                        else -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Image could not be loaded",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }

            // CONTROLS
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Color Preview
                Column(modifier = Modifier.weight(1f)) {
                    Text("COLOR", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Box(
                        modifier = Modifier
                            .height(56.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(selectedColor)
                        )
                    }
                    Text(
                        "#${selectedColor.value.toString().takeLast(6).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Category Dropdown
                Column(modifier = Modifier.weight(2f)) {
                    Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = Color.Gray)

                    CategoryDropdown(
                        selected = forcedCategoryForOutfitSlot ?: selectedCategory,
                        enabled = forcedCategoryForOutfitSlot == null,
                        onSelect = { selectedCategory = it }
                    )

                    if (forcedCategoryForOutfitSlot != null) {
                        Text(
                            text = "Category is locked to this outfit slot.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    )
}

private fun colorToHex(color: Color): String {
    val argb = color.toArgb()
    return String.format("#%08X", argb)
}

suspend fun loadBitmapFromUrl(url: String): Bitmap? {
    return withContext(Dispatchers.IO) {
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.doInput = true
            connection.connect()

            val input = connection.inputStream
            BitmapFactory.decodeStream(input)
        } catch (e: Exception) {
            null
        }
    }
}

private suspend fun loadBitmapFromClothingItem(
    item: ClothingItem,
    context: Context
): Bitmap? {
    val raw = item.imageURL
    if (raw.isBlank()) return null

    if (raw.startsWith("http://") || raw.startsWith("https://")) {
        return loadBitmapFromUrl(raw)
    }

    // Repo stored an absolute file path from camera capture
    val absoluteFile = File(raw)
    if (absoluteFile.isAbsolute && absoluteFile.exists()) {
        return BitmapFactory.decodeFile(absoluteFile.absolutePath)
    }

    // Repo stored a drawable file name like "shirt1.png"
    val drawableName = raw.substringBeforeLast(".")
    val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
    if (resId != 0) {
        return BitmapFactory.decodeResource(context.resources, resId)
    }

    // Repo stored a cache-relative file name
    val cacheFile = File(context.cacheDir, raw)
    if (cacheFile.exists()) {
        return BitmapFactory.decodeFile(cacheFile.absolutePath)
    }

    // If all decode paths fail
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDropdown(
    selected: String,
    enabled: Boolean = true,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val categories = ClothingItemCategory.entries
        .filter { it != ClothingItemCategory.NULL }
        .map { it.name }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            if (enabled) {
                expanded = !expanded
            }
        }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            trailingIcon = { Icon(Icons.Default.KeyboardArrowDown, null) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.LightGray,
                focusedBorderColor = Color(0xFF4F46E5)
            )
        )

        if (enabled) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                categories.forEach {
                    DropdownMenuItem(
                        text = { Text(it) },
                        onClick = {
                            onSelect(it)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
// Normalize loaded bitmap before passing to imagecolorpicker
private fun normalizeBitmapForPicker(source: Bitmap, maxSize: Int = 1024): Bitmap {
    val srcW = source.width.coerceAtLeast(1)
    val srcH = source.height.coerceAtLeast(1)

    val largest = maxOf(srcW, srcH)
    val scale = if (largest > maxSize) {
        maxSize.toFloat() / largest.toFloat()
    } else {
        1f
    }

    val outW = (srcW * scale).toInt().coerceAtLeast(1)
    val outH = (srcH * scale).toInt().coerceAtLeast(1)

    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(source, outW, outH, true)
    } else {
        source
    }

    val cleanBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(cleanBitmap)
    canvas.drawBitmap(scaled, 0f, 0f, null)

    return cleanBitmap
}

// Given a image path, load the bitmap sitting at that path
private fun loadCapturedBitmap(tempImagePath: String): Bitmap? {
    if (tempImagePath.isBlank()) return null

    val bitmap = BitmapFactory.decodeFile(tempImagePath) ?: return null

    val exif = ExifInterface(tempImagePath)
    val orientation = exif.getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL
    )

    val matrix = Matrix()

    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
    }

    val rotated = Bitmap.createBitmap(
        bitmap,
        0,
        0,
        bitmap.width,
        bitmap.height,
        matrix,
        true
    )

    return normalizeBitmapForPicker(rotated)
}
