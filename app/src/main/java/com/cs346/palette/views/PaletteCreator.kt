package com.cs346.palette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.*
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.navigation.NavHostController
import com.cs346.palette.components.Screen
import com.cs346.palette.components.AddPageTemplate
import com.cs346.palette.domain.PaletteColors
import com.cs346.palette.domain.PaletteRepository
import java.util.UUID
import kotlinx.coroutines.launch

private fun buildPrefilledColourCards(
    prefillColors: List<Long>,
    cardCount: Int
): List<Color?> {
    val seededCards = MutableList<Color?>(cardCount) { null }

    prefillColors
        .take(cardCount)
        .forEachIndexed { index, colorValue ->
            seededCards[index] = Color(colorValue)
        }

    return seededCards
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteCreatorPage(
    navController: NavHostController,
    palettesRepo: PaletteRepository,
    uuid: String?
) {

    val scope = rememberCoroutineScope()

    val editingPalette = !uuid.isNullOrBlank()
    val paletteUUID = remember(uuid) {
        if (!uuid.isNullOrBlank()) {
            try {
                UUID.fromString(uuid)
            } catch (_: IllegalArgumentException) {
                null
            }
        } else {
            null
        }
    }

    val prefillColors = remember {
        navController.previousBackStackEntry
            ?.savedStateHandle
            ?.get<LongArray>("palette_creator_prefill_colors")
            ?.toList()
            ?.distinct()
            .orEmpty()
    }

    LaunchedEffect(Unit) {
        navController.previousBackStackEntry
            ?.savedStateHandle
            ?.remove<LongArray>("palette_creator_prefill_colors")
    }

    var paletteName by remember { mutableStateOf("") }
    var paletteFavorite by remember { mutableStateOf("false") }

    val cardCount = 5
    val labels = listOf(
        "Primary Colour",
        "Primary Colour",
        "Secondary Colour",
        "Secondary Colour",
        "Secondary Colour"
    )

    var colourCards = remember {
        List(cardCount) { null as Color? }.toMutableStateList()
    }

    LaunchedEffect(uuid, prefillColors) {
        if (editingPalette && paletteUUID != null) {
            val palette = palettesRepo.getPalette(paletteUUID)
            val colors = palettesRepo.getColors(paletteUUID)

            paletteName = palette?.metadata?.get("name") ?: ""
            paletteFavorite = palette?.metadata?.get("favorite") ?: "false"

            colourCards.clear()
            colourCards.addAll(
                listOf<Color?>(
                    colors?.primary?.getOrNull(0)?.toInt()?.let { Color(it) },
                    colors?.primary?.getOrNull(1)?.toInt()?.let { Color(it) },
                    colors?.secondary?.getOrNull(0)?.toInt()?.let { Color(it) },
                    colors?.secondary?.getOrNull(1)?.toInt()?.let { Color(it) },
                    colors?.secondary?.getOrNull(2)?.toInt()?.let { Color(it) }
                )
            )
        } else {
            paletteName = ""
            paletteFavorite = "false"

            colourCards.clear()
            colourCards.addAll(
                buildPrefilledColourCards(
                    prefillColors = prefillColors,
                    cardCount = cardCount
                )
            )
        }
    }

    // COLOUR PICKER SETUP
    val controller = rememberColorPickerController() // holds the colour picker's selected colour
    var showColourPicker by remember { mutableStateOf(false) } // is the picker showing right away? no.
    var activeCard by remember { mutableIntStateOf(-1) } // tracks which card is clicked

    // to help with activating the selected cards' colour picker
    fun openColourPicker(cardNumber: Int) {
        activeCard = cardNumber // which card is selected?
        showColourPicker = true // reveal the modal
        colourCards[cardNumber]?.let {
            controller.selectByColor(it, fromUser = false)
        }
    }

    var attemptedSave by remember { mutableStateOf(false) } // checks for save (only displays error message on attempt)
    val isNameValid = paletteName.trim().isNotEmpty() // check if name has ANY letters

    AddPageTemplate(
        title = "Palette Creator",
        onBack = { navController.popBackStack() },
        onSave = {

            attemptedSave = true // user must attempt save at least once to see error message
            if (!isNameValid) return@AddPageTemplate // stay on add page if name not valid

            val paletteColors = PaletteColors(
                primary = listOfNotNull(
                    colourCards[0]?.toArgb()?.toLong(),
                    colourCards[1]?.toArgb()?.toLong()
                ),
                secondary = listOfNotNull(
                    colourCards[2]?.toArgb()?.toLong(),
                    colourCards[3]?.toArgb()?.toLong(),
                    colourCards[4]?.toArgb()?.toLong()
                )
            )

            scope.launch {
                if (editingPalette && paletteUUID != null) {
                    palettesRepo.setColors(paletteUUID, paletteColors)
                    palettesRepo.setPaletteMeta(
                        paletteUUID,
                        mapOf(
                            "name" to paletteName,
                            "favorite" to paletteFavorite,
                            "owner" to "User"
                        )
                    )

                    navController.navigate(Screen.Palettes.route)
                } else {
                    val newPaletteUUID = palettesRepo.createPalette(paletteColors)
                    palettesRepo.setPaletteMeta(
                        newPaletteUUID,
                        mapOf(
                            "name" to paletteName,
                            "favorite" to "false",
                            "owner" to "User"
                        )
                    )

                    val shouldReturnToOutfitCreator = navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.get<Boolean>("return_to_outfit_creator_after_palette_create") == true

                    if (shouldReturnToOutfitCreator) {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("created_palette_uuid", newPaletteUUID.toString())

                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.Palettes.route)
                    }
                }
            }

                 },
        saveText = "Save Palette",
        content = {

            // setting the name...
            OutlinedTextField(
                value = paletteName,
                onValueChange = { paletteName = it },
                label = { Text("Palette Name") },
                placeholder = { Text("e.g. Warm Neutrals") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                supportingText = { // if name field left blank, display this...
                    if (attemptedSave && !isNameValid) {
                        Text(
                            text = "Name is required.",
                            color = Color.Red
                        )
                    }
                }
            )

            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp) // space between colour cards
            ) {
                // create the colour cards
                labels.forEachIndexed { i, label -> // for each i in label...
                    ColourCard(
                        label = label,
                        color = colourCards[i],
                        onClick = { openColourPicker(i) },
                        onClear = { colourCards[i] = null },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    )

    // COLOUR PICKER MODAL
    if (showColourPicker && activeCard in 0 until cardCount) { // if box is selected...
        AlertDialog(
            onDismissRequest = { showColourPicker = false },
            confirmButton = {
                TextButton(
                    onClick = { // applying the colour change
                        val selected = controller.selectedColor.value
                        colourCards = colourCards.also { it[activeCard] = selected }
                        showColourPicker = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = { // exit with no saved changes
                TextButton(
                    onClick = {
                        showColourPicker = false
                    }
                ) { Text("Cancel") }
            },
            title = { Text("Pick a color") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box( // box to preview colour from colour picker
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(controller.selectedColor.value, RoundedCornerShape(10.dp))
                            .border(1.dp, Color.Black.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                    )

                    // HUE/SATURATION/VALUE Picker
                    HsvColorPicker(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        controller = controller
                    )

                    // BRIGHTNESS SLIDER
                    BrightnessSlider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp),
                        controller = controller
                    )

                    // OPACITY SLIDER
                    AlphaSlider( // select opacity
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
fun ColourCard( // for storing the colour picker's selected values
    label: String, // primary or secondary?
    color: Color?, // what colour fills this box
    onClick: () -> Unit, // passing a lambda... what will happen on a box click?
    onClear: () -> Unit, // what happens if we clear a colour?
    modifier: Modifier = Modifier
) {

    // determines text colour based on luminance of colour (whether closer to black or white)
    fun getTextColour(background: Color): Color {
        // text = white if background dark, and text = black if background is light
        return if (background.luminance() < 0.5f) Color.White else Color.Black
    }

    val displayColor = color ?: Color.White
    val hex = "#${color?.value.toString().takeLast(6).uppercase()}" // for displaying hex value
    val shape = RoundedCornerShape(16.dp)
    val textColor = getTextColour(displayColor)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = modifier
                .background(displayColor, shape)
                .border(1.5.dp, Color.Black.copy(alpha = 0.15f), shape)
                .clickable { onClick() } // insert the ability to transition to the modal
                .padding(12.dp)
        ) {
            Text( // primary + secondary colour label
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = textColor, // changes with luminance
                modifier = Modifier.align(Alignment.TopStart)
            )

            Text( // hex code label
                text = hex,
                style = MaterialTheme.typography.labelLarge,
                color = textColor, // changes with luminance
                textAlign = TextAlign.End,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }

        if (color != null) { // if populated, add a button to reset colour
            IconButton(
                onClick = { onClear() },
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear color"
                )
            }
        }
    }
}
