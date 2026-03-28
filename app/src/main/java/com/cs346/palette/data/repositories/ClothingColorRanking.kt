package com.cs346.palette.data.repositories

import com.cs346.palette.domain.ClothingItem

internal fun rankClothingItemsByTargetColor(
    items: List<ClothingItem>,
    targetColor: Long
): List<ClothingItem> =
    items.sortedWith(
        compareBy<ClothingItem> { item -> colorDistanceScore(item.primaryColor, targetColor) }
            .thenByDescending { it.primaryColor != null }
    )

private fun colorDistanceScore(itemColor: Long?, targetColor: Long): Long {
    if (itemColor == null) return Long.MAX_VALUE

    val ir = (itemColor.toInt() shr 16) and 0xFF
    val ig = (itemColor.toInt() shr 8) and 0xFF
    val ib = itemColor.toInt() and 0xFF

    val tr = (targetColor.toInt() shr 16) and 0xFF
    val tg = (targetColor.toInt() shr 8) and 0xFF
    val tb = targetColor.toInt() and 0xFF

    val dr = ir - tr
    val dg = ig - tg
    val db = ib - tb

    return (dr * dr + dg * dg + db * db).toLong()
}