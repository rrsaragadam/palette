package com.cs346.palette.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteCarousel(
    images: List<Int>,
    modifier: Modifier = Modifier
) {
    HorizontalUncontainedCarousel(
        state = rememberCarouselState { images.size },
        modifier = modifier,
        itemWidth = LocalConfiguration.current.screenWidthDp.dp * 0.5f
    ) { i ->
        Image(
            painter = painterResource(id = images[i]),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .height(205.dp)
        )
    }
}
