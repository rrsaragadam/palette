package com.cs346.palette.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.cs346.palette.components.DisplayPage
import com.cs346.palette.domain.UserRepository
import com.cs346.palette.domain.UserProfile

import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchProfilesScreen(
    navController: NavHostController,
    userRepo: UserRepository,
    currentUserId: UUID,
    onProfileClick: (UserProfile) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val context = LocalContext.current
    
    // We update the results based on search query
    val profiles = remember(searchQuery, currentUserId) {
        userRepo.getRange(0, 50, searchQuery = searchQuery, excludeId = currentUserId)
            .filter { it.id != currentUserId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search Profiles") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Search by name or bio...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(profiles) { profile ->
                    ProfileListItem(profile) {
                        onProfileClick(profile)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileListItem(profile: UserProfile, onClick: () -> Unit) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // PFP
            if (!profile.pfpUrl.isNullOrEmpty()) {
                val drawableName = profile.pfpUrl.substringBeforeLast(".")
                val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
                
                AsyncImage(
                    model = if (resId != 0) resId else profile.pfpUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(
                    modifier = Modifier.size(50.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    // Default icon if no pfp
                }
            }

            Column {
                Text(profile.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    profile.bio,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
