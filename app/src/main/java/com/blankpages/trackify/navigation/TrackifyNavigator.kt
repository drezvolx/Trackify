package com.blankpages.trackify.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination

/** Mochy-style per-tab navigation. Top-level only; no hardcoded strings except tab route names. */
object TrackifyNavigator {
    const val POP_UP_TO_START = true
    const val LAUNCH_SINGLE_TOP = true
    const val SAVE_STATE = true
    const val RESTORE_STATE = true

    fun routeOf(tab: TrackifyTab): String = tab.name

    /** Enter tab as tab, never child of current. */
    fun navigateToTab(navController: NavController, tab: TrackifyTab) {
        navController.navigate(routeOf(tab)) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = SAVE_STATE
            }
            launchSingleTop = LAUNCH_SINGLE_TOP
            restoreState = RESTORE_STATE
        }
    }

    /** Reselect current tab -> `scrollToTop`. */
    fun onTabTapped(navController: NavController, tab: TrackifyTab, isSelected: Boolean, scrollToTop: () -> Unit) {
        if (!isSelected) {
            navigateToTab(navController, tab)
            return
        }
        if (navController.currentDestination?.route == routeOf(tab)) {
            scrollToTop()
            return
        }
        if (!navController.popBackStack(routeOf(tab), inclusive = false)) navigateToTab(navController, tab)
        scrollToTop()
    }

    fun popBackStack(navController: NavController, tab: TrackifyTab): Boolean =
        navController.popBackStack(routeOf(tab), inclusive = false)
}
