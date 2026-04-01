package com.cs346.palette.data.repositories

import com.cs346.palette.domain.PaletteColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Before
import org.junit.Ignore
import org.junit.Test
import java.util.UUID

val scope = CoroutineScope(Dispatchers.Unconfined)

class MockPaletteRepositoryTest {

    private lateinit var palettesRepo: MockPaletteRepository

    @Before
    fun setup() {
        palettesRepo = MockPaletteRepository()
    }

    @Test
    fun getRange_returnsRequestedNumberOfPalettes() {
        scope.launch {
            val result = palettesRepo.getRange(
                start = 0,
                size = 3,
                sortBy = null,
                filterBy = null
            )
            assertEquals(3, result.size)
        }
    }

    @Test
    fun getRange_returnsEmptyListWhenStartPastEnd() {
        scope.launch {
            val result = palettesRepo.getRange(
                start = 999,
                size = 5,
                sortBy = null,
                filterBy = null
            )

            assertTrue(result.isEmpty())
        }
    }

    @Test
    fun getRange_sortsByName() {
        scope.launch {
            val result = palettesRepo.getRange(
                start = 0,
                size = 20,
                sortBy = "name",
                filterBy = null
            )

            val names = result.map { it.metadata["name"] ?: "" }
            assertEquals(names.sorted(), names)
        }
    }

    @Test
    fun getRange_filtersByColors() {
        scope.launch {
            val firstPalette = palettesRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                filterBy = null
            ).first()

            val result = palettesRepo.getRange(
                start = 0,
                size = 20,
                sortBy = null,
            )

            assertTrue(result.isNotEmpty())
            assertTrue(result.all { it.colors == firstPalette.colors })
        }
    }

    @Test
    fun getPalette_returnsCorrectPalette() {
        scope.launch {
            val palette = palettesRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                filterBy = null
            ).first()

            val found = palettesRepo.getPalette(palette.uuid)

            assertNotNull(found)
            assertEquals(palette.uuid, found?.uuid)
            assertEquals(palette.colors, found?.colors)
            assertEquals(palette.metadata, found?.metadata)
        }
    }

    @Test
    fun getPalette_returnsNullForMissingId() {
        scope.launch {
            val found = palettesRepo.getPalette(UUID.randomUUID())
            assertNull(found)
        }
    }

    @Test
    fun getColors_returnsCorrectColors() {
        scope.launch {
            val palette = palettesRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                filterBy = null
            ).first()

            val colors = palettesRepo.getColors(palette.uuid)

            assertEquals(palette.colors, colors)
        }
    }


    @Test
    fun getColors_returnsNullForMissingId() {
        scope.launch {
            val colors = palettesRepo.getColors(UUID.randomUUID())
            assertNull(colors)
        }
    }

    @Test
    fun setColors_updatesPaletteColors() {
        scope.launch {
            val palette = palettesRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                filterBy = null
            ).first()

            val newColors = PaletteColors(
                primary = listOf(0xFF111111L, 0xFF222222L),
                secondary = listOf(0xFF333333L)
            )

            palettesRepo.setColors(palette.uuid, newColors)

            val updated = palettesRepo.getPalette(palette.uuid)
            assertEquals(newColors, updated?.colors)
        }
    }

    @Test
    fun setColors_doesNothingForMissingId() {
        scope.launch {
            val missingId = UUID.randomUUID()
            val newColors = PaletteColors(
                primary = listOf(0xFF111111L),
                secondary = listOf(0xFF222222L)
            )

            palettesRepo.setColors(missingId, newColors)

            val found = palettesRepo.getPalette(missingId)

            assertNull(found)
        }
    }

    @Test
    fun createPalette_addsNewPaletteAtFront() {
        scope.launch {
            val newColors = PaletteColors(
                primary = listOf(0xFF111111L, 0xFF222222L),
                secondary = listOf(0xFF333333L)
            )

            val newId = palettesRepo.createPalette(newColors)

            val firstPalette = palettesRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                filterBy = null
            ).first()

            assertEquals(newId, firstPalette.uuid)
            assertEquals(newColors, firstPalette.colors)
            assertTrue(firstPalette.metadata.isEmpty())
        }
    }

    @Test
    fun setPaletteMeta_replacesMetadata() {
        scope.launch {
            val palette = palettesRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                filterBy = null
            ).first()

            val newMetadata = mapOf(
                "name" to "Updated Palette",
                "favorite" to "false"
            )

            palettesRepo.setPaletteMeta(palette.uuid, newMetadata)

            val updated = palettesRepo.getPalette(palette.uuid)

            assertNotNull(updated)
            assertEquals(newMetadata, updated?.metadata)
        }
    }

    @Test
    fun setPaletteMeta_doesNothingForMissingUUUID() {
        scope.launch {
            val missingUUID = UUID.randomUUID()

            palettesRepo.setPaletteMeta(
                missingUUID,
                mapOf("name" to "Should Not Exist")
            )

            val found = palettesRepo.getPalette(missingUUID)
            assertNull(found)
        }
    }

    @Test
    fun deletePalette_removesExistingPalette() {
        scope.launch {
            val palette = palettesRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                filterBy = null
            ).first()

            val deleted = palettesRepo.deletePalette(palette.uuid)

            assertTrue(deleted)
            assertNull(palettesRepo.getPalette(palette.uuid))
        }
    }

    @Test
    fun deletePalette_returnsFalseForMissingPalette() {
        scope.launch {
            val deleted = palettesRepo.deletePalette(UUID.randomUUID())
            assertFalse(deleted)
        }
    }
}