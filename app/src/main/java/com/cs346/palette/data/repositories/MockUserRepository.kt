package com.cs346.palette.data.repositories

import com.cs346.palette.domain.UserRepository
import com.cs346.palette.domain.UserProfile
import java.util.*

class MockUserRepository : UserRepository {
    private val profiles = mutableListOf(
        UserProfile(
            id = UUID.randomUUID(),
            name = "John Doe",
            bio = "I love vintage fashion and sustainability.",
            pfpUrl = "a.png"
        ),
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
        searchQuery: String?
    ): List<UserProfile> {
        val filtered = if (searchQuery.isNullOrBlank()) {
            profiles
        } else {
            profiles.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.bio.contains(searchQuery, ignoreCase = true)
            }
        }

        val sorted = when (sortBy) {
            UserRepository.SortableAttribute.NAME -> if (ascending) filtered.sortedBy { it.name } else filtered.sortedByDescending { it.name }
            else -> filtered
        }

        val startIndex = minOf(start, sorted.size)
        val endIndex = minOf(start + size, sorted.size)
        return sorted.subList(startIndex, endIndex)
    }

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
}
