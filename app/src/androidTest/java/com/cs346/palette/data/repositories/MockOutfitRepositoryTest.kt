package com.cs346.palette.data.repositories

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.OutfitRepository
import org.junit.Assert
import org.junit.Before
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@Ignore("Temporarily disabled")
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
        val result = outfitsRepo.getRange(
            start = 0,
            size = 5,
            sortBy = null,
            ascending = true
        )

        Assert.assertEquals(5, result.size)
    }

    @Test
    fun getRange_returnsEmptyListWhenStartPastEnd() {
        val result = outfitsRepo.getRange(
            start = 999,
            size = 5,
            sortBy = null,
            ascending = true
        )

        Assert.assertTrue(result.isEmpty())
    }

    @Test
    fun getRange_sortsByMetadataNameAscending() {
        val result = outfitsRepo.getRange(
            start = 0,
            size = 100,
            sortBy = OutfitRepository.SortableAttribute.META_NAME,
            ascending = true
        )

        val names = result.map { it.metadata["name"] ?: "" }
        Assert.assertEquals(names.sorted(), names)
    }

    @Test
    fun getRange_sortsByMetadataOccasionAscending() {
        val result = outfitsRepo.getRange(
            start = 0,
            size = 100,
            sortBy = OutfitRepository.SortableAttribute.META_OCCASION,
            ascending = true
        )

        val occasions = result.map { it.metadata["occasion"] ?: "" }
        Assert.assertEquals(occasions.sorted(), occasions)
    }

    @Test
    fun getRange_sortsByMetadataNameDescending() {
        val result = outfitsRepo.getRange(
            start = 0,
            size = 100,
            sortBy = OutfitRepository.SortableAttribute.META_NAME,
            ascending = false
        )

        val names = result.map { it.metadata["name"] ?: "" }
        Assert.assertEquals(names.sortedDescending(), names)
    }

    @Test
    fun getClothingItems_returnsCorrectItemsForOutfit() {
        val outfit = outfitsRepo.getRange(
            start = 0,
            size = 1,
            sortBy = null,
            ascending = true
        ).first()

        val clothingIds = outfitsRepo.getClothingItems(outfit.id)

        Assert.assertEquals(outfit.clothingItemIds, clothingIds)
        Assert.assertEquals(4, clothingIds.size)
    }

    @Test
    fun getClothingItems_returnsEmptyListForMissingOutfit() {
        val clothingIds = outfitsRepo.getClothingItems(UUID.randomUUID())
        Assert.assertTrue(clothingIds.isEmpty())
    }

    @Test
    fun createOutfit_addsOutfitAtFront() {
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
            ascending = true
        ).first()

        Assert.assertEquals(newOutfitId, firstOutfit.id)
        Assert.assertEquals(listOf(hatId, shirtId, pantsId, shoesId), firstOutfit.clothingItemIds)
        Assert.assertEquals(paletteId, firstOutfit.paletteId)
        Assert.assertTrue(firstOutfit.metadata.isEmpty())
    }

    @Test
    fun setOutfitMeta_updatesMetadata() {
        val outfit = outfitsRepo.getRange(
            start = 0,
            size = 1,
            sortBy = null,
            ascending = true
        ).first()

        outfitsRepo.setOutfitMeta(
            outfit.id,
            mapOf("name" to "Custom Outfit", "occasion" to "Party")
        )

        val updated = outfitsRepo.getRange(
            start = 0,
            size = 100,
            sortBy = null,
            ascending = true
        ).find { it.id == outfit.id }

        Assert.assertNotNull(updated)
        Assert.assertEquals("Custom Outfit", updated?.metadata?.get("name"))
        Assert.assertEquals("Party", updated?.metadata?.get("occasion"))
    }

    @Test
    fun setOutfitMeta_doesNothingWhenMetadataIsNull() {
        val outfit = outfitsRepo.getRange(
            start = 0,
            size = 1,
            sortBy = null,
            ascending = true
        ).first()

        val before = outfit.metadata

        outfitsRepo.setOutfitMeta(outfit.id, null)

        val after = outfitsRepo.getRange(
            start = 0,
            size = 100,
            sortBy = null,
            ascending = true
        ).find { it.id == outfit.id }

        Assert.assertEquals(before, after?.metadata)
    }

    @Test
    fun getPalette_returnsCorrectPaletteUUID() {
        val outfit = outfitsRepo.getRange(
            start = 0,
            size = 1,
            sortBy = null,
            ascending = true
        ).first()

        val paletteUUID = outfitsRepo.getPalette(outfit.id)

        Assert.assertEquals(outfit.paletteId, paletteUUID)
    }

    @Test
    fun getPalette_returnsNullForMissingOutfit() {
        val paletteId = outfitsRepo.getPalette(UUID.randomUUID())
        Assert.assertNull(paletteId)
    }

    @Test
    fun setPalette_updatesPaletteId() {
        val outfit = outfitsRepo.getRange(
            start = 0,
            size = 1,
            sortBy = null,
            ascending = true
        ).first()

        val newPaletteId = palettesRepo.getRange(1, 1, null, null).first().uuid

        outfitsRepo.setPalette(outfit.id, newPaletteId)

        val updatedPaletteId = outfitsRepo.getPalette(outfit.id)
        Assert.assertEquals(newPaletteId, updatedPaletteId)
    }

    @Test
    fun deleteOutfit_removesExistingOutfit() {
        val outfit = outfitsRepo.getRange(
            start = 0,
            size = 1,
            sortBy = null,
            ascending = true
        ).first()

        val deleted = outfitsRepo.deleteOutfit(outfit.id)

        Assert.assertTrue(deleted)
        Assert.assertNull(outfitsRepo.getPalette(outfit.id))
    }

    @Test
    fun deleteOutfit_returnsFalseForMissingOutfit() {
        val deleted = outfitsRepo.deleteOutfit(UUID.randomUUID())
        Assert.assertFalse(deleted)
    }
}