package com.cs346.palette.domain

import java.util.UUID

/**
 * primary: max 2 colors
 * secondary: max 3 colours
 * Colours are represented as ARGB Long values.
 */
data class PaletteColors(
    val primary: List<Long>,
    val secondary: List<Long>
)

data class Palette(
    val uuid: UUID,
    val colors: PaletteColors,
    val metadata: Map<String, String> = emptyMap()
)
