package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.permissions.VerlynPermissions
import com.example.feature.controls.ControlsScreen
import com.example.feature.device.DeviceScreen
import com.example.feature.equalizer.AudioScreen
import com.example.feature.home.HomeScreen
import com.example.feature.settings.SettingsScreen
import com.example.ui.VerlynViewModel
import com.example.ui.theme.VerlynBlack
import com.example.ui.theme.VerlynElectricBlue
import com.example.ui.theme.VerlynElectricBlueContainer
import com.example.ui.theme.VerlynTextSecondary
import com.example.ui.theme.VerlynTheme
import com.example.ui.theme.VerlynZinc

private enum class VerlynDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    AUDIO("audio", "Audio", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    CONTROLS("controls", "Controls", Icons.Rounded.Tune, Icons.Outlined.Tune),
    DEVICE("device", "Device", Icons.Rounded.Headphones, Icons.Outlined.Headphones),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )
        val appContainer = (application as VerlynApplication).container
        setContent {
            VerlynTheme {
                val vm: VerlynViewModel = viewModel(factory = VerlynViewModel.Factory(appContainer))
                VerlynApp(viewModel = vm)
            }
        }
    }
}

@Composable
private fun VerlynApp(viewModel: VerlynViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: VerlynDestination.HOME.route
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val btPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results.values.all { it }
        viewModel.refreshSystemState()
        viewModel.emitMessage(
            if (granted) "Bluetooth permissions granted" else "Bluetooth permission denied",
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshSystemState()
        viewModel.emitMessage(
            if (granted) "Notifications enabled" else "Notifications denied",
        )
    }

    val requestBluetooth: () -> Unit = {
        val perms = VerlynPermissions.requiredBluetoothPermissions()
        if (perms.isNotEmpty()) {
            btPermLauncher.launch(perms)
        } else {
            viewModel.refreshSystemState()
            viewModel.emitMessage("Bluetooth permissions not required on this Android version")
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshSystemState()
            viewModel.emitMessage("Notifications allowed on this Android version")
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navigateTo: (VerlynDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VerlynBlack),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = VerlynBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = VerlynZinc,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        VerlynDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = VerlynElectricBlue,
                                    indicatorColor = VerlynElectricBlueContainer,
                                    unselectedIconColor = VerlynTextSecondary,
                                    unselectedTextColor = VerlynTextSecondary,
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = VerlynZinc,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        VerlynDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = VerlynElectricBlue,
                                    indicatorColor = VerlynElectricBlueContainer,
                                    unselectedIconColor = VerlynTextSecondary,
                                    unselectedTextColor = VerlynTextSecondary,
                                ),
                                modifier = Modifier.testTag("nav_rail_${dest.route}"),
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = VerlynDestination.HOME.route,
                        enterTransition = { fadeIn(animationSpec = tween(180)) },
                        exitTransition = { fadeOut(animationSpec = tween(140)) },
                    ) {
                        composable(VerlynDestination.HOME.route) {
                            HomeScreen(
                                viewModel = viewModel,
                                onNavigateToAudio = { navigateTo(VerlynDestination.AUDIO) },
                                onNavigateToControls = { navigateTo(VerlynDestination.CONTROLS) },
                                onNavigateToDevice = { navigateTo(VerlynDestination.DEVICE) },
                                onNavigateToSettings = { navigateTo(VerlynDestination.SETTINGS) },
                                onRequestBluetoothPermissions = requestBluetooth,
                            )
                        }
                        composable(VerlynDestination.AUDIO.route) {
                            AudioScreen(viewModel = viewModel)
                        }
                        composable(VerlynDestination.CONTROLS.route) {
                            ControlsScreen(viewModel = viewModel)
                        }
                        composable(VerlynDestination.DEVICE.route) {
                            DeviceScreen(viewModel = viewModel)
                        }
                        composable(VerlynDestination.SETTINGS.route) {
                            SettingsScreen(
                                viewModel = viewModel,
                                onRequestBluetoothPermissions = requestBluetooth,
                                onRequestNotificationPermission = requestNotifications,
                            )
                        }
                    }
                }
            }
        }
    }
}
