package com.cs346.palette.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.PaletteScrollableGrid
import com.cs346.palette.components.rememberPagedItems
import com.cs346.palette.components.rememberPagedItemsSuspend
import java.util.UUID

@Composable
fun ScrollableGridPage(
    navController: NavHostController,
    title: String,
    loadPage: suspend (Int, Int) -> List<CarouselItem>,
    clickableOptionsFactory: (MutableState<List<CarouselItem>>) -> Map<String, (UUID) -> Unit>
) {

    val (items, loadMore) = rememberPagedItemsSuspend(12, loadPage)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        IconButton(onClick = {
            navController.popBackStack()
        },
            modifier = Modifier.align(Alignment.Start)
        ) {
            Icon(Icons.Default.Close, contentDescription = "Close")
        }

        Text(
            title,
            style = MaterialTheme.typography.titleLarge
        )

        PaletteScrollableGrid(
            items = items.value,
            clickableOptions = clickableOptionsFactory(items),
            modifier = Modifier.fillMaxSize(),
            onLoadMore = loadMore
        )
    }
}
