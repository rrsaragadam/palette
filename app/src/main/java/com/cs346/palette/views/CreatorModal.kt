package com.cs346.palette.views

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.cs346.palette.R
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.rememberPagedItems
import com.cs346.palette.domain.ClothingItem
import androidx.compose.ui.platform.LocalContext
import com.cs346.palette.domain.toCarouselItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorModal(
    clothingItemName: String,
    items: List<ClothingItem>,
    loadMore: () -> Unit,
    onClose: () -> Unit,
    onSelectItem: (ClothingItem) -> Unit,
    onOpenCamera: () -> Unit,
) {
    val modalState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    // convert to carouselItem here
    val carouselItems = remember(items, context) {
        items.map { it.toCarouselItem(context) }
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = modalState,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(0.4f)
        ) {
            if (items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No clothing items matched the current swatch color for this slot.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Would you like to add a new item with the camera instead?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            onClose()
                            onOpenCamera()
                        }
                    ) {
                        Text("Add New Item With Camera")
                    }
                }
            } else {
                PaletteCarouselSection(
                    title = clothingItemName,
                    items = carouselItems,
                    onItemClick = { item: CarouselItem ->
                        when (item) {
                            is CarouselItem.UrlItem,
                            is CarouselItem.ImageItem,
                            is CarouselItem.FileItem -> {
                                val selectedIndex = carouselItems.indexOfFirst { it === item }
                                if (selectedIndex != -1) {
                                    onSelectItem(items[selectedIndex])
                                    onClose()
                                }
                            }
                            is CarouselItem.OutfitItem,
                            is CarouselItem.Palette -> {
                                // ignore in clothing picker modal
                            }
                        }
                    },
                    onLoadMore = loadMore,
                )
            }
        }
    }
}
