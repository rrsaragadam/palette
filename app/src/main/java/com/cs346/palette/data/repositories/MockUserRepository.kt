package com.cs346.palette.data.repositories

import com.cs346.palette.domain.UserRepository
import com.cs346.palette.domain.UserProfile
import java.util.*

class MockUserRepository : UserRepository {
    // A stable current user profile for this session
    private val loggedInUser = UserProfile(
        id = UUID.fromString("00000000-0000-0000-0000-000000000001"),
        name = "John Doe",
        bio = "Fashion enthusiast and digital artist.",
        pfpUrl = "a.png"
    )

    private val profiles = mutableListOf(
        loggedInUser,
        UserProfile(
            id = UUID.randomUUID(),
            name = "Jane Smith",
            bio = "Minimalist and capsule wardrobe enthusiast.",
            pfpUrl = "b.png"
        ),
        UserProfile(
            id = UUID.randomUUID(),
            name = "Aria Nova",
            bio = "Cyberpunk inspired aesthetics only.",
            pfpUrl = "c.png"
        ),
        UserProfile(
            id = UUID.randomUUID(),
            name = "Samwise G",
            bio = "If you want comfort, I have it.",
            pfpUrl = "strawberry.png"
        )
    )

    override fun getRange(
        start: Int,
        size: Int,
        sortBy: UserRepository.SortableAttribute?,
        ascending: Boolean,
        searchQuery: String?,
        excludeId: UUID?
    ): List<UserProfile> {
        val filtered = profiles.filter {
            val matchesSearch = if (searchQuery.isNullOrBlank()) true else {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.bio.contains(searchQuery, ignoreCase = true)
            }
            val isExcluded = excludeId != null && it.id == excludeId
            matchesSearch && !isExcluded
        }

        val sorted = when (sortBy) {
            UserRepository.SortableAttribute.NAME -> if (ascending) filtered.sortedBy { it.name } else filtered.sortedByDescending { it.name }
            else -> filtered
        }

        val startIndex = minOf(start, sorted.size)
        val endIndex = minOf(start + size, sorted.size)
        return sorted.subList(startIndex, endIndex)
    }

    override fun getLoggedInUser(): UserProfile = loggedInUser

    override fun getCurrentUserId(): UUID? = loggedInUser.id

    override fun getProfile(id: UUID): UserProfile? = profiles.find { it.id == id }

    override fun deleteProfile(id: UUID): Boolean = profiles.removeIf { it.id == id }

    override fun createProfile(name: String, bio: String, pfpUrl: String?): UUID {
        val newProfile = UserProfile(UUID.randomUUID(), name, pfpUrl, bio)
        profiles.add(newProfile)
        return newProfile.id
    }

    override fun setProfileData(
        id: UUID,
        name: String?,
        bio: String?,
        pfpUrl: String?,
        metadata: Map<String, String>?
    ): Boolean {
        val index = profiles.indexOfFirst { it.id == id }
        if (index == -1) return false

        val current = profiles[index]
        profiles[index] = current.copy(
            name = name ?: current.name,
            bio = bio ?: current.bio,
            pfpUrl = pfpUrl ?: current.pfpUrl,
            metadata = metadata ?: current.metadata
        )
        return true
    }

    override suspend fun uploadProfilePicture(image: android.graphics.Bitmap): String? {
        // Just return a mock URL for now
        return "mock_pfp_url.png"
    }
}
