package com.cs346.palette.views

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.cs346.palette.R
import com.cs346.palette.components.*
import com.cs346.palette.domain.*
import com.cs346.palette.data.repositories.SupabaseUserRepository
import com.cs346.palette.supabase
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavHostController,
    userProfile: UserProfile,
    isOwnProfile: Boolean,
    outfitRepo: OutfitRepository,
    clothingItemRepo: ClothingItemRepository?,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (outfits, loadMoreOutfits) = rememberPagedItemsSuspend(4) { offset, size ->
        if (outfitRepo != null && clothingItemRepo != null) {
            outfitRepo
                .getPublicOutfitforUser(
                    profileId = userProfile.id,
                    offset = offset,
                    size = size
                )
                .map { it.toCarouselItem(context, clothingItemRepo) }
        } else {
            emptyList()
        }
    }

    // Local profile state to handle UI updates when PFP changes
    var currentProfile by remember { mutableStateOf(userProfile) }

    val userRepo = remember { SupabaseUserRepository(context, supabase) }

    val pfpPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    val bitmap = if (Build.VERSION.SDK_INT < 28) {
                        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    } else {
                        val source = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(source)
                    }

                    val uploadedUrl = userRepo.uploadProfilePicture(bitmap)
                    if (uploadedUrl != null) {
                        val success = userRepo.setProfileData(
                            id = currentProfile.id,
                            pfpUrl = uploadedUrl
                        )
                        if (success) {
                            currentProfile = currentProfile.copy(pfpUrl = uploadedUrl)
                        }
                    }
                }
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isOwnProfile) "Profile" else currentProfile.name) },
                navigationIcon = {
                    if (!isOwnProfile) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (isOwnProfile) {
                        TextButton(onClick = onLogout) {
                            Text("Logout", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            
            // Profile Picture
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    .then(
                        if (isOwnProfile) {
                            Modifier.clickable { pfpPicker.launch("image/*") }
                        } else Modifier
                    )
            ) {
                if (!currentProfile.pfpUrl.isNullOrEmpty()) {
                    // For mock data, we check if it's a drawable resource name first
                    val drawableName = currentProfile.pfpUrl!!.substringBeforeLast(".")
                    val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
                    
                    AsyncImage(
                        model = if (resId != 0) resId else currentProfile.pfpUrl,
                        contentDescription = "Profile Picture",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "Profile Picture",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // Name
            Text(
                text = currentProfile.name,
                style = MaterialTheme.typography.headlineMedium
            )

            // Bio
            Text(
                text = currentProfile.bio,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isOwnProfile) {
                    // Edit Button
                    Button(
                        onClick = { navController.navigate(Screen.EditProfile.route) }
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Edit Profile")
                    }
                }

                // Search Button
                OutlinedButton(
                    onClick = { navController.navigate(Screen.SearchProfiles.route) }
                ) {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Search Users")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            // Public Outfits
            PaletteCarouselSection(
                title = if (isOwnProfile) "Your Outfits" else "Public Outfits",
                items = outfits.value,
                onLoadMore = loadMoreOutfits
            )
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
