package com.spendly.app.ui.nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Add
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.spendly.app.ui.screens.accounts.AccountDetailScreen
import com.spendly.app.ui.screens.accounts.AccountEditScreen
import com.spendly.app.ui.screens.accounts.AccountsScreen
import com.spendly.app.ui.screens.home.HomeScreen
import com.spendly.app.ui.screens.insights.AnalyticsScreen
import com.spendly.app.ui.screens.insights.CalendarScreen
import com.spendly.app.ui.screens.insights.TrendScreen
import com.spendly.app.ui.screens.manage.ManageScreen
import com.spendly.app.ui.screens.reports.ReportsScreen
import com.spendly.app.ui.screens.search.SearchScreen
import com.spendly.app.ui.screens.settings.BackupScreen
import com.spendly.app.ui.screens.settings.CustomizeScreen
import com.spendly.app.ui.screens.settings.ProfileSheet
import com.spendly.app.ui.screens.settings.SettingsScreen
import com.spendly.app.ui.screens.sms.SmsInboxScreen
import com.spendly.app.ui.screens.transaction.TransactionEditScreen

private data class Tab(val route: Any, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(HomeRoute, "Home", Icons.Rounded.Home),
    Tab(AccountsRoute, "Accounts", Icons.Rounded.AccountBalanceWallet),
    Tab(ReportsRoute, "Reports", Icons.Rounded.DonutLarge),
    Tab(SearchRoute(), "Search", Icons.Rounded.Search),
)

@Composable
fun AppShell() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val dest = entry?.destination
    val currentTab = when {
        dest == null -> 0
        dest.hasRoute<HomeRoute>() -> 0
        dest.hasRoute<AccountsRoute>() -> 1
        dest.hasRoute<ReportsRoute>() -> 2
        dest.hasRoute<SearchRoute>() && entry?.toRoute<SearchRoute>()?.title.isNullOrEmpty() -> 3
        else -> -1
    }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    val openProfile = { showProfile = true }

    // "Share to Pana". AppShell only exists after unlock + onboarding, so shares respect App lock.
    val repo = com.spendly.app.ui.components.LocalRepo.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val shared by repo.incomingShare.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(shared) {
        val text = shared ?: return@LaunchedEffect
        repo.incomingShare.value = null
        val id = repo.handleSharedText(text)
        if (id != null) nav.navigate(TxEditRoute(smsId = id))
        else android.widget.Toast.makeText(ctx, "No amount found in the shared text", android.widget.Toast.LENGTH_LONG).show()
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = nav,
            startDestination = HomeRoute,
            enterTransition = { slideInHorizontally { it / 6 } + fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { slideOutHorizontally { it / 6 } + fadeOut() },
        ) {
            composable<HomeRoute>(enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                HomeScreen(nav, openProfile)
            }
            composable<AccountsRoute>(enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                AccountsScreen(nav, openProfile)
            }
            composable<ReportsRoute>(enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                ReportsScreen(nav, openProfile)
            }
            composable<SearchRoute>(enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                SearchScreen(nav, it.toRoute(), openProfile)
            }
            composable<TxEditRoute>(
                enterTransition = { slideInVertically { it / 4 } + fadeIn() },
                popExitTransition = { slideOutVertically { it / 4 } + fadeOut() },
            ) { TransactionEditScreen(nav, it.toRoute()) }
            composable<AccountDetailRoute> { AccountDetailScreen(nav, it.toRoute<AccountDetailRoute>().id) }
            composable<AccountEditRoute> { AccountEditScreen(nav, it.toRoute<AccountEditRoute>().id) }
            composable<CustomizeRoute> { CustomizeScreen(nav) }
            composable<SettingsRoute> { SettingsScreen(nav) }
            composable<BackupRoute> { BackupScreen(nav) }
            composable<CalendarRoute> { CalendarScreen(nav) }
            composable<TrendRoute> { TrendScreen(nav) }
            composable<AnalyticsRoute> { AnalyticsScreen(nav) }
            composable<SmsInboxRoute> { SmsInboxScreen(nav) }
            composable<ImportRoute> { com.spendly.app.ui.screens.settings.ImportScreen(nav) }
            composable<GoalDetailRoute> { com.spendly.app.ui.screens.manage.GoalDetailScreen(nav, it.toRoute<GoalDetailRoute>().id) }
            composable<BudgetDetailRoute> { com.spendly.app.ui.screens.manage.BudgetDetailScreen(nav, it.toRoute<BudgetDetailRoute>().id) }
            composable<ManageRoute> { ManageScreen(nav, it.toRoute<ManageRoute>().kind) }
        }

        AnimatedVisibility(
            visible = currentTab >= 0,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            FloatingDock(currentTab, onAdd = { nav.navigate(TxEditRoute()) }) { i -> nav.switchTab(tabs[i].route) }
        }
    }

    if (showProfile) {
        ProfileSheet(nav, onDismiss = { showProfile = false })
    }
}

private fun NavHostController.switchTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Pana's dock: a floating glass capsule with icon-only tabs, a glowing dot under the active tab,
 * and the primary "add" action built into the centre.
 */
@Composable
private fun FloatingDock(selected: Int, onAdd: () -> Unit, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
        shape = RoundedCornerShape(30.dp),
        color = cs.surfaceContainerHighest.copy(alpha = 0.96f),
        shadowElevation = 16.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, cs.outline.copy(alpha = 0.25f)),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            tabs.forEachIndexed { i, tab ->
                if (i == 2) {
                    Surface(
                        onClick = onAdd,
                        shape = RoundedCornerShape(18.dp),
                        color = cs.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp).size(52.dp),
                        shadowElevation = 6.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, "Add transaction", Modifier.size(28.dp), tint = cs.onSecondary)
                        }
                    }
                }
                DockItem(tab, i == selected) { onSelect(i) }
            }
        }
    }
}

@Composable
private fun DockItem(tab: Tab, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val tint by animateColorAsState(if (selected) cs.primary else cs.onSurfaceVariant, label = "dock")
    val dot by animateFloatAsState(if (selected) 1f else 0f, label = "dot")
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = androidx.compose.ui.graphics.Color.Transparent) {
        Column(Modifier.size(width = 54.dp, height = 52.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(tab.icon, tab.label, Modifier.size(24.dp), tint = tint)
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier
                    .size(width = (18 * dot).dp, height = 4.dp)
                    .background(cs.primary.copy(alpha = dot), CircleShape),
            )
        }
    }
}
