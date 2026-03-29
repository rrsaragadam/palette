package com.cs346.palette.domain

import java.util.UUID

/**
 * Interface for the User Profile repository.
 * Handles persistence and retrieval of UserProfile domain models.
 */
interface UserRepository {
    enum class SortableAttribute { NAME, CREATED_AT }

    /**
     * Retrieves a range of user profiles with optional search and sorting.
     * @param start The starting index for the range.
     * @param size The number of profiles to retrieve.
     * @param sortBy Optional field to sort by.
     * @param ascending Optional sort direction.
     * @param searchQuery Optional text search for names or bios.
     * @param excludeId Optional UUID to exclude from the results (e.g., current user).
     */
    fun getRange(
        start: Int,
        size: Int,
        sortBy: SortableAttribute? = null,
        ascending: Boolean = true,
        searchQuery: String? = null,
        excludeId: UUID? = null
    ): List<UserProfile>

    /**
     * Retrieves the currently logged-in user's profile.
     */
    fun getLoggedInUser(): UserProfile

    /**
     * Retrieves the currently logged-in user's UUID without fetching the full profile.
     */
    fun getCurrentUserId(): UUID?

    /**
     * Retrieves a specific profile by its UUID.
     */
    fun getProfile(id: UUID): UserProfile?

    /**
     * Deletes a user profile.
     */
    fun deleteProfile(id: UUID): Boolean

    /**
     * Creates a new user profile.
     */
    fun createProfile(name: String, bio: String, pfpUrl: String? = null): UUID

    /**
     * Updates an existing profile's data and metadata.
     */
    fun setProfileData(
        id: UUID,
        name: String? = null,
        bio: String? = null,
        pfpUrl: String? = null,
        metadata: Map<String, String>? = null
    ): Boolean

    /**
     * Uploads a profile picture to storage and returns the public URL.
     */
    suspend fun uploadProfilePicture(image: android.graphics.Bitmap): String?
}
