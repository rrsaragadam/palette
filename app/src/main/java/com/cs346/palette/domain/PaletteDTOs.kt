package com.cs346.palette.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Palettes(
    @Serializable(with = UUIDSerializer::class)
    val id: UUID,
    @Serializable(with = UUIDSerializer::class)
    @SerialName("profile_id")
    val profileId: UUID?,
    val name: String? = null,
    @SerialName("is_favourite")
    val isFavourite: Boolean = false,
    @SerialName("updated_at")
    val updatedAt: String? = null,
    val metadata: Map<String, String>
)

@Serializable
data class PaletteComponents(
    @Serializable(with = UUIDSerializer::class)
    val id: UUID,
    @Serializable(with = UUIDSerializer::class)
    @SerialName("palette_id")
    val paletteId: UUID?,
    @SerialName("hex_code")
    val hexCode: String,
    @SerialName("color_cube")
    val colorCube: List<Int>? = null,
    @SerialName("color_type")
    val colorType: String,
    val metadata: Map<String, String>
)

@Serializable
data class PaletteMetaUpdate(
    val name: String? = null,
    @SerialName("is_favourite")
    val isFavourite: Boolean,
    val metadata: Map<String, String>
)
