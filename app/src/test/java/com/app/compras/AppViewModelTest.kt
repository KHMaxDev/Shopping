package com.app.compras

import androidx.lifecycle.viewModelScope
import com.app.compras.domain.model.*
import com.app.compras.domain.repository.*
import com.app.compras.feature.settings.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    @Test fun readFailureIsNotReplacedWithAnEmptyProfileAndCanRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var testedViewModel: AppViewModel? = null
        try {
            var broken = true
            val settings = object : SettingsRepository {
                override val settings = flow { if (broken) throw IOException("read"); emit(UserSettings(true)) }
                override suspend fun completeTutorial() = Unit
                override suspend fun setBudgetAlerts(enabled: Boolean) = Unit
                override suspend fun setTypography(scale: Float, font: FontChoice) = Unit
            }
            val vm = AppViewModel(settings, FakeProfile())
            testedViewModel = vm
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect() }
            runCurrent()
            assertEquals(AppState.ReadError, vm.state.value)
            broken = false; vm.retry(); runCurrent()
            assertTrue(vm.state.value is AppState.Ready)
            assertTrue((vm.state.value as AppState.Ready).settings.tutorialCompleted)
        } finally {
            testedViewModel?.viewModelScope?.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun failedTutorialWriteKeepsOnboardingIncomplete() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var testedViewModel: AppViewModel? = null
        try {
            val repository = object : SettingsRepository {
                override val settings = MutableStateFlow(UserSettings())
                override suspend fun completeTutorial() { throw IOException("full disk") }
                override suspend fun setBudgetAlerts(enabled: Boolean) = Unit
                override suspend fun setTypography(scale: Float, font: FontChoice) = Unit
            }
            val vm = AppViewModel(repository, FakeProfile())
            testedViewModel = vm
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect() }
            vm.completeTutorial(); runCurrent()
            assertEquals(SaveStatus.ERROR, vm.saveStatus.value)
            assertFalse((vm.state.value as AppState.Ready).settings.tutorialCompleted)
        } finally {
            testedViewModel?.viewModelScope?.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun returningFromExternalCameraKeepsReadyStateWhileStorageReopens() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = object : SettingsRepository {
            override val settings = flow { delay(100); emit(UserSettings(true)) }
            override suspend fun completeTutorial() = Unit
            override suspend fun setBudgetAlerts(enabled: Boolean) = Unit
            override suspend fun setTypography(scale: Float, font: FontChoice) = Unit
        }
        val vm = AppViewModel(repository, FakeProfile())
        try {
            val first = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect() }
            advanceTimeBy(101)
            assertTrue(vm.state.value is AppState.Ready)
            first.cancel()
            advanceTimeBy(10_000)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect() }
            runCurrent()
            assertTrue(vm.state.value is AppState.Ready)
        } finally {
            vm.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private class FakeProfile : ProfileRepository {
        override val profile = MutableStateFlow(UserProfile())
        override suspend fun updateName(name: String) { profile.value = UserProfile(name) }
    }
}

