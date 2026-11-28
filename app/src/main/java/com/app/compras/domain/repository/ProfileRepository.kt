package com.app.compras.domain.repository

import com.app.compras.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    val profile: Flow<UserProfile>
    suspend fun updateName(name: String)
}
