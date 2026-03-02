package com.cs346.palette.views

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cs346.palette.R
import com.cs346.palette.components.CarouselItem
import com.cs346.palette.components.PaletteCarouselSection
import com.cs346.palette.components.rememberPagedItems
import com.cs346.palette.domain.ClothingItem
import com.cs346.palette.domain.ClothingItemRepository


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorModal(
    clothingItemName: String,
    items: List<CarouselItem>,
    loadMore: () -> Unit,
    onClose: () -> Unit,
) {
    val modalState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentIndex by remember { mutableStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = modalState,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(0.4f)
        ) {
            PaletteCarouselSection(
                clothingItemName,
                items,
                listOf(),
                loadMore
            ) { centeredItem -> currentIndex = centeredItem }
            // todo : use the current index for selection
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onClose,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = "Select",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.background
                )
            }
        }
    }
}
