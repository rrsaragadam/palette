package com.cs346.palette

import android.os.Bundle
import android.os.Parcelable
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cs346.palette.ui.theme.PaletteTheme
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

// All the views
import com.cs346.palette.views.*
import com.cs346.palette.components.*
import com.cs346.palette.data.repositories.MockPaletteRepository
import com.cs346.palette.domain.PaletteRepository
import com.cs346.palette.data.repositories.MockClothingItemRepository
import com.cs346.palette.domain.ClothingItemCategory
// importing camera
import com.cs346.palette.views.WardrobeCameraScreen

// importing create page
import com.cs346.palette.views.WardrobeCreatorScreen
// For full workflow with camera
import android.net.Uri
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.cs346.palette.domain.toCarouselItems

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
//        enableEdgeToEdge()
        setContent {
            PaletteTheme {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp() {
    val navController = rememberNavController()

    class MainActivity : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
//        enableEdgeToEdge()
            setContent {
                PaletteTheme {
                    MainApp()
                }
            }
        }
    }

    @Composable
    fun MainApp() {
        val navController = rememberNavController()
        val palettesRepo = MockPaletteRepository()
        var creatorModalSlot by remember { mutableStateOf<OutfitSlot?>(null) };
        var headSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
        var bodySlotImage by remember { mutableStateOf<CarouselItem?>(null) }
        var lowerSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
        var shoesSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
        // Jar
        val appContext = LocalContext.current.applicationContext
        val clothingItemRepository = remember { MockClothingItemRepository(appContext) }

        // Define the items you want in the bottom bar
        val bottomNavItems = listOf(
            Screen.Wardrobe,
            Screen.Outfits,
            Screen.Palettes
        )

        Scaffold(
            bottomBar = {
                NavigationBar {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination

                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = null) },
                            label = { Text(screen.title) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    // Pop up to the start destination of the graph to
                                    // avoid building up a large stack of destinations
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    // Avoid multiple copies of the same destination
                                    launchSingleTop = true
                                    // Restore state when reselecting a previously selected item
                                    restoreState = true
                                }
                            }
                        )
                    }

                }
            }
        ) { innerPadding ->
            // This is where the actual pages are swapped
            NavHost(
                navController = navController,
                startDestination = Screen.Wardrobe.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                // screen routes are defined in components/screen.kt add more there
                composable(Screen.Wardrobe.route) {
                    // Pass navController if you want buttons inside this page to work
                    Wardrobe(navController, clothingItemRepository)
                }
                composable(Screen.Outfits.route) {
                    Outfits(navController)
                }
                composable(Screen.Palettes.route) {
                    Palettes(navController)
                }
                // This screen is not in the bottom bar, but we can navigate to it via buttons
                // This code defines a route in navcontroller's route table
                // The add item composable
                composable(
                    route = "${Screen.AddItem.route}?tempImagePath={tempImagePath}",
                    arguments = listOf(
                        navArgument("tempImagePath") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    // The original address to the image again
                    val tempImagePath = Uri.decode(
                        backStackEntry.arguments?.getString("tempImagePath").orEmpty()
                    )

                    pictureColourPickerScreen(
                        navController = navController,
                        clothingItemRepository = clothingItemRepository,
                        tempImagePath = tempImagePath
                    )
                }

                composable(Screen.Camera.route) {
                    WardrobeCameraScreen(
                        // TempImagePath now is tempFile.absolutePath
                        onTakePhoto = { tempImagePath ->
                            // Avoid messy URL breaking navController routing
                            val encodedPath = Uri.encode(tempImagePath)
                            navController.navigate("${Screen.AddItem.route}?tempImagePath=$encodedPath")
                        },
                        onOpenGallery = {}
                    )
                }

                composable(Screen.OutfitCreator.route) {
                    WardrobeCreatorScreen(
                        headImageResId = headSlotImage,
                        bodyImageResId = bodySlotImage,
                        lowerImageResId = lowerSlotImage,
                        shoesImageResId = shoesSlotImage,
                        onPickSlot = { slot ->
                            creatorModalSlot = slot
                        },

                        onBack = {navController.navigate(Screen.Outfits.route)},

                        // Opens the palette
                        onOpenPalette = {
                            navController.navigate(Screen.PaletteSelector.route)
                        },

                        onSave = {
                            navController.navigate(Screen.Outfits.route)
                        }
                    )
                }

                composable(Screen.PaletteCreator.route) {
                    PaletteCreatorPage(navController, palettesRepo)
                }

                // For palette
                composable(Screen.PaletteSelector.route) {
                    PaletteSelectorScreen(navController)
                }
            }

            creatorModalSlot?.let { slot ->
                val (title, category) = when (slot) {
                    OutfitSlot.Head -> "Hats" to ClothingItemCategory.HAT.name
                    OutfitSlot.Body -> "Shirts" to ClothingItemCategory.SHIRT.name
                    OutfitSlot.LowerBody -> "Pants" to ClothingItemCategory.PANTS.name
                    OutfitSlot.Shoes -> "Shoes" to ClothingItemCategory.SHOES.name
                }

                val context = LocalContext.current

                val (items, loadMore) = rememberPagedItems(4, { offset, size ->
                    clothingItemRepository
                        .getRange(offset, size, null, true, category)
                        .toCarouselItems(context)
                })

                CreatorModal(
                    title,
                    items,
                    loadMore,
                    { creatorModalSlot = null },
                    { selectedItem ->
                        when (slot) {
                            OutfitSlot.Head -> headSlotImage = selectedItem
                            OutfitSlot.Body -> bodySlotImage = selectedItem
                            OutfitSlot.LowerBody -> lowerSlotImage = selectedItem
                            OutfitSlot.Shoes -> shoesSlotImage = selectedItem
                        }
                        creatorModalSlot = null
                    },
                )
            }

        }
    }
    val palettesRepo = MockPaletteRepository()
    var creatorModalSlot by remember { mutableStateOf<OutfitSlot?>(null) };
    var headSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    var bodySlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    var lowerSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    var shoesSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    // Jar
    val appContext = LocalContext.current.applicationContext
    val clothingItemRepository = remember { MockClothingItemRepository(appContext) }

    // Define the items you want in the bottom bar
    val bottomNavItems = listOf(
        Screen.Wardrobe,
        Screen.Outfits,
        Screen.Palettes
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                bottomNavItems.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = null) },
                        label = { Text(screen.title) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                // Pop up to the start destination of the graph to
                                // avoid building up a large stack of destinations
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                // Avoid multiple copies of the same destination
                                launchSingleTop = true
                                // Restore state when reselecting a previously selected item
                                restoreState = true
                            }
                        }
                    )
                }

            }
        }
    ) { innerPadding ->
        // This is where the actual pages are swapped
        NavHost(
            navController = navController,
            startDestination = Screen.Wardrobe.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // screen routes are defined in components/screen.kt add more there
            composable(Screen.Wardrobe.route) {
                // Pass navController if you want buttons inside this page to work
                Wardrobe(navController, clothingItemRepository)
            }
            composable(Screen.Outfits.route) {
                Outfits(navController)
            }
            composable(Screen.Palettes.route) {
                Palettes(navController)
            }
            // This screen is not in the bottom bar, but we can navigate to it via buttons
            // This code defines a route in navcontroller's route table
            // The add item composable
            composable(
                route = "${Screen.AddItem.route}?tempImagePath={tempImagePath}",
                arguments = listOf(
                    navArgument("tempImagePath") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                // The original address to the image again
                val tempImagePath = Uri.decode(
                    backStackEntry.arguments?.getString("tempImagePath").orEmpty()
                )

                pictureColourPickerScreen(
                    navController = navController,
                    clothingItemRepository = clothingItemRepository,
                    tempImagePath = tempImagePath
                )
            }

            composable(Screen.Camera.route) {
                WardrobeCameraScreen(
                    // TempImagePath now is tempFile.absolutePath
                    onTakePhoto = { tempImagePath ->
                        // Avoid messy URL breaking navController routing
                        val encodedPath = Uri.encode(tempImagePath)
                        navController.navigate("${Screen.AddItem.route}?tempImagePath=$encodedPath")
                    },
                    onOpenGallery = {}
                )
            }

            composable(Screen.OutfitCreator.route) {
                WardrobeCreatorScreen(
                    headImageResId = headSlotImage,
                    bodyImageResId = bodySlotImage,
                    lowerImageResId = lowerSlotImage,
                    shoesImageResId = shoesSlotImage,
                    onPickSlot = { slot ->
                        creatorModalSlot = slot
                    },

                    onBack = {navController.navigate(Screen.Outfits.route)},

                    // Opens the palette
                    onOpenPalette = {
                        navController.navigate(Screen.PaletteSelector.route)
                    },
                    
                    onSave = {
                        navController.navigate(Screen.Outfits.route)
                    }
                )
            }

            composable(Screen.PaletteCreator.route) {
                PaletteCreatorPage(navController, palettesRepo)
            }

            // For palette
            composable(Screen.PaletteSelector.route) {
                PaletteSelectorScreen(navController)
            }
        }

        creatorModalSlot?.let { slot ->
            val (title, category) = when (slot) {
                OutfitSlot.Head -> "Hats" to ClothingItemCategory.HAT.name
                OutfitSlot.Body -> "Shirts" to ClothingItemCategory.SHIRT.name
                OutfitSlot.LowerBody -> "Pants" to ClothingItemCategory.PANTS.name
                OutfitSlot.Shoes -> "Shoes" to ClothingItemCategory.SHOES.name
            }

            val context = LocalContext.current

            val (items, loadMore) = rememberPagedItems(4, { offset, size ->
                clothingItemRepository
                    .getRange(offset, size, null, true, category)
                    .toCarouselItems(context)
            })

            CreatorModal(
                title,
                items,
                loadMore,
                { creatorModalSlot = null },
                { selectedResId ->
                    when (slot) {
                        OutfitSlot.Head -> headSlotImage = selectedResId
                        OutfitSlot.Body -> bodySlotImage = selectedResId
                        OutfitSlot.LowerBody -> lowerSlotImage = selectedResId
                        OutfitSlot.Shoes -> shoesSlotImage = selectedResId
                    }
                    creatorModalSlot = null
                },
            )
        }

    }
}