package com.cs346.palette.data.repositories

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.OutfitRepository
import kotlinx.coroutines.launch
import org.junit.Assert
import org.junit.Before
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class MockOutfitRepositoryTest {

    private lateinit var context: Context
    private lateinit var clothingRepo: MockClothingItemRepository
    private lateinit var palettesRepo: MockPaletteRepository
    private lateinit var outfitsRepo: MockOutfitRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        clothingRepo = MockClothingItemRepository(context)
        palettesRepo = MockPaletteRepository()
        outfitsRepo = MockOutfitRepository(clothingRepo, palettesRepo)
    }

    @Test
    fun getRange_returnsRequestedNumberOfOutfits() {
        scope.launch {
            val result = outfitsRepo.getRange(
                start = 0,
                size = 5,
                sortBy = null,
            )

            Assert.assertEquals(5, result.size)
        }
    }

    @Test
    fun getRange_returnsEmptyListWhenStartPastEnd() {
        scope.launch {
            val result = outfitsRepo.getRange(
                start = 999,
                size = 5,
                sortBy = null,
            )

            Assert.assertTrue(result.isEmpty())
        }
    }

    @Test
    fun getRange_sortsByMetadataNameAscending() {
        scope.launch {
            val result = outfitsRepo.getRange(
                start = 0,
                size = 100,
                sortBy = "tags",
            )

            val names = result.map { it.metadata["name"] ?: "" }
            Assert.assertEquals(names.sorted(), names)
        }
    }

    @Test
    fun getRange_sortsByMetadataOccasionAscending() {
        scope.launch {
            val result = outfitsRepo.getRange(
                start = 0,
                size = 100,
                sortBy = "updated_at",
            )

            val occasions = result.map { it.metadata["occasion"] ?: "" }
            Assert.assertEquals(occasions.sorted(), occasions)
        }
    }

    @Test
    fun getRange_sortsByMetadataNameDescending() {
        scope.launch {
            val result = outfitsRepo.getRange(
                start = 0,
                size = 100,
            )

            val names = result.map { it.metadata["name"] ?: "" }
            Assert.assertEquals(names.sortedDescending(), names)
        }
    }

    @Test
    fun getClothingItems_returnsCorrectItemsForOutfit() {
        scope.launch {
            val outfit = outfitsRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
            ).first()

            val clothingIds = outfitsRepo.getClothingItems(outfit.id)

            Assert.assertEquals(outfit.clothingItemIds, clothingIds)
            Assert.assertEquals(4, clothingIds.size)
        }
    }

    @Test
    fun getClothingItems_returnsEmptyListForMissingOutfit() {
        scope.launch {
            val clothingIds = outfitsRepo.getClothingItems(UUID.randomUUID())
            Assert.assertTrue(clothingIds.isEmpty())
        }
    }

    @Test
    fun createOutfit_addsOutfitAtFront() {
        scope.launch {
            val hatId = clothingRepo.getRange(0, 10, null, true, ClothingItemCategory.HAT.name).first().id
            val shirtId = clothingRepo.getRange(0, 10, null, true, ClothingItemCategory.SHIRT.name).first().id
            val pantsId = clothingRepo.getRange(0, 10, null, true, ClothingItemCategory.PANTS.name).first().id
            val shoesId = clothingRepo.getRange(0, 10, null, true, ClothingItemCategory.SHOES.name).first().id
            val paletteId = palettesRepo.getRange(0, 1, null, null).first().uuid

            val newOutfitId = outfitsRepo.createOutfit(
                clothingItems = listOf(hatId, shirtId, pantsId, shoesId),
                paletteId = paletteId
            )

            val firstOutfit = outfitsRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
            ).first()

            Assert.assertEquals(newOutfitId, firstOutfit.id)
            Assert.assertEquals(listOf(hatId, shirtId, pantsId, shoesId), firstOutfit.clothingItemIds)
            Assert.assertEquals(paletteId, firstOutfit.paletteId)
            Assert.assertTrue(firstOutfit.metadata.isEmpty())
        }
    }

    @Test
    fun setOutfitMeta_updatesMetadata() {
        scope.launch {
            val outfit = outfitsRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
            ).first()

            outfitsRepo.setOutfitMeta(
                outfit.id,
                mapOf("name" to "Custom Outfit", "occasion" to "Party")
            )

            val updated = outfitsRepo.getRange(
                start = 0,
                size = 100,
                sortBy = null,
            ).find { it.id == outfit.id }

            Assert.assertNotNull(updated)
            Assert.assertEquals("Custom Outfit", updated?.metadata?.get("name"))
            Assert.assertEquals("Party", updated?.metadata?.get("occasion"))
        }
    }

    @Test
    fun setOutfitMeta_doesNothingWhenMetadataIsNull() {
        scope.launch {
            val outfit = outfitsRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
            ).first()

            val before = outfit.metadata

            outfitsRepo.setOutfitMeta(outfit.id, null)

            val after = outfitsRepo.getRange(
                start = 0,
                size = 100,
                sortBy = null,
            ).find { it.id == outfit.id }

            Assert.assertEquals(before, after?.metadata)
        }
    }

    @Test
    fun getPalette_returnsCorrectPaletteUUID() {
        scope.launch {
            val outfit = outfitsRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
            ).first()

            val paletteUUID = outfitsRepo.getPalette(outfit.id)

            Assert.assertEquals(outfit.paletteId, paletteUUID)
        }
    }

    @Test
    fun getPalette_returnsNullForMissingOutfit() {
        scope.launch {
            val paletteId = outfitsRepo.getPalette(UUID.randomUUID())
            Assert.assertNull(paletteId)
        }
    }

    @Test
    fun setPalette_updatesPaletteId() {
        scope.launch {
            val outfit = outfitsRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
            ).first()

            val newPaletteId = palettesRepo.getRange(1, 1, null, null).first().uuid

            outfitsRepo.setPalette(outfit.id, newPaletteId)

            val updatedPaletteId = outfitsRepo.getPalette(outfit.id)
            Assert.assertEquals(newPaletteId, updatedPaletteId)
        }
    }

    @Test
    fun deleteOutfit_removesExistingOutfit() {
        scope.launch {
            val outfit = outfitsRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
            ).first()

            val deleted = outfitsRepo.deleteOutfit(outfit.id)

            Assert.assertTrue(deleted)
            Assert.assertNull(outfitsRepo.getPalette(outfit.id))
        }
    }

    @Test
    fun deleteOutfit_returnsFalseForMissingOutfit() {
        scope.launch {
            val deleted = outfitsRepo.deleteOutfit(UUID.randomUUID())
            Assert.assertFalse(deleted)
        }
    }
}