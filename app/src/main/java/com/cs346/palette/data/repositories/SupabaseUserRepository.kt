package com.cs346.palette.data.repositories

import com.cs346.palette.domain.UserRepository
import com.cs346.palette.domain.UserProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.runBlocking
import java.util.UUID

class SupabaseUserRepository(private val client: SupabaseClient) : UserRepository {

    override fun getRange(
        start: Int,
        size: Int,
        sortBy: UserRepository.SortableAttribute?,
        ascending: Boolean,
        searchQuery: String?,
        excludeId: UUID?
    ): List<UserProfile> = runBlocking {
        val query = client.from("profiles").select() {
            filter {
                if (!searchQuery.isNullOrBlank()) {
                    or {
                        ilike("name", "%$searchQuery%")
                        ilike("bio", "%$searchQuery%")
                    }
                }
                if (excludeId != null) {
                    neq("id", excludeId.toString())
                }
            }
            
            val order = if (ascending) Order.ASCENDING else Order.DESCENDING
            when (sortBy) {
                UserRepository.SortableAttribute.NAME -> order("name", order)
                UserRepository.SortableAttribute.CREATED_AT -> order("created_at", order)
                else -> {}
            }
            
            range(start.toLong(), (start + size - 1).toLong())
        }
        query.decodeList<UserProfile>()
    }

    override fun getLoggedInUser(): UserProfile = runBlocking {
        val userId = getCurrentUserId()
            ?: throw IllegalStateException("No user logged in")
        
        getProfile(userId)
            ?: throw IllegalStateException("Profile not found for logged in user")
    }

    override fun getCurrentUserId(): UUID? {
        val id = client.auth.currentUserOrNull()?.id
        return if (id != null) UUID.fromString(id) else null
    }

    override fun getProfile(id: UUID): UserProfile? = runBlocking {
        client.from("profiles")
            .select {
                filter {
                    eq("id", id.toString())
                }
            }
            .decodeSingleOrNull<UserProfile>()
    }

    override fun deleteProfile(id: UUID): Boolean = runBlocking {
        try {
            client.from("profiles").delete {
                filter {
                    eq("id", id.toString())
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun createProfile(name: String, bio: String, pfpUrl: String?): UUID = runBlocking {
        val userId = getCurrentUserId()
            ?: throw IllegalStateException("No user logged in to create profile")
        
        val newProfile = UserProfile(
            id = userId,
            name = name,
            bio = bio,
            pfpUrl = pfpUrl
        )
        
        client.from("profiles").insert(newProfile)
        newProfile.id
    }

    override fun setProfileData(
        id: UUID,
        name: String?,
        bio: String?,
        pfpUrl: String?,
        metadata: Map<String, String>?
    ): Boolean = runBlocking {
        try {
            // Fetch existing profile to preserve other fields if needed, 
            // or just construct a new one if we're doing a full update.
            val existingProfile = getProfile(id)
            val updatedProfile = UserProfile(
                id = id,
                name = name ?: existingProfile?.name ?: "",
                bio = bio ?: existingProfile?.bio ?: "",
                pfpUrl = pfpUrl ?: existingProfile?.pfpUrl,
                metadata = metadata ?: existingProfile?.metadata ?: emptyMap()
            )
            
            println("Attempting to upsert profile: $updatedProfile")
            client.from("profiles").upsert(updatedProfile)
            println("Successfully upserted profile for ID: $id")
            true
        } catch (e: Exception) {
            println("Error updating profile for ID $id: ${e.message}")
            e.printStackTrace()
            false
        }
    }
}
