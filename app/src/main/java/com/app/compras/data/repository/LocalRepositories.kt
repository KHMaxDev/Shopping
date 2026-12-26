package com.app.compras.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.app.compras.data.local.ProfileDao
import com.app.compras.data.local.UserProfileEntity
import com.app.compras.domain.model.*
import com.app.compras.domain.repository.*
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class LocalSettingsRepository @Inject constructor(
    private val store: DataStore<Preferences>,
) : SettingsRepository {
    private object Keys {
        val alerts = booleanPreferencesKey("budget_alerts")
        val tutorial = booleanPreferencesKey("tutorial_completed")
        val scale = floatPreferencesKey("font_scale")
        val font = stringPreferencesKey("font_family")
    }

    override val settings = store.data.map { prefs ->
        UserSettings(
            budgetAlerts = prefs[Keys.alerts] ?: true,
            tutorialCompleted = prefs[Keys.tutorial] ?: false,
            fontScale = (prefs[Keys.scale] ?: 1f).takeIf { it.isFinite() }?.coerceIn(1f, 1.5f) ?: 1f,
            fontChoice = FontChoice.entries.firstOrNull { it.name == prefs[Keys.font] } ?: FontChoice.SYSTEM,
        )
    }

    override suspend fun setBudgetAlerts(enabled: Boolean) { store.edit { it[Keys.alerts] = enabled } }

    override suspend fun completeTutorial() { store.edit { it[Keys.tutorial] = true } }

    override suspend fun setTypography(scale: Float, font: FontChoice) {
        require(scale.isFinite() && scale in 1f..1.5f)
        store.edit { it[Keys.scale] = scale; it[Keys.font] = font.name }
    }
}

class LocalProfileRepository @Inject constructor(private val dao: ProfileDao) : ProfileRepository {
    override val profile = dao.observeProfile().map { UserProfile(it?.displayName.orEmpty()) }

    override suspend fun updateName(name: String) {
        val normalized = name.trim()
        require(normalized.length <= 80)
        dao.upsert(UserProfileEntity(displayName = normalized))
    }
}
