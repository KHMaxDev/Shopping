package com.app.compras.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.compras.domain.model.*
import com.app.compras.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AppState {
    data object Loading : AppState
    data object ReadError : AppState
    data class Ready(val settings: UserSettings, val profile: UserProfile) : AppState
}

enum class SaveStatus { IDLE, SAVING, SAVED, ERROR }

@HiltViewModel
class AppViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val reload = MutableStateFlow(0)
    private val _saveStatus = MutableStateFlow(SaveStatus.IDLE)
    val saveStatus = _saveStatus.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val state: StateFlow<AppState> = reload.flatMapLatest {
        combine(settingsRepository.settings, profileRepository.profile) { settings, profile ->
            AppState.Ready(settings, profile) as AppState
        }.catch { error ->
            if (error is CancellationException) throw error
            emit(AppState.ReadError)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState.Loading)

    fun retry() { reload.value++ }
    fun clearStatus() {
        if (_saveStatus.value != SaveStatus.SAVING) _saveStatus.value = SaveStatus.IDLE
    }
    fun completeTutorial() = write { settingsRepository.completeTutorial() }
    fun saveProfile(name: String) = write { profileRepository.updateName(name) }
    fun setBudgetAlerts(enabled: Boolean) = write { settingsRepository.setBudgetAlerts(enabled) }
    fun setTypography(scale: Float, font: FontChoice) = write { settingsRepository.setTypography(scale, font) }

    private fun write(action: suspend () -> Unit) {
        if (_saveStatus.value == SaveStatus.SAVING) return
        viewModelScope.launch {
            _saveStatus.value = SaveStatus.SAVING
            try {
                action()
                _saveStatus.value = SaveStatus.SAVED
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _saveStatus.value = SaveStatus.ERROR
            }
        }
    }
}

