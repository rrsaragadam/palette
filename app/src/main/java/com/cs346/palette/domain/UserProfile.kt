package com.cs346.palette.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class UserProfile(
    @Serializable(with = UUIDSerializer::class)
    val id: UUID,
    val name: String,
    @SerialName("pfp_url")
    val pfpUrl: String? = null,
    val bio: String,
    @SerialName("created_at")
    val createdAt: String? = null,
    val metadata: Map<String, String> = emptyMap()
)
