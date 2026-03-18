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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import com.cs346.palette.BuildConfig
import com.cs346.palette.data.repositories.SupabaseUserRepository
import com.cs346.palette.data.repositories.DatabaseClothingItemRepository
import com.cs346.palette.data.repositories.SupabasePaletteRepository
import com.cs346.palette.domain.ClothingItemRepository
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import io.ktor.websocket.WebSocketDeflateExtension.Companion.install
import kotlinx.coroutines.launch
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer

val supabase = createSupabaseClient(
    supabaseUrl = "https://stpgnbjxsxglnrsmfdwb.supabase.co",
    supabaseKey = "sb_publishable_gVr6dswSYZgFJYqCpqt4qg_zGPgBR0b"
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
    val userRepo = remember { SupabaseUserRepository(supabase) }
    // A selected item in creator_page
    var creatorModalSlot by remember { mutableStateOf<OutfitSlot?>(null) }


    val appContext = LocalContext.current.applicationContext

    // User Profile state (Current User)
    var currentUserProfile by remember {
        mutableStateOf<UserProfile?>(null)
    }

    // User Profile ID (Current User)
    var currentUserProfileId by remember {
        mutableStateOf<UUID?>(null)
    }


    // Effect to load profile when session is available
    LaunchedEffect(Unit) {
        supabase.auth.sessionStatus.collect { status ->
            if (status is SessionStatus.Authenticated) {
                try {
                    currentUserProfile = userRepo.getLoggedInUser()
                    currentUserProfileId = userRepo.getCurrentUserId()
                } catch (e: Exception) {
                    // Profile might not exist yet if just signed up
                    val user = status.session.user
                    if (user != null) {
                        val newProfile = UserProfile(
                            id = UUID.fromString(user.id),
                            name = user.email ?: "Unknown User",
                            bio = ""
                        )
                        currentUserProfile = newProfile
                        currentUserProfileId = newProfile.id
                        // Attempt to create the row in the DB immediately
                        launch {
                            userRepo.setProfileData(
                                id = newProfile.id,
                                name = newProfile.name,
                                bio = newProfile.bio
                            )
                        }
                    }
                }
            } else {
                currentUserProfile = null
                currentUserProfileId = null
            }
        }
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

    val activeId = currentUserProfileId

    if (activeId == null) {
        Text("Loading...")
        return
    } else {
        val palettesRepo = remember(activeId) {
            SupabasePaletteRepository(
                supabase = supabase,
                profileId = activeId
            )
        }
        val clothingRepo = remember { DatabaseClothingItemRepository(appContext, supabase) }
        val outfitRepo = remember { MockOutfitRepository(clothingRepo, palettesRepo) };

        Scaffold(
            bottomBar = {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                val currentRoute = currentDestination?.route?.substringBefore("?")
                val showBottomBar =
                    currentRoute != null && currentRoute != Screen.Login.route && currentRoute != Screen.Signup.route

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
                    val profile = viewedProfile ?: currentUserProfile
                    val coroutineScope = rememberCoroutineScope()
                    if (profile != null) {
                        ProfileScreen(
                            navController = navController,
                            userProfile = profile,
                            isOwnProfile = viewedProfile == null || viewedProfile?.id == currentUserProfile?.id,
                            outfitRepo = outfitRepo,
                            clothingItemRepo = clothingRepo,
                            onLogout = {
                                coroutineScope.launch {
                                    try {
                                        supabase.auth.signOut()
                                        currentUserProfile = null
                                        navController.navigate(Screen.Login.route) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    } catch (e: Exception) {
                                        println("Logout failed: ${e.message}")
                                    }
                                }
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                composable(Screen.EditProfile.route) {
                    currentUserProfile?.let { profile ->
                        val coroutineScope = rememberCoroutineScope()
                        EditProfileScreen(
                            navController = navController,
                            userProfile = profile,
                            onSave = { updatedProfile ->
                                coroutineScope.launch {
                                    val success = userRepo.setProfileData(
                                        id = updatedProfile.id,
                                        name = updatedProfile.name,
                                        bio = updatedProfile.bio,
                                        pfpUrl = updatedProfile.pfpUrl
                                    )
                                    if (success) {
                                        currentUserProfile = updatedProfile
                                    }
                                }
                            }
                        )
                    } ?: run {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                composable(Screen.SearchProfiles.route) {
                    SearchProfilesScreen(
                        navController = navController,
                        userRepo = userRepo,
                        currentUserId = currentUserProfile?.id ?: UUID.randomUUID(),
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
                                        val items =
                                            clothingRepo.getRange(offset, size, null, true, type)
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
                            var paletteItems by remember {
                                mutableStateOf<List<CarouselItem>>(
                                    emptyList()
                                )
                            }

                            LaunchedEffect(type) {
                                paletteItems = palettesRepo
                                    .getRange(0, 100, null, null)
                                    .map { it.toCarouselItem(context) }
                            }

                            ScrollableGridPage(
                                navController = navController,
                                title = if (type == "YOURS") "Your Palettes" else "Our Palettes",
                                loadPage = { offset, size ->
                                    val end = (offset + size).coerceAtMost(paletteItems.size)
                                    if (offset >= paletteItems.size) emptyList()
                                    else paletteItems.subList(offset, end)
                                },
                                clickableOptionsFactory = { items ->
                                    mapOf(
                                        "Edit" to { uuid ->
                                            navController.navigate("${Screen.PaletteCreator.route}?uuid=$uuid")
                                        },
                                        "Delete" to { uuid ->
                                            scope.launch {
                                                val deleted = palettesRepo.deletePalette(uuid)
                                                if (deleted) {
                                                    paletteItems =
                                                        paletteItems.filter { it.uuid != uuid }
                                                    items.value =
                                                        items.value.filter { it.uuid != uuid }
                                                }
                                            }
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
                                        .map {
                                            scope.launch {
                                                it.toCarouselItem(
                                                    context,
                                                    clothingRepo
                                                )
                                            } as CarouselItem
                                        }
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
}