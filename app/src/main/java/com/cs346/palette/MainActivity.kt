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
    val palettesRepo = remember {MockPaletteRepository()}
    // A selected item in creator_page
    var creatorModalSlot by remember { mutableStateOf<OutfitSlot?>(null) }


    val appContext = LocalContext.current.applicationContext

    // Define the items you want in the bottom bar
    val bottomNavItems = listOf(
        Screen.Wardrobe,
        Screen.Outfits,
        Screen.Palettes
    )

    val clothingRepo = remember {MockClothingItemRepository(appContext)};
    val outfitRepo = remember {MockOutfitRepository(clothingRepo, palettesRepo)};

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
                            val currentRoute = currentDestination?.route

                            // If user is currently inside creatorpage and use navbar
                            // then just popback
                            if (currentRoute?.startsWith(Screen.OutfitCreator.route) == true) {
                                navController.popBackStack(
                                    Screen.Outfits.route,
                                    inclusive = false
                                )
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

            composable(
                route = "${Screen.AddItem.route}?tempImagePath={tempImagePath}&uuid={uuid}",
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
                val tempImagePath = Uri.decode(
                    backStackEntry.arguments?.getString("tempImagePath").orEmpty()
                )
                val uuid = Uri.decode(
                    backStackEntry.arguments?.getString("uuid").orEmpty()
                )
                // todo: someone implement taking in the uuid here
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
                        navController.navigate($$"$${Screen.AddItem.route}?tempImagePath=$$encodedPath")
                    },
                    onOpenGallery = {},
                    onClose = {
                        navController.navigate(Screen.Wardrobe.route)
                    }
                )
            }

            // Handler when nav to creator_page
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

                OutfitCreatorRoute(
                    navController = navController,
                    clothingRepo = clothingRepo,
                    outfitRepo = outfitRepo,
                    palettesRepo = palettesRepo,
                    uuidString = uuidString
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

    }
}