package com.read4deen.app

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

enum class AppTab(val icon: ImageVector) {
    Home(Icons.Filled.NightsStay),
    Quran(Icons.Filled.MenuBook),
    Dhikr(Icons.Filled.Grain),
    Quotes(Icons.Filled.FormatQuote),
    Friend(Icons.Filled.Forum);

    val label: String
        get() = when (this) {
            Home -> L("Home")
            Quran -> L("Quran")
            Dhikr -> L("Dhikr")
            Quotes -> L("Quotes")
            Friend -> "Rafiq"
        }
}

private const val SURAH_ROUTE = "surah?n={n}&en={en}&ar={ar}&focus={focus}"

fun NavHostController.openSurah(number: Int, englishName: String, arabicName: String, focus: Int = 0) {
    navigate("surah?n=$number&en=${Uri.encode(englishName)}&ar=${Uri.encode(arabicName)}&focus=$focus")
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val slide = tween<androidx.compose.ui.unit.IntOffset>(380)

    NavHost(
        navController = nav,
        startDestination = "main",
        enterTransition = { slideInHorizontally(slide) { it / 4 } + fadeIn(tween(300)) },
        exitTransition = { slideOutHorizontally(slide) { -it / 6 } + fadeOut(tween(250)) },
        popEnterTransition = { slideInHorizontally(slide) { -it / 6 } + fadeIn(tween(300)) },
        popExitTransition = { slideOutHorizontally(slide) { it / 4 } + fadeOut(tween(250)) },
    ) {
        composable("main") { MainScreen(nav) }

        composable(
            route = SURAH_ROUTE,
            arguments = listOf(
                navArgument("n") { type = NavType.IntType; defaultValue = 1 },
                navArgument("en") { type = NavType.StringType; defaultValue = "" },
                navArgument("ar") { type = NavType.StringType; defaultValue = "" },
                navArgument("focus") { type = NavType.IntType; defaultValue = 0 },
            ),
        ) { entry ->
            val args = entry.arguments
            SurahScreen(
                number = args?.getInt("n") ?: 1,
                englishName = Uri.decode(args?.getString("en") ?: ""),
                arabicName = Uri.decode(args?.getString("ar") ?: ""),
                focusAyah = args?.getInt("focus") ?: 0,
                onBack = { nav.popBackStack() },
            )
        }

        // Settings and Saved slide up like sheets.
        composable(
            route = "settings",
            enterTransition = { slideInVertically(tween(380)) { it } + fadeIn(tween(250)) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { slideOutVertically(tween(320)) { it } + fadeOut(tween(250)) },
        ) { SettingsScreen(onDone = { nav.popBackStack() }) }

        composable(
            route = "bookmarks",
            enterTransition = { slideInVertically(tween(380)) { it } + fadeIn(tween(250)) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { slideOutVertically(tween(320)) { it } + fadeOut(tween(250)) },
        ) { BookmarksScreen(nav) }
    }
}

@Composable
private fun MainScreen(nav: NavHostController) {
    val c = Theme.c
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val tab = AppTab.entries[tabIndex]

    // Hide the tab bar while the keyboard is open, so the Rafiq input sits right above it.
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Scaffold(
        containerColor = c.bgTop,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(visible = !imeVisible, enter = fadeIn(), exit = fadeOut()) {
                NavigationBar(containerColor = c.navBg, tonalElevation = 0.dp) {
                    for (entry in AppTab.entries) {
                        NavigationBarItem(
                            selected = tab == entry,
                            onClick = {
                                if (tab != entry) {
                                    Haptics.tap()
                                    tabIndex = entry.ordinal
                                }
                            },
                            icon = { Icon(entry.icon, contentDescription = null) },
                            label = { Text(entry.label, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = c.onGold,
                                selectedTextColor = c.gold,
                                indicatorColor = c.gold,
                                unselectedIconColor = c.text.copy(alpha = 0.6f),
                                unselectedTextColor = c.text.copy(alpha = 0.6f),
                            ),
                        )
                    }
                }
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            Crossfade(targetState = tab, animationSpec = tween(220), label = "tabs") { current ->
                when (current) {
                    AppTab.Home -> HomeScreen(nav)
                    AppTab.Quran -> SurahListScreen(nav)
                    AppTab.Dhikr -> DhikrScreen()
                    AppTab.Quotes -> QuoteScreen()
                    AppTab.Friend -> FriendScreen(nav)
                }
            }
        }
    }
}
