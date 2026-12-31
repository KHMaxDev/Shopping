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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.domain.model.*
import com.app.compras.feature.expenses.*
import com.app.compras.feature.home.HomeScreen
import com.app.compras.feature.lists.*
import com.app.compras.feature.onboarding.TutorialScreen
import com.app.compras.feature.prices.PriceHistory
import com.app.compras.feature.purchases.*
import com.app.compras.feature.scan.ScanTicket
import com.app.compras.feature.settings.*

private val detailRoutes = setOf("tutorial", "record", "scan", "purchase", "edit", "summary")
private const val largestLabelScale = 1.3f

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
    var openList by rememberSaveable { mutableStateOf("") }
    var purchaseList by rememberSaveable { mutableStateOf("") }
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
        if (target.substringBefore("/") in detailRoutes) {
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
        confirmButton = { DialogButton(stringResource(R.string.discard), {
            val target = pendingRoute!!; pendingRoute = null; draftName = state.profile.displayName; navigate(target)
        }, danger = true) },
        dismissButton = { DialogButton(stringResource(R.string.keep_editing), { pendingRoute = null }) },
    )
    Scaffold(bottomBar = {
        if (route in destinations.map { it.route }) {
            // Five labels share the width, so they stop growing; each screen repeats its name at full size.
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(largestLabelScale))) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    destinations.forEach { destination ->
                        val selected = route == destination.route
                        NavigationBarItem(selected = selected,
                            onClick = { if (!selected) requestNavigation(destination.route) else if (route == "lists") openList = "" },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(stringResource(destination.label), maxLines = 1, softWrap = false, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primary, selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary, unselectedIconColor = MaterialTheme.colorScheme.onSurface, unselectedTextColor = MaterialTheme.colorScheme.onSurface))
                    }
                }
            }
        }
    }) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            fun finished(id: String) = nav.navigate("summary/$id?saved=true") { popUpTo("home"); launchSingleTop = true }
            composable("home") {
                HomeScreen(state.profile.displayName, purchases, expenses, lists, openList = { openList = it; navigate("lists") },
                    record = { purchaseList = ""; navigate("record") }, openBudget = { navigate("expenses") })
            }
            composable("prices") { PriceHistory(purchases) }
            composable("lists") { ShoppingLists(lists, purchases, openList, { openList = it }) { purchaseList = it; navigate("record") } }
            composable("expenses") { Expenses(purchases, expenses, state.settings.budgetAlerts, onBudgetAlerts, status, open = { navigate("summary/$it") }) { purchaseList = ""; navigate("record") } }
            composable("record") { RecordPurchase({ nav.popBackStack() }, { navigate("scan") }, { navigate("purchase") }) }
            composable("scan") { ScanTicket(purchases, lists, purchaseList, { nav.popBackStack() }, ::finished) }
            composable("purchase") { PurchaseForm(purchases, lists, listId = purchaseList, back = { nav.popBackStack() }, done = ::finished) }
            composable("edit/{id}") { entry ->
                val receipts by purchases.receipts.collectAsStateWithLifecycle()
                receipts.find { it.purchase.id == entry.arguments?.getString("id") }?.let { receipt ->
                    PurchaseForm(purchases, lists, receipt, back = { nav.popBackStack() }) { nav.popBackStack() }
                }
            }
            composable("summary/{id}?saved={saved}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                PurchaseSummary(id, entry.arguments?.getString("saved") == "true", purchases, expenses,
                    edit = { navigate("edit/$id") }, openBudget = { navigate("expenses") }) { nav.popBackStack() }
            }
            composable("profile") {
                ProfileScreen(state.settings, draftName, status, { draftName = it; onClearStatus() },
                    { onSaveName(draftName) }, onTypography, { requestNavigation("tutorial") })
            }
            composable("tutorial") { TutorialScreen(true, SaveStatus.IDLE) { nav.popBackStack() } }
        }
    }
}
