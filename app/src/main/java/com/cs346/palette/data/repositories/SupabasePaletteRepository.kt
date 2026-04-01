package com.cs346.palette.data.repositories

import com.cs346.palette.domain.Palette
import com.cs346.palette.domain.PaletteColors
import com.cs346.palette.domain.PaletteRepository
import com.cs346.palette.domain.PaletteComponents
import com.cs346.palette.domain.PaletteMetaUpdate
import com.cs346.palette.domain.Palettes
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Supabase-backed implementation of PaletteRepository.
 *
 * Assumes:
 * - A "palettes" table matching the Palettes DTO
 * - A "palette_components" table matching the PaletteComponents DTO
 * - Supabase client is configured elsewhere and injected here
 *
 * Notes:
 * - One domain Palette is composed from:
 *      1 row in palettes
 *      N rows in palette_components
 * - `metadata["name"]` maps to the top-level `name` column
 * - `metadata["favorite"]` maps to the top-level `is_favourite` column
 * - all remaining metadata stays inside the metadata JSON/map column
 *
 * You may need small syntax tweaks depending on your supabase-kt version.
 */
class SupabasePaletteRepository(
    private val supabase: SupabaseClient,
    private val profileId: UUID?
) : PaletteRepository {
    init {
        seedDatabaseIfNeeded()
    }

    private fun seedDatabaseIfNeeded() {

        val seedPalettes = listOf(
            Pair(
                PaletteColors(
                    primary = listOf(0xFFFF0000L, 0xFF000000L),
                    secondary = listOf(0xFFFFFFFFL)
                ),
                mapOf(
                    "name" to "Red Black White",
                    "favorite" to "true",
                    "owner" to "Palette"
                )
            ),
            Pair(
                PaletteColors(
                    primary = listOf(0xFF0000FFL, 0xFFFFFFFFL),
                    secondary = listOf(0xFF000000L)
                ),
                mapOf(
                    "name" to "Blue White Black",
                    "favorite" to "false",
                    "owner" to "Palette"
                )
            ),
            Pair(
                PaletteColors(
                    primary = listOf(0xFF00FF00L, 0xFF000000L),
                    secondary = listOf(0xFFFFFF00L)
                ),
                mapOf(
                    "name" to "Green Black Yellow",
                    "favorite" to "true",
                    "owner" to "Palette"
                )
            ),
            Pair(
                PaletteColors(
                    primary = listOf(0xFFFFFFFFL, 0xFF000000L),
                    secondary = listOf(0xFFFF0000L)
                ),
                mapOf(
                    "name" to "White Black Red",
                    "favorite" to "false",
                    "owner" to "Palette"
                )
            )
        )

        val fillDatabase = false

        if (!fillDatabase) return

        CoroutineScope(Dispatchers.IO).launch {
            seedPalettes.forEachIndexed { index, (paletteColors, metadata) ->
                try {
                    println("Adding seed palette $index")

                    val id = createPalette(paletteColors)

                    setPaletteMeta(
                        uuid = id,
                        metadata = metadata
                    )

                    println("Seeded palette $index")
                } catch (e: Exception) {
                    println("Failed to seed palette $index: ${e.message}")
                    e.printStackTrace()
                }
            }

            println("Done seeding palettes")
        }
    }

    override suspend fun getRange(
        start: Int,
        size: Int,
        sortBy: String?,
        filterBy: String?
    ): List<Palette> {

        val paletteRows = supabase
            .from("palettes")
            .select {
                when (filterBy) {
                    "User" -> {
                        filter {
                            eq("profile_id", profileId.toString())
                            eq("metadata->>owner", "User")
                        }
                    }
                    "favourite" -> {
                        filter {
                            eq("profile_id", profileId.toString())
                            eq("is_favourite", true)
                        }
                    }
                    else -> {
                        filter {
                            eq("metadata->>owner", "Palette")
                        }
                    }
                }

                when (sortBy) {
                    "name" -> order("name", order = Order.ASCENDING)
                    "name_desc" -> order("name", order = Order.DESCENDING)
                    "updated_at" -> order("updated_at", order = Order.DESCENDING)
                    "updated_at_asc" -> order("updated_at", order = Order.ASCENDING)
                    else -> order("updated_at", order = Order.DESCENDING)
                }

                range(start.toLong(), (start + size - 1).toLong())
            }
            .decodeList<Palettes>()
            .distinctBy { it.id }

        if (paletteRows.isEmpty()) return emptyList()

        val paletteIds = paletteRows.map { it.id }

        val componentRows = supabase
            .from("palette_components")
            .select {
                filter {
                    isIn("palette_id", paletteIds.map { it.toString() })
                }
            }
            .decodeList<PaletteComponents>()
            .distinctBy { it.id }

        val componentsByPalette = componentRows.groupBy { it.paletteId }

        return paletteRows.map { paletteRow ->
            paletteRow.toDomain(componentsByPalette[paletteRow.id].orEmpty())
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

        if (normalizedTargetColors.isEmpty() || filterBy != "User" || profileId == null) {
            return getRange(start, size, null, filterBy)
        }

        val params = buildJsonObject {
            put("p_profile_id", profileId.toString())
            put("p_threshold", threshold_palette_component)
            put("p_limit", size)
            put("p_offset", start)

            put(
                "p_target_colors",
                buildJsonArray {
                    normalizedTargetColors.forEach { color ->
                        val (r, g, b) = rgbFromArgbLong(color)
                        add(
                            buildJsonArray {
                                add(r)
                                add(g)
                                add(b)
                            }
                        )
                    }
                }
            )
        }

        val paletteRows = supabase.postgrest.rpc(
            function = "search_palettes_by_target_colors",
            parameters = params
        ).decodeList<Palettes>()
            .distinctBy { it.id }

        if (paletteRows.isEmpty()) return emptyList()

        val paletteIds = paletteRows.map { it.id }

        val componentRows = supabase
            .from("palette_components")
            .select {
                filter {
                    isIn("palette_id", paletteIds.map { it.toString() })
                }
            }
            .decodeList<PaletteComponents>()
            .distinctBy { it.id }

        val componentsByPalette = componentRows.groupBy { it.paletteId }

        return paletteRows.map { paletteRow ->
            paletteRow.toDomain(componentsByPalette[paletteRow.id].orEmpty())
        }
    }

    override suspend fun getPalette(uuid: UUID): Palette? {
        val paletteRow = supabase
            .from("palettes")
            .select {
                filter {
                    eq("id", uuid.toString())

                    or {
                        eq("profile_id", profileId.toString())
                        eq("metadata->>owner", "Palette")
                    }
                }
            }
            .decodeSingleOrNull<Palettes>()
            ?: return null

        val componentRows = supabase
            .from("palette_components")
            .select {
                filter {
                    eq("palette_id", uuid.toString())
                }
            }
            .decodeList<PaletteComponents>()

        return paletteRow.toDomain(componentRows)
    }

    override suspend fun getColors(uuid: UUID): PaletteColors? {
        return getPalette(uuid)?.colors
    }

    override suspend fun setColors(uuid: UUID, colors: PaletteColors) {
        // Replace all existing components for this palette
        supabase
            .from("palette_components")
            .delete {
                filter {
                    eq("palette_id", uuid.toString())
                }
            }

        val newComponents = buildComponentRows(uuid, colors)

        if (newComponents.isNotEmpty()) {
            supabase
                .from("palette_components")
                .insert(newComponents)
        }
    }

    override suspend fun createPalette(paletteObject: PaletteColors): UUID {
        val newUuid = UUID.randomUUID()

        val paletteRow = Palettes(
            id = newUuid,
            profileId = profileId,
            name = null,
            isFavourite = false,
            metadata = emptyMap()
        )

        supabase
            .from("palettes")
            .insert(paletteRow)

        val components = buildComponentRows(newUuid, paletteObject)
        if (components.isNotEmpty()) {
            supabase
                .from("palette_components")
                .insert(components)
        }

        return newUuid
    }

    override suspend fun setPaletteMeta(uuid: UUID, metadata: Map<String, String>) {
        val update = PaletteMetaUpdate(
            name = metadata["name"],
            isFavourite = metadata["favorite"]?.toBooleanStrictOrNull() ?: false,
            metadata = metadata
        )

        supabase
            .from("palettes")
            .update(update) {
                filter {
                    eq("id", uuid.toString())
                    eq("profile_id", profileId.toString())
                }
            }
    }

    override suspend fun deletePalette(uuid: UUID): Boolean {
        // delete children first
        supabase
            .from("palette_components")
            .delete {
                filter {
                    eq("palette_id", uuid.toString())
                }
            }

        val deleted = supabase
            .from("palettes")
            .delete {
                filter {
                    eq("id", uuid.toString())
                    eq("profile_id", profileId.toString())
                }
            }

        return deleted.data.isNotEmpty()
    }

    // HELPERS

    private fun Palettes.toDomain(components: List<PaletteComponents>): Palette {
        val grouped = components
            .distinctBy { it.id }
            .groupBy { it.colorType }

        val primary = grouped["primary"]
            .orEmpty()
            .distinctBy { it.hexCode }
            .map { hexToColorLong(it.hexCode) }

        val secondary = grouped["secondary"]
            .orEmpty()
            .distinctBy { it.hexCode }
            .map { hexToColorLong(it.hexCode) }

        val mergedMetadata = metadata.toMutableMap().apply {
            name?.let { put("name", it) }
            put("favorite", isFavourite.toString())
            updatedAt?.let { put("updatedAt", it) }
        }

        return Palette(
            uuid = id,
            colors = PaletteColors(
                primary = primary,
                secondary = secondary
            ),
            metadata = mergedMetadata
        )
    }

    private fun buildComponentRows(
        paletteId: UUID,
        colors: PaletteColors
    ): List<PaletteComponents> {
        val primaryComponents = colors.primary.map { color ->
            PaletteComponents(
                id = UUID.randomUUID(),
                paletteId = paletteId,
                hexCode = colorLongToHex(color),
                colorCube = paletteColorsToColorCube(color),
                colorType = "primary",
                metadata = emptyMap()
            )
        }

        val secondaryComponents = colors.secondary.map { color ->
            PaletteComponents(
                id = UUID.randomUUID(),
                paletteId = paletteId,
                hexCode = colorLongToHex(color),
                colorCube = paletteColorsToColorCube(color),
                colorType = "secondary",
                metadata = emptyMap()
            )
        }

        return primaryComponents + secondaryComponents
    }

    fun hexToColorLong(hex: String): Long {
        val cleaned = hex.removePrefix("#").uppercase()

        val normalized = when {
            cleaned.length == 6 -> "FF$cleaned"
            cleaned.length == 8 -> cleaned
            cleaned.length == 16 -> cleaned.takeLast(8)
            else -> throw IllegalArgumentException("Invalid hex color: $hex")
        }

        return normalized.toLong(16)
    }

    private fun colorLongToHex(color: Long): String {
        val argb = color and 0xFFFFFFFFL
        return "#%08X".format(argb)
    }

    private fun rgbFromArgbLong(color: Long): Triple<Int, Int, Int> {
        val argb = color.toInt()
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return Triple(r, g, b)
    }
}

fun paletteColorsToColorCube(color: Long): String {
    val argb = color.toInt()
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return "($r,$g,$b)"
}