package com.example.cfproxytunnel

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cfproxytunnel.database.LogCategory
import com.example.cfproxytunnel.ui.TunnelViewModel
import com.example.cfproxytunnel.ui.navigation.TopDestination
import com.example.cfproxytunnel.ui.screens.ConfigScreen
import com.example.cfproxytunnel.ui.screens.HomeScreen
import com.example.cfproxytunnel.ui.screens.LogsScreen
import com.example.cfproxytunnel.ui.screens.ServersScreen
import com.example.cfproxytunnel.ui.screens.SettingsScreen
import com.example.cfproxytunnel.ui.theme.CfProxyTunnelTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CfProxyTunnelApp()
        }
    }
}

@Composable
fun CfProxyTunnelApp(viewModel: TunnelViewModel = viewModel()) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.runtimeStats.collectAsStateWithLifecycle()
    val configs by viewModel.configs.collectAsStateWithLifecycle()
    val activeConfig by viewModel.activeConfig.collectAsStateWithLifecycle()
    val portProfiles by viewModel.portProfiles.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val publicIp by viewModel.publicIp.collectAsStateWithLifecycle()
    val portTestResults by viewModel.portTestResults.collectAsStateWithLifecycle()
    val isTestingPorts by viewModel.isTestingPorts.collectAsStateWithLifecycle()
    val benchmarks by viewModel.benchmarks.collectAsStateWithLifecycle()
    val isBenchmarking by viewModel.isBenchmarking.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiMessage) {
        uiMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearUiMessage()
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.startVpnTunnel()
        } else {
            viewModel.logEvent(LogCategory.WARNING, "VPN", "VPN permission denied by user")
            viewModel.showMessage("VPN permission is required to start the tunnel")
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    fun requestStartVpn(configId: String? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            viewModel.startVpnTunnel(configId)
        }
    }

    CfProxyTunnelTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.dynamicColor,
    ) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: TopDestination.HOME.route

        fun navigateTop(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(windowInsets = WindowInsets.navigationBars) {
                            TopDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTop(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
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
                        NavigationRail {
                            TopDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTop(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = TopDestination.HOME.route,
                        modifier = Modifier.weight(1f),
                    ) {
                        composable(TopDestination.HOME.route) {
                            HomeScreen(
                                stats = stats,
                                activeConfig = activeConfig,
                                allConfigs = configs,
                                publicIp = publicIp,
                                onConnectClick = { requestStartVpn() },
                                onDisconnectClick = { viewModel.stopVpnTunnel() },
                                onSelectConfig = { viewModel.selectActiveConfig(it) },
                                onQuickPortChange = { port ->
                                    activeConfig?.let { cfg ->
                                        viewModel.applyQuickPortAndMethod(cfg.method, port)
                                    }
                                },
                                onRefreshPublicIp = { viewModel.refreshPublicIp() },
                                onOpenLogs = { navigateTop(TopDestination.LOGS.route) },
                            )
                        }

                        composable(TopDestination.CONFIG.route) {
                            ConfigScreen(
                                configs = configs,
                                activeConfigId = activeConfig?.id,
                                onSelectActive = { viewModel.selectActiveConfig(it) },
                                onSaveConfig = { viewModel.saveConfig(it) },
                                onDuplicateConfig = { viewModel.duplicateConfig(it) },
                                onRenameConfig = { id, newName -> viewModel.renameConfig(id, newName) },
                                onDeleteConfig = { viewModel.deleteConfig(it) },
                                onSetDefaultConfig = { viewModel.setDefaultConfig(it) },
                                onImportJson = { viewModel.importJsonConfigs(it) },
                                onExportSingleJson = { viewModel.exportConfigJson(it) },
                                onExportAllBackupJson = { viewModel.exportAllBackupJson() },
                                onNotify = { viewModel.showMessage(it) },
                            )
                        }

                        composable(TopDestination.SERVERS.route) {
                            ServersScreen(
                                configs = configs,
                                activeConfig = activeConfig,
                                portProfiles = portProfiles,
                                benchmarks = benchmarks,
                                isBenchmarking = isBenchmarking,
                                portTestResults = portTestResults,
                                isTestingPorts = isTestingPorts,
                                onRunAutoSelect = { viewModel.benchmarkAndAutoSelectServer(true) },
                                onSelectAndConnect = { id ->
                                    viewModel.selectActiveConfig(id)
                                    navigateTop(TopDestination.HOME.route)
                                },
                                onRunPortCheck = { host, ports, type, sni, hdr, path, u, p, tok, to ->
                                    viewModel.runPortCheck(host, ports, type, sni, hdr, path, u, p, tok, to)
                                },
                                onSavePortProfile = { name, ports, tls, to ->
                                    viewModel.savePortProfile(name, ports, tls, to)
                                },
                                onDeletePortProfile = { viewModel.deletePortProfile(it) },
                            )
                        }

                        composable(TopDestination.LOGS.route) {
                            LogsScreen(
                                logs = logs,
                                onClearLogs = { viewModel.clearLogs() },
                                onExportLogs = { viewModel.getExportableLogsText() },
                                onNotify = { viewModel.showMessage(it) },
                            )
                        }

                        composable(TopDestination.SETTINGS.route) {
                            SettingsScreen(
                                settings = settings,
                                installedApps = installedApps,
                                onLoadInstalledApps = { viewModel.loadInstalledApps() },
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetDynamicColor = { viewModel.setDynamicColor(it) },
                                onSaveNetworking = { mtu, d1, d2, dl, v6 ->
                                    viewModel.updateVpnNetworking(mtu, d1, d2, dl, v6)
                                },
                                onSaveReliability = { rec, ap, fo, to ->
                                    viewModel.updateReliabilitySettings(rec, ap, fo, to)
                                },
                                onUpdateSplitTunnel = { mode, pkgs ->
                                    viewModel.updateSplitTunnel(mode, pkgs)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
