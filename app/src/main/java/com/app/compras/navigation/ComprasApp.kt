package com.app.compras.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.domain.model.*
import com.app.compras.feature.expenses.*
import com.app.compras.feature.lists.*
import com.app.compras.feature.onboarding.TutorialScreen
import com.app.compras.feature.prices.PriceHistory
import com.app.compras.feature.purchases.*
import com.app.compras.feature.scan.ScanTicket
import com.app.compras.feature.settings.*

private data class Destination(val route: String, val label: Int, val icon: ImageVector)
private val destinations = listOf(
    Destination("home", R.string.home, Icons.Outlined.Home),
    Destination("prices", R.string.prices, Icons.Outlined.Search),
    Destination("lists", R.string.lists, Icons.AutoMirrored.Outlined.List),
    Destination("expenses", R.string.expenses, Icons.Outlined.ShoppingCart),
    Destination("profile", R.string.profile, Icons.Outlined.Person),
)

@Composable
fun ComprasApp(purchases: PurchasesViewModel, expenses: ExpensesViewModel, lists: ListsViewModel, state: AppState, status: SaveStatus, onRetry: () -> Unit, onCompleteTutorial: () -> Unit,
    onSaveName: (String) -> Unit, onTypography: (Float, FontChoice) -> Unit, onClearStatus: () -> Unit,
    onBudgetAlerts: (Boolean) -> Unit = {}) {
    Surface(Modifier.fillMaxSize()) {
        when (state) {
            AppState.Loading -> Page(Modifier.safeDrawingPadding()) {
                CircularProgressIndicator()
                Text(stringResource(R.string.loading))
            }
            AppState.ReadError -> Page(Modifier.safeDrawingPadding()) {
                Text(stringResource(R.string.read_error))
                Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            is AppState.Ready -> {
                if (!state.settings.tutorialCompleted) {
                    Box(Modifier.safeDrawingPadding()) { TutorialScreen(false, status, onCompleteTutorial) }
                } else {
                    MainNavigation(purchases, expenses, lists, state, status, onSaveName, onTypography, onClearStatus, onBudgetAlerts)
                }
            }
        }
    }
}

@Composable
private fun MainNavigation(purchases: PurchasesViewModel, expenses: ExpensesViewModel, lists: ListsViewModel, state: AppState.Ready, status: SaveStatus, onSaveName: (String) -> Unit,
    onTypography: (Float, FontChoice) -> Unit, onClearStatus: () -> Unit, onBudgetAlerts: (Boolean) -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    var draftName by rememberSaveable { mutableStateOf(state.profile.displayName) }
    var lastSavedName by rememberSaveable { mutableStateOf(state.profile.displayName) }
    var pendingRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var sectionMenu by remember { mutableStateOf(false) }
    val largeText = LocalDensity.current.fontScale > 1.5f
    LaunchedEffect(state.profile.displayName) {
        if (state.profile.displayName != lastSavedName) {
            draftName = state.profile.displayName
            lastSavedName = state.profile.displayName
        }
    }
    LaunchedEffect(route) { onClearStatus() }
    fun navigate(target: String) {
        if (target == "home") {
            nav.popBackStack("home", inclusive = false)
            return
        }
        if (target == "tutorial" || target == "scan" || target == "purchase" || target.startsWith("edit/")) {
            nav.navigate(target) { launchSingleTop = true }
            return
        }
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    fun requestNavigation(target: String) {
        if (route == "profile" && draftName.trim() != state.profile.displayName) pendingRoute = target
        else navigate(target)
    }
    BackHandler(route == "profile" && draftName.trim() != state.profile.displayName) { pendingRoute = "home" }
    if (pendingRoute != null) AlertDialog(
        onDismissRequest = { pendingRoute = null },
        title = { Text(stringResource(R.string.discard_title)) },
        text = { Text(stringResource(R.string.discard_body)) },
        confirmButton = { TextButton(onClick = {
            val target = pendingRoute!!; pendingRoute = null; draftName = state.profile.displayName; navigate(target)
        }) { Text(stringResource(R.string.discard)) } },
        dismissButton = { TextButton(onClick = { pendingRoute = null }) { Text(stringResource(R.string.keep_editing)) } },
    )
    Scaffold(bottomBar = {
        if (route in destinations.map { it.route } && largeText) Surface(tonalElevation = 3.dp) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text(stringResource(destinations.first { it.route == route }.label), style = MaterialTheme.typography.titleMedium)
                Box {
                    TextButton(onClick = { sectionMenu = true }) { Text(stringResource(R.string.sections)) }
                    DropdownMenu(expanded = sectionMenu, onDismissRequest = { sectionMenu = false }) {
                        destinations.forEach { destination ->
                            DropdownMenuItem(text = { Text(stringResource(destination.label)) }, onClick = {
                                sectionMenu = false
                                if (route != destination.route) requestNavigation(destination.route)
                            })
                        }
                    }
                }
            }
        } else if (route in destinations.map { it.route }) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            destinations.forEach { destination ->
                NavigationBarItem(selected = route == destination.route,
                    onClick = { if (route != destination.route) requestNavigation(destination.route) },
                    icon = { Icon(destination.icon, contentDescription = null) },
                    label = { Text(stringResource(destination.label)) })
            }
        }
    }) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            composable("home") {
                Page {
                    Text(if (state.profile.displayName.isBlank()) stringResource(R.string.home_title) else stringResource(R.string.home_greeting, state.profile.displayName), style = MaterialTheme.typography.headlineMedium)
                    Button(onClick = { navigate("purchase") }) { Text(stringResource(R.string.registrar_compra)) }
                    OutlinedButton(onClick = { navigate("scan") }) { Text(stringResource(R.string.escanear_ticket)) }
                    OutlinedButton(onClick = { navigate("expenses") }) { Text(stringResource(R.string.ver_historial_y_presupuesto)) }
                    TextButton(onClick = { navigate("profile") }) { Text(stringResource(R.string.configure_profile)) }
                }
            }
            composable("prices") { PriceHistory(purchases) }
            composable("lists") { ShoppingLists(lists, purchases) }
            composable("expenses") { Expenses(purchases, expenses, state.settings.budgetAlerts, onBudgetAlerts, status, edit = { navigate("edit/$it") }) { navigate("purchase") } }
            composable("edit/{id}") { entry ->
                val receipts by purchases.receipts.collectAsStateWithLifecycle()
                receipts.find { it.purchase.id == entry.arguments?.getString("id") }?.let { receipt ->
                    PurchaseForm(purchases, receipt, home = { navigate("home") }, back = { nav.popBackStack() }) { nav.popBackStack() }
                }
            }
            composable("scan") { ScanTicket(purchases, home = { navigate("home") }, back = { nav.popBackStack() }) {
                nav.navigate("expenses") { popUpTo("scan") { inclusive = true }; launchSingleTop = true }
            } }
            composable("purchase") { PurchaseForm(purchases, home = { navigate("home") }, back = { nav.popBackStack() }) { nav.navigate("expenses") { popUpTo("purchase") { inclusive = true }; launchSingleTop = true } } }
            composable("profile") {
                ProfileScreen(state.settings, draftName, status, { draftName = it; onClearStatus() },
                    { onSaveName(draftName) }, onTypography, { requestNavigation("tutorial") })
            }
            composable("tutorial") { TutorialScreen(true, SaveStatus.IDLE) { nav.popBackStack() } }
        }
    }
}
