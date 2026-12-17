package com.apkguardian.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.features.authentication.AccessScreen
import com.apkguardian.features.authentication.EmergencyScreen
import com.apkguardian.features.authentication.PinChangeScreen
import com.apkguardian.features.authentication.PinCreateScreen
import com.apkguardian.features.administration.AdminScreen
import com.apkguardian.features.appmanagement.AppDetailScreen
import com.apkguardian.features.approval.ApprovalScreen
import com.apkguardian.features.background.BackgroundScreen
import com.apkguardian.features.backup.BackupScreen
import com.apkguardian.features.appmanagement.AppListScreen
import com.apkguardian.features.dashboard.DashboardScreen
import com.apkguardian.features.installation.InstallationScreen
import com.apkguardian.features.playstore.PlayStoreScreen
import com.apkguardian.features.threats.ThreatsScreen
import com.apkguardian.features.dashboard.ProtectionStatusScreen
import com.apkguardian.features.diagnostics.DiagnosticsScreen
import com.apkguardian.features.history.HistoryScreen
import com.apkguardian.features.modules.Modules
import com.apkguardian.features.modules.ModulesScreen
import com.apkguardian.features.parental.ChildModeScreen
import com.apkguardian.features.placeholder.ModuleInfoScreen
import com.apkguardian.features.usb.UsbAdbScreen
import com.apkguardian.features.webprotection.WebProtectionScreen
import com.apkguardian.features.settings.SettingsScreen
import com.apkguardian.features.setup.SetupScreen
import com.apkguardian.features.welcome.WelcomeScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabItem(Routes.DASHBOARD, "Panel", Icons.Default.Home),
    TabItem(Routes.MODULES, "Módulos", Icons.Default.List),
    TabItem(Routes.HISTORY, "Historial", Icons.Default.DateRange),
    TabItem(Routes.SETTINGS, "Ajustes", Icons.Default.Settings),
)

@Composable
fun AppNavigation(prefs: AppPreferences, auth: AuthRepository, startDestination: String) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute: String? = backStackEntry?.destination?.route
    val showBottomBar = tabs.any { it.route == currentRoute }

    fun openTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Vuelve al centro de PIN si se llegó desde allí; si no, al panel.
    fun leavePinFlow(current: String) {
        if (!navController.popBackStack(Routes.PIN, false)) {
            navController.navigate(Routes.DASHBOARD) {
                popUpTo(current) { inclusive = true }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { openTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.WELCOME) {
                WelcomeScreen(onStart = { navController.navigate(Routes.SETUP) })
            }
            composable(Routes.SETUP) {
                SetupScreen(
                    onBack = { navController.popBackStack() },
                    onFinish = {
                        scope.launch {
                            prefs.setSetupDone(true)
                            val hasPin = auth.state.first().hasPin
                            navController.navigate(if (hasPin) Routes.DASHBOARD else Routes.PIN_CREATE) {
                                popUpTo(Routes.WELCOME) { inclusive = true }
                            }
                        }
                    },
                )
            }
            composable(Routes.DASHBOARD) {
                DashboardScreen(auth = auth, onOpen = { navController.navigate(it) })
            }
            composable(Routes.MODULES) {
                ModulesScreen(onOpen = { navController.navigate(it) })
            }
            composable(Routes.HISTORY) { HistoryScreen(auth) }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    prefs = prefs,
                    onOpenDiagnostics = { navController.navigate(Routes.DIAGNOSTICS) },
                    onRepeatSetup = {
                        scope.launch {
                            prefs.setSetupDone(false)
                            navController.navigate(Routes.WELCOME) {
                                popUpTo(Routes.DASHBOARD) { inclusive = true }
                            }
                        }
                    },
                )
            }
            composable(Routes.PROTECTION_STATUS) {
                ProtectionStatusScreen(
                    auth = auth,
                    onBack = { navController.popBackStack() },
                    onOpen = { navController.navigate(it) },
                )
            }
            composable(Routes.DIAGNOSTICS) {
                DiagnosticsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.PIN) {
                AccessScreen(
                    auth = auth,
                    onBack = { navController.popBackStack() },
                    onCreatePin = { navController.navigate(Routes.PIN_CREATE) },
                    onChangePin = { navController.navigate(Routes.PIN_CHANGE) },
                    onEmergency = { navController.navigate(Routes.EMERGENCY) },
                )
            }
            composable(Routes.PIN_CREATE) {
                PinCreateScreen(
                    auth = auth,
                    onDone = {
                        scope.launch {
                            val hasEmergency = auth.state.first().hasEmergency
                            if (hasEmergency) {
                                leavePinFlow(Routes.PIN_CREATE)
                            } else {
                                navController.navigate(Routes.EMERGENCY) {
                                    popUpTo(Routes.PIN_CREATE) { inclusive = true }
                                }
                            }
                        }
                    },
                    onSkip = { leavePinFlow(Routes.PIN_CREATE) },
                )
            }
            composable(Routes.PIN_CHANGE) {
                PinChangeScreen(
                    auth = auth,
                    onCancel = { navController.popBackStack() },
                    onDone = { navController.popBackStack() },
                )
            }
            composable(Routes.EMERGENCY) {
                EmergencyScreen(
                    auth = auth,
                    onBack = { leavePinFlow(Routes.EMERGENCY) },
                    onFinished = { leavePinFlow(Routes.EMERGENCY) },
                )
            }
            composable(Routes.APP_MANAGER) {
                AppListScreen(
                    onBack = { navController.popBackStack() },
                    onOpenApp = { navController.navigate("${Routes.APP_DETAIL}/$it") },
                )
            }
            composable(
                route = "${Routes.APP_DETAIL}/{pkg}",
                arguments = listOf(navArgument("pkg") { type = NavType.StringType }),
            ) { entry ->
                AppDetailScreen(
                    packageName = entry.arguments?.getString("pkg").orEmpty(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.INSTALL_BLOCK) {
                InstallationScreen(
                    onBack = { navController.popBackStack() },
                    onOpenApp = { navController.navigate("${Routes.APP_DETAIL}/$it") },
                    onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                )
            }
            composable(Routes.PLAY_STORE) {
                PlayStoreScreen(
                    onBack = { navController.popBackStack() },
                    onOpenApps = { navController.navigate(Routes.APP_MANAGER) },
                    onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                    onOpenApproval = { navController.navigate(Routes.APPROVAL) },
                )
            }
            composable(Routes.USB_ADB) {
                UsbAdbScreen(
                    auth = auth,
                    onBack = { navController.popBackStack() },
                    onCreatePin = { navController.navigate(Routes.PIN_CREATE) },
                )
            }
            composable(Routes.CHILD_MODE) {
                ChildModeScreen(
                    auth = auth,
                    onBack = { navController.popBackStack() },
                    onCreatePin = { navController.navigate(Routes.PIN_CREATE) },
                )
            }
            composable(Routes.WEB) {
                WebProtectionScreen(
                    auth = auth,
                    onBack = { navController.popBackStack() },
                    onCreatePin = { navController.navigate(Routes.PIN_CREATE) },
                )
            }
            composable(Routes.BACKGROUND) {
                BackgroundScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.BACKUP) {
                BackupScreen(auth = auth, onBack = { navController.popBackStack() })
            }
            composable(Routes.APPROVAL) {
                ApprovalScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ADMIN) {
                AdminScreen(
                    auth = auth,
                    onBack = { navController.popBackStack() },
                    onOpenInstallation = { navController.navigate(Routes.INSTALL_BLOCK) },
                    onOpenPlayStore = { navController.navigate(Routes.PLAY_STORE) },
                    onCreatePin = { navController.navigate(Routes.PIN_CREATE) },
                )
            }
            composable(Routes.THREATS) {
                ThreatsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenApps = { navController.navigate(Routes.APP_MANAGER) },
                )
            }
            Modules.all.filter { !it.implemented }.forEach { module ->
                composable(module.route) {
                    ModuleInfoScreen(module = module, onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
