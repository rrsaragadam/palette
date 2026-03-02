package com.cs346.palette.views

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.skydoves.colorpicker.compose.ImageColorPicker
import com.github.skydoves.colorpicker.compose.PaletteContentScale
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import com.cs346.palette.R
import com.cs346.palette.components.AddPageTemplate
import com.cs346.palette.components.Screen
// Camera workflow
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.cs346.palette.domain.ClothingItemRepository
import java.io.ByteArrayOutputStream

@Composable
fun pictureColourPickerScreen(
    navController: NavController,
    clothingItemRepository: ClothingItemRepository,
    tempImagePath: String = ""
) {
    val controller = rememberColorPickerController()
    var selectedColor by remember { mutableStateOf(Color.White) }
    var selectedCategory by remember { mutableStateOf("Sweater") }

    // Load captured image from temp cache path
    val decodedBitmap = remember(tempImagePath) {
        if (tempImagePath.isBlank()) null else BitmapFactory.decodeFile(tempImagePath)
    }

    // IMPORTANT: imageResource(...) is composable, so don't call it inside remember { }
    val paletteBitmap =
        decodedBitmap?.asImageBitmap() ?: ImageBitmap.imageResource(R.drawable.green_sweater)

    fun saveNewItem() {
        val bitmap = decodedBitmap ?: return

        // 1) Create item first (repo remains simple)
        val itemId = clothingItemRepository.createClothingItem(bitmap)

        // 2) Metadata + base64 are built HERE (not in repository)
        val pngBytes = ByteArrayOutputStream().use { baos ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }
        val base64Png = Base64.encodeToString(pngBytes, Base64.NO_WRAP)

        val normalizedCategory = normalizeCategory(selectedCategory)
        val sampledArgb = selectedColor.toArgb().toLong() and 0xFFFFFFFFL

        clothingItemRepository.setClothingItemMeta(
            id = itemId,
            primaryColor = sampledArgb,
            metadata = mapOf(
                "favourite" to "false",
                "category" to normalizedCategory,      // normalized for app logic
                "uiCategory" to selectedCategory,      // raw dropdown label
                "source" to "camera",
                "sourceScreen" to "pictureColourPickerScreen",
                "mimeType" to "image/png",
                "encoding" to "base64",
                "imageBase64Png" to base64Png,
                "sampledColorHex" to colorToHex(selectedColor),
                "captureTempPath" to tempImagePath
            )
        )
        // Navigate back to Wardrobe
        navController.navigate(Screen.Wardrobe.route)
    }

    AddPageTemplate(
        title = "New Item",
        onBack = { navController.navigate(Screen.Wardrobe.route) },
        onSave = { saveNewItem() },
        onSave = { navController.navigate(Screen.Wardrobe.route) },
        saveText = "Save Selection",
        content = {
            // IMAGE PICKER CARD
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ImageColorPicker(
                        modifier = Modifier.fillMaxSize(),
                        controller = controller,
                        paletteImageBitmap = paletteBitmap,
                        paletteContentScale = PaletteContentScale.FIT,
                        onColorChanged = { selectedColor = it.color }
                    )

                    // "Drag to sample" pill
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
                    CategoryDropdown(selected = selectedCategory, onSelect = { selectedCategory = it })
                }
            }
        }
    )
}


// Hardcoded mapping Jar
private fun normalizeCategory(uiCategory: String): String {
    return when (uiCategory) {
        "Sweater", "T-Shirt", "Jacket" -> "shirt"
        "Pants" -> "pants"
        "Shoes" -> "shoes"
        "Hat" -> "hat"
        else -> "shirt"
    }
}

private fun colorToHex(color: Color): String {
    val argb = color.toArgb()
    return String.format("#%08X", argb)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val categories = listOf("Sweater", "T-Shirt", "Pants", "Jacket", "Shoes", "Hat")

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            trailingIcon = { Icon(Icons.Default.KeyboardArrowDown, null) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.LightGray,
                focusedBorderColor = Color(0xFF4F46E5)
            )
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            categories.forEach {
                DropdownMenuItem(text = { Text(it) }, onClick = { onSelect(it); expanded = false })
            }
        }
    }
}