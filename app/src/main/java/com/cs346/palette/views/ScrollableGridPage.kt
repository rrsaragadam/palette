package com.cs346.palette.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
    loadPage: suspend (Int, Int, String, String) -> List<CarouselItem>,
    clickableOptionsFactory: (MutableState<List<CarouselItem>>) -> Map<String, (UUID) -> Unit>,
    sortByOptions: List<String> = emptyList(),
    filterByOptions: List<String> = emptyList(),
) {
    var selectedSortBy by remember { mutableStateOf(sortByOptions.firstOrNull() ?: "") }
    var selectedFilterBy by remember { mutableStateOf(filterByOptions.firstOrNull() ?: "") }

    val (items, loadMore, refresh) = rememberPagedItemsSuspend(12) { offset, size ->
        loadPage(offset, size, selectedSortBy, selectedFilterBy)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.align(Alignment.Start)
        ) {
            Icon(Icons.Default.Close, contentDescription = "Close")
        }

        Text(
            title,
            style = MaterialTheme.typography.titleLarge
        )

        // Dropdowns for sort/filter
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            if (sortByOptions.isNotEmpty()) {
                DropdownMenuSelector(
                    options = sortByOptions,
                    selectedOption = selectedSortBy,
                    onOptionSelected = { newSort ->
                        selectedSortBy = newSort
                        refresh()
                    },
                    label = "Sort By"
                )
            }

            if (filterByOptions.isNotEmpty()) {
                DropdownMenuSelector(
                    options = filterByOptions,
                    selectedOption = selectedFilterBy,
                    onOptionSelected = { newFilter ->
                        selectedFilterBy = newFilter
                        refresh()
                    },
                    label = "Filter"
                )
            }
        }

        PaletteScrollableGrid(
            items = items.value,
            clickableOptions = clickableOptionsFactory(items),
            modifier = Modifier.fillMaxSize(),
            onLoadMore = loadMore
        )
    }
}

@Composable
fun DropdownMenuSelector(
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit,
    label: String
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Button(onClick = { expanded = true }) {
            Text("$label: $selectedOption")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}