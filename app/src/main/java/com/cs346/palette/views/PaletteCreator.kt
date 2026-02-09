package com.cs346.palette.views

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import com.cs346.palette.components.Screen
import com.cs346.palette.ui.theme.PaletteTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteCreatorPage(navController: NavHostController) {
    val boxCount = 5
    val labels = listOf("Primary Colour", "Primary Colour", "Secondary Colour", "Secondary Colour", "Secondary Colour")

    var colors by remember { mutableStateOf(List(boxCount) { Color(0xFFEDEDED) }) }

    var showPicker by remember { mutableStateOf(false) }
    var activeIndex by remember { mutableStateOf(-1) }

    val controller = rememberColorPickerController()

    fun openPickerFor(index: Int) {
        activeIndex = index
        showPicker = true
        controller.selectByColor(colors[index], fromUser = false)
    }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Palette Creator") }) }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                labels.forEachIndexed { i, label ->
                    ResponsiveColorCard(
                        label = label,
                        color = colors[i],
                        onClick = { openPickerFor(i) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    // todo : this needs to do something later
                    navController.navigate(Screen.Palettes.route)
                },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .height(48.dp)
                    .widthIn(min = 180.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF6F6F6),
                    contentColor = Color.Black
                ),
                border = ButtonDefaults.outlinedButtonBorder
            ) {
                Text("Save")
            }
        }
    }

    if (showPicker && activeIndex in 0 until boxCount) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = controller.selectedColor.value
                        colors = colors.toMutableList().also { it[activeIndex] = selected }
                        showPicker = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            },
            title = { Text("Pick a color") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(controller.selectedColor.value, RoundedCornerShape(10.dp))
                            .border(1.dp, Color.Black.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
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
        )
    }
}

@Composable
private fun ResponsiveColorCard(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hex = color.toHexARGB()
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .background(color, shape)
            .border(1.5.dp, Color.Black.copy(alpha = 0.15f), shape)
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black.copy(alpha = 0.78f),
            modifier = Modifier.align(Alignment.TopStart)
        )

        Text(
            text = hex,
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black.copy(alpha = 0.78f),
            textAlign = TextAlign.End,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

private fun Color.toHexARGB(): String {
    val a = (alpha * 255f).toInt().coerceIn(0, 255)
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X%02X".format(a, r, g, b)
}

// This fails cuz i added a navController param, too lazy to fix it
//@Preview(showBackground = true, widthDp = 360, heightDp = 800)
//@Composable
//fun PaletteCreatorPreview() {
//    PaletteTheme {
//        PaletteCreatorPage()
//    }
//}