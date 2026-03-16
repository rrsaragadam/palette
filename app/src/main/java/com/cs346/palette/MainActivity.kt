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
import com.cs346.palette.domain.toCarouselItems
import java.util.UUID
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.auth.Auth
import com.cs346.palette.BuildConfig
import com.cs346.palette.data.repositories.DatabaseClothingItemRepository
import com.cs346.palette.domain.ClothingItemRepository
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import io.ktor.websocket.WebSocketDeflateExtension.Companion.install
import kotlinx.coroutines.launch
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer

val supabase = createSupabaseClient(
    supabaseUrl = BuildConfig.SUPABASE_URL,
    supabaseKey = BuildConfig.SUPABASE_KEY
) {
    install(Postgrest)
    install(Storage)
    install(Auth)
}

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
    val userRepo = remember { MockUserRepository() }
    // A selected item in creator_page
    var creatorModalSlot by remember { mutableStateOf<OutfitSlot?>(null) }


    val appContext = LocalContext.current.applicationContext

    // User Profile state (Current User)
    var currentUserProfile by remember {
        mutableStateOf(userRepo.getLoggedInUser())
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

    val clothingRepo = remember { DatabaseClothingItemRepository(appContext, supabase) }
    val outfitRepo = remember {MockOutfitRepository(clothingRepo, palettesRepo)};

    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            val currentRoute = currentDestination?.route?.substringBefore("?")
            val showBottomBar = currentRoute != null && currentRoute != Screen.Login.route && currentRoute != Screen.Signup.route

            if (showBottomBar) {
                NavigationBar {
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
        }
    ) { innerPadding ->
        // This is where the actual pages are swapped
        NavHost(
            navController = navController,
            startDestination = Screen.Login.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Login.route) {
                LoginScreen(navController)
            }
            composable(Screen.Signup.route) {
                SignupScreen(navController)
            }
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
                    currentUserId = currentUserProfile.id,
                    onProfileClick = { profile ->
                        viewedProfile = profile
                        navController.navigate(Screen.Profile.route)
                    }
                )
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
                val tempImagePath = backStackEntry.arguments?.getString("tempImagePath") ?: ""
                val uuidString = backStackEntry.arguments?.getString("uuid") ?: ""

                pictureColourPickerScreen(
                    navController = navController,
                    clothingItemRepository = clothingRepo,
                    tempImagePath = tempImagePath,
                    uuidString = uuidString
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
                PaletteCreatorPage(navController, palettesRepo, uuid)
            }

            // For palette
            composable(Screen.PaletteSelector.route) {
                PaletteSelectorScreen(navController, palettesRepo)
            }


            composable("category/{source}/{type}") { backStackEntry ->

                val source = backStackEntry.arguments?.getString("source")!!
                val type = backStackEntry.arguments?.getString("type")!!
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                when (source) {

                    "clothing" -> {
                        ScrollableGridPage(
                            navController = navController,
                            title = type,
                            loadPage = { offset, size ->
                                val result = mutableStateOf<List<CarouselItem>>(emptyList())
                                scope.launch {
                                    val items = clothingRepo.getRange(offset, size, null, true, type)
                                    result.value = items.toCarouselItems(context)
                                }
                                result.value
                            },
                            clickableOptionsFactory = { items ->
                                mapOf(
                                    "Edit" to { uuid ->
                                        navController.navigate("${Screen.AddItem.route}?uuid=$uuid")
                                    },
                                    "Delete" to { uuid ->
                                        scope.launch {
                                            clothingRepo.deleteClothingItem(uuid)
                                            items.value = items.value.filter { it.uuid != uuid }
                                        }
                                    }
                                )
                            }
                        )
                    }

                    "palette" -> {
                        ScrollableGridPage(
                            navController = navController,
                            title = if (type == "YOURS") "Your Palettes" else "Our Palettes",
                            loadPage = { offset, size ->
                                palettesRepo
                                    .getRange(offset, size, null, null)
                                    .map { it.toCarouselItem(context) }
                            },
                            clickableOptionsFactory = { items ->
                                mapOf(
                                    "Edit" to { uuid ->
                                        navController.navigate("${Screen.PaletteCreator.route}?uuid=$uuid")
                                    },
                                    "Delete" to { uuid ->
                                        palettesRepo.deletePalette(uuid)
                                        items.value = items.value.filter { it.uuid != uuid }
                                    }
                                )
                            }
                        )
                    }

                    "outfit" -> {
                        ScrollableGridPage(
                            navController = navController,
                            title = "Your Outfits",
                            loadPage = { offset, size ->
                                outfitRepo
                                    .getRange(offset, size)
                                    .map { scope.launch { it.toCarouselItem(context, clothingRepo) } as CarouselItem }
                            },
                            clickableOptionsFactory = { items ->
                                mapOf(
                                    "Edit" to { uuid ->
                                        navController.navigate("${Screen.OutfitCreator.route}?uuid=$uuid")
                                    },
                                    "Delete" to { uuid ->
                                        outfitRepo.deleteOutfit(uuid)
                                        items.value = items.value.filter { it.uuid != uuid }
                                    }
                                )
                            }
                        )
                    }

                    else -> {
                        Text("Unknown source: $source")
                    }
                }
            }

        }


    }
}