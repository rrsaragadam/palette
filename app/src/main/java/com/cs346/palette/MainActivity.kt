package com.cs346.palette

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cs346.palette.ui.theme.PaletteTheme

// All the views
import com.cs346.palette.views.CreatorModal
import com.cs346.palette.views.Outfits
import com.cs346.palette.views.Palettes
import com.cs346.palette.views.Wardrobe
// importing camera
import com.cs346.palette.views.WardrobeCameraScreen

// importing create page
import com.cs346.palette.views.WardrobeCreatorScreen


@Composable
fun DevNavBar() {
    var currentScreen by remember { mutableStateOf("Wardrobe") }

    @Composable
    fun navbarButton(name: String) {
        Button(onClick = { currentScreen = name }) {
            Text(name)
        }
    }

    Column {
        // Navbar
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            navbarButton("P")
            navbarButton("O")
            navbarButton("W")
            navbarButton("CM")
        }

        // Display current screen
        when (currentScreen) {
            "W" -> Wardrobe()
            "P" -> Palettes()
            "O" -> Outfits()
            "CM" -> CreatorModal("Hats", listOf(
                R.drawable.hat1,
                R.drawable.hat2,
                R.drawable.hat3,
                R.drawable.hat4,
            ))
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
//        enableEdgeToEdge()
        setContent {
            PaletteTheme {
//                DevNavBar()
//                WardrobeCreatorScreen()
//                WardrobeCameraScreen()
//                Outfits()
//                Palettes()
//                Wardrobe()
            }
        }
    }
}