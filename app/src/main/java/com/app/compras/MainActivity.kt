package com.app.compras

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.compras.core.designsystem.ComprasTheme
import com.app.compras.domain.model.UserSettings
import com.app.compras.feature.settings.*
import com.app.compras.navigation.ComprasApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @javax.inject.Inject lateinit var database: com.app.compras.data.local.ComprasDatabase
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val status by viewModel.saveStatus.collectAsStateWithLifecycle()
            ComprasTheme((state as? AppState.Ready)?.settings ?: UserSettings()) {
                androidx.compose.runtime.CompositionLocalProvider(com.app.compras.navigation.LocalShopping provides database.shoppingDao()) {
                ComprasApp(state, status, viewModel::retry, viewModel::completeTutorial,
                    viewModel::saveProfile, viewModel::setTypography, viewModel::clearStatus, viewModel::setBudgetAlerts)
                }
            }
        }
    }
}

