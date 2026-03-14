package com.cs346.palette.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

// This class defines the "Address" for each page
sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Login : Screen("login", "Login", Icons.Filled.Person)
    object Signup : Screen("signup", "Signup", Icons.Filled.Person)
    object Wardrobe : Screen("wardrobe", "Wardrobe", Icons.Filled.Home)
    object Outfits : Screen("outfits", "Outfits", Icons.Filled.List)
    object Palettes : Screen("palettes", "Palettes", Icons.Filled.Palette)
    object Profile : Screen("profile", "Profile", Icons.Filled.Person)
    object EditProfile : Screen("edit_profile", "Edit Profile", Icons.Filled.Person)
    object SearchProfiles : Screen("search_profiles", "Search", Icons.Filled.Search)

    object AddItem : Screen("add_item", "Add Item", Icons.Filled.Add)
    object Camera : Screen("camera", "Camera", Icons.Filled.Camera)

    object OutfitCreator : Screen("outfit_creator", "Outfit Creator", Icons.Filled.Add)

    object PaletteCreator : Screen("palette_creator", "Palette Creator", Icons.Filled.Add)

    object PaletteSelector : Screen(
        route = "palette_selector",
        title = "Palette Selector",
        Icons.Filled.Add
    )
}