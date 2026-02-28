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
        // Adding some initial mock data
        val mockUUID1 = UUID.randomUUID()
        val mockUUID2 = UUID.randomUUID()

        palettes.add(
            Palette(
                uuid = mockUUID1,
                colors = PaletteColors(
                    primary = listOf(0xFFD0BCFFL, 0xFFCCC2DCL), // Purple80, PurpleGrey80
                    secondary = listOf(0xFFEFB8C8L) // Pink80
                ),
                metadata = mapOf("name" to "Pastel Dream", "favorite" to "true")
            )
        )

        palettes.add(
            Palette(
                uuid = mockUUID2,
                colors = PaletteColors(
                    primary = listOf(0xFF6650a4L, 0xFF625b71L), // Purple40, PurpleGrey40
                    secondary = listOf(0xFF7D5260L) // Pink40
                ),
                metadata = mapOf("name" to "Deep Tones", "favorite" to "false")
            )
        )
    }

    override fun getRange(
        start: Int,
        size: Int,
        sortBy: String?,
        filterBy: PaletteColors?
    ): List<Palette> {
        var filteredList = if (filterBy != null) {
            palettes.filter { it.colors == filterBy }
        } else {
            palettes
        }

        // Basic sorting example (by name in metadata)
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

    override fun getPalette(uuid: UUID): Palette? {
        return palettes.find { it.uuid == uuid }
    }

    override fun getColors(uuid: UUID): PaletteColors? {
        return palettes.find { it.uuid == uuid }?.colors
    }

    override fun createPalette(paletteObject: PaletteColors): UUID {
        val newUuid = UUID.randomUUID()
        palettes.add(Palette(uuid = newUuid, colors = paletteObject))
        return newUuid
    }

    override fun setPaletteMeta(uuid: UUID, metadata: Map<String, String>) {
        val index = palettes.indexOfFirst { it.uuid == uuid }
        if (index != -1) {
            val existingPalette = palettes[index]
            palettes[index] = existingPalette.copy(metadata = metadata)
        }
    }
}
