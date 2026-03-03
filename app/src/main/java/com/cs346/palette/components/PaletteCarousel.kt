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
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min


sealed class CarouselItem {
    data class ImageItem(val resId: Int) : CarouselItem()
    data class FileItem(val file: java.io.File) : CarouselItem()
    data class OutfitItem(val content: @Composable () -> Unit) : CarouselItem()
    data class Palette(val colors: PaletteColors): CarouselItem()
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun PaletteCarousel(
    items: List<CarouselItem>,
    clickableOptions: List<String>,
    modifier: Modifier = Modifier,
    onItemClick: ((CarouselItem) -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
    spacing: Dp = 16.dp,
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val sidePadding = screenWidth / 4

    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo }
            .collect { visibleItems ->
                if (visibleItems.isNotEmpty() && visibleItems.last().index >= items.size - 3) {
                    onLoadMore?.invoke()
                }
            }
    }

    LazyRow(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = sidePadding),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        flingBehavior = flingBehavior
    ) {
        itemsIndexed(items) { _, item ->
            var expanded by remember { mutableStateOf(false) }

            val boxHeight = when (item) {
                is CarouselItem.ImageItem -> 220.dp
                is CarouselItem.FileItem -> 220.dp
                is CarouselItem.OutfitItem -> 600.dp
                is CarouselItem.Palette -> 220.dp
            }

            Box(
                modifier = Modifier
                    .height(boxHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.5.dp, MaterialTheme.colorScheme.onBackground, RoundedCornerShape(16.dp))
                    .clickable {
                        if (onItemClick != null) {
                            onItemClick(item)
                        } else if (clickableOptions.isNotEmpty()) {
                            expanded = true
                        }
                    }, // If onItemClick provided, use it
                        // if not, open dropdown menu
                contentAlignment = Alignment.Center
            ) {

                when (item) {
                    is CarouselItem.ImageItem -> {
                        Image(
                            painter = painterResource(id = item.resId),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        )
                    }
                    is CarouselItem.FileItem -> {
                        Image(
                            painter = rememberAsyncImagePainter(item.file),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        )
                    }
                    is CarouselItem.OutfitItem -> {
                        item.content()
                    }
                    is CarouselItem.Palette -> {
                        val colors = item.colors

                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f, matchHeightConstraintsFirst = true),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                colors.primary.forEach { argb ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(Color(argb))
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                colors.secondary.forEach { argb ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(Color(argb))
                                    )
                                }
                            }
                        }
                    }
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    clickableOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PaletteCarouselSection(
    title: String,
    items: List<CarouselItem>,
    clickableOptions: List<String> = listOf("Edit", "Delete"),
    onItemClick: ((CarouselItem) -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        PaletteCarousel(
            items = items,
            clickableOptions = clickableOptions,
            modifier = Modifier.fillMaxWidth(),
            onItemClick = onItemClick,
            onLoadMore = onLoadMore,
        )
    }
}

@Composable
fun <T> rememberPagedItems(
    pageSize: Int = 4,
    loadPage: (offset: Int, size: Int) -> List<T>
): Pair<List<T>, () -> Unit> {

    var offset by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<T>>(emptyList()) }

    LaunchedEffect(Unit) {
        val newItems = loadPage(offset, pageSize)
        items = newItems
        offset += newItems.size
    }

    val loadMore = {
        val newItems = loadPage(offset, pageSize)

        if (newItems.isNotEmpty()) {
            items = items + newItems
            offset += newItems.size
        }
    }

    return items to loadMore
}

