package com.cuktech.ultra

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.cuktech.ultra.ble.BleConnectionStatus
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import com.cuktech.ultra.ui.components.AmbientGlassBackground
import com.cuktech.ultra.ui.components.LiquidGlassBottomBar
import com.cuktech.ultra.ui.components.LiquidNavItem
import com.cuktech.ultra.ui.screens.BleLogScreen
import com.cuktech.ultra.ui.screens.DashboardScreen
import com.cuktech.ultra.ui.screens.ModeDetailsScreen
import com.cuktech.ultra.ui.screens.ModesScreen
import com.cuktech.ultra.ui.screens.PortsScreen
import com.cuktech.ultra.ui.screens.QrXiaomiSheet
import com.cuktech.ultra.ui.screens.SettingsScreen
import com.cuktech.ultra.ui.theme.CuktechTheme
import com.cuktech.ultra.ui.theme.resolveIsDark
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val viewModel: ChargerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val savedConfig by viewModel.savedConfig.collectAsState()
            val isDark = resolveIsDark(savedConfig.themeMode)
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            CuktechTheme(
                themeMode = savedConfig.themeMode,
                backgroundPreset = savedConfig.backgroundPreset
            ) {
                CuktechApp(vm = viewModel)
            }
        }
    }
}

@Composable
private fun CuktechApp(vm: ChargerViewModel) {
    val context = LocalContext.current
    val state by vm.chargerState.collectAsState()
    val powerHistory by vm.powerHistory.collectAsState()
    val savedConfig by vm.savedConfig.collectAsState()
    val scannedDevices by vm.scannedDevices.collectAsState()
    val bleLogs by vm.bleLogs.collectAsState()
    val qrState by vm.qrState.collectAsState()
    val otaState by vm.otaState.collectAsState()

    val navItems = remember {
        listOf(
            LiquidNavItem("Tổng quan", Icons.Rounded.Dashboard),
            LiquidNavItem("Cổng sạc", Icons.Rounded.ElectricalServices),
            LiquidNavItem("Chế độ", Icons.Rounded.Tune),
            LiquidNavItem("Cài đặt", Icons.Rounded.Settings)
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { navItems.size })
    var pendingTabIndex by remember { mutableStateOf<Int?>(null) }
    val coroutineScope = rememberCoroutineScope()
    var selectedPort by remember { mutableStateOf(PortId.C1) }
    var showDebugLog by remember { mutableStateOf(false) }
    var showModeDetails by remember { mutableStateOf(false) }

    // System back / swipe-back from full-screen subpages returns cleanly instead of exiting the app
    BackHandler(enabled = showDebugLog) {
        showDebugLog = false
    }
    BackHandler(enabled = showModeDetails && !showDebugLog) {
        showModeDetails = false
    }

    fun navigateToTab(index: Int) {
        val target = index.coerceIn(0, navItems.lastIndex)
        if (target == pagerState.currentPage && pendingTabIndex == null) return
        pendingTabIndex = target
        coroutineScope.launch {
            try {
                // Jump cleanly without dragging across intermediate pages when going e.g. 3 <-> 0
                if (abs(target - pagerState.currentPage) > 1) {
                    pagerState.scrollToPage(target)
                } else {
                    pagerState.animateScrollToPage(target)
                }
            } finally {
                pendingTabIndex = null
            }
        }
    }

    val requiredPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    fun hasBlePermissions(): Boolean = requiredPermissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.all { it }) {
            vm.tryAutoConnectIfConfigured(true)
        }
    }

    LaunchedEffect(Unit) {
        vm.checkOtaUpdateOnLaunchIfEnabled()
        if (hasBlePermissions()) {
            vm.tryAutoConnectIfConfigured(true)
        } else {
            permLauncher.launch(requiredPermissions)
        }
    }

    AmbientGlassBackground(preset = savedConfig.backgroundPreset) {
        if (showDebugLog) {
            BleLogScreen(
                state = state,
                logs = bleLogs,
                onBack = { showDebugLog = false },
                onTogglePause = vm::setLogPaused,
                onClearLogs = vm::clearLogs
            )
        } else if (showModeDetails) {
            ModeDetailsScreen(
                currentMode = state.sceneMode,
                onSelectMode = vm::setSceneMode,
                onBack = { showModeDetails = false }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 3
                ) { page ->
                    when (page) {
                        0 -> DashboardScreen(
                            state = state,
                            savedConfig = savedConfig,
                            powerHistory = powerHistory,
                            onSelectMode = vm::setSceneMode,
                            onOpenModeDetails = { showModeDetails = true },
                            onToggleUsbATrickle = vm::setUsbATrickle,
                            onOpenPortsTab = { navigateToTab(1) },
                            onOpenChargerScreenTab = { navigateToTab(2) },
                            onToggleBleConnection = {
                                if (state.status != BleConnectionStatus.DISCONNECTED) {
                                    vm.disconnectBle()
                                } else if (savedConfig.mac.isNotBlank()) {
                                    if (hasBlePermissions()) {
                                        vm.connectToSavedOrMac(null)
                                    } else {
                                        permLauncher.launch(requiredPermissions)
                                    }
                                } else {
                                    navigateToTab(3)
                                }
                            },
                            onOpenPortDetail = { port ->
                                selectedPort = port
                                navigateToTab(1)
                            },
                            onSwitchCharger = { mac ->
                                if (hasBlePermissions()) {
                                    vm.switchActiveCharger(mac)
                                } else {
                                    vm.switchActiveCharger(mac)
                                    permLauncher.launch(requiredPermissions)
                                }
                            }
                        )
                        1 -> PortsScreen(
                            state = state,
                            savedConfig = savedConfig,
                            selectedPort = selectedPort,
                            onSelectPort = { selectedPort = it },
                            onTogglePort = vm::setPortEnabled,
                            onSetPortTimer = vm::setPortTimer,
                            onSetWhLimit = vm::setWhLimit,
                            onUpdateProtocols = vm::updateProtocolSwitches,
                            onToggleUsbATrickle = vm::setUsbATrickle,
                            onToggleFullChargeCutoff = vm::setFullChargeCutoff
                        )
                        2 -> ModesScreen(
                            state = state,
                            onSelectMode = vm::setSceneMode,
                            onOpenModeDetails = { showModeDetails = true },
                            onSelectTimeout = vm::setScreenTimeout,
                            onSelectLanguageCn = vm::setLanguageCn,
                            onToggleIdleScreenOff = vm::setIdleScreenOff,
                            onToggleScreenOrientLock = vm::setScreenOrientLock
                        )
                        3 -> SettingsScreen(
                            state = state,
                            savedConfig = savedConfig,
                            scannedDevices = scannedDevices,
                            otaState = otaState,
                            onScanBle = {
                                if (hasBlePermissions()) vm.scanBle() else permLauncher.launch(requiredPermissions)
                            },
                            onConnectMac = { mac ->
                                if (hasBlePermissions()) vm.connectToSavedOrMac(mac) else permLauncher.launch(requiredPermissions)
                            },
                            onDisconnectBle = vm::disconnectBle,
                            onOpenQrLogin = vm::openQrSheet,
                            onLogoutMiAccount = vm::logoutMiAccount,
                            onSwitchCharger = { mac ->
                                if (hasBlePermissions()) {
                                    vm.switchActiveCharger(mac)
                                } else {
                                    vm.switchActiveCharger(mac)
                                    permLauncher.launch(requiredPermissions)
                                }
                            },
                            onAddOrUpdateCharger = { name, mac, token, bleKey, server, did ->
                                vm.addOrUpdateCharger(name, mac, token, bleKey, server, did)
                            },
                            onEditCharger = { oldMac, name, mac, token, bleKey, server ->
                                vm.editCharger(oldMac, name, mac, token, bleKey, server)
                            },
                            onRemoveCharger = vm::removeCharger,
                            onClearAllChargers = vm::clearAllChargers,
                            onToggleAutoConnect = vm::setAutoConnect,
                            onToggleKeepBackground = vm::setKeepBackground,
                            onSelectThemeMode = vm::setThemeMode,
                            onSelectBackgroundPreset = vm::setBackgroundPreset,
                            onCycleRefreshInterval = vm::cycleRefreshInterval,
                            onOpenDebugLog = { showDebugLog = true },
                            onSaveOtaConfig = vm::saveOtaConfig,
                            onCheckOtaUpdate = { src -> vm.checkForOtaUpdate(src) },
                            onDownloadInstallOta = vm::downloadAndInstallOta
                        )
                    }
                }

                LiquidGlassBottomBar(
                    items = navItems,
                    selectedIndex = pendingTabIndex ?: pagerState.currentPage,
                    onSelect = ::navigateToTab,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        QrXiaomiSheet(
            qrState = qrState,
            savedMacs = savedConfig.chargers.map { it.mac.uppercase() }.toSet(),
            onSelectServer = vm::selectQrServer,
            onDismiss = vm::closeQrSheet,
            onRefreshQr = { vm.refreshQrCode(qrState.server) },
            onSelectDevice = vm::applyCloudCredential
        )
    }
}
