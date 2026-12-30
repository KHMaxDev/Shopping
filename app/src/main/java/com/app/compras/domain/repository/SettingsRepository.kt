package com.app.compras.domain.repository

import com.app.compras.domain.model.FontChoice
import com.app.compras.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun completeTutorial()
    suspend fun setBudgetAlerts(enabled: Boolean)
    suspend fun setTypography(scale: Float, font: FontChoice)
}
