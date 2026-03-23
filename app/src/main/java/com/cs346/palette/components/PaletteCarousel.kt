package com.cs346.palette.components

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Surface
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
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min

sealed class CarouselItem(open val uuid: UUID) {
    data class ImageItem(val resId: Int, override val uuid: UUID) : CarouselItem(uuid)
    data class FileItem(val file: java.io.File, override val uuid: UUID) : CarouselItem(uuid)
    data class OutfitItem(val content: @Composable () -> Unit, override val uuid: UUID) : CarouselItem(uuid)
    data class Palette(val colors: PaletteColors, override val uuid: UUID, val name: String) : CarouselItem(uuid)
    data class UrlItem(val url: String, override val uuid: UUID) : CarouselItem(uuid)
}

@Composable
fun CarouselItemView(
    item: CarouselItem,
    modifier: Modifier = Modifier
) {
    when (item) {
        is CarouselItem.ImageItem -> {
            Image(
                painter = painterResource(item.resId),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        }

        is CarouselItem.FileItem -> {
            Image(
                painter = rememberAsyncImagePainter(item.file),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        }

        is CarouselItem.OutfitItem -> {
            item.content()
        }

        is CarouselItem.UrlItem -> {
            Image(
                painter = rememberAsyncImagePainter(item.url),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        }

        is CarouselItem.Palette -> {
            val colors = item.colors

            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    colors.primary.forEach {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(it))
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    colors.secondary.forEach {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(it))
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun PaletteCarousel(
    items: List<CarouselItem>,
    clickableOptions: Map<String, (UUID) -> Unit>,
    modifier: Modifier = Modifier,
    onItemClick: ((CarouselItem) -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
    spacing: Dp = 16.dp,
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val sidePadding = screenWidth / 4

    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    var lastLoadTriggerItemCount by remember { mutableIntStateOf(-1) }

    LaunchedEffect(listState, items.size, onLoadMore) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisibleIndex ->
                val shouldLoadMore = items.isNotEmpty() && lastVisibleIndex >= items.size - 3
                if (shouldLoadMore && lastLoadTriggerItemCount != items.size) {
                    lastLoadTriggerItemCount = items.size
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
                is CarouselItem.UrlItem -> 220.dp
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

                CarouselItemView(item,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                )

                (item as? CarouselItem.Palette)?.name?.let { name -> // only if item is a Palette
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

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

@Composable
fun PaletteCarouselSection(
    title: String,
    items: List<CarouselItem>,
    clickableOptions: Map<String, (UUID) -> Unit> = mapOf(),
    onItemClick: ((CarouselItem) -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null
) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {

        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.clickable {
                onTitleClick?.invoke()
            }
        )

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
): Pair<MutableState<List<T>>, () -> Unit> {

    var offset by remember { mutableIntStateOf(0) }
    val items = remember { mutableStateOf<List<T>>(emptyList()) }

    LaunchedEffect(Unit) {
        val newItems = loadPage(offset, pageSize)
        items.value = newItems
        offset += newItems.size
    }

    val loadMore = {
        val newItems = loadPage(offset, pageSize)
        if (newItems.isNotEmpty()) {
            items.value += newItems
            offset += newItems.size
        }
    }

    return items to loadMore
}

@Composable
fun <T> rememberPagedItemsSuspend(
    pageSize: Int = 4,
    loadPage: suspend (offset: Int, size: Int) -> List<T>
): Pair<MutableState<List<T>>, () -> Unit> {
    var offset by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var endReached by remember { mutableStateOf(false) }
    val items = remember { mutableStateOf<List<T>>(emptyList()) }
    val scope = rememberCoroutineScope()

    suspend fun loadNextPage() {
        if (isLoading || endReached) return

        isLoading = true
        try {
            val newItems = loadPage(offset, pageSize)

            if (newItems.isEmpty()) {
                endReached = true
                return
            }

            items.value = if (offset == 0) newItems else items.value + newItems
            offset += newItems.size

            if (newItems.size < pageSize) {
                endReached = true
            }
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadNextPage()
    }

    val loadMore: () -> Unit = {
        scope.launch {
            loadNextPage()
        }
    }

    return items to loadMore
}
