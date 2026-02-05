package com.cs346.palette.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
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
import kotlin.math.absoluteValue


sealed class CarouselItem {
    data class ImageItem(val resId: Int) : CarouselItem()
    data class OutfitItem(val content: @Composable () -> Unit) : CarouselItem()
}

@Composable
fun PaletteCarousel(
    items: List<CarouselItem>,
    modifier: Modifier = Modifier,
    itemWidthFraction: Float = 0.6f,
    spacing: Dp = 16.dp
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LazyRow(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = spacing),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        flingBehavior = flingBehavior,
    ) {
        itemsIndexed(items) { _, item ->
            val boxHeight = when (item) {
                is CarouselItem.ImageItem -> 220.dp
                is CarouselItem.OutfitItem -> 400.dp
            }

            Box(
                modifier = Modifier
                    .width(screenWidth * itemWidthFraction)
                    .height(boxHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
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
                    is CarouselItem.OutfitItem -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            item.content()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaletteCarouselSection(
    title: String,
    items: List<CarouselItem>
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(title, style = androidx.compose.material.MaterialTheme.typography.h5)
        PaletteCarousel(
            items = items,
            modifier = Modifier
                .fillMaxWidth()
        )
    }
}
