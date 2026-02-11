package com.cs346.palette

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
import androidx.compose.ui.graphics.luminance
import androidx.navigation.NavHostController
import com.cs346.palette.components.Screen
import androidx.compose.ui.tooling.preview.Preview
import com.cs346.palette.ui.theme.PaletteTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteCreatorPage(navController: NavHostController) {
    // BOX SETUP
    val cardCount = 5 // to set the number of boxes
    val labels = listOf(
        "Primary Colour",
        "Primary Colour",
        "Secondary Colour",
        "Secondary Colour",
        "Secondary Colour") // to set the labels for each box, must match the # of boxes in boxCount

    // so we can recompose the colour of the boxes
    var colourCards by remember { mutableStateOf(List(cardCount) { Color.White }) }

    // COLOUR PICKER SETUP
    val controller = rememberColorPickerController() // holds the colour picker's selected colour
    var showColourPicker by remember { mutableStateOf(false) } // is the picker showing right away? no.
    var activeCard by remember { mutableIntStateOf(-1) } // tracks which box is clicked

    // to help with activating the selected cards' colour picker
    fun openColourPicker(cardNumber: Int) {
        activeCard = cardNumber // which card is selected?
        showColourPicker = true // reveal the modal
        controller.selectByColor(colourCards[cardNumber], fromUser = false)
    }

    Scaffold( // using the standard screen structure provided here
        topBar = { CenterAlignedTopAppBar(
            title = { Text("Palette Creator")}) } // setting the title
    ) { padding ->
        Column( // holds the colour cards and save button
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp) // space between colour cards
            ) {
                // create the colour cards
                labels.forEachIndexed { i, label -> // for each i in label...
                    ColourCard(
                        label = label,
                        color = colourCards[i],
                        onClick = { openColourPicker(i) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(20.dp)) // space between colour cards and the "save" button

            // SAVE BUTTON
            Button(
                onClick = { navController.navigate(Screen.Palettes.route) },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .height(48.dp)
                    .widthIn(min = 180.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                border = ButtonDefaults.outlinedButtonBorder
            ) {
                Text("Save Palette")
            }
        }
    }

    // COLOUR PICKER MODAL
    if (showColourPicker && activeCard in 0 until cardCount) { // if box is selected...
        AlertDialog(
            onDismissRequest = { showColourPicker = false },
            confirmButton = {
                TextButton(
                    onClick = { // applying the colour change
                        val selected = controller.selectedColor.value
                        colourCards = colourCards.toMutableList().also { it[activeCard] = selected }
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
private fun ColourCard( // for storing the colour picker's selected values
    label: String, // primary or secondary?
    color: Color, // what colour fills this box
    onClick: () -> Unit, // passing a lambda... what will happen on a box click?
    modifier: Modifier = Modifier
) {

    // determines text colour based on luminance of colour (whether closer to black or white)
    fun getTextColour(background: Color): Color {
        // text = white if background dark, and text = black if background is light
        return if (background.luminance() < 0.5f) Color.White else Color.Black
    }

    val hex = "#${color.value.toString().takeLast(6).uppercase()}" // for displaying hex value
    val shape = RoundedCornerShape(16.dp)
    val textColor = getTextColour(color)

    Box(
        modifier = modifier
            .background(color, shape)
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
}

/*
@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
fun PaletteCreatorPreview() {WS
    PaletteTheme {
        PaletteCreatorPage()
    }
}
*/