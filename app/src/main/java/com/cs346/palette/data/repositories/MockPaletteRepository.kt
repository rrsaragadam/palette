package com.cs346.palette.data.repositories

import com.cs346.palette.domain.Palette
import com.cs346.palette.domain.PaletteColors
import com.cs346.palette.domain.PaletteRepository
import java.util.UUID

/**
 * A mock implementation of PaletteRepository using an in-memory list.
 * for testing before db connection
 */
class MockPaletteRepository : PaletteRepository {
    private val palettes = mutableListOf<Palette>()

    init {
        val mockUUID1 = UUID.randomUUID()
        val mockUUID2 = UUID.randomUUID()
        val mockUUID3 = UUID.randomUUID()
        val mockUUID4 = UUID.randomUUID()
        val mockUUID5 = UUID.randomUUID()
        val mockUUID6 = UUID.randomUUID()
        val mockUUID7 = UUID.randomUUID()

        palettes.add(
            Palette(
                uuid = mockUUID1,
                colors = PaletteColors(
                    primary = listOf(0xFFD0BCFFL, 0xFFCCC2DCL),
                    secondary = listOf(0xFFEFB8C8L)
                ),
                metadata = mapOf("name" to "Pastel Dream", "favorite" to "true", "owner" to "Palette")
            )
        )

        palettes.add(
            Palette(
                uuid = mockUUID2,
                colors = PaletteColors(
                    primary = listOf(0xFF6650A4L, 0xFF625B71L),
                    secondary = listOf(0xFF7D5260L)
                ),
                metadata = mapOf("name" to "Deep Tones", "favorite" to "false", "owner" to "Palette")
            )
        )

        palettes.add(
            Palette(
                uuid = mockUUID3,
                colors = PaletteColors(
                    primary = listOf(0xFFB3E5FCL, 0xFF81D4FAL),
                    secondary = listOf(0xFF4FC3F7L)
                ),
                metadata = mapOf("name" to "Ocean Breeze", "favorite" to "false", "owner" to "Palette")
            )
        )

        palettes.add(
            Palette(
                uuid = mockUUID4,
                colors = PaletteColors(
                    primary = listOf(0xFFC8E6C9L, 0xFFA5D6A7L),
                    secondary = listOf(0xFF66BB6AL)
                ),
                metadata = mapOf("name" to "Forest Light", "favorite" to "true", "owner" to "Palette")
            )
        )

        palettes.add(
            Palette(
                uuid = mockUUID5,
                colors = PaletteColors(
                    primary = listOf(0xFFFFF9C4L, 0xFFFFF59DL),
                    secondary = listOf(0xFFFFEE58L)
                ),
                metadata = mapOf("name" to "Sunny Glow", "favorite" to "false", "owner" to "Palette")
            )
        )

        palettes.add(
            Palette(
                uuid = mockUUID6,
                colors = PaletteColors(
                    primary = listOf(0xFFFFCCBCL, 0xFFFFAB91L),
                    secondary = listOf(0xFFFF8A65L)
                ),
                metadata = mapOf("name" to "Coral Sunset", "favorite" to "true", "owner" to "Palette")
            )
        )

        palettes.add(
            Palette(
                uuid = mockUUID7,
                colors = PaletteColors(
                    primary = listOf(0xFFD7CCC8L, 0xFFBCAAA4L),
                    secondary = listOf(0xFFA1887FL)
                ),
                metadata = mapOf("name" to "Warm Neutrals", "favorite" to "false", "owner" to "Palette")
            )
        )
    }


    override suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: String?,
        filterBy: String?
    ): List<Palette> {
        var filteredList = if (filterBy != null) {
            palettes.filter { it.metadata["owner"] == filterBy }
        } else {
            palettes
        }

        if (sortBy == "name") {
            filteredList = filteredList.sortedBy { it.metadata["name"] ?: "" }
        }

        val end = (start + size).coerceAtMost(filteredList.size)
        return if (start < filteredList.size) {
            filteredList.subList(start, end)
        } else {
            emptyList()
        }
    }

    override suspend fun getRangeByTargetColors(
        start: Int,
        size: Int,
        targetColors: List<Long>,
        threshold_palette_component: Int,
        filterBy: String?
    ): List<Palette> {
        val normalizedTargetColors = targetColors.distinct()

        if (normalizedTargetColors.isEmpty()) {
            return getRange(start, size, null, filterBy)
        }

        var filteredList = if (filterBy != null) {
            palettes.filter { it.metadata["owner"] == filterBy }
        } else {
            palettes
        }

        filteredList = filteredList.filter { palette ->
            val paletteColors = (palette.colors.primary + palette.colors.secondary).distinct()

            normalizedTargetColors.all { targetColor ->
                paletteColors.any { paletteColor ->
                    colorDistanceSquared(paletteColor, targetColor) <= threshold_palette_component
                }
            }
        }

        val end = (start + size).coerceAtMost(filteredList.size)
        return if (start < filteredList.size) {
            filteredList.subList(start, end)
        } else {
            emptyList()
        }
    }

    private fun colorDistanceSquared(left: Long, right: Long): Int {
        val leftInt = left.toInt()
        val rightInt = right.toInt()

        val lr = (leftInt shr 16) and 0xFF
        val lg = (leftInt shr 8) and 0xFF
        val lb = leftInt and 0xFF

        val rr = (rightInt shr 16) and 0xFF
        val rg = (rightInt shr 8) and 0xFF
        val rb = rightInt and 0xFF

        val dr = lr - rr
        val dg = lg - rg
        val db = lb - rb

        return dr * dr + dg * dg + db * db
    }

    override suspend fun getPalette(uuid: UUID): Palette? {
        return palettes.find { it.uuid == uuid }
    }

    override suspend fun getColors(uuid: UUID): PaletteColors? {
        return palettes.find { it.uuid == uuid }?.colors
    }

    override suspend fun setColors(uuid: UUID, colors: PaletteColors) {
        val index = palettes.indexOfFirst { it.uuid == uuid }
        if (index != -1) {
            val existingPalette = palettes[index]
            palettes[index] = existingPalette.copy(colors = colors)
        }
    }

    override suspend fun createPalette(paletteObject: PaletteColors): UUID {
        val newUuid = UUID.randomUUID()
        palettes.add(0, Palette(uuid = newUuid, colors = paletteObject))
        return newUuid
    }

    override suspend fun setPaletteMeta(uuid: UUID, metadata: Map<String, String>) {
        val index = palettes.indexOfFirst { it.uuid == uuid }
        if (index != -1) {
            val existingPalette = palettes[index]
            palettes[index] = existingPalette.copy(metadata = metadata)
        }
    }

    override suspend fun deletePalette(uuid: UUID): Boolean {
        val index = palettes.indexOfFirst { it.uuid == uuid }
        if (index == -1) return false
        palettes.removeAt(index)
        return true
    }
}
