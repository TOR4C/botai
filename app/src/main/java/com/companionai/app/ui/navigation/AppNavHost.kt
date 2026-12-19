package com.companionai.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.companionai.app.ui.screens.PersonaScreen
import com.companionai.app.ui.screens.SettingsScreen
import com.companionai.app.ui.screens.StageScreen
import com.companionai.app.ui.theme.AccentCyan
import com.companionai.app.ui.theme.InkMuted
import com.companionai.app.ui.theme.StudioObsidian
import com.companionai.app.ui.theme.StudioSurface
import com.companionai.app.ui.theme.StudioSurfaceElevated

private enum class Dest(val route: String, val label: String, val icon: ImageVector) {
    STAGE("stage", "Stage", Icons.Rounded.LiveTv),
    PERSONAS("personas", "Persona", Icons.Rounded.Groups),
    SETTINGS("settings", "Setelan", Icons.Rounded.Settings)
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Dest.STAGE.route
    var cleanStage by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = StudioObsidian,
        bottomBar = {
            if (!cleanStage || currentRoute != Dest.STAGE.route) {
                NavigationBar(containerColor = StudioSurface) {
                    Dest.entries.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != dest.route) {
                                    navController.navigate(dest.route) {
                                        popUpTo(Dest.STAGE.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AccentCyan,
                                selectedTextColor = AccentCyan,
                                indicatorColor = StudioSurfaceElevated,
                                unselectedIconColor = InkMuted,
                                unselectedTextColor = InkMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Dest.STAGE.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Dest.STAGE.route) {
                StageScreen(
                    cleanStage = cleanStage,
                    onToggleCleanStage = { cleanStage = !cleanStage }
                )
            }
            composable(Dest.PERSONAS.route) {
                PersonaScreen()
            }
            composable(Dest.SETTINGS.route) {
                SettingsScreen()
            }
        }
    }
}
