package com.cs346.palette

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.cs346.palette.ui.theme.PaletteTheme
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

// All the views
import com.cs346.palette.views.*
import com.cs346.palette.components.*
import com.cs346.palette.data.repositories.MockPaletteRepository
import com.cs346.palette.data.repositories.MockClothingItemRepository
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.toCarouselItem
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
import com.cs346.palette.data.repositories.MockOutfitRepository
import java.util.UUID
import androidx.compose.runtime.LaunchedEffect


// Startapp
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    val selectedPalette by remember{ mutableStateOf<Int?>(0)}
    // A selected item in creator_page
    var creatorModalSlot by remember { mutableStateOf<OutfitSlot?>(null) }
    var headSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    var bodySlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    var lowerSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    var shoesSlotImage by remember { mutableStateOf<CarouselItem?>(null) }
    // UUID of selected item creator_page
    var headSlotItemId by remember { mutableStateOf<UUID?>(null) }
    var bodySlotItemId by remember { mutableStateOf<UUID?>(null) }
    var lowerSlotItemId by remember { mutableStateOf<UUID?>(null) }
    var shoesSlotItemId by remember { mutableStateOf<UUID?>(null) }
    // changexx
    var editingOutfitId by remember { mutableStateOf<UUID?>(null) }
    // current selected tag
    var creatorInitialTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    // all available tags in outfit creation
    val creatorAvailableTags = listOf("Casual", "Formal", "Work", "Date", "Gym")

    // Reset creator_page selections when exist
    // Also reseting the selected item UUID
    val resetCreatorSelections = {
        creatorModalSlot = null
        headSlotImage = null
        bodySlotImage = null
        lowerSlotImage = null
        shoesSlotImage = null
        headSlotItemId = null
        bodySlotItemId = null
        lowerSlotItemId = null
        shoesSlotItemId = null
        editingOutfitId = null
        creatorInitialTags = emptySet()
    }

    val appContext = LocalContext.current.applicationContext

    // Define the items you want in the bottom bar
    val bottomNavItems = listOf(
        Screen.Wardrobe,
        Screen.Outfits,
        Screen.Palettes
    )

    val clothingRepo = MockClothingItemRepository(appContext);
    val outfitRepo = MockOutfitRepository(clothingRepo, palettesRepo);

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
                Wardrobe(navController, clothingRepo)
            }
            composable(Screen.Outfits.route) {
                Outfits(navController, outfitRepo, clothingRepo)
            }
            composable(Screen.Palettes.route) {
                Palettes(navController, palettesRepo)
            }
            composable(
                route = "${Screen.AddItem.route}?tempImagePath={tempImagePath}?uuid={uuid}",
                arguments = listOf(
                    navArgument("tempImagePath") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    },
                    navArgument("uuid") {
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
                val uuid = Uri.decode(
                    backStackEntry.arguments?.getString("uuid").orEmpty()
                )

                // todo : someone implement taking in the uuid here
                pictureColourPickerScreen(
                    navController = navController,
                    clothingItemRepository = clothingRepo,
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

            // changexx
            composable(
                route = "${Screen.OutfitCreator.route}?uuid={uuid}",
                arguments = listOf(
                    navArgument("uuid") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val uuidString = backStackEntry.arguments?.getString("uuid").orEmpty()

                LaunchedEffect(uuidString) {
                    if (uuidString.isBlank()) {
                        resetCreatorSelections()
                    } else {
                        val outfitId = try {
                            UUID.fromString(uuidString)
                        } catch (e: IllegalArgumentException) {
                            null
                        }

                        // changexx
                        if (outfitId == null) {
                            resetCreatorSelections()
                        } else {
                            val outfit = outfitRepo.getOutfit(outfitId)

                            if (outfit == null) {
                                resetCreatorSelections()
                            } else {
                                editingOutfitId = outfit.id

                                creatorInitialTags =
                                    outfit.metadata["tags"]
                                        ?.split(",")
                                        ?.map { it.trim() }
                                        ?.filter { it.isNotBlank() }
                                        ?.toSet()
                                        ?: emptySet()

                                val ids = outfit.clothingItemIds
                                if (ids.size >= 4) {
                                    val headItem = clothingRepo.getClothingItem(ids[0])
                                    val bodyItem = clothingRepo.getClothingItem(ids[1])
                                    val lowerItem = clothingRepo.getClothingItem(ids[2])
                                    val shoesItem = clothingRepo.getClothingItem(ids[3])

                                    headSlotItemId = headItem?.id
                                    bodySlotItemId = bodyItem?.id
                                    lowerSlotItemId = lowerItem?.id
                                    shoesSlotItemId = shoesItem?.id

                                    headSlotImage = headItem?.toCarouselItem(appContext)
                                    bodySlotImage = bodyItem?.toCarouselItem(appContext)
                                    lowerSlotImage = lowerItem?.toCarouselItem(appContext)
                                    shoesSlotImage = shoesItem?.toCarouselItem(appContext)
                                }
                            }
                        }
                    }
                }

                WardrobeCreatorScreen(
                    navController = navController,
                    allTags = creatorAvailableTags,
                    initialTags = creatorInitialTags,
                    headImageResId = headSlotImage,
                    bodyImageResId = bodySlotImage,
                    lowerImageResId = lowerSlotImage,
                    shoesImageResId = shoesSlotImage,
                    onPickSlot = { slot ->
                        creatorModalSlot = slot
                    },

                    onBack = {
                        resetCreatorSelections()
                        navController.navigate(Screen.Outfits.route)
                    },

                    onOpenPalette = {
                        navController.navigate(Screen.PaletteSelector.route)
                    },

                    onSave = { draft ->
                        val headId = headSlotItemId
                        val bodyId = bodySlotItemId
                        val lowerId = lowerSlotItemId
                        val shoesId = shoesSlotItemId
                        val defaultPaletteId = palettesRepo.getRange(0, 1, null, null).firstOrNull()?.uuid

                        if (
                            headId != null &&
                            bodyId != null &&
                            lowerId != null &&
                            shoesId != null &&
                            defaultPaletteId != null
                        ) {
                            val clothingIds = listOf(headId, bodyId, lowerId, shoesId)

                            val savedOutfitId =
                                if (editingOutfitId == null) {
                                    outfitRepo.createOutfit(
                                        clothingItems = clothingIds,
                                        paletteId = defaultPaletteId
                                    )
                                } else {
                                    outfitRepo.updateOutfit(
                                        id = editingOutfitId!!,
                                        clothingItems = clothingIds,
                                        paletteId = defaultPaletteId
                                    )
                                    editingOutfitId!!
                                }

                            if (draft.tags.isNotEmpty()) {
                                outfitRepo.setOutfitMeta(
                                    savedOutfitId,
                                    mapOf("tags" to draft.tags.joinToString(","))
                                )
                            }

                            resetCreatorSelections()
                            navController.navigate(Screen.Outfits.route)
                        }
                    }
                )
            }


            composable(
                route = "${Screen.PaletteCreator.route}?uuid={uuid}",
                arguments = listOf(
                    navArgument("uuid") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    }
                )
            ) {
                val uuid = it.arguments?.getString("uuid")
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

            // Load clothing item from clothingRepo
            // Item now is a List of clothingItem
            val (items, loadMore) = rememberPagedItems(4) { offset, size ->
                clothingRepo.getRange(offset, size, null, true, category)
            }

            // CreatorModal now return ClothingItem
            // image and UUID is returned to actually create an outfit item
            CreatorModal(
                title,
                items.value,
                loadMore,
                { creatorModalSlot = null },
                { selectedItem ->
                    val selectedPreview = selectedItem.toCarouselItem(appContext)

                    when (slot) {
                        OutfitSlot.Head -> {
                            headSlotImage = selectedPreview
                            headSlotItemId = selectedItem.id
                        }
                        OutfitSlot.Body -> {
                            bodySlotImage = selectedPreview
                            bodySlotItemId = selectedItem.id
                        }
                        OutfitSlot.LowerBody -> {
                            lowerSlotImage = selectedPreview
                            lowerSlotItemId = selectedItem.id
                        }
                        OutfitSlot.Shoes -> {
                            shoesSlotImage = selectedPreview
                            shoesSlotItemId = selectedItem.id
                        }
                    }
                    creatorModalSlot = null
                },
            )
        }

    }
}