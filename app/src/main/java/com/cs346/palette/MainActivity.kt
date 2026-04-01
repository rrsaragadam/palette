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
import androidx.compose.runtime.collectAsState


// All the views
import com.cs346.palette.views.*
import com.cs346.palette.components.*
import com.cs346.palette.data.repositories.MockPaletteRepository
import com.cs346.palette.domain.OutfitRepository
import com.cs346.palette.domain.toCarouselItem
import com.cs346.palette.domain.UserProfile
// importing camera
import com.cs346.palette.views.WardrobeCameraScreen

// importing create page
// For full workflow with camera
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.navArgument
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
import com.cs346.palette.data.repositories.SupabaseOutfitRepository
import com.cs346.palette.data.repositories.SupabaseUserRepository
import com.cs346.palette.data.repositories.DatabaseClothingItemRepository
import com.cs346.palette.data.repositories.SupabasePaletteRepository
import com.cs346.palette.domain.ClothingItemRepository
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage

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
    val appContext = LocalContext.current.applicationContext
    val userRepo = remember { SupabaseUserRepository(appContext, supabase) }
    // A selected item in creator_page
    var creatorModalSlot by remember { mutableStateOf<OutfitSlot?>(null) }

    // User Profile state (Current User)
    var currentUserProfile by remember {
        mutableStateOf<UserProfile?>(null)
    }

    // User Profile ID (Current User)
    var currentUserProfileId by remember {
        mutableStateOf<UUID?>(null)
    }

    // Keep track of if the session has been loaded initially
    var sessionLoaded by remember { mutableStateOf(false) }


    // Effect to load profile when session is available
    LaunchedEffect(Unit) {
        supabase.auth.sessionStatus.collect { status ->
            when (status) {
                is SessionStatus.Authenticated -> {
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
                    sessionLoaded = true
                    // If we're at the login or signup screen, move to wardrobe
                    val currentRoute = navController.currentDestination?.route
                    if (currentRoute == Screen.Login.route || currentRoute == Screen.Signup.route) {
                        navController.navigate(Screen.Wardrobe.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }

                is SessionStatus.NotAuthenticated -> {
                    currentUserProfile = null
                    currentUserProfileId = null
                    sessionLoaded = true

                    val currentRoute = navController.currentDestination?.route
                    if (currentRoute != null && currentRoute != Screen.Login.route && currentRoute != Screen.Signup.route) {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }

                else -> {
                    // LoadingFromStorage, NetworkRecovery
                    // Wait until definitely authenticated or not before showing UI
                }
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

    val palettesRepo = remember(activeId) {
        SupabasePaletteRepository(
            supabase = supabase,
            profileId = activeId
        )
    }
    val outfitRepo: OutfitRepository? = remember(currentUserProfile?.id) {
        currentUserProfile?.id?.let { SupabaseOutfitRepository(supabase, it) }
    }

    val clothingRepo: ClothingItemRepository? = remember(appContext, currentUserProfile?.id) {
        currentUserProfile?.id?.let { profileId ->
            DatabaseClothingItemRepository(appContext, supabase, profileId)
        }
    }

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
        if (!sessionLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            NavHost(
                navController = navController,
                startDestination = if (currentUserProfile != null) Screen.Wardrobe.route else Screen.Login.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.Login.route) {
                    LoginScreen(navController)
                }
                composable(Screen.Signup.route) {
                    SignupScreen(navController)
                }
                composable(Screen.Wardrobe.route) {
                    if (clothingRepo != null) {
                        Wardrobe(navController, clothingRepo)
                    }
                }
                composable(Screen.Outfits.route) {
                    if (outfitRepo != null && clothingRepo != null) {
                        Outfits(navController, outfitRepo, clothingRepo)
                    }
                }
                composable(Screen.Palettes.route) {
                    Palettes(navController, palettesRepo)
                }

                composable(Screen.Profile.route) {
                    val profile = viewedProfile ?: currentUserProfile
                    val repo = outfitRepo
                    val coroutineScope = rememberCoroutineScope()

                    if (profile != null && repo != null) {
                        ProfileScreen(
                            navController = navController,
                            userProfile = profile,
                            isOwnProfile = viewedProfile == null || viewedProfile?.id == currentUserProfile?.id,
                            outfitRepo = repo,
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
                    route = "${Screen.AddItem.route}?tempImagePath={tempImagePath}&uuid={uuid}&returnTo={returnTo}&slot={slot}",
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
                        },
                        navArgument("returnTo") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = "wardrobe"
                        },
                        navArgument("slot") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    val tempImagePath = backStackEntry.arguments?.getString("tempImagePath") ?: ""
                    val uuidString = backStackEntry.arguments?.getString("uuid") ?: ""
                    val returnTo = backStackEntry.arguments?.getString("returnTo") ?: "wardrobe"
                    val targetSlot = backStackEntry.arguments?.getString("slot").orEmpty()

                    if (clothingRepo != null) {
                        pictureColourPickerScreen(
                            navController = navController,
                            clothingItemRepository = clothingRepo,
                            tempImagePath = tempImagePath,
                            uuidString = uuidString,
                            returnTo = returnTo,
                            targetSlot = targetSlot
                        )
                    }
                }

                composable(Screen.Camera.route) {
                    val sourceHandle = navController.previousBackStackEntry?.savedStateHandle
                    val cameraHandle = navController.currentBackStackEntry?.savedStateHandle

                    val returnMode = sourceHandle?.get<String>("camera_return_mode") ?: "wardrobe"
                    val targetSlot = sourceHandle?.get<String>("camera_outfit_slot")

                    val createdItemUuidFlow =
                        cameraHandle?.getStateFlow<String?>("created_clothing_item_uuid", null)
                    val createdItemUuid by createdItemUuidFlow?.collectAsState(initial = null)
                        ?: remember { mutableStateOf<String?>(null) }

                    val createdItemSlotFlow =
                        cameraHandle?.getStateFlow<String?>("created_clothing_item_slot", null)
                    val createdItemSlot by createdItemSlotFlow?.collectAsState(initial = null)
                        ?: remember { mutableStateOf<String?>(null) }

                    LaunchedEffect(createdItemUuid, createdItemSlot, returnMode) {
                        if (returnMode != "outfit_creator") return@LaunchedEffect

                        val itemUuid = createdItemUuid ?: return@LaunchedEffect
                        val slot = createdItemSlot ?: return@LaunchedEffect

                        sourceHandle?.set("created_clothing_item_uuid", itemUuid)
                        sourceHandle?.set("created_clothing_item_slot", slot)

                        cameraHandle?.remove<String>("created_clothing_item_uuid")
                        cameraHandle?.remove<String>("created_clothing_item_slot")
                        sourceHandle?.remove<String>("camera_return_mode")
                        sourceHandle?.remove<String>("camera_outfit_slot")

                        navController.popBackStack()
                    }

                    WardrobeCameraScreen(
                        onTakePhoto = { tempImagePath ->
                            val encodedPath = Uri.encode(tempImagePath)
                            val encodedReturnTo = Uri.encode(returnMode)

                            val slotQuery =
                                if (returnMode == "outfit_creator" && !targetSlot.isNullOrBlank()) {
                                    "&slot=${Uri.encode(targetSlot)}"
                                } else {
                                    ""
                                }

                            navController.navigate(
                                "${Screen.AddItem.route}?tempImagePath=$encodedPath&returnTo=$encodedReturnTo$slotQuery"
                            )
                        },
                        onOpenGallery = {},
                        onClose = {
                            sourceHandle?.remove<String>("camera_return_mode")
                            sourceHandle?.remove<String>("camera_outfit_slot")
                            navController.popBackStack()
                        }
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
                ) { backStackEntry ->
                    val uuidString = backStackEntry.arguments?.getString("uuid").orEmpty()

                    if (outfitRepo != null && clothingRepo != null) {
                        OutfitCreatorRoute(
                            navController = navController,
                            clothingRepo = clothingRepo,
                            outfitRepo = outfitRepo,
                            palettesRepo = palettesRepo,
                            uuidString = uuidString
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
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
                                title = type.lowercase().replaceFirstChar { it.uppercase() } + "s",
                                loadPage = { offset, size, sortBy, filterBy ->

                                    val sortField = "UPDATED_AT"
                                    val descending = when (sortBy) {
                                        "Date Increasing" -> false
                                        "Date Decreasing" -> true
                                        else -> false
                                    }

                                    val filterFavourite = (filterBy == "Favourite")

                                    clothingRepo
                                        ?.getRange(offset, size, sortField, descending, type, filterFavourite)
                                        ?.toCarouselItems(context)
                                        ?: emptyList()
                                },
                                clickableOptionsFactory = { items ->
                                    mapOf(
                                        "Edit" to { uuid ->
                                            navController.navigate("${Screen.AddItem.route}?uuid=$uuid")
                                        },
                                        "Delete" to { uuid ->
                                            scope.launch {
                                                clothingRepo?.deleteClothingItem(uuid)
                                                items.value = items.value.filter { it.uuid != uuid }
                                            }
                                        }
                                    )
                                },
                                sortByOptions = listOf("Date Increasing", "Date Decreasing"),
                                filterByOptions = listOf("All", "Favourite")
                            )
                        }

                        "outfit" -> {
                            val availableTags = listOf("Casual", "Formal", "Work", "Date", "Gym")
                            ScrollableGridPage(
                                navController = navController,
                                title = "Outfits",
                                loadPage = { offset, size, sortBy, filterBy ->

                                    val sortParam = when (sortBy) {
                                        "Date Increasing" -> "updated_at_asc"
                                        "Date Decreasing" -> "updated_at_desc"
                                        else -> null
                                    }

                                    val filterParam = when (filterBy) {
                                        "Favourite" -> "favourite"
                                        "Public" -> "public"
                                        "Private" -> "private"
                                        else -> {
                                            if (availableTags.any { it.equals(filterBy, ignoreCase = false) }) {
                                                "tag-" + filterBy
                                            } else null
                                        }
                                    }

                                    outfitRepo
                                        ?.getRange(offset, size, sortParam, filterParam)
                                        ?.map { it.toCarouselItem(context, clothingRepo!!) }
                                        ?: emptyList()
                                },
                                clickableOptionsFactory = { items ->
                                    mapOf(
                                        "Edit" to { uuid ->
                                            navController.navigate("${Screen.OutfitCreator.route}?uuid=$uuid")
                                        },
                                        "Delete" to { uuid ->
                                            scope.launch {
                                                outfitRepo?.deleteOutfit(uuid)
                                                items.value = items.value.filter { it.uuid != uuid }
                                            }
                                        }
                                    )
                                },
                                sortByOptions = listOf(
                                    "Date Increasing",
                                    "Date Decreasing",
                                ),
                                filterByOptions = listOf("All", "Favourite", "Public") + availableTags
                            )
                        }

                        "palette" -> {
                            ScrollableGridPage(
                                navController = navController,
                                title = "Palettes",
                                loadPage = { offset, size, sortBy, filterBy ->

                                    val sortField = when (sortBy) {
                                        "Date Increasing" -> "updated_at_asc"
                                        "Date Decreasing" -> "updated_at"
                                        "Name A-Z" -> "name"
                                        "Name Z-A" -> "name_desc"
                                        else -> "updated_at"
                                    }

                                    val filterField = when (filterBy) {
                                        "All" -> "Palette"
                                        "Favourite" -> "favourite"
                                        "User" -> "User"
                                        else -> "Palette"
                                    }

                                    palettesRepo
                                        ?.getRange(offset, size, sortField, filterField)
                                        ?.map { it.toCarouselItem(context) } // <- call your Palette -> CarouselItem mapper
                                        ?: emptyList()
                                },
                                clickableOptionsFactory = { items ->
                                    mapOf(
                                        "Edit" to { uuid ->
                                            navController.navigate("${Screen.PaletteCreator.route}?uuid=$uuid")
                                        },
                                        "Delete" to { uuid ->
                                            scope.launch {
                                                palettesRepo?.deletePalette(uuid)
                                                items.value = items.value.filter { it.uuid != uuid }
                                            }
                                        }
                                    )
                                },
                                sortByOptions = listOf("Name A-Z", "Name Z-A", "Date Increasing", "Date Decreasing"),
                                filterByOptions = listOf("All")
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