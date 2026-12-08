package com.harissabtulibur.pelacaksinyal

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private val ZoneGreen = Color(0xFF22C55E)
private val ZoneBlue = Color(0xFF38BDF8)
private val ZoneYellow = Color(0xFFFACC15)
private val AlertRed = Color(0xFFF87171)
private val CardBg = Color(0xFF0E1729)
private val CardElevatedBg = Color(0xFF152238)
private val CardBorder = Color(0xFF22334F)
private val ZoneRedAccent = Color(0xFFF87171)

private data class ProjectedRadarDot(
    val device: TrackedSignalDevice,
    val x: Float,
    val y: Float,
    val baseX: Float,
    val baseY: Float,
    val radiusPx: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarScreen(viewModel: RadarViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val networkState by viewModel.networkState.collectAsStateWithLifecycle()
    val deviceState by viewModel.deviceRadarState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showChannelSheet by remember { mutableStateOf(false) }
    var showNetworkSheet by remember { mutableStateOf(false) }
    var showEditPointDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showRouterLoginSheet by remember { mutableStateOf(false) }
    var showProximityCalibrationDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionsResult()
    }

    val bluetoothEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onBluetoothEnableResult()
    }

    val requestEnableBluetooth: () -> Unit = {
        launchBluetoothEnablePrompt(context) { intent ->
            bluetoothEnableLauncher.launch(intent)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus(autoStartIfReady = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshSystemStatus()
        val permState = viewModel.uiState.value.permissionState
        if (!permState.allPermissionsGranted) {
            permissionLauncher.launch(viewModel.getRequiredRuntimePermissions())
        } else if (permState.canScanAny) {
            viewModel.startScanning()
        } else {
            viewModel.openPermissionDialog()
        }
    }

    // Fullscreen Edge-to-Edge Container
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .displayCutoutPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactTopBar(
            isScanning = if (deviceState.activeTab == AppRadarTab.RF_RADAR) {
                uiState.isScanning
            } else {
                deviceState.isDeviceScanning
            },
            is3DMode = uiState.is3DMode && uiState.hasGyroscope,
            hasGyroscope = uiState.hasGyroscope,
            refreshRateHz = uiState.refreshRateHz,
            onToggleScan = {
                if (deviceState.activeTab == AppRadarTab.WIFI_DEVICE_RADAR) {
                    if (deviceState.isDeviceScanning) {
                        viewModel.stopBasicDeviceScan()
                    } else if (deviceState.scanMode == DeviceScanMode.BASIC_SCAN) {
                        viewModel.startBasicDeviceScan()
                    } else {
                        showRouterLoginSheet = true
                    }
                } else {
                    if (!uiState.permissionState.canScanAny) {
                        permissionLauncher.launch(viewModel.getRequiredRuntimePermissions())
                    } else {
                        viewModel.toggleScanning()
                    }
                }
            },
            onToggle3D = { viewModel.toggle3DMode() },
            onOpenNetworkTools = {
                viewModel.refreshNetworkSummary()
                showNetworkSheet = true
            },
            onOpenSettings = { showSettingsSheet = true },
            onOpenAbout = { showAboutDialog = true }
        )

        AppModeSwitcherBar(
            activeTab = deviceState.activeTab,
            newDeviceCount = deviceState.newDeviceCount,
            onSelectTab = { viewModel.setAppRadarTab(it) }
        )

        if (deviceState.activeTab == AppRadarTab.WIFI_DEVICE_RADAR) {
            WifiDeviceRadarContent(
                deviceState = deviceState,
                networkSummary = networkState.networkSummary,
                onRefreshNetwork = { viewModel.refreshNetworkSummary() },
                onSelectScanMode = { viewModel.setDeviceScanMode(it) },
                onSelectPositionMode = { viewModel.setDeviceRadarPositionMode(it) },
                onStartBasicScan = { viewModel.startBasicDeviceScan() },
                onStopBasicScan = { viewModel.stopBasicDeviceScan() },
                onOpenRouterLoginSheet = { showRouterLoginSheet = true },
                onRefreshRouterClients = { viewModel.refreshRouterClients() },
                onOpenCalibrationDialog = { showProximityCalibrationDialog = true },
                onSelectDevice = { viewModel.selectNetworkDevice(it) },
                onZoomIn = { viewModel.zoomInDeviceRadar() },
                onZoomOut = { viewModel.zoomOutDeviceRadar() },
                onResetZoom = { viewModel.resetDeviceRadarZoom() },
                onPinchZoom = { factor -> viewModel.setDeviceRadarZoom(deviceState.deviceRadarZoom * factor) },
                onClearNewBadges = { viewModel.clearNewDeviceMarkers() },
                onClearDevices = { viewModel.clearDiscoveredNetworkDevices() },
                onInspectIpInNetTools = { ip ->
                    viewModel.updateNetworkTargetHost(ip)
                    viewModel.refreshNetworkSummary()
                    showNetworkSheet = true
                }
            )
        } else {
            if (uiState.permissionState.isBluetoothSupported && !uiState.permissionState.canScanBle) {
                BluetoothActionBanner(
                    permissionState = uiState.permissionState,
                    onRequestBtPermission = {
                        permissionLauncher.launch(viewModel.getBluetoothRuntimePermissions())
                    },
                    onEnableBluetooth = requestEnableBluetooth
                )
            }

            if (!uiState.permissionState.canScanWifi) {
                PermissionWarningBanner(
                    permissionState = uiState.permissionState,
                    onResolveClick = { viewModel.openPermissionDialog() }
                )
            }

            // Radar Interaktif 2D & 3D (Zoom In/Out + Edit Titik)
            SignalRadarCard(
                uiState = uiState,
                onSelectDevice = { id -> viewModel.selectDevice(id) },
                onLongPressDevice = { id ->
                    if (uiState.selectedDeviceId != id) {
                        viewModel.selectDevice(id)
                    }
                    viewModel.setEditPointMode(true)
                },
                onManualDrag = { dx, dy ->
                    viewModel.adjustManualOrientation(deltaAzimuth = dx * 0.45f, deltaPitch = dy * 0.2f)
                },
                onPinchZoom = { zoomFactor ->
                    viewModel.setRadarZoom(uiState.radarZoom * zoomFactor)
                },
                onZoomIn = { viewModel.zoomInRadar() },
                onZoomOut = { viewModel.zoomOutRadar() },
                onResetZoom = { viewModel.resetRadarZoom() },
                onToggleExpand = { viewModel.toggleRadarExpanded() },
                onDragEditBearing = { bearingDeg ->
                    viewModel.updateEditingLiveBearing(bearingDeg)
                },
                onCommitDragEdit = { viewModel.commitLiveRadarDragEdit() },
                onCancelDragEdit = { viewModel.cancelLiveRadarDragEdit() }
            )

            // Kartu Pelacak Target (Real-time jarak + tombol Edit Titik & Geser di Radar)
            val selectedForTracker = uiState.selectedDevice
            AnimatedVisibility(
                visible = selectedForTracker != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                if (selectedForTracker != null) {
                    TargetTrackerCard(
                        device = selectedForTracker,
                        windowSize = uiState.movingAverageWindow,
                        refreshRateHz = uiState.refreshRateHz,
                        isEditPointMode = uiState.isEditPointMode,
                        onResetPeak = { viewModel.resetSelectedPeakRssi() },
                        onOpenEditDialog = { showEditPointDialog = true },
                        onToggleDragEditMode = { viewModel.setEditPointMode(!uiState.isEditPointMode) },
                        onClose = { viewModel.selectDevice(null) }
                    )
                }
            }

            FilterTabRow(
                selectedFilter = uiState.selectedFilter,
                totalCount = uiState.devices.size,
                wifiCount = uiState.devices.count { it.type == SignalType.WIFI },
                bleCount = uiState.devices.count { it.type == SignalType.BLUETOOTH },
                channelCount = uiState.wifiChannelSummaries.size,
                onSelectFilter = { viewModel.selectFilter(it) },
                onOpenChannelCheck = { showChannelSheet = true },
                onOpenNetworkTools = {
                    viewModel.refreshNetworkSummary()
                    showNetworkSheet = true
                }
            )

            CompactDeviceList(
                devices = uiState.filteredDevices,
                selectedDeviceId = uiState.selectedDeviceId,
                isScanning = uiState.isScanning,
                onSelectDevice = { id -> viewModel.selectDevice(id) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    val selectedForEditDialog = uiState.selectedDevice
    if (showEditPointDialog && selectedForEditDialog != null) {
        EditPointDialog(
            device = selectedForEditDialog,
            onDismiss = { showEditPointDialog = false },
            onSave = { customName, bearingDeg, txOffset, manualDist ->
                viewModel.saveDevicePointEdit(
                    deviceId = selectedForEditDialog.id,
                    customName = customName,
                    bearingDegrees = bearingDeg,
                    txPowerOffsetDbm = txOffset,
                    manualDistanceMeters = manualDist
                )
                showEditPointDialog = false
            },
            onResetDefault = {
                viewModel.resetDevicePointEdit(selectedForEditDialog.id)
                showEditPointDialog = false
            }
        )
    }

    if (showRouterLoginSheet) {
        RouterLoginSheet(
            deviceState = deviceState,
            gatewaySuggestion = networkState.networkSummary.gatewayIp,
            onDismiss = { showRouterLoginSheet = false },
            onUpdateConfig = { ip, user, pass, brand, model, https, port, savePw ->
                viewModel.updateRouterConfig(
                    routerIp = ip,
                    username = user,
                    password = pass,
                    brand = brand,
                    modelName = model,
                    useHttps = https,
                    port = port,
                    savePassword = savePw
                )
            },
            onConnect = { viewModel.connectAndScanRouter() },
            onDisconnect = { viewModel.disconnectRouter() },
            onClearPassword = { viewModel.clearSavedRouterPassword() }
        )
    }

    if (showProximityCalibrationDialog) {
        ProximityCalibrationDialog(
            currentOffsetDbm = deviceState.proximityCalibrationDbm,
            onOffsetChange = { viewModel.updateProximityCalibrationDbm(it) },
            onDismiss = { showProximityCalibrationDialog = false }
        )
    }

    if (showNetworkSheet) {
        NetworkToolsSheet(
            networkState = networkState,
            onDismiss = { showNetworkSheet = false },
            onRefreshSummary = { viewModel.refreshNetworkSummary() },
            onTargetHostChange = { viewModel.updateNetworkTargetHost(it) },
            onPingCountChange = { viewModel.updatePingCount(it) },
            onStartPing = { viewModel.startPing() },
            onStopPing = { viewModel.stopPing() },
            onStartTraceroute = { viewModel.startTraceroute() },
            onStopTraceroute = { viewModel.stopTraceroute() },
            onRunDnsLookup = { viewModel.runDnsLookup() },
            onStartPortScan = { viewModel.startPortScan() },
            onStopPortScan = { viewModel.stopPortScan() },
            onStartLanScan = { viewModel.startLanScan() },
            onStopLanScan = { viewModel.stopLanScan() }
        )
    }

    if (showSettingsSheet) {
        CollapsibleSettingsSheet(
            uiState = uiState,
            onDismiss = { showSettingsSheet = false },
            onToggleAutoSensors = { viewModel.setAutoSensors(it) },
            onResetOrientation = { viewModel.resetManualOrientation() },
            onTiltSensitivityChange = { viewModel.updateTiltSensitivity(it) },
            onRefreshRateChange = { viewModel.updateRefreshRateHz(it) },
            onTxPowerChange = { viewModel.updateTxPower(it) },
            onPathLossChange = { viewModel.updatePathLossExponent(it) },
            onMovingAverageChange = { viewModel.updateMovingAverageWindow(it) },
            onRequestBluetoothPermissions = {
                permissionLauncher.launch(viewModel.getBluetoothRuntimePermissions())
            },
            onEnableBluetooth = requestEnableBluetooth,
            onRequestPermissions = {
                permissionLauncher.launch(viewModel.getRequiredRuntimePermissions())
            },
            onOpenBluetoothSettings = { openBluetoothSettings(context) },
            onOpenAppSettings = { openAppSettings(context) },
            onOpenLocationSettings = { openLocationSettings(context) },
            onOpenDeveloperSettings = { openDeveloperSettings(context) },
            onOpenFullAbout = {
                showSettingsSheet = false
                showAboutDialog = true
            }
        )
    }

    if (showChannelSheet) {
        ChannelAnalyzerSheet(
            uiState = uiState,
            onDismiss = { showChannelSheet = false },
            onRequestBtPermissions = {
                permissionLauncher.launch(viewModel.getBluetoothRuntimePermissions())
            },
            onEnableBluetooth = requestEnableBluetooth,
            onSelectDevice = { deviceId ->
                viewModel.selectDevice(deviceId)
                showChannelSheet = false
            }
        )
    }

    if (uiState.showPermissionDialog) {
        PermissionRequiredDialog(
            permissionState = uiState.permissionState,
            onDismiss = { viewModel.dismissPermissionDialog() },
            onRequestPermissions = {
                viewModel.dismissPermissionDialog()
                permissionLauncher.launch(viewModel.getRequiredRuntimePermissions())
            },
            onRequestBtPermissions = {
                viewModel.dismissPermissionDialog()
                permissionLauncher.launch(viewModel.getBluetoothRuntimePermissions())
            },
            onEnableBluetooth = {
                viewModel.dismissPermissionDialog()
                requestEnableBluetooth()
            },
            onOpenAppSettings = { openAppSettings(context) },
            onOpenLocationSettings = { openLocationSettings(context) }
        )
    }

    if (showAboutDialog) {
        AboutAppDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
private fun CompactTopBar(
    isScanning: Boolean,
    is3DMode: Boolean,
    hasGyroscope: Boolean,
    refreshRateHz: Int,
    onToggleScan: () -> Unit,
    onToggle3D: () -> Unit,
    onOpenNetworkTools: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ZoneBlue.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radar,
                    contentDescription = "Radar",
                    tint = ZoneBlue,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = "Pelacak Sinyal",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onToggleScan)
                        .padding(vertical = 1.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isScanning) ZoneGreen else Color(0xFF64748B))
                    )
                    Text(
                        text = if (isScanning) "Live • ${refreshRateHz}Hz" else "Jeda",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isScanning) ZoneGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = onToggleScan,
                shape = RoundedCornerShape(10.dp),
                color = if (isScanning) ZoneGreen.copy(alpha = 0.16f) else CardElevatedBg,
                border = BorderStroke(
                    1.dp,
                    if (isScanning) ZoneGreen.copy(alpha = 0.5f) else CardBorder
                )
            ) {
                Icon(
                    imageVector = if (isScanning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isScanning) "Jeda Pemindaian" else "Mulai Pemindaian",
                    tint = if (isScanning) ZoneGreen else ZoneBlue,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(18.dp)
                )
            }

            Surface(
                onClick = onToggle3D,
                shape = RoundedCornerShape(10.dp),
                color = if (is3DMode) ZoneBlue.copy(alpha = 0.18f) else CardElevatedBg,
                border = BorderStroke(
                    1.dp,
                    if (is3DMode) ZoneBlue.copy(alpha = 0.6f) else CardBorder
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = "Mode 2D atau 3D",
                        tint = if (is3DMode) ZoneBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (!hasGyroscope) "2D" else if (is3DMode) "3D" else "2D",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (is3DMode) ZoneBlue else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                onClick = onOpenNetworkTools,
                shape = RoundedCornerShape(10.dp),
                color = CardElevatedBg,
                border = BorderStroke(1.dp, ZoneGreen.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = "Alat Jaringan (Ping & Traceroute)",
                    tint = ZoneGreen,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(18.dp)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Pengaturan",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onOpenAbout,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "Tentang Aplikasi",
                    tint = ZoneBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BluetoothActionBanner(
    permissionState: PermissionStatusState,
    onRequestBtPermission: () -> Unit,
    onEnableBluetooth: () -> Unit
) {
    val needsPermission = !permissionState.hasBluetoothPermission
    val actionLabel = if (needsPermission) "Izinkan BT" else "Nyalakan BT"
    val reason = if (needsPermission) {
        "Izin Bluetooth (Scan & Connect) diperlukan agar perangkat BLE terdeteksi."
    } else {
        "Bluetooth mati. Nyalakan Bluetooth untuk memindai sinyal BLE sekitar."
    }

    Surface(
        onClick = if (needsPermission) onRequestBtPermission else onEnableBluetooth,
        shape = RoundedCornerShape(12.dp),
        color = ZoneBlue.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, ZoneBlue.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.BluetoothSearching,
                contentDescription = null,
                tint = ZoneBlue,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = reason,
                fontSize = 11.sp,
                color = Color(0xFFE0F2FE),
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ZoneBlue
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF031525),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionWarningBanner(
    permissionState: PermissionStatusState,
    onResolveClick: () -> Unit
) {
    val reason = when {
        !permissionState.hasLocationPermission || !permissionState.hasNearbyWifiPermission ->
            "Izin Lokasi & Wi-Fi Sekitar diperlukan untuk memindai sinyal Wi-Fi."
        !permissionState.isLocationServiceEnabled ->
            "Layanan Lokasi (GPS) mati. Android mewajibkan GPS aktif untuk scan Wi-Fi."
        !permissionState.isWifiEnabled ->
            "Wi-Fi sedang mati. Aktifkan Wi-Fi untuk melihat router & channel."
        else -> "Persiapan izin Wi-Fi diperlukan."
    }

    Surface(
        onClick = onResolveClick,
        shape = RoundedCornerShape(12.dp),
        color = AlertRed.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = AlertRed,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = reason,
                fontSize = 11.sp,
                color = Color(0xFFFEE2E2),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Atur",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = AlertRed
            )
        }
    }
}

@Composable
private fun SignalRadarCard(
    uiState: RadarUiState,
    onSelectDevice: (String) -> Unit,
    onLongPressDevice: (String) -> Unit,
    onManualDrag: (Float, Float) -> Unit,
    onPinchZoom: (Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onToggleExpand: () -> Unit,
    onDragEditBearing: (Float) -> Unit,
    onCommitDragEdit: () -> Unit,
    onCancelDragEdit: () -> Unit
) {
    val active3D = uiState.is3DMode && uiState.hasGyroscope
    val animatedTiltFactor by animateFloatAsState(
        targetValue = if (active3D) cos(Math.toRadians(uiState.pitchDegrees.toDouble())).toFloat().coerceIn(0.48f, 0.92f) else 1.0f,
        animationSpec = spring(stiffness = 280f),
        label = "tiltFactor"
    )
    val animatedRoll by animateFloatAsState(
        targetValue = if (active3D) uiState.rollDegrees else 0f,
        animationSpec = spring(stiffness = 280f),
        label = "rollDeg"
    )
    val animatedZoom by animateFloatAsState(
        targetValue = uiState.radarZoom,
        animationSpec = spring(stiffness = 340f),
        label = "radarZoom"
    )

    val sweepTransition = rememberInfiniteTransition(label = "radarSweep")
    val sweepAngle by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepAngle"
    )

    val textMeasurer = rememberTextMeasurer()
    val projectedDots = remember { mutableListOf<ProjectedRadarDot>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val radarHeight = if (uiState.isRadarExpanded) 355.dp else 225.dp

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(
            1.dp,
            if (uiState.isEditPointMode) ZoneYellow.copy(alpha = 0.75f) else CardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.useAutoSensors) Icons.Rounded.Explore else Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = ZoneBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (uiState.useAutoSensors) {
                            "Kompas ${uiState.azimuthDegrees.toInt()}°"
                        } else {
                            "Manual ${uiState.azimuthDegrees.toInt()}°"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "%s • %.1fx • %dHz",
                            if (active3D) "3D" else "2D",
                            uiState.radarZoom,
                            uiState.refreshRateHz
                        ),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ZoneBlue
                    )
                    Icon(
                        imageVector = if (uiState.isRadarExpanded) {
                            Icons.Rounded.FullscreenExit
                        } else {
                            Icons.Rounded.Fullscreen
                        },
                        contentDescription = "Perluas Radar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onToggleExpand)
                    )
                }
            }

            // Mode Edit Titik Banner di atas Canvas
            val editingSelected = uiState.selectedDevice
            if (uiState.isEditPointMode && editingSelected != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ZoneYellow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZoneYellow.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Edit Titik: ${editingSelected.name}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ZoneYellow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Seret jari di radar ke arah benar (${(uiState.editingLiveBearing ?: editingSelected.bearingDegrees).toInt()}°)",
                                fontSize = 10.5.sp,
                                color = Color(0xFFFEF08A)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = onCancelDragEdit,
                                shape = RoundedCornerShape(8.dp),
                                color = CardElevatedBg
                            ) {
                                Text(
                                    text = "Batal",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                onClick = onCommitDragEdit,
                                shape = RoundedCornerShape(8.dp),
                                color = ZoneGreen
                            ) {
                                Text(
                                    text = "Simpan",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF03210E),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(radarHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF0A162B), Color(0xFF050A16))
                        )
                    )
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(
                        uiState.isEditPointMode,
                        uiState.azimuthDegrees,
                        animatedTiltFactor,
                        animatedRoll,
                        active3D
                    ) {
                        if (uiState.isEditPointMode) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                val cx = w / 2f
                                val cy = if (active3D) h * 0.56f else h * 0.5f
                                val dx = change.position.x - cx
                                val dy = (change.position.y - cy) / animatedTiltFactor.coerceAtLeast(0.3f)
                                val rollRad = Math.toRadians((-animatedRoll).toDouble())
                                val localX = (dx * cos(rollRad) - dy * sin(rollRad)).toFloat()
                                val localY = (dx * sin(rollRad) + dy * cos(rollRad)).toFloat()
                                val relDeg = Math.toDegrees(atan2(localY.toDouble(), localX.toDouble())).toFloat()
                                val worldAngle = ((relDeg + uiState.azimuthDegrees + 90f) % 360f + 360f) % 360f
                                onDragEditBearing(worldAngle)
                            }
                        }
                    }
                    .pointerInput(uiState.isEditPointMode, uiState.useAutoSensors) {
                        if (!uiState.isEditPointMode) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                if (kotlin.math.abs(zoom - 1f) > 0.01f) {
                                    onPinchZoom(zoom)
                                } else if (!uiState.useAutoSensors) {
                                    onManualDrag(pan.x, pan.y)
                                }
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { tapOffset ->
                                val hit = projectedDots.minByOrNull { dot ->
                                    hypot(dot.x - tapOffset.x, dot.y - tapOffset.y)
                                }
                                if (hit != null && hypot(hit.x - tapOffset.x, hit.y - tapOffset.y) <= 44f) {
                                    onSelectDevice(hit.device.id)
                                }
                            },
                            onLongPress = { tapOffset ->
                                val hit = projectedDots.minByOrNull { dot ->
                                    hypot(dot.x - tapOffset.x, dot.y - tapOffset.y)
                                }
                                if (hit != null && hypot(hit.x - tapOffset.x, hit.y - tapOffset.y) <= 48f) {
                                    onLongPressDevice(hit.device.id)
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val centerX = size.width / 2f
                    val centerY = if (active3D) size.height * 0.56f else size.height * 0.5f
                    val maxRadius = min(size.width, size.height) * 0.41f
                    val tiltScaleY = animatedTiltFactor
                    val rollRad = Math.toRadians(animatedRoll.toDouble())
                    val effectiveMaxRangeMeters = (15.0f / animatedZoom).coerceIn(3.5f, 40.0f)

                    fun projectPoint(
                        worldAngleDeg: Float,
                        normDistance: Float,
                        elevationPx: Float = 0f
                    ): Pair<Offset, Offset> {
                        val relativeAngleRad = Math.toRadians((worldAngleDeg - uiState.azimuthDegrees - 90f).toDouble())
                        val localX = cos(relativeAngleRad).toFloat() * maxRadius * normDistance
                        val localY = sin(relativeAngleRad).toFloat() * maxRadius * normDistance

                        val rolledX = (localX * cos(rollRad) - localY * sin(rollRad)).toFloat()
                        val rolledY = (localX * sin(rollRad) + localY * cos(rollRad)).toFloat() * tiltScaleY

                        val baseOffset = Offset(centerX + rolledX, centerY + rolledY)
                        val elevatedOffset = Offset(baseOffset.x, baseOffset.y - elevationPx)
                        return baseOffset to elevatedOffset
                    }

                    val ring1Meters = 2.0f / animatedZoom
                    val ring2Meters = 5.0f / animatedZoom
                    val ring3Meters = effectiveMaxRangeMeters

                    val zones = listOf(
                        Triple(1.0f, ZoneYellow, String.format(Locale.US, "%.1fm", ring3Meters)),
                        Triple(0.66f, ZoneBlue, String.format(Locale.US, "%.1fm", ring2Meters)),
                        Triple(0.33f, ZoneGreen, String.format(Locale.US, "%.1fm", ring1Meters))
                    )

                    zones.forEach { (factor, color, label) ->
                        val rx = maxRadius * factor
                        val ry = rx * tiltScaleY
                        drawOval(
                            color = color.copy(alpha = 0.06f),
                            topLeft = Offset(centerX - rx, centerY - ry),
                            size = Size(rx * 2f, ry * 2f)
                        )
                        drawOval(
                            color = color.copy(alpha = 0.55f),
                            topLeft = Offset(centerX - rx, centerY - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )

                        val labelResult = textMeasurer.measure(
                            text = label,
                            style = TextStyle(
                                color = color.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        drawText(
                            textLayoutResult = labelResult,
                            topLeft = Offset(centerX + 4.dp.toPx(), centerY - ry + 2.dp.toPx())
                        )
                    }

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    val (northBase, _) = projectPoint(0f, 1.0f)
                    val (southBase, _) = projectPoint(180f, 1.0f)
                    val (eastBase, _) = projectPoint(90f, 1.0f)
                    val (westBase, _) = projectPoint(270f, 1.0f)

                    drawLine(
                        color = Color(0xFF283A5A),
                        start = northBase,
                        end = southBase,
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                    drawLine(
                        color = Color(0xFF283A5A),
                        start = westBase,
                        end = eastBase,
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )

                    if (active3D) {
                        drawLine(
                            color = ZoneBlue.copy(alpha = 0.45f),
                            start = Offset(centerX, centerY),
                            end = Offset(centerX, centerY - maxRadius * 0.55f),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    val cardinals = listOf(
                        "U" to 0f,
                        "T" to 90f,
                        "S" to 180f,
                        "B" to 270f
                    )
                    cardinals.forEach { (dir, deg) ->
                        val (pos, _) = projectPoint(deg, 1.12f)
                        val measured = textMeasurer.measure(
                            text = dir,
                            style = TextStyle(
                                color = if (dir == "U") ZoneRedAccent else Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                pos.x - measured.size.width / 2f,
                                pos.y - measured.size.height / 2f
                            )
                        )
                    }

                    if (uiState.isScanning) {
                        val rx = maxRadius
                        val ry = maxRadius * tiltScaleY
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.78f to Color.Transparent,
                                0.94f to ZoneBlue.copy(alpha = 0.14f),
                                1.0f to ZoneBlue.copy(alpha = 0.42f),
                                center = Offset(centerX, centerY)
                            ),
                            startAngle = sweepAngle - 55f,
                            sweepAngle = 55f,
                            useCenter = true,
                            topLeft = Offset(centerX - rx, centerY - ry),
                            size = Size(rx * 2f, ry * 2f)
                        )
                    }

                    drawCircle(
                        color = Color.White,
                        radius = 4.5.dp.toPx(),
                        center = Offset(centerX, centerY)
                    )

                    projectedDots.clear()
                    uiState.filteredDevices.take(45).forEach { device ->
                        val isSelected = device.id == uiState.selectedDeviceId
                        val displayBearing = if (isSelected && uiState.isEditPointMode && uiState.editingLiveBearing != null) {
                            uiState.editingLiveBearing
                        } else {
                            device.bearingDegrees
                        }

                        // Jarak ternormalisasi yang responsif terhadap Zoom In / Zoom Out
                        val scaledDistMeters = device.estimatedDistanceMeters * animatedZoom
                        val normalizedDist = when {
                            scaledDistMeters < 2.0f ->
                                (scaledDistMeters / 2.0f) * 0.33f
                            scaledDistMeters <= 5.0f ->
                                0.33f + ((scaledDistMeters - 2.0f) / 3.0f) * 0.33f
                            else ->
                                0.66f + ((scaledDistMeters - 5.0f) / 15.0f).coerceIn(0f, 0.33f)
                        }.coerceIn(0.06f, 0.99f)

                        val elevation = if (active3D) {
                            ((1.0f - normalizedDist) * 44.dp.toPx() + 10.dp.toPx())
                        } else {
                            0f
                        }

                        val (basePos, topPos) = projectPoint(displayBearing, normalizedDist, elevation)
                        val dotColor = zoneColor(device.zone)
                        val depthScale = if (active3D) {
                            (0.82f + ((topPos.y - (centerY - maxRadius)) / (maxRadius * 2f)) * 0.35f)
                                .coerceIn(0.75f, 1.25f)
                        } else {
                            1.0f
                        }
                        val dotRadius = (if (isSelected) 7.5.dp.toPx() else 5.0.dp.toPx()) * depthScale

                        if (active3D) {
                            drawCircle(
                                color = dotColor.copy(alpha = 0.25f),
                                radius = dotRadius * 0.8f,
                                center = basePos
                            )
                            drawLine(
                                color = dotColor.copy(alpha = if (isSelected) 0.9f else 0.45f),
                                start = basePos,
                                end = topPos,
                                strokeWidth = if (isSelected) 2.dp.toPx() else 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        if (device.isEditedPoint && !isSelected) {
                            drawCircle(
                                color = ZoneYellow.copy(alpha = 0.7f),
                                radius = dotRadius + 2.dp.toPx(),
                                center = topPos,
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }

                        if (isSelected) {
                            drawCircle(
                                color = if (uiState.isEditPointMode) ZoneYellow.copy(alpha = 0.35f) else dotColor.copy(alpha = 0.28f),
                                radius = dotRadius * 2.2f,
                                center = topPos
                            )
                            drawCircle(
                                color = if (uiState.isEditPointMode) ZoneYellow else Color.White,
                                radius = dotRadius + 2.5.dp.toPx(),
                                center = topPos,
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }

                        drawCircle(
                            color = dotColor,
                            radius = dotRadius,
                            center = topPos
                        )

                        projectedDots.add(
                            ProjectedRadarDot(
                                device = device,
                                x = topPos.x,
                                y = topPos.y,
                                baseX = basePos.x,
                                baseY = basePos.y,
                                radiusPx = dotRadius
                            )
                        )
                    }
                }

                // Kontrol Zoom In / Zoom Out / Reset di pojok kanan bawah Canvas
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        onClick = onZoomIn,
                        shape = RoundedCornerShape(8.dp),
                        color = CardElevatedBg.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Zoom In Radar",
                            tint = ZoneBlue,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(18.dp)
                        )
                    }
                    Surface(
                        onClick = onResetZoom,
                        shape = RoundedCornerShape(8.dp),
                        color = CardElevatedBg.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1fx", uiState.radarZoom),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        onClick = onZoomOut,
                        shape = RoundedCornerShape(8.dp),
                        color = CardElevatedBg.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = "Zoom Out Radar",
                            tint = ZoneBlue,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZoneLegendDot(color = ZoneGreen, label = "Dekat (<2m)")
                ZoneLegendDot(color = ZoneBlue, label = "Sedang (2–5m)")
                ZoneLegendDot(color = ZoneYellow, label = "Jauh (>5m)")
            }
        }
    }
}

@Composable
private fun ZoneLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TargetTrackerCard(
    device: TrackedSignalDevice,
    windowSize: Int,
    refreshRateHz: Int,
    isEditPointMode: Boolean,
    onResetPeak: () -> Unit,
    onOpenEditDialog: () -> Unit,
    onToggleDragEditMode: () -> Unit,
    onClose: () -> Unit
) {
    val accentColor = zoneColor(device.zone)
    val animatedDistance by animateFloatAsState(
        targetValue = device.estimatedDistanceMeters,
        animationSpec = tween(durationMillis = (1000 / refreshRateHz.coerceIn(1, 20)).coerceIn(45, 300)),
        label = "liveDistance"
    )
    val trendText = when (device.trend) {
        SignalTrend.MENDEKAT -> "MENDEKAT"
        SignalTrend.MENJAUH -> "MENJAUH"
        SignalTrend.STABIL -> "Stabil"
    }
    val trendColor = when (device.trend) {
        SignalTrend.MENDEKAT -> ZoneGreen
        SignalTrend.MENJAUH -> ZoneBlue
        SignalTrend.STABIL -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val channelMeta = if (device.type == SignalType.WIFI && device.frequencyMhz != null) {
        "${device.bandLabel} (${device.frequencyMhz} MHz • ${device.channelWidthLabel})"
    } else {
        "${device.bandLabel} • ${device.channelWidthLabel}"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardElevatedBg),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (device.type == SignalType.WIFI) Icons.Rounded.Wifi else Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (device.isEditedPoint) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ZoneYellow.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, ZoneYellow.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = ZoneYellow,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "Tersimpan",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ZoneYellow
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "${device.vendor} • $channelMeta",
                        fontSize = 11.sp,
                        color = if (device.isRandomizedMac) ZoneYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${device.macAddress} • Sudut ${device.bearingDegrees.toInt()}°",
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup Pelacak Target",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = CardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = String.format(Locale.US, "%.2f m", animatedDistance),
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                    Text(
                        text = if (device.manualDistanceMeters != null) {
                            "Jarak Terkunci Manual"
                        } else {
                            String.format(
                                Locale.US,
                                "Avg %.1f dBm (%d smp • %dHz)",
                                device.smoothedRssi,
                                windowSize,
                                refreshRateHz
                            )
                        },
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = trendColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, trendColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = trendText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = trendColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Peak: ${device.peakRssi} dBm",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset Peak RSSI",
                            tint = ZoneBlue,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable(onClick = onResetPeak)
                        )
                    }
                    Text(
                        text = "Mentah: ${device.currentRssi} dBm",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Tombol Edit Titik & Geser Langsung di Radar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onToggleDragEditMode,
                    shape = RoundedCornerShape(9.dp),
                    color = if (isEditPointMode) ZoneYellow.copy(alpha = 0.22f) else CardBg,
                    border = BorderStroke(
                        1.dp,
                        if (isEditPointMode) ZoneYellow else CardBorder
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditLocationAlt,
                            contentDescription = null,
                            tint = if (isEditPointMode) ZoneYellow else ZoneBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isEditPointMode) "Sedang Geser..." else "Geser Titik di Radar",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isEditPointMode) ZoneYellow else ZoneBlue
                        )
                    }
                }

                Surface(
                    onClick = onOpenEditDialog,
                    shape = RoundedCornerShape(9.dp),
                    color = CardBg,
                    border = BorderStroke(1.dp, ZoneGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = ZoneGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Edit & Simpan Titik",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ZoneGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditPointDialog(
    device: TrackedSignalDevice,
    onDismiss: () -> Unit,
    onSave: (customName: String?, bearingDegrees: Float, txOffsetDbm: Float, manualDistanceMeters: Float?) -> Unit,
    onResetDefault: () -> Unit
) {
    var nameText by remember { mutableStateOf(device.name) }
    var bearingDeg by remember { mutableFloatStateOf(device.bearingDegrees) }
    var txOffset by remember { mutableFloatStateOf(device.txPowerOffsetDbm) }
    var useManualDist by remember { mutableStateOf(device.manualDistanceMeters != null) }
    var manualDist by remember { mutableFloatStateOf(device.manualDistanceMeters ?: device.estimatedDistanceMeters) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardElevatedBg,
        icon = {
            Icon(
                imageVector = Icons.Rounded.EditLocationAlt,
                contentDescription = null,
                tint = ZoneYellow,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Edit & Simpan Titik Radar",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "MAC: ${device.macAddress}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Label / Nama Perangkat", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZoneBlue,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Arah Sudut di Radar: ${bearingDeg.toInt()}°",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ZoneBlue
                )
                Slider(
                    value = bearingDeg,
                    onValueChange = { bearingDeg = it },
                    valueRange = 0f..359f,
                    colors = SliderDefaults.colors(thumbColor = ZoneBlue, activeTrackColor = ZoneBlue)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("U 0°" to 0f, "T 90°" to 90f, "S 180°" to 180f, "B 270°" to 270f).forEach { (lbl, deg) ->
                        Surface(
                            onClick = { bearingDeg = deg },
                            shape = RoundedCornerShape(8.dp),
                            color = if (kotlin.math.abs(bearingDeg - deg) < 10f) ZoneBlue.copy(alpha = 0.2f) else CardBg,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 5.dp)
                            ) {
                                Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                HorizontalDivider(color = CardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kunci Jarak Manual", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (useManualDist) "Jarak tetap sesuai input Anda" else "Jarak otomatis real-time dari RSSI",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = useManualDist,
                        onCheckedChange = { useManualDist = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ZoneYellow)
                    )
                }

                if (useManualDist) {
                    Text(
                        text = String.format(Locale.US, "Jarak Terkunci: %.1f m", manualDist),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ZoneYellow
                    )
                    Slider(
                        value = manualDist,
                        onValueChange = { manualDist = it },
                        valueRange = 0.3f..30.0f,
                        colors = SliderDefaults.colors(thumbColor = ZoneYellow, activeTrackColor = ZoneYellow)
                    )
                } else {
                    Text(
                        text = String.format(Locale.US, "Koreksi Offset TxPower Titik: %+.1f dBm", txOffset),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = txOffset,
                        onValueChange = { txOffset = it },
                        valueRange = -15f..15f,
                        colors = SliderDefaults.colors(thumbColor = ZoneGreen, activeTrackColor = ZoneGreen)
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        val cleaned = if (nameText.trim() == device.originalName) null else nameText.trim()
                        onSave(
                            cleaned,
                            bearingDeg,
                            txOffset,
                            if (useManualDist) manualDist else null
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZoneGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        tint = Color(0xFF03210E),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Titik Permanen", color = Color(0xFF03210E), fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (device.isEditedPoint) {
                        TextButton(onClick = onResetDefault) {
                            Text("Reset Asli", color = AlertRed)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    )
}

@Composable
private fun FilterTabRow(
    selectedFilter: SignalFilter,
    totalCount: Int,
    wifiCount: Int,
    bleCount: Int,
    channelCount: Int,
    onSelectFilter: (SignalFilter) -> Unit,
    onOpenChannelCheck: () -> Unit,
    onOpenNetworkTools: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tabs = listOf(
            Triple(SignalFilter.SEMUA, "Semua ($totalCount)", Icons.Rounded.SignalCellularAlt),
            Triple(SignalFilter.WIFI, "Wi-Fi ($wifiCount)", Icons.Rounded.Wifi),
            Triple(SignalFilter.BLUETOOTH, "BLE ($bleCount)", Icons.Rounded.Bluetooth)
        )

        tabs.forEach { (filter, title, icon) ->
            val selected = selectedFilter == filter
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                label = {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = CardBg,
                    selectedContainerColor = ZoneBlue.copy(alpha = 0.18f),
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedLabelColor = ZoneBlue,
                    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedLeadingIconColor = ZoneBlue
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = CardBorder,
                    selectedBorderColor = ZoneBlue.copy(alpha = 0.6f)
                )
            )
        }

        FilterChip(
            selected = false,
            onClick = onOpenChannelCheck,
            label = {
                Text(
                    text = "Cek Channel ($channelCount)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Router,
                    contentDescription = "Cek Channel",
                    modifier = Modifier.size(15.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                containerColor = CardElevatedBg,
                labelColor = ZoneGreen,
                iconColor = ZoneGreen
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false,
                borderColor = ZoneGreen.copy(alpha = 0.45f)
            )
        )

        FilterChip(
            selected = false,
            onClick = onOpenNetworkTools,
            label = {
                Text(
                    text = "Ping & Net Tools",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Lan,
                    contentDescription = "Alat Jaringan",
                    modifier = Modifier.size(15.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                containerColor = CardElevatedBg,
                labelColor = ZoneYellow,
                iconColor = ZoneYellow
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false,
                borderColor = ZoneYellow.copy(alpha = 0.45f)
            )
        )
    }
}

@Composable
private fun CompactDeviceList(
    devices: List<TrackedSignalDevice>,
    selectedDeviceId: String?,
    isScanning: Boolean,
    onSelectDevice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (devices.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBg),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radar,
                    contentDescription = null,
                    tint = ZoneBlue.copy(alpha = 0.7f),
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = if (isScanning) {
                        "Memindai sinyal Wi-Fi & Bluetooth sekitar..."
                    } else {
                        "Belum ada sinyal tercatat. Tekan tombol Mulai."
                    },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(devices, key = { it.id }) { device ->
                val isSelected = device.id == selectedDeviceId
                val zoneClr = zoneColor(device.zone)
                val freqInfo = if (device.type == SignalType.WIFI && device.frequencyMhz != null) {
                    " • ${device.frequencyMhz} MHz"
                } else {
                    ""
                }
                Surface(
                    onClick = { onSelectDevice(device.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) CardElevatedBg else CardBg,
                    border = BorderStroke(
                        width = if (isSelected) 1.4.dp else 1.dp,
                        color = if (isSelected) zoneClr.copy(alpha = 0.8f) else CardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(zoneClr.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (device.type == SignalType.WIFI) {
                                    Icons.Rounded.Wifi
                                } else {
                                    Icons.Rounded.Bluetooth
                                },
                                contentDescription = null,
                                tint = zoneClr,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = device.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (device.isEditedPoint) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Titik Tersimpan",
                                        tint = ZoneYellow,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${device.vendor} • ${device.bandLabel}$freqInfo",
                                fontSize = 11.sp,
                                color = if (device.isRandomizedMac) {
                                    ZoneYellow
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = String.format(Locale.US, "%.2f m", device.estimatedDistanceMeters),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = zoneClr
                            )
                            Text(
                                text = String.format(Locale.US, "%.0f dBm", device.smoothedRssi),
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NetworkToolsSheet(
    networkState: NetworkToolsUiState,
    onDismiss: () -> Unit,
    onRefreshSummary: () -> Unit,
    onTargetHostChange: (String) -> Unit,
    onPingCountChange: (Int) -> Unit,
    onStartPing: () -> Unit,
    onStopPing: () -> Unit,
    onStartTraceroute: () -> Unit,
    onStopTraceroute: () -> Unit,
    onRunDnsLookup: () -> Unit,
    onStartPortScan: () -> Unit,
    onStopPortScan: () -> Unit,
    onStartLanScan: () -> Unit,
    onStopLanScan: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Info IP", "Ping", "Traceroute", "Port & DNS", "Scan LAN")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A1120),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Alat Diagnostik Jaringan",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Ping, Traceroute, DNS, Port Scanner & LAN Discovery",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            // Tab Navigasi Tools
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    val active = selectedTab == index
                    FilterChip(
                        selected = active,
                        onClick = { selectedTab = index },
                        label = {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CardBg,
                            selectedContainerColor = ZoneBlue.copy(alpha = 0.2f),
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedLabelColor = ZoneBlue
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            borderColor = CardBorder,
                            selectedBorderColor = ZoneBlue
                        )
                    )
                }
            }

            // Input Target Host (untuk Ping, Traceroute, DNS & Port Scan)
            if (selectedTab in 1..3) {
                OutlinedTextField(
                    value = networkState.targetHost,
                    onValueChange = onTargetHostChange,
                    label = { Text("Target Host / IP Address", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZoneBlue,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickTargets = buildList {
                        if (networkState.networkSummary.gatewayIp != "-") {
                            add("Gateway (${networkState.networkSummary.gatewayIp})" to networkState.networkSummary.gatewayIp)
                        }
                        add("8.8.8.8" to "8.8.8.8")
                        add("1.1.1.1" to "1.1.1.1")
                        add("google.com" to "google.com")
                    }
                    quickTargets.forEach { (label, value) ->
                        Surface(
                            onClick = { onTargetHostChange(value) },
                            shape = RoundedCornerShape(8.dp),
                            color = CardElevatedBg,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                color = ZoneBlue,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> NetworkInfoTabContent(
                        summary = networkState.networkSummary,
                        onRefresh = onRefreshSummary,
                        onUseGateway = {
                            if (networkState.networkSummary.gatewayIp != "-") {
                                onTargetHostChange(networkState.networkSummary.gatewayIp)
                                selectedTab = 1
                            }
                        }
                    )
                    1 -> PingTabContent(
                        state = networkState,
                        onPingCountChange = onPingCountChange,
                        onStart = onStartPing,
                        onStop = onStopPing
                    )
                    2 -> TracerouteTabContent(
                        state = networkState,
                        onStart = onStartTraceroute,
                        onStop = onStopTraceroute
                    )
                    3 -> PortDnsTabContent(
                        state = networkState,
                        onRunDns = onRunDnsLookup,
                        onStartPortScan = onStartPortScan,
                        onStopPortScan = onStopPortScan
                    )
                    4 -> LanScanTabContent(
                        state = networkState,
                        onStart = onStartLanScan,
                        onStop = onStopLanScan,
                        onSelectHost = { ip ->
                            onTargetHostChange(ip)
                            selectedTab = 3
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkInfoTabContent(
    summary: NetworkInterfaceSummary,
    onRefresh: () -> Unit,
    onUseGateway: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusRow("Koneksi Aktif", summary.transportLabel, ZoneGreen)
            StatusRow("Interface", summary.interfaceName, ZoneBlue)
            StatusRow("IP Lokal (IPv4)", summary.localIpv4, MaterialTheme.colorScheme.onSurface)
            StatusRow("Gateway / Router", summary.gatewayIp, ZoneYellow)
            StatusRow(
                "DNS Server",
                if (summary.dnsServers.isEmpty()) "-" else summary.dnsServers.joinToString(", "),
                MaterialTheme.colorScheme.onSurface
            )
            if (summary.localIpv6 != "-") {
                StatusRow("IPv6 Lokal", summary.localIpv6, MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (summary.wifiSsid != "-") {
                HorizontalDivider(color = CardBorder)
                StatusRow("SSID Wi-Fi", summary.wifiSsid, ZoneBlue)
                summary.linkSpeedMbps?.let {
                    StatusRow("Kecepatan Link", "$it Mbps", ZoneGreen)
                }
                summary.frequencyMhz?.let {
                    StatusRow("Frekuensi Wi-Fi", "$it MHz", MaterialTheme.colorScheme.onSurface)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Segarkan Info", fontSize = 12.sp)
                }
                if (summary.gatewayIp != "-") {
                    Button(
                        onClick = onUseGateway,
                        colors = ButtonDefaults.buttonColors(containerColor = ZoneBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ping Gateway", color = Color(0xFF031525), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PingTabContent(
    state: NetworkToolsUiState,
    onPingCountChange: (Int) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(4, 10, 20).forEach { count ->
            val active = state.pingCount == count
            Surface(
                onClick = { onPingCountChange(count) },
                shape = RoundedCornerShape(8.dp),
                color = if (active) ZoneBlue.copy(alpha = 0.2f) else CardBg,
                border = BorderStroke(1.dp, if (active) ZoneBlue else CardBorder)
            ) {
                Text(
                    text = "${count}x",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) ZoneBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = if (state.isPinging) onStop else onStart,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (state.isPinging) AlertRed else ZoneGreen
            )
        ) {
            Text(
                text = if (state.isPinging) "Stop Ping" else "Mulai Ping",
                color = Color(0xFF031525),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }

    if (state.pingSent > 0 || state.pingLines.isNotEmpty()) {
        val lossPct = if (state.pingSent > 0) {
            (((state.pingSent - state.pingReceived).coerceAtLeast(0).toFloat() / state.pingSent) * 100f).toInt()
        } else 0
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardElevatedBg,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Terkirim / Terima", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${state.pingSent} / ${state.pingReceived} (Loss $lossPct%)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Min / Avg / Max", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (state.pingAvgMs != null) {
                            String.format(Locale.US, "%.1f / %.1f / %.1f ms", state.pingMinMs ?: 0f, state.pingAvgMs, state.pingMaxMs ?: 0f)
                        } else {
                            "- ms"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ZoneGreen
                    )
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF050A14),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state.pingLines.isEmpty()) {
                Text(
                    text = "Tekan 'Mulai Ping' untuk menguji latensi ICMP/TCP ke target.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.pingLines.forEach { line ->
                    Text(
                        text = line.rawLine,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (line.isSuccess) ZoneGreen else ZoneYellow
                    )
                }
            }
        }
    }
}

@Composable
private fun TracerouteTabContent(
    state: NetworkToolsUiState,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    Button(
        onClick = if (state.isTracing) onStop else onStart,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (state.isTracing) AlertRed else ZoneBlue
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (state.isTracing) "Hentikan Traceroute" else "Jalankan Traceroute",
            color = Color(0xFF031525),
            fontWeight = FontWeight.Bold
        )
    }

    if (state.isTracing) {
        LinearProgressIndicator(
            color = ZoneBlue,
            trackColor = CardBg,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (state.tracerouteHops.isEmpty() && !state.isTracing) {
        Text(
            text = "Melacak setiap router hop dari perangkat Anda hingga host tujuan (TTL 1..24).",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        state.tracerouteHops.forEach { hop ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CardBg,
                border = BorderStroke(
                    1.dp,
                    when {
                        hop.isDestination -> ZoneGreen.copy(alpha = 0.6f)
                        hop.isTimedOut -> CardBorder
                        else -> ZoneBlue.copy(alpha = 0.35f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (hop.isDestination) ZoneGreen.copy(alpha = 0.2f) else CardElevatedBg
                    ) {
                        Text(
                            text = "#${hop.hopNumber}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hop.isDestination) ZoneGreen else ZoneBlue,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = hop.ipAddress ?: "* * * (Timeout)",
                            fontSize = 12.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hop.isTimedOut) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                        if (!hop.hostname.isNullOrBlank()) {
                            Text(
                                text = hop.hostname,
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = hop.rttMs?.let { String.format(Locale.US, "%.1f ms", it) } ?: "-",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hop.isDestination) ZoneGreen else ZoneYellow
                    )
                }
            }
        }
    }
}

@Composable
private fun PortDnsTabContent(
    state: NetworkToolsUiState,
    onRunDns: () -> Unit,
    onStartPortScan: () -> Unit,
    onStopPortScan: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onRunDns,
            enabled = !state.isDnsLoading,
            colors = ButtonDefaults.buttonColors(containerColor = ZoneBlue),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = if (state.isDnsLoading) "Resolving..." else "DNS Lookup",
                color = Color(0xFF031525),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
        Button(
            onClick = if (state.isPortScanning) onStopPortScan else onStartPortScan,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (state.isPortScanning) AlertRed else ZoneGreen
            ),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = if (state.isPortScanning) "Stop Scan" else "Scan Port TCP",
                color = Color(0xFF031525),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }

    state.dnsResult?.let { dns ->
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("Hasil DNS (${dns.latencyMs} ms)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ZoneBlue)
                if (dns.error != null) {
                    Text(dns.error, fontSize = 11.5.sp, color = AlertRed)
                } else {
                    dns.canonicalHost?.let { StatusRow("Canonical", it, MaterialTheme.colorScheme.onSurface) }
                    if (dns.ipv4List.isNotEmpty()) {
                        StatusRow("IPv4 (A)", dns.ipv4List.joinToString("\n"), ZoneGreen)
                    }
                    if (dns.ipv6List.isNotEmpty()) {
                        StatusRow("IPv6 (AAAA)", dns.ipv6List.take(2).joinToString("\n"), ZoneYellow)
                    }
                }
            }
        }
    }

    if (state.isPortScanning) {
        LinearProgressIndicator(color = ZoneGreen, trackColor = CardBg, modifier = Modifier.fillMaxWidth())
    }

    if (state.portResults.isNotEmpty()) {
        Text(
            text = "Port Terbuka: ${state.portResults.count { it.isOpen }} / ${state.portResults.size} port dicek",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = ZoneGreen
        )
        state.portResults.forEach { p ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CardBg,
                border = BorderStroke(1.dp, if (p.isOpen) ZoneGreen.copy(alpha = 0.5f) else CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Port ${p.port} (${p.serviceName})",
                        fontSize = 12.sp,
                        fontWeight = if (p.isOpen) FontWeight.Bold else FontWeight.Normal,
                        color = if (p.isOpen) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (p.isOpen) "TERBUKA (${p.latencyMs}ms)" else "Tutup",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (p.isOpen) ZoneGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LanScanTabContent(
    state: NetworkToolsUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSelectHost: (String) -> Unit
) {
    val prefix = state.networkSummary.subnetPrefix
    Button(
        onClick = if (state.isLanScanning) onStop else onStart,
        enabled = prefix.isNotBlank(),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (state.isLanScanning) AlertRed else ZoneGreen
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (state.isLanScanning) {
                "Hentikan Scan LAN (${(state.lanProgress * 100).toInt()}%)"
            } else if (prefix.isNotBlank()) {
                "Pindai Perangkat LAN ($prefix.1–254)"
            } else {
                "Sambungkan ke Wi-Fi atau USB-C Ethernet"
            },
            color = Color(0xFF031525),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }

    if (state.isLanScanning) {
        LinearProgressIndicator(
            progress = { state.lanProgress },
            color = ZoneGreen,
            trackColor = CardBg,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (state.lanHosts.isEmpty() && !state.isLanScanning) {
        Text(
            text = "Menemukan IP aktif, MAC address, dan vendor di jaringan Wi-Fi atau adapter Ethernet USB-C lokal Anda. Ketuk hasil host untuk cek Port/Ping.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        state.lanHosts.forEach { host ->
            Surface(
                onClick = { onSelectHost(host.ipAddress) },
                shape = RoundedCornerShape(10.dp),
                color = CardBg,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = host.ipAddress,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = ZoneBlue
                        )
                        Text(
                            text = listOfNotNull(host.vendor, host.macAddress, host.hostname).joinToString(" • "),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${host.rttMs} ms",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ZoneGreen
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollapsibleSettingsSheet(
    uiState: RadarUiState,
    onDismiss: () -> Unit,
    onToggleAutoSensors: (Boolean) -> Unit,
    onResetOrientation: () -> Unit,
    onTiltSensitivityChange: (Float) -> Unit,
    onRefreshRateChange: (Int) -> Unit,
    onTxPowerChange: (Float) -> Unit,
    onPathLossChange: (Float) -> Unit,
    onMovingAverageChange: (Int) -> Unit,
    onRequestBluetoothPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenFullAbout: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expandSensors by remember { mutableStateOf(false) }
    var expandCalibration by remember { mutableStateOf(true) }
    var expandPermissions by remember { mutableStateOf(true) }
    var expandAbout by remember { mutableStateOf(false) }

    val previewDevice = uiState.selectedDevice ?: uiState.devices.firstOrNull()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A1120),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Pengaturan & Kalibrasi Real-Time",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Atur refresh rate, moving average, kalibrasi jarak, dan izin Bluetooth secara langsung.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CollapsibleSectionCard(
                title = "1. Refresh Rate, Moving Avg & Jarak Real-Time",
                subtitle = "${uiState.refreshRateHz} Hz (${uiState.refreshIntervalMs}ms) • Avg ${uiState.movingAverageWindow} • Tx ${uiState.txPowerDbm.toInt()} dBm",
                icon = Icons.Rounded.Speed,
                expanded = expandCalibration,
                onToggle = { expandCalibration = !expandCalibration }
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardElevatedBg,
                    border = BorderStroke(1.dp, ZoneBlue.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (previewDevice != null) {
                                    "Monitor Live: ${previewDevice.name}"
                                } else {
                                    "Monitor Live (Menunggu Sinyal)"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ZoneBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${uiState.refreshRateHz} Hz",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ZoneGreen
                            )
                        }

                        if (previewDevice != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("RSSI Mentah", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${previewDevice.currentRssi} dBm", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Moving Avg", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        String.format(Locale.US, "%.1f dBm", previewDevice.smoothedRssi),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ZoneBlue
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Jarak Real-Time", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        String.format(Locale.US, "%.2f m", previewDevice.estimatedDistanceMeters),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = zoneColor(previewDevice.zone)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Mulai pemindaian atau pilih perangkat di radar untuk melihat perhitungan moving average & jarak berubah secara real-time.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "Refresh Rate Real-Time: ${uiState.refreshRateHz} Hz (setiap ${uiState.refreshIntervalMs} ms)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ZoneGreen
                )
                Slider(
                    value = uiState.refreshRateHz.toFloat(),
                    onValueChange = { onRefreshRateChange(it.toInt()) },
                    valueRange = 1f..20f,
                    steps = 18,
                    colors = SliderDefaults.colors(thumbColor = ZoneGreen, activeTrackColor = ZoneGreen)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 5, 10, 20).forEach { presetHz ->
                        val active = uiState.refreshRateHz == presetHz
                        Surface(
                            onClick = { onRefreshRateChange(presetHz) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) ZoneGreen.copy(alpha = 0.2f) else CardElevatedBg,
                            border = BorderStroke(1.dp, if (active) ZoneGreen else CardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${presetHz}Hz",
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) ZoneGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Jendela Moving Average: ${uiState.movingAverageWindow} sampel terakhir",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = uiState.movingAverageWindow.toFloat(),
                    onValueChange = { onMovingAverageChange(it.toInt()) },
                    valueRange = 3f..15f,
                    steps = 11,
                    colors = SliderDefaults.colors(thumbColor = ZoneGreen, activeTrackColor = ZoneGreen)
                )

                Text(
                    text = "TxPower Referensi Jarak 1m: ${uiState.txPowerDbm.toInt()} dBm",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = uiState.txPowerDbm,
                    onValueChange = onTxPowerChange,
                    valueRange = -75f..-45f,
                    colors = SliderDefaults.colors(thumbColor = ZoneBlue, activeTrackColor = ZoneBlue)
                )

                Text(
                    text = String.format(Locale.US, "Konstanta Path Loss Jarak (n): %.2f", uiState.pathLossExponent),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = uiState.pathLossExponent,
                    onValueChange = onPathLossChange,
                    valueRange = 1.8f..4.0f,
                    colors = SliderDefaults.colors(thumbColor = ZoneBlue, activeTrackColor = ZoneBlue)
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ZoneYellow.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, ZoneYellow.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Catatan Wi-Fi Scan Throttling Android: Sejak Android 9+, pembaruan scan Wi-Fi dibatasi 4x per 2 menit oleh sistem, sedangkan BLE berjalan terus-menerus mengikuti Refresh Rate di atas. Anda dapat mematikan pembatasan Wi-Fi di Opsi Pengembang.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Color(0xFFFEF08A),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            CollapsibleSectionCard(
                title = "2. Izin Bluetooth, Wi-Fi & Pintasan Setelan",
                subtitle = if (uiState.permissionState.isReadyForFullScan) {
                    "Bluetooth & Wi-Fi Siap Penuh"
                } else if (!uiState.permissionState.canScanBle) {
                    "Bluetooth Perlu Izin / Diaktifkan"
                } else {
                    "Perlu Tindakan Izin / Lokasi"
                },
                icon = Icons.Rounded.Security,
                expanded = expandPermissions,
                onToggle = { expandPermissions = !expandPermissions }
            ) {
                StatusRow(
                    label = "Izin Bluetooth Scan (BLE)",
                    value = if (uiState.permissionState.hasBluetoothScanPermission) "Diizinkan" else "Ditolak",
                    valueColor = if (uiState.permissionState.hasBluetoothScanPermission) ZoneGreen else AlertRed
                )
                StatusRow(
                    label = "Izin Bluetooth Connect",
                    value = if (uiState.permissionState.hasBluetoothConnectPermission) "Diizinkan" else "Ditolak",
                    valueColor = if (uiState.permissionState.hasBluetoothConnectPermission) ZoneGreen else AlertRed
                )
                StatusRow(
                    label = "Adaptor Bluetooth",
                    value = if (!uiState.permissionState.isBluetoothSupported) {
                        "Tidak Didukung"
                    } else if (uiState.permissionState.isBluetoothEnabled) {
                        "Aktif (ON)"
                    } else {
                        "Mati (OFF)"
                    },
                    valueColor = if (uiState.permissionState.isBluetoothEnabled) ZoneGreen else ZoneYellow
                )
                StatusRow(
                    label = "Status BLE Scanner",
                    value = "${uiState.blePacketCount} paket",
                    valueColor = if (uiState.blePacketCount > 0) ZoneGreen else ZoneBlue
                )
                Text(
                    text = uiState.bleStatusMessage,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = CardBorder)

                StatusRow(
                    label = "Izin Lokasi Presisi",
                    value = if (uiState.permissionState.hasLocationPermission) "Diizinkan" else "Ditolak",
                    valueColor = if (uiState.permissionState.hasLocationPermission) ZoneGreen else AlertRed
                )
                StatusRow(
                    label = "Izin Wi-Fi Sekitar",
                    value = if (uiState.permissionState.hasNearbyWifiPermission) "Diizinkan" else "Ditolak",
                    valueColor = if (uiState.permissionState.hasNearbyWifiPermission) ZoneGreen else AlertRed
                )
                StatusRow(
                    label = "Layanan Lokasi (GPS)",
                    value = if (uiState.permissionState.isLocationServiceEnabled) "Aktif" else "Mati",
                    valueColor = if (uiState.permissionState.isLocationServiceEnabled) ZoneGreen else AlertRed
                )

                if (!uiState.permissionState.hasBluetoothPermission) {
                    Button(
                        onClick = onRequestBluetoothPermissions,
                        colors = ButtonDefaults.buttonColors(containerColor = ZoneBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = Color(0xFF031525),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Izinkan Bluetooth Sekarang", color = Color(0xFF031525), fontWeight = FontWeight.Bold)
                    }
                }

                if (uiState.permissionState.isBluetoothSupported && !uiState.permissionState.isBluetoothEnabled) {
                    Button(
                        onClick = onEnableBluetooth,
                        colors = ButtonDefaults.buttonColors(containerColor = ZoneGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsBluetooth,
                            contentDescription = null,
                            tint = Color(0xFF03210E),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nyalakan Bluetooth", color = Color(0xFF03210E), fontWeight = FontWeight.Bold)
                    }
                }

                if (!uiState.permissionState.allPermissionsGranted) {
                    OutlinedButton(
                        onClick = onRequestPermissions,
                        border = BorderStroke(1.dp, ZoneBlue.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Minta Semua Izin Runtime", color = ZoneBlue, fontWeight = FontWeight.SemiBold)
                    }
                }

                ShortcutButton(
                    icon = Icons.Rounded.SettingsBluetooth,
                    label = "Buka Setelan Bluetooth",
                    onClick = onOpenBluetoothSettings
                )
                ShortcutButton(
                    icon = Icons.Rounded.Settings,
                    label = "Buka Setelan Aplikasi (Izin)",
                    onClick = onOpenAppSettings
                )
                ShortcutButton(
                    icon = Icons.Rounded.LocationOn,
                    label = "Buka Setelan Lokasi (GPS)",
                    onClick = onOpenLocationSettings
                )
                ShortcutButton(
                    icon = Icons.Rounded.DeveloperMode,
                    label = "Buka Setelan Pengembang",
                    onClick = onOpenDeveloperSettings
                )
            }

            CollapsibleSectionCard(
                title = "3. Sensor Kompas, Magnetometer & Gyroscope",
                subtitle = if (uiState.useAutoSensors) "Mode Otomatis Aktif" else "Mode Geser Manual",
                icon = Icons.Rounded.Sensors,
                expanded = expandSensors,
                onToggle = { expandSensors = !expandSensors }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kompas & Gyro Otomatis",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (uiState.useAutoSensors) {
                                "Mengikuti arah magnetometer & kemiringan gyroscope"
                            } else {
                                "Geser radar secara manual dengan jari"
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.useAutoSensors,
                        onCheckedChange = onToggleAutoSensors,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ZoneBlue
                        )
                    )
                }

                if (!uiState.useAutoSensors) {
                    OutlinedButton(
                        onClick = onResetOrientation,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset Orientasi Manual", fontSize = 12.sp)
                    }
                }

                HorizontalDivider(color = CardBorder)

                StatusRow(
                    label = "Gyroscope (Mode 3D)",
                    value = if (uiState.hasGyroscope) "Tersedia" else "Tidak Tersedia (Mode 2D)",
                    valueColor = if (uiState.hasGyroscope) ZoneGreen else ZoneYellow
                )
                StatusRow(
                    label = "Magnetometer (Kompas)",
                    value = if (uiState.hasMagnetometer) "Tersedia" else "Tidak Tersedia",
                    valueColor = if (uiState.hasMagnetometer) ZoneGreen else AlertRed
                )
                val accuracyLabel = when (uiState.magnetometerAccuracy) {
                    MagnetometerAccuracy.TINGGI -> "Tinggi (Optimal)"
                    MagnetometerAccuracy.SEDANG -> "Sedang"
                    MagnetometerAccuracy.RENDAH -> "Rendah — Kalibrasi Angka 8"
                    MagnetometerAccuracy.TIDAK_TERKALIBRASI -> "Perlu Kalibrasi (Gerakkan Angka 8)"
                    MagnetometerAccuracy.TIDAK_TERSEDIA -> "Tidak Tersedia"
                }
                val accuracyColor = when (uiState.magnetometerAccuracy) {
                    MagnetometerAccuracy.TINGGI -> ZoneGreen
                    MagnetometerAccuracy.SEDANG -> ZoneBlue
                    MagnetometerAccuracy.RENDAH, MagnetometerAccuracy.TIDAK_TERKALIBRASI -> ZoneYellow
                    MagnetometerAccuracy.TIDAK_TERSEDIA -> AlertRed
                }
                StatusRow(
                    label = "Akurasi Magnetometer",
                    value = accuracyLabel,
                    valueColor = accuracyColor
                )

                Text(
                    text = String.format(Locale.US, "Sensitivitas Tilt 3D: %.1fx", uiState.tiltSensitivity),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = uiState.tiltSensitivity,
                    onValueChange = onTiltSensitivityChange,
                    valueRange = 0.4f..1.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = ZoneBlue,
                        activeTrackColor = ZoneBlue
                    )
                )
            }

            CollapsibleSectionCard(
                title = "4. Tentang Aplikasi",
                subtitle = "Versi ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${uiState.savedPointCount} titik tersimpan",
                icon = Icons.Rounded.Info,
                expanded = expandAbout,
                onToggle = { expandAbout = !expandAbout }
            ) {
                StatusRow(label = "Nama Aplikasi", value = "Pelacak Sinyal Sekitar", valueColor = ZoneBlue)
                StatusRow(
                    label = "Versi",
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                StatusRow(label = "Titik Tersimpan", value = "${uiState.savedPointCount} perangkat", valueColor = ZoneYellow)
                StatusRow(label = "Author", value = "harissabtulibur", valueColor = ZoneGreen)
                Text(
                    text = "Radar sinyal Wi-Fi & BLE fullscreen 2D/3D dengan zoom, edit & simpan posisi titik, refresh rate real-time, pemeriksa channel, serta alat diagnostik jaringan (Ping, Traceroute, DNS, Port Scan, LAN Discovery).",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onOpenFullAbout,
                    border = BorderStroke(1.dp, ZoneBlue.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tampilkan Dialog Tentang", color = ZoneBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelAnalyzerSheet(
    uiState: RadarUiState,
    onDismiss: () -> Unit,
    onRequestBtPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onSelectDevice: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bleDevices = uiState.devices.filter { it.type == SignalType.BLUETOOTH }
    val wifiChannels = uiState.wifiChannelSummaries

    val recommended24Channel = remember(wifiChannels) {
        val counts24 = mapOf(
            1 to wifiChannels.filter { it.band == "2.4 GHz" && it.channelNumber in 1..3 }.sumOf { it.deviceCount },
            6 to wifiChannels.filter { it.band == "2.4 GHz" && it.channelNumber in 4..8 }.sumOf { it.deviceCount },
            11 to wifiChannels.filter { it.band == "2.4 GHz" && it.channelNumber in 9..14 }.sumOf { it.deviceCount }
        )
        counts24.minByOrNull { it.value }?.key ?: 1
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A1120),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Pemeriksa Channel Wi-Fi & BLE",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Cek kepadatan channel Wi-Fi dan status radio Bluetooth LE",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = ZoneBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Channel & Status Bluetooth LE",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    StatusRow(
                        label = "Izin Bluetooth (Scan & Connect)",
                        value = if (uiState.permissionState.hasBluetoothPermission) "Aktif" else "Belum Diizinkan",
                        valueColor = if (uiState.permissionState.hasBluetoothPermission) ZoneGreen else AlertRed
                    )
                    StatusRow(
                        label = "Adaptor Bluetooth",
                        value = if (uiState.permissionState.isBluetoothEnabled) "Menyala" else "Mati",
                        valueColor = if (uiState.permissionState.isBluetoothEnabled) ZoneGreen else ZoneYellow
                    )
                    StatusRow(
                        label = "Channel Advertising BLE",
                        value = "Ch 37 (2402) • Ch 38 (2426) • Ch 39 (2480 MHz)",
                        valueColor = ZoneBlue
                    )
                    StatusRow(
                        label = "Perangkat / Paket BLE",
                        value = "${bleDevices.size} perangkat • ${uiState.blePacketCount} paket",
                        valueColor = if (bleDevices.isNotEmpty()) ZoneGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = uiState.bleStatusMessage,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!uiState.permissionState.hasBluetoothPermission) {
                        Button(
                            onClick = onRequestBtPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = ZoneBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Izinkan Bluetooth Sekarang", color = Color(0xFF031525), fontWeight = FontWeight.Bold)
                        }
                    } else if (!uiState.permissionState.isBluetoothEnabled) {
                        Button(
                            onClick = onEnableBluetooth,
                            colors = ButtonDefaults.buttonColors(containerColor = ZoneGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Nyalakan Bluetooth", color = Color(0xFF03210E), fontWeight = FontWeight.Bold)
                        }
                    }

                    if (bleDevices.isNotEmpty()) {
                        HorizontalDivider(color = CardBorder)
                        bleDevices.take(8).forEach { ble ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectDevice(ble.id) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ble.name,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${ble.vendor} • ${ble.channelWidthLabel}",
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${ble.currentRssi} dBm",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = zoneColor(ble.zone)
                                )
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = ZoneGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Channel Wi-Fi Terdeteksi",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (wifiChannels.any { it.band == "2.4 GHz" }) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ZoneGreen.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, ZoneGreen.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Saran 2.4G: Ch $recommended24Channel",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ZoneGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (wifiChannels.isEmpty()) {
                        Text(
                            text = "Belum ada channel Wi-Fi terdeteksi. Pastikan Wi-Fi & GPS aktif lalu mulai pemindaian.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        wifiChannels.forEach { info ->
                            val congestionRatio = (info.deviceCount / 5f).coerceIn(0.15f, 1f)
                            val congestionColor = when {
                                info.deviceCount <= 1 -> ZoneGreen
                                info.deviceCount <= 3 -> ZoneBlue
                                else -> ZoneYellow
                            }
                            val congestionLabel = when {
                                info.deviceCount <= 1 -> "Sepi"
                                info.deviceCount <= 3 -> "Normal"
                                else -> "Padat"
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CardElevatedBg,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Ch ${info.channelNumber} • ${info.band} (${info.frequencyMhz} MHz • ${info.widthLabel})",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "$congestionLabel (${info.deviceCount} AP)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = congestionColor
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { congestionRatio },
                                        color = congestionColor,
                                        trackColor = Color(0xFF1E293B),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    Text(
                                        text = "Terkuat: ${info.strongestRssi} dBm • ${info.deviceNames.joinToString(", ")}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "chevronRotation"
    )

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ZoneBlue,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Tutup" else "Buka",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = CardBorder)
                    content()
                }
            }
        }
    }
}

@Composable
private fun StatusRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun ShortcutButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ZoneBlue,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PermissionRequiredDialog(
    permissionState: PermissionStatusState,
    onDismiss: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestBtPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardElevatedBg,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = ZoneBlue,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Izin Bluetooth, Wi-Fi & Lokasi",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "Pastikan seluruh izin dan radio di bawah ini aktif agar pemindaian Bluetooth BLE dan Wi-Fi berjalan:",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PermissionChecklistItem("Izin Bluetooth Scan (BLE)", permissionState.hasBluetoothScanPermission)
                PermissionChecklistItem("Izin Bluetooth Connect", permissionState.hasBluetoothConnectPermission)
                PermissionChecklistItem("Adaptor Bluetooth Aktif", permissionState.isBluetoothEnabled)
                PermissionChecklistItem("Izin Lokasi Presisi", permissionState.hasLocationPermission)
                PermissionChecklistItem("Izin Perangkat Wi-Fi Sekitar", permissionState.hasNearbyWifiPermission)
                PermissionChecklistItem("Layanan Lokasi (GPS) Aktif", permissionState.isLocationServiceEnabled)
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!permissionState.hasBluetoothPermission) {
                    Button(
                        onClick = onRequestBtPermissions,
                        colors = ButtonDefaults.buttonColors(containerColor = ZoneBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Izinkan Bluetooth Sekarang",
                            color = Color(0xFF031525),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (permissionState.isBluetoothSupported && !permissionState.isBluetoothEnabled) {
                    Button(
                        onClick = onEnableBluetooth,
                        colors = ButtonDefaults.buttonColors(containerColor = ZoneGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nyalakan Bluetooth",
                            color = Color(0xFF03210E),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenAppSettings,
                    border = BorderStroke(1.dp, ZoneBlue.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Buka Setelan Aplikasi", color = ZoneBlue, fontWeight = FontWeight.SemiBold)
                }

                if (!permissionState.isLocationServiceEnabled) {
                    OutlinedButton(
                        onClick = onOpenLocationSettings,
                        border = BorderStroke(1.dp, ZoneYellow.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = ZoneYellow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buka Setelan Lokasi", color = ZoneYellow)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onRequestPermissions) {
                        Text("Minta Semua Izin", color = ZoneGreen)
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Nanti", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    )
}

@Composable
private fun PermissionChecklistItem(label: String, granted: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = null,
            tint = if (granted) ZoneGreen else AlertRed,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (granted) MaterialTheme.colorScheme.onSurface else Color(0xFFFECACA)
        )
    }
}

@Composable
private fun AboutAppDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardElevatedBg,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ZoneBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radar,
                    contentDescription = null,
                    tint = ZoneBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Pelacak Sinyal Sekitar",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardBg,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusRow(
                            label = "Versi Aplikasi",
                            value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            valueColor = ZoneBlue
                        )
                        StatusRow(
                            label = "Author",
                            value = "harissabtulibur",
                            valueColor = ZoneGreen
                        )
                    }
                }

                Text(
                    text = "Radar sinyal Wi-Fi & BLE fullscreen 2D/3D dengan zoom in/out, edit & simpan posisi titik radar, jarak real-time Moving Average RSSI, pemeriksa channel, serta alat diagnostik jaringan (Ping, Traceroute, DNS, Port Scan & LAN Discovery).",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ZoneBlue)
            ) {
                Text("Tutup", color = Color(0xFF031525), fontWeight = FontWeight.Bold)
            }
        }
    )
}

private fun zoneColor(zone: DistanceZone): Color {
    return when (zone) {
        DistanceZone.SANGAT_DEKAT -> ZoneGreen
        DistanceZone.DEKAT -> ZoneBlue
        DistanceZone.JAUH -> ZoneYellow
    }
}

@SuppressLint("MissingPermission")
private fun launchBluetoothEnablePrompt(
    context: Context,
    launchIntent: (Intent) -> Unit
) {
    try {
        launchIntent(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
    } catch (_: Exception) {
        openBluetoothSettings(context)
    }
}

private fun openBluetoothSettings(context: Context) {
    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        openAppSettings(context)
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun openLocationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun openDeveloperSettings(context: Context) {
    val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(devIntent)
    } catch (_: Exception) {
        val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallbackIntent)
    }
}
