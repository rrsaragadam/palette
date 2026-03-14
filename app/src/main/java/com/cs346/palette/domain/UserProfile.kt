package com.cs346.palette.domain

import java.util.UUID

data class UserProfile(
    val id: UUID,
    val name: String,
    val pfpUrl: String? = null,
    val bio: String,
    val createdAt: String? = null,
    val metadata: Map<String, String> = emptyMap()
)
