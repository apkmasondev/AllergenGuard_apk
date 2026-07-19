package com.example.allergenguard.data.repository

import com.example.allergenguard.data.local.UserProfileDao
import com.example.allergenguard.data.local.toEntity
import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.domain.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class UserProfileRepositoryImpl @Inject constructor(
    private val dao: UserProfileDao
) : UserProfileRepository {

    override fun getUserProfile(): Flow<UserProfile> {
        return dao.getUserProfile().map { entity ->
            entity?.toDomainModel() ?: UserProfile() // Return empty profile if not found
        }
    }

    override suspend fun saveUserProfile(profile: UserProfile) {
        withContext(Dispatchers.IO) {
            dao.insertUserProfile(profile.toEntity())
        }
    }
}
