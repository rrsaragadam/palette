package com.cs346.palette.domain

import java.util.UUID

data class ClothingItem(
    val id: UUID,
    val imageURL: String,
    val primaryColor: Long?,
    val metadata: Map<String, String> = emptyMap(),
)

