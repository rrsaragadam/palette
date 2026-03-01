package com.cs346.palette.domain

import java.util.UUID

data class Outfit(
    val id: UUID,
    val clothingItemIds: List<UUID>,
    val paletteId: UUID,
    val metadata: Map<String, String> = emptyMap(),
)

