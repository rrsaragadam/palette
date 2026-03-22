package com.cs346.palette.views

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
import androidx.compose.runtime.Composable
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
import com.cs346.palette.domain.ClothingItemRepository
import com.cs346.palette.domain.OutfitRepository
import com.cs346.palette.domain.UserProfile
import com.cs346.palette.domain.toCarouselItem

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
    val (outfits, loadMoreOutfits) = rememberPagedItemsSuspend(4) { offset, size ->
        if (outfitRepo != null && clothingItemRepo != null) {
            outfitRepo
                .getRange(offset, size)
                .map { it.toCarouselItem(context, clothingItemRepo) }
        } else {
            emptyList()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isOwnProfile) "Profile" else userProfile.name) },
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
            ) {
                if (!userProfile.pfpUrl.isNullOrEmpty()) {
                    // For mock data, we check if it's a drawable resource name first
                    val drawableName = userProfile.pfpUrl.substringBeforeLast(".")
                    val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
                    
                    AsyncImage(
                        model = if (resId != 0) resId else userProfile.pfpUrl,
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
                text = userProfile.name,
                style = MaterialTheme.typography.headlineMedium
            )

            // Bio
            Text(
                text = userProfile.bio,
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
