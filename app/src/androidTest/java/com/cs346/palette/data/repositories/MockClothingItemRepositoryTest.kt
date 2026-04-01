package com.cs346.palette.data.repositories

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cs346.palette.domain.ClothingItemCategory
import com.cs346.palette.domain.ClothingItemRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Before
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

val scope = CoroutineScope(Dispatchers.IO)
@RunWith(AndroidJUnit4::class)
class MockClothingItemRepositoryTest {

    private lateinit var context: Context
    private lateinit var clothingRepo: MockClothingItemRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        clothingRepo = MockClothingItemRepository(context)
    }

    @Test
    fun getRange_returnsRequestedNumberOfItems() {
        scope.launch {
            val result = clothingRepo.getRange(
                start = 0,
                size = 5,
                sortBy = null,
                ascending = true,
                category = null
            )

            assertEquals(5, result.size)
        }
    }

    @Test
    fun getRange_returnsEmptyListWhenStartPastEnd() {
        scope.launch {
            val result = clothingRepo.getRange(
                start = 999,
                size = 5,
                sortBy = null,
                ascending = true,
                category = null
            )

            assertTrue(result.isEmpty())
        }
    }
    @Test
    fun getRange_filtersByCategory() {
        scope.launch {
            val result = clothingRepo.getRange(
                start = 0,
                size = 20,
                sortBy = null,
                ascending = true,
                category = ClothingItemCategory.HAT.name
            )

            assertTrue(result.isNotEmpty())
            assertTrue(result.all { it.metadata["category"] == ClothingItemCategory.HAT.name })
        }
    }

    @Test
    fun getRange_sortsByPrimaryColorAscending() {
        scope.launch {
            val result = clothingRepo.getRange(
                start = 0,
                size = 50,
                sortBy = "primary_color",
                ascending = true,
                category = null
            )

            val colors = result.map { it.primaryColor ?: Long.MIN_VALUE }
            assertEquals(colors.sorted(), colors)
        }
    }

    @Test
    fun getRange_sortsByPrimaryColorDescending() {
        scope.launch {
            val result = clothingRepo.getRange(
                start = 0,
                size = 50,
                sortBy = "updated_at",
                ascending = false,
                category = null
            )

            val colors = result.map { it.primaryColor ?: Long.MIN_VALUE }
            assertEquals(colors.sortedDescending(), colors)
        }
    }

    @Test
    fun getRange_sortsByCategoryAscending() {
        scope.launch {
            val result = clothingRepo.getRange(
                start = 0,
                size = 50,
                sortBy = "category",
                ascending = true,
                category = null
            )

            val categories = result.map { it.metadata["category"] ?: "" }
            assertEquals(categories.sorted(), categories)
        }
    }

    @Test
    fun getClothingItem_returnsCorrectItem() {
        scope.launch {
            val item = clothingRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                ascending = true,
                category = null
            ).first()

            val found = clothingRepo.getClothingItem(item.id)

            assertNotNull(found)
            assertEquals(item.id, found?.id)
            assertEquals(item.imageURL, found?.imageURL)
            assertEquals(item.primaryColor, found?.primaryColor)
            assertEquals(item.metadata, found?.metadata)
        }
    }

    @Test
    fun getClothingItem_returnsNullForMissingId() {
        scope.launch {
            val found = clothingRepo.getClothingItem(UUID.randomUUID())
            assertNull(found)
        }
    }

    @Test
    fun createClothingItem_addsNewItemAtFrontAndSavesFile() {
        scope.launch {
            val bitmap = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)

            val newId = clothingRepo.createClothingItem(bitmap)

            val firstItem = clothingRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                ascending = true,
                category = null
            ).first()

            assertEquals(newId, firstItem.id)
            assertNull(firstItem.primaryColor)
            assertTrue(firstItem.metadata.isEmpty())
            assertTrue(File(firstItem.imageURL).exists())
        }
    }

    @Test
    fun setClothingItemMeta_updatesPrimaryColorAndMetadata() {
        scope.launch {
            val item = clothingRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                ascending = true,
                category = null
            ).first()

            clothingRepo.setClothingItemMeta(
                id = item.id,
                primaryColor = 0xFF123456L,
                metadata = mapOf(
                    "favourite" to "false",
                    "note" to "updated"
                )
            )

            val updated = clothingRepo.getClothingItem(item.id)

            assertNotNull(updated)
            assertEquals(0xFF123456L, updated?.primaryColor)
            assertEquals("false", updated?.metadata?.get("favourite"))
            assertEquals("updated", updated?.metadata?.get("note"))
        }
    }

    @Test
    fun setClothingItemMeta_keepsOldPrimaryColorWhenNullPassed() {
        scope.launch {
            val item = clothingRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                ascending = true,
                category = null
            ).first()

            val oldColor = item.primaryColor

            clothingRepo.setClothingItemMeta(
                id = item.id,
                primaryColor = null,
                metadata = mapOf("note" to "only metadata changed")
            )

            val updated = clothingRepo.getClothingItem(item.id)

            assertEquals(oldColor, updated?.primaryColor)
            assertEquals("only metadata changed", updated?.metadata?.get("note"))
        }
    }

    @Test
    fun setClothingItemMeta_doesNothingForMissingId() {
        scope.launch {
            val missingId = UUID.randomUUID()

            clothingRepo.setClothingItemMeta(
                id = missingId,
                primaryColor = 0xFF123456L,
                metadata = mapOf("note" to "should not exist")
            )

            val found = clothingRepo.getClothingItem(missingId)
            assertNull(found)
        }
    }

    @Test
    fun deleteClothingItem_removesExistingItem() {
        scope.launch {
            val item = clothingRepo.getRange(
                start = 0,
                size = 1,
                sortBy = null,
                ascending = true,
                category = null
            ).first()

            val deleted = clothingRepo.deleteClothingItem(item.id)

            assertTrue(deleted)
            assertNull(clothingRepo.getClothingItem(item.id))
        }
    }

    @Test
    fun deleteClothingItem_returnsFalseForMissingItem() {
        scope.launch {
            val deleted = clothingRepo.deleteClothingItem(UUID.randomUUID())
            assertFalse(deleted)
        }
    }
}