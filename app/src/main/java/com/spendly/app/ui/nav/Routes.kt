package com.spendly.app.ui.nav

import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object AccountsRoute
@Serializable object ReportsRoute

@Serializable
data class SearchRoute(
    val categoryId: Long = 0,
    val labelId: Long = 0,
    val personId: Long = 0,
    val placeId: Long = 0,
    val accountId: Long = 0,
    val title: String = "",
)

@Serializable
data class TxEditRoute(
    val id: Long = 0,
    val type: String = "EXPENSE",
    val templateId: Long = 0,
    val smsId: Long = 0,
    val accountId: Long = 0,
    val debtId: Long = 0,
    val loanId: Long = 0,
    // Context pre-fills (0 = none), e.g. when adding from a person / place / category page
    val personId: Long = 0,
    val placeId: Long = 0,
    val categoryId: Long = 0,
    val labelId: Long = 0,
    /** LocalDate.toEpochDay(), or Long.MIN_VALUE for today. */
    val epochDay: Long = Long.MIN_VALUE,
)

@Serializable data class AccountDetailRoute(val id: Long)
@Serializable data class AccountEditRoute(val id: Long = 0)
@Serializable object CustomizeRoute
@Serializable object SettingsRoute
@Serializable object BackupRoute
@Serializable object CalendarRoute
@Serializable object TrendRoute
@Serializable object AnalyticsRoute
@Serializable object SmsInboxRoute
@Serializable object ImportRoute
@Serializable data class BudgetDetailRoute(val id: Long)
@Serializable data class GoalDetailRoute(val id: Long)

/** Generic CRUD screens for the overview card entities. */
@Serializable data class ManageRoute(val kind: String)

object Kinds {
    const val BUDGETS = "budgets"
    const val GOALS = "goals"
    const val DEBTS = "debts"
    const val LABELS = "labels"
    const val CATEGORIES = "categories"
    const val PLACES = "places"
    const val PEOPLE = "people"
    const val LOANS = "loans"
    const val RECURRING = "recurring"
    const val ASSETS = "assets"
    const val SPLITS = "splits"
    const val TEMPLATES = "templates"
}
