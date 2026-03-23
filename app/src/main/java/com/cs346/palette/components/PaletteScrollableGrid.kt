package com.cs346.palette.components

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import coil.compose.rememberAsyncImagePainter
import com.cs346.palette.domain.PaletteColors
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min

@Composable
fun PaletteScrollableGrid(
    items: List<CarouselItem>,
    clickableOptions: Map<String, (UUID) -> Unit>,
    modifier: Modifier = Modifier,
    onItemClick: ((CarouselItem) -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
) {

    val gridState = rememberLazyGridState()
    var lastLoadTriggerItemCount by remember { mutableIntStateOf(-1) }

    LaunchedEffect(gridState, items.size, onLoadMore) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisibleIndex ->
                val shouldLoadMore = items.isNotEmpty() && lastVisibleIndex >= items.size - 6
                if (shouldLoadMore && lastLoadTriggerItemCount != items.size) {
                    lastLoadTriggerItemCount = items.size
                    onLoadMore?.invoke()
                }
            }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        state = gridState,
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(items, key = { it.uuid }) { item ->
            var expanded by remember { mutableStateOf(false) }

            val boxHeight = when (item) {
                is CarouselItem.ImageItem -> 220.dp
                is CarouselItem.FileItem -> 220.dp
                is CarouselItem.OutfitItem -> 600.dp
                is CarouselItem.Palette -> 220.dp
                is CarouselItem.UrlItem -> 220.dp
            }

            Box(
                modifier = Modifier
                    .height(boxHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(
                        1.5.dp,
                        MaterialTheme.colorScheme.onBackground,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        if (onItemClick != null) {
                            onItemClick(item)
                        } else if (clickableOptions.isNotEmpty()) {
                            expanded = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                CarouselItemView(
                    item,
                    modifier = Modifier.fillMaxSize()
                )

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    clickableOptions.forEach { (option, implementation) ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                expanded = false
                                implementation(item.uuid)
                            }
                        )
                    }
                }
            }
        }
    }
}
