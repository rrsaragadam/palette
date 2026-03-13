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
import com.cs346.palette.data.repositories.MockUserRepository
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.toCarouselItem
import com.cs346.palette.domain.UserProfile
import com.cs346.palette.domain.UserRepository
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
    val userRepo = MockUserRepository()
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
    }

    // Jar
    val appContext = LocalContext.current.applicationContext

    // User Profile state (Current User)
    var currentUserProfile by remember {
        mutableStateOf(
            UserProfile(
                id = UUID.randomUUID(),
                name = "John Doe",
                bio = "Fashion enthusiast and digital artist.",
                pfpUrl = "a.png"
            )
        )
    }

    // Viewed Profile (For search results)
    var viewedProfile by remember { mutableStateOf<UserProfile?>(null) }

    // Define the items you want in the bottom bar
    val bottomNavItems = listOf(
        Screen.Wardrobe,
        Screen.Outfits,
        Screen.Palettes,
        Screen.Profile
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
                            if (screen == Screen.Profile) {
                                viewedProfile = null
                            }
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
            composable(Screen.Profile.route) {
                ProfileScreen(
                    navController = navController,
                    userProfile = viewedProfile ?: currentUserProfile,
                    isOwnProfile = viewedProfile == null || viewedProfile?.id == currentUserProfile.id,
                    outfitRepo = outfitRepo,
                    clothingItemRepo = clothingRepo
                )
            }
            composable(Screen.EditProfile.route) {
                EditProfileScreen(
                    navController = navController,
                    userProfile = currentUserProfile,
                    onSave = { updatedProfile ->
                        currentUserProfile = updatedProfile
                    }
                )
            }
            composable(Screen.SearchProfiles.route) {
                SearchProfilesScreen(
                    navController = navController,
                    userRepo = userRepo,
                    onProfileClick = { profile ->
                        viewedProfile = profile
                        navController.navigate(Screen.Profile.route)
                    }
                )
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

            composable(
                route = "${Screen.OutfitCreator.route}?uuid={uuid}",
                arguments = listOf(
                    navArgument("uuid") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    }
                )
            ) {
                val uuid = it.arguments?.getString("uuid")
                // todo : someone put this into the creator screen
                WardrobeCreatorScreen(
                    navController = navController,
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

                    // Opens the palette
                    onOpenPalette = {
                        navController.navigate(Screen.PaletteSelector.route)
                    },

                    // Reads selected item UUID
                    onSave = { draft ->
                        val headId = headSlotItemId
                        val bodyId = bodySlotItemId
                        val lowerId = lowerSlotItemId
                        val shoesId = shoesSlotItemId
                        // default palette ID, to be change later maybe xx
                        val defaultPaletteId = palettesRepo.getRange(0, 1, null, null).firstOrNull()?.uuid

                        // If passed as legit outfit create item with outfitrepo
                        if (
                            headId != null &&
                            bodyId != null &&
                            lowerId != null &&
                            shoesId != null &&
                            defaultPaletteId != null
                        ) {
                            val newOutfitId = outfitRepo.createOutfit(
                                clothingItems = listOf(headId, bodyId, lowerId, shoesId),
                                paletteId = defaultPaletteId
                            )

                            // Saving the tag
                            if (draft.tags.isNotEmpty()) {
                                outfitRepo.setOutfitMeta(
                                    newOutfitId,
                                    mapOf("tags" to draft.tags.joinToString(","))
                                )
                            }

                            // Possibly more metadata to be saved in the future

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