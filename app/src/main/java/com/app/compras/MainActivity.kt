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
import com.app.compras.feature.expenses.ExpensesViewModel
import com.app.compras.feature.lists.ListsViewModel
import com.app.compras.feature.purchases.PurchasesViewModel
import com.app.compras.feature.settings.*
import com.app.compras.navigation.ComprasApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()
    private val purchases: PurchasesViewModel by viewModels()
    private val expenses: ExpensesViewModel by viewModels()
    private val lists: ListsViewModel by viewModels()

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
                ComprasApp(purchases, expenses, lists, state, status, viewModel::retry, viewModel::completeTutorial,
                    viewModel::saveProfile, viewModel::setTypography, viewModel::clearStatus, viewModel::setBudgetAlerts)
            }
        }
    }
}

