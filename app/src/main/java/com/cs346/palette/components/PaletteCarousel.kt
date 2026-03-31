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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import coil.compose.rememberAsyncImagePainter
import com.cs346.palette.domain.PaletteColors
import kotlinx.coroutines.launch
import java.util.UUID

sealed class CarouselItem(open val uuid: UUID) {
    data class ImageItem(val resId: Int, override val uuid: UUID) : CarouselItem(uuid)
    data class FileItem(val file: java.io.File, override val uuid: UUID) : CarouselItem(uuid)
    data class OutfitItem(
        val content: @Composable () -> Unit,
        override val uuid: UUID,
        val isPublic: Boolean = false,
        val isFavourite: Boolean = false
    ) : CarouselItem(uuid)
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
    itemClickableOptionsProvider: ((CarouselItem) -> Map<String, (UUID) -> Unit>)? = null,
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
            val resolvedClickableOptions = itemClickableOptionsProvider?.invoke(item) ?: clickableOptions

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
                        } else if (resolvedClickableOptions.isNotEmpty()) {
                            expanded = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {

                CarouselItemView(
                    item,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                )

                (item as? CarouselItem.Palette)?.name?.let { name ->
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
                    resolvedClickableOptions.forEach { (option, implementation) ->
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
    onTitleClick: (() -> Unit)? = null,
    itemClickableOptionsProvider: ((CarouselItem) -> Map<String, (UUID) -> Unit>)? = null
) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onTitleClick != null) Modifier.clickable { onTitleClick() }
                    else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onTitleClick != null) {
                    Text(
                        text = "Grid view",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        PaletteCarousel(
            items = items,
            clickableOptions = clickableOptions,
            modifier = Modifier.fillMaxWidth(),
            onItemClick = onItemClick,
            onLoadMore = onLoadMore,
            itemClickableOptionsProvider = itemClickableOptionsProvider,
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
): Triple<MutableState<List<T>>, () -> Unit, () -> Unit> {

    var offset by remember { mutableIntStateOf(0) }
    val items = remember { mutableStateOf<List<T>>(emptyList()) }
    val scope = rememberCoroutineScope()

    var requestVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(requestVersion) {
        val currentVersion = requestVersion

        val newItems = loadPage(0, pageSize)

        if (currentVersion != requestVersion) return@LaunchedEffect

        items.value = newItems
        offset = newItems.size
    }

    val loadMore: () -> Unit = {
        val currentVersion = requestVersion
        val currentOffset = offset

        scope.launch {
            val newItems = loadPage(offset, pageSize)

            if (currentVersion != requestVersion) return@launch

            if (newItems.isNotEmpty()) {
                items.value = items.value + newItems
                offset = currentOffset + newItems.size
            }
        }
    }

    val refresh: () -> Unit = {
        requestVersion++
        offset = 0
        items.value = emptyList()
    }

    return Triple(items, loadMore, refresh)
}