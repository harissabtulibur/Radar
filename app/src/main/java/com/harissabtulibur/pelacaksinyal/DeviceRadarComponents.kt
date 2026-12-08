package com.harissabtulibur.pelacaksinyal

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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private val DevGreen = Color(0xFF22C55E)
private val DevBlue = Color(0xFF38BDF8)
private val DevYellow = Color(0xFFFACC15)
private val DevRed = Color(0xFFF87171)
private val DevSlate = Color(0xFF94A3B8)
private val DevCardBg = Color(0xFF0E1729)
private val DevElevatedBg = Color(0xFF152238)
private val DevBorder = Color(0xFF22334F)

private data class ProjectedNetworkDot(
    val device: TrackedNetworkDevice,
    val x: Float,
    val y: Float,
    val radiusPx: Float
)

@Composable
fun AppModeSwitcherBar(
    activeTab: AppRadarTab,
    newDeviceCount: Int,
    onSelectTab: (AppRadarTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val rfSelected = activeTab == AppRadarTab.RF_RADAR
        Surface(
            onClick = { onSelectTab(AppRadarTab.RF_RADAR) },
            shape = RoundedCornerShape(11.dp),
            color = if (rfSelected) DevBlue.copy(alpha = 0.18f) else DevCardBg,
            border = BorderStroke(1.dp, if (rfSelected) DevBlue else DevBorder),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radar,
                    contentDescription = null,
                    tint = if (rfSelected) DevBlue else DevSlate,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Radar Sinyal RF",
                    fontSize = 12.sp,
                    fontWeight = if (rfSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (rfSelected) DevBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val devSelected = activeTab == AppRadarTab.WIFI_DEVICE_RADAR
        Surface(
            onClick = { onSelectTab(AppRadarTab.WIFI_DEVICE_RADAR) },
            shape = RoundedCornerShape(11.dp),
            color = if (devSelected) DevGreen.copy(alpha = 0.18f) else DevCardBg,
            border = BorderStroke(1.dp, if (devSelected) DevGreen else DevBorder),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Devices,
                    contentDescription = null,
                    tint = if (devSelected) DevGreen else DevSlate,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (newDeviceCount > 0) {
                        "Wi-Fi Device ($newDeviceCount Baru)"
                    } else {
                        "Wi-Fi Device Radar"
                    },
                    fontSize = 12.sp,
                    fontWeight = if (devSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (devSelected) DevGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ColumnScope.WifiDeviceRadarContent(
    deviceState: DeviceRadarUiState,
    networkSummary: NetworkInterfaceSummary,
    onRefreshNetwork: () -> Unit,
    onSelectScanMode: (DeviceScanMode) -> Unit,
    onSelectPositionMode: (DeviceRadarPositionMode) -> Unit,
    onStartBasicScan: () -> Unit,
    onStopBasicScan: () -> Unit,
    onOpenRouterLoginSheet: () -> Unit,
    onRefreshRouterClients: () -> Unit,
    onOpenCalibrationDialog: () -> Unit,
    onSelectDevice: (String?) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onPinchZoom: (Float) -> Unit,
    onClearNewBadges: () -> Unit,
    onClearDevices: () -> Unit,
    onInspectIpInNetTools: (String) -> Unit
) {
    // 1. Banner Status Interface Jaringan (Wi-Fi atau USB-C Ethernet)
    NetworkInterfaceBanner(
        summary = networkSummary,
        onRefresh = onRefreshNetwork
    )

    // 2. Kontrol Mode A (Basic Scan) & Mode B (Router Login)
    DeviceScanControlsCard(
        deviceState = deviceState,
        networkSummary = networkSummary,
        onSelectScanMode = onSelectScanMode,
        onStartBasicScan = onStartBasicScan,
        onStopBasicScan = onStopBasicScan,
        onOpenRouterLoginSheet = onOpenRouterLoginSheet,
        onRefreshRouterClients = onRefreshRouterClients
    )

    // 3. Radar 2D Perangkat Jaringan (Posisi Logis / Kedekatan Sinyal)
    DeviceRadar2DCard(
        deviceState = deviceState,
        onSelectPositionMode = onSelectPositionMode,
        onOpenCalibrationDialog = onOpenCalibrationDialog,
        onSelectDevice = { id -> onSelectDevice(id) },
        onZoomIn = onZoomIn,
        onZoomOut = onZoomOut,
        onResetZoom = onResetZoom,
        onPinchZoom = onPinchZoom
    )

    // 4. Kartu Informasi Perangkat Terpilih (Captured into local val - NO smart cast issues)
    val selectedDev = deviceState.selectedNetworkDevice
    AnimatedVisibility(
        visible = selectedDev != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        if (selectedDev != null) {
            SelectedNetworkDeviceCard(
                device = selectedDev,
                onInspectIp = {
                    if (selectedDev.ipAddress.isNotBlank() && selectedDev.ipAddress != "-") {
                        onInspectIpInNetTools(selectedDev.ipAddress)
                    }
                },
                onClose = { onSelectDevice(null) }
            )
        }
    }

    // 5. Ringkasan Jumlah & Daftar Perangkat Terdeteksi
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Perangkat (${deviceState.devices.size}) • Aktif: ${deviceState.responsiveCount} • Tanpa Respon: ${deviceState.noResponseCount}",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (deviceState.newDeviceCount > 0) {
                Surface(
                    onClick = onClearNewBadges,
                    shape = RoundedCornerShape(7.dp),
                    color = DevYellow.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, DevYellow.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Tandai Lihat",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = DevYellow,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            if (deviceState.devices.isNotEmpty() && !deviceState.isDeviceScanning) {
                Surface(
                    onClick = onClearDevices,
                    shape = RoundedCornerShape(7.dp),
                    color = DevCardBg,
                    border = BorderStroke(1.dp, DevBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Bersihkan Daftar",
                        tint = DevSlate,
                        modifier = Modifier
                            .padding(4.dp)
                            .size(14.dp)
                    )
                }
            }
        }
    }

    NetworkDeviceList(
        devices = deviceState.devices,
        selectedId = deviceState.selectedNetworkDeviceId,
        isScanning = deviceState.isDeviceScanning,
        positionMode = deviceState.positionMode,
        onSelectDevice = { id -> onSelectDevice(id) },
        modifier = Modifier.weight(1f)
    )
}

@Composable
private fun NetworkInterfaceBanner(
    summary: NetworkInterfaceSummary,
    onRefresh: () -> Unit
) {
    val isReady = (summary.isWifiConnected || summary.isEthernetConnected) && summary.subnetPrefix.isNotBlank()
    val accent = when {
        summary.isEthernetConnected -> DevBlue
        summary.isWifiConnected -> DevGreen
        else -> DevYellow
    }
    val mediumIcon = when {
        summary.isEthernetConnected -> Icons.Rounded.Lan
        summary.isWifiConnected -> Icons.Rounded.Wifi
        else -> Icons.Rounded.Warning
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DevCardBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = mediumIcon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isReady) {
                        "${summary.transportLabel} • IP ${summary.localIpv4} (/${summary.prefixLength})"
                    } else {
                        "Belum terhubung ke Wi-Fi atau Adapter Ethernet USB-C"
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isReady) {
                        "Gateway: ${summary.gatewayIp} • Subnet: ${summary.subnetPrefix}.0/${summary.prefixLength} • IF: ${summary.interfaceName}"
                    } else {
                        "Colokkan USB-C Ethernet atau sambungkan Wi-Fi lokal untuk memindai."
                    },
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Segarkan Jaringan",
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DeviceScanControlsCard(
    deviceState: DeviceRadarUiState,
    networkSummary: NetworkInterfaceSummary,
    onSelectScanMode: (DeviceScanMode) -> Unit,
    onStartBasicScan: () -> Unit,
    onStopBasicScan: () -> Unit,
    onOpenRouterLoginSheet: () -> Unit,
    onRefreshRouterClients: () -> Unit
) {
    val isBasic = deviceState.scanMode == DeviceScanMode.BASIC_SCAN
    val canRunBasic = (networkSummary.isWifiConnected || networkSummary.isEthernetConnected) &&
        networkSummary.subnetPrefix.isNotBlank()

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DevCardBg),
        border = BorderStroke(1.dp, DevBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { onSelectScanMode(DeviceScanMode.BASIC_SCAN) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (isBasic) DevBlue.copy(alpha = 0.18f) else DevElevatedBg,
                    border = BorderStroke(1.dp, if (isBasic) DevBlue else DevBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Mode A: Basic Scan",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isBasic) DevBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = { onSelectScanMode(DeviceScanMode.ROUTER_LOGIN) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (!isBasic) DevGreen.copy(alpha = 0.18f) else DevElevatedBg,
                    border = BorderStroke(1.dp, if (!isBasic) DevGreen else DevBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (!isBasic) DevGreen else DevSlate,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Mode B: Login Router",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isBasic) DevGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isBasic) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = if (deviceState.isDeviceScanning) onStopBasicScan else onStartBasicScan,
                        enabled = canRunBasic || deviceState.isDeviceScanning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (deviceState.isDeviceScanning) DevRed else DevGreen
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (deviceState.isDeviceScanning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF031525),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (deviceState.isDeviceScanning) {
                                "Hentikan (${(deviceState.scanProgress * 100).toInt()}%)"
                            } else {
                                "Scan Subnet Lokal"
                            },
                            color = Color(0xFF031525),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onOpenRouterLoginSheet,
                        colors = ButtonDefaults.buttonColors(containerColor = DevBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Router,
                            contentDescription = null,
                            tint = Color(0xFF031525),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (deviceState.routerConnectionStatus == RouterConnectionStatus.CONNECTED) {
                                "Router: ${deviceState.routerConfig.brand.displayName} (Terhubung)"
                            } else {
                                "Konfigurasi & Login Router"
                            },
                            color = Color(0xFF031525),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (deviceState.routerConnectionStatus == RouterConnectionStatus.CONNECTED) {
                        Surface(
                            onClick = onRefreshRouterClients,
                            shape = RoundedCornerShape(10.dp),
                            color = DevGreen.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, DevGreen)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh Klien Router",
                                tint = DevGreen,
                                modifier = Modifier
                                    .padding(9.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                }
            }

            if (deviceState.isDeviceScanning) {
                LinearProgressIndicator(
                    progress = { if (isBasic) deviceState.scanProgress else 0.7f },
                    color = DevGreen,
                    trackColor = DevElevatedBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Text(
                text = deviceState.statusMessage,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeviceRadar2DCard(
    deviceState: DeviceRadarUiState,
    onSelectPositionMode: (DeviceRadarPositionMode) -> Unit,
    onOpenCalibrationDialog: () -> Unit,
    onSelectDevice: (String) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onPinchZoom: (Float) -> Unit
) {
    val isProximity = deviceState.positionMode == DeviceRadarPositionMode.SIGNAL_PROXIMITY
    val animatedZoom by animateFloatAsState(
        targetValue = deviceState.deviceRadarZoom,
        animationSpec = spring(stiffness = 340f),
        label = "deviceRadarZoom"
    )
    val sweepTransition = rememberInfiniteTransition(label = "deviceRadarSweep")
    val sweepAngle by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "deviceSweepAngle"
    )
    val pulseAlpha by sweepTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "newDevicePulse"
    )

    val textMeasurer = rememberTextMeasurer()
    val projectedDots = remember { mutableListOf<ProjectedNetworkDot>() }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DevCardBg),
        border = BorderStroke(1.dp, DevBorder),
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { onSelectPositionMode(DeviceRadarPositionMode.LOGICAL_POSITION) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (!isProximity) DevBlue.copy(alpha = 0.2f) else DevElevatedBg,
                        border = BorderStroke(1.dp, if (!isProximity) DevBlue else DevBorder)
                    ) {
                        Text(
                            text = "A. Posisi Logis",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isProximity) DevBlue else DevSlate,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        onClick = { onSelectPositionMode(DeviceRadarPositionMode.SIGNAL_PROXIMITY) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isProximity) DevGreen.copy(alpha = 0.2f) else DevElevatedBg,
                        border = BorderStroke(1.dp, if (isProximity) DevGreen else DevBorder)
                    ) {
                        Text(
                            text = "B. Kedekatan Sinyal",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isProximity) DevGreen else DevSlate,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (isProximity) {
                    Surface(
                        onClick = onOpenCalibrationDialog,
                        shape = RoundedCornerShape(8.dp),
                        color = DevElevatedBg,
                        border = BorderStroke(1.dp, DevYellow.copy(alpha = 0.55f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Kalibrasi Sinyal",
                                tint = DevYellow,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%+d dB", deviceState.proximityCalibrationDbm),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DevYellow
                            )
                        }
                    }
                }
            }

            // Penafian wajib: bukan koordinat fisik sebenarnya
            Text(
                text = if (!isProximity) {
                    "Posisi Logis: dikelompokkan berdasarkan peran/kategori jaringan (bukan koordinat fisik)."
                } else {
                    "Kedekatan Sinyal: cincin dikelompokkan dari RSSI router + kalibrasi (bukan arah fisik)."
                },
                fontSize = 10.sp,
                color = DevYellow.copy(alpha = 0.88f)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF0A162B), Color(0xFF050A16))
                        )
                    )
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (kotlin.math.abs(zoom - 1f) > 0.01f) {
                                onPinchZoom(zoom)
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { tap ->
                            val hit = projectedDots.minByOrNull { dot ->
                                hypot(dot.x - tap.x, dot.y - tap.y)
                            }
                            if (hit != null && hypot(hit.x - tap.x, hit.y - tap.y) <= 44f) {
                                onSelectDevice(hit.device.id)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    val maxRadius = min(size.width, size.height) * 0.42f
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                    if (!isProximity) {
                        val rings = listOf(
                            0.30f to DevBlue,
                            0.62f to DevGreen,
                            0.95f to DevSlate
                        )
                        rings.forEach { (factor, clr) ->
                            val r = (maxRadius * factor * animatedZoom).coerceAtMost(maxRadius * 1.15f)
                            drawCircle(
                                color = clr.copy(alpha = 0.35f),
                                radius = r,
                                center = Offset(centerX, centerY),
                                style = Stroke(width = 1.3.dp.toPx())
                            )
                        }
                        // Garis sektor 3 kategori (Wi-Fi / LAN / Lainnya)
                        listOf(315f, 75f, 195f).forEach { deg ->
                            val rad = Math.toRadians((deg - 90f).toDouble())
                            drawLine(
                                color = Color(0xFF283A5A),
                                start = Offset(centerX, centerY),
                                end = Offset(
                                    centerX + cos(rad).toFloat() * maxRadius,
                                    centerY + sin(rad).toFloat() * maxRadius
                                ),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }
                        val sectorLabels = listOf(
                            Triple("Wi-Fi", 0f, DevGreen),
                            Triple("LAN Kabel", 120f, DevBlue),
                            Triple("Jaringan", 240f, DevYellow)
                        )
                        sectorLabels.forEach { (txt, deg, clr) ->
                            val rad = Math.toRadians((deg - 90f).toDouble())
                            val lx = centerX + cos(rad).toFloat() * (maxRadius * 0.85f)
                            val ly = centerY + sin(rad).toFloat() * (maxRadius * 0.85f)
                            val measured = textMeasurer.measure(
                                text = txt,
                                style = TextStyle(color = clr.copy(alpha = 0.8f), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            )
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(lx - measured.size.width / 2f, ly - measured.size.height / 2f)
                            )
                        }
                    } else {
                        val proxRings = listOf(
                            Triple(SignalProximityLevel.SANGAT_KUAT.ringFactor, DevGreen, "Sangat Kuat"),
                            Triple(SignalProximityLevel.KUAT.ringFactor, Color(0xFF4ADE80), "Kuat"),
                            Triple(SignalProximityLevel.SEDANG.ringFactor, DevBlue, "Sedang"),
                            Triple(SignalProximityLevel.LEMAH.ringFactor, DevYellow, "Lemah"),
                            Triple(SignalProximityLevel.SANGAT_LEMAH.ringFactor, DevRed, "Sangat Lemah")
                        )
                        proxRings.forEach { (factor, clr, lbl) ->
                            val r = (maxRadius * factor * animatedZoom).coerceAtMost(maxRadius * 1.15f)
                            drawCircle(
                                color = clr.copy(alpha = 0.4f),
                                radius = r,
                                center = Offset(centerX, centerY),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            val measured = textMeasurer.measure(
                                text = lbl,
                                style = TextStyle(color = clr.copy(alpha = 0.78f), fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold)
                            )
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(centerX + 4.dp.toPx(), centerY - r + 1.dp.toPx())
                            )
                        }
                    }

                    if (deviceState.isDeviceScanning) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.78f to Color.Transparent,
                                0.94f to DevGreen.copy(alpha = 0.14f),
                                1.0f to DevGreen.copy(alpha = 0.42f),
                                center = Offset(centerX, centerY)
                            ),
                            startAngle = sweepAngle - 55f,
                            sweepAngle = 55f,
                            useCenter = true,
                            topLeft = Offset(centerX - maxRadius, centerY - maxRadius),
                            size = androidx.compose.ui.geometry.Size(maxRadius * 2f, maxRadius * 2f)
                        )
                    }

                    // Pusat Radar
                    drawCircle(
                        color = Color.White.copy(alpha = 0.8f),
                        radius = 3.5.dp.toPx(),
                        center = Offset(centerX, centerY)
                    )

                    projectedDots.clear()
                    deviceState.devices.forEachIndexed { idx, dev ->
                        val isSelected = dev.id == deviceState.selectedNetworkDeviceId
                        val normDist = if (!isProximity) {
                            when (dev.category) {
                                DeviceCategory.ROUTER_GATEWAY -> 0.10f
                                DeviceCategory.WIFI_CLIENT -> 0.48f + ((idx % 4) * 0.11f)
                                DeviceCategory.WIRED_LAN -> 0.48f + ((idx % 4) * 0.11f)
                                DeviceCategory.OTHER_NETWORK -> 0.56f + ((idx % 4) * 0.10f)
                            }
                        } else {
                            if (dev.category == DeviceCategory.ROUTER_GATEWAY) 0.08f else dev.proximityLevel.ringFactor
                        }

                        val angleDeg = if (!isProximity) dev.logicalAngleDeg else dev.proximityAngleDeg
                        val angleRad = Math.toRadians((angleDeg - 90f).toDouble())
                        val rPx = (maxRadius * normDist * animatedZoom).coerceIn(0f, maxRadius * 1.05f)
                        val x = centerX + cos(angleRad).toFloat() * rPx
                        val y = centerY + sin(angleRad).toFloat() * rPx

                        val baseColor = when (dev.status) {
                            DeviceReachabilityStatus.OFFLINE -> DevSlate.copy(alpha = 0.45f)
                            DeviceReachabilityStatus.NO_RESPONSE -> DevYellow
                            DeviceReachabilityStatus.RESPONSIVE -> when (dev.category) {
                                DeviceCategory.ROUTER_GATEWAY -> Color(0xFF22D3EE)
                                DeviceCategory.WIFI_CLIENT -> DevGreen
                                DeviceCategory.WIRED_LAN -> DevBlue
                                DeviceCategory.OTHER_NETWORK -> DevBlue
                            }
                        }
                        val dotRadius = when {
                            isSelected -> 8.dp.toPx()
                            dev.category == DeviceCategory.ROUTER_GATEWAY -> 7.dp.toPx()
                            else -> 5.2.dp.toPx()
                        }

                        if (dev.isNewDevice) {
                            drawCircle(
                                color = DevYellow.copy(alpha = pulseAlpha),
                                radius = dotRadius + 4.dp.toPx(),
                                center = Offset(x, y),
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }

                        if (isSelected) {
                            drawCircle(
                                color = Color.White,
                                radius = dotRadius + 2.5.dp.toPx(),
                                center = Offset(x, y),
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }

                        if (dev.status == DeviceReachabilityStatus.NO_RESPONSE) {
                            drawCircle(
                                color = baseColor.copy(alpha = 0.25f),
                                radius = dotRadius,
                                center = Offset(x, y)
                            )
                            drawCircle(
                                color = baseColor,
                                radius = dotRadius,
                                center = Offset(x, y),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        } else {
                            drawCircle(
                                color = baseColor,
                                radius = dotRadius,
                                center = Offset(x, y)
                            )
                        }

                        projectedDots.add(ProjectedNetworkDot(dev, x, y, dotRadius))
                    }
                }

                // Kontrol Zoom di pojok kanan bawah Canvas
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
                        color = DevElevatedBg.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, DevBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Zoom In",
                            tint = DevBlue,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(17.dp)
                        )
                    }
                    Surface(
                        onClick = onResetZoom,
                        shape = RoundedCornerShape(8.dp),
                        color = DevElevatedBg.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, DevBorder)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1fx", deviceState.deviceRadarZoom),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        onClick = onZoomOut,
                        shape = RoundedCornerShape(8.dp),
                        color = DevElevatedBg.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, DevBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = "Zoom Out",
                            tint = DevBlue,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(17.dp)
                        )
                    }
                }
            }

            // Legenda Status Dot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendPill(color = DevGreen, label = "Merespons")
                LegendPill(color = DevYellow, label = "Tanpa Respon / Baru")
                LegendPill(color = DevSlate, label = "Offline (Router)")
            }
        }
    }
}

@Composable
private fun LegendPill(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedNetworkDeviceCard(
    device: TrackedNetworkDevice,
    onInspectIp: () -> Unit,
    onClose: () -> Unit
) {
    val statusColor = when (device.status) {
        DeviceReachabilityStatus.RESPONSIVE -> DevGreen
        DeviceReachabilityStatus.NO_RESPONSE -> DevYellow
        DeviceReachabilityStatus.OFFLINE -> DevSlate
    }
    val statusLabel = when (device.status) {
        DeviceReachabilityStatus.RESPONSIVE -> "Merespons"
        DeviceReachabilityStatus.NO_RESPONSE -> "Tidak Merespons (Mungkin Firewall / Sleep)"
        DeviceReachabilityStatus.OFFLINE -> "Offline (Laporan Router)"
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DevElevatedBg),
        border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = device.displayName,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (device.isNewDevice) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = DevYellow.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, DevYellow)
                        ) {
                            Text(
                                text = "BARU",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DevYellow,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup Detail",
                        tint = DevSlate,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = "IP: ${device.ipAddress} • MAC: ${device.macAddress ?: "Tidak tersedia"} • Vendor: ${device.vendor}",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Kategori: ${device.category.label} • Media: ${device.connectionMedium}${device.bandLabel?.let { " ($it)" } ?: ""}",
                fontSize = 11.sp,
                color = DevBlue
            )
            Text(
                text = "Status: $statusLabel • Sumber: ${device.sourceLabel}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = statusColor
            )
            if (device.rssiDbm != null) {
                Text(
                    text = "RSSI Klien (Router): ${device.rssiDbm} dBm • Kategori: ${device.proximityLevel.label}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DevGreen
                )
            } else if (device.rttMs != null) {
                Text(
                    text = "Waktu Respon (RTT): ${device.rttMs} ms",
                    fontSize = 11.sp,
                    color = DevGreen
                )
            }

            if (device.ipAddress.isNotBlank() && device.ipAddress != "-") {
                OutlinedButton(
                    onClick = onInspectIp,
                    border = BorderStroke(1.dp, DevGreen.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = DevGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ping / Port Scan ${device.ipAddress}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DevGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkDeviceList(
    devices: List<TrackedNetworkDevice>,
    selectedId: String?,
    isScanning: Boolean,
    positionMode: DeviceRadarPositionMode,
    onSelectDevice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (devices.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DevCardBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isScanning) {
                    "Memindai perangkat di jaringan lokal..."
                } else {
                    "Belum ada perangkat jaringan tercatat. Pilih Mode A (Basic Scan) atau Mode B (Login Router)."
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(devices, key = { it.id }) { dev ->
                val isSelected = dev.id == selectedId
                val statusClr = when (dev.status) {
                    DeviceReachabilityStatus.RESPONSIVE -> DevGreen
                    DeviceReachabilityStatus.NO_RESPONSE -> DevYellow
                    DeviceReachabilityStatus.OFFLINE -> DevSlate
                }
                val icon = when (dev.category) {
                    DeviceCategory.ROUTER_GATEWAY -> Icons.Rounded.Router
                    DeviceCategory.WIRED_LAN -> Icons.Rounded.Lan
                    DeviceCategory.WIFI_CLIENT -> Icons.Rounded.Wifi
                    DeviceCategory.OTHER_NETWORK -> Icons.Rounded.Devices
                }

                Surface(
                    onClick = { onSelectDevice(dev.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) DevElevatedBg else DevCardBg,
                    border = BorderStroke(
                        width = if (isSelected) 1.4.dp else 1.dp,
                        color = if (isSelected) statusClr else DevBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(statusClr.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = statusClr,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = dev.displayName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (dev.isNewDevice) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = DevYellow.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, DevYellow)
                                    ) {
                                        Text(
                                            text = "BARU",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DevYellow,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${dev.ipAddress} • ${dev.vendor}${dev.bandLabel?.let { " • $it" } ?: ""}",
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            val rightPrimary = when {
                                dev.rssiDbm != null -> "${dev.rssiDbm} dBm"
                                dev.rttMs != null -> "${dev.rttMs} ms"
                                else -> dev.category.label
                            }
                            val rightSecondary = when {
                                positionMode == DeviceRadarPositionMode.SIGNAL_PROXIMITY && dev.rssiDbm != null ->
                                    dev.proximityLevel.label
                                dev.status == DeviceReachabilityStatus.RESPONSIVE -> "Merespons"
                                dev.status == DeviceReachabilityStatus.NO_RESPONSE -> "Tanpa Respon"
                                else -> "Offline"
                            }
                            Text(
                                text = rightPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusClr
                            )
                            Text(
                                text = rightSecondary,
                                fontSize = 9.5.sp,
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
fun RouterLoginSheet(
    deviceState: DeviceRadarUiState,
    gatewaySuggestion: String,
    onDismiss: () -> Unit,
    onUpdateConfig: (
        routerIp: String?,
        username: String?,
        password: String?,
        brand: RouterBrand?,
        modelName: String?,
        useHttps: Boolean?,
        port: Int?,
        savePassword: Boolean?
    ) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onClearPassword: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPassword by remember { mutableStateOf(false) }
    val cfg = deviceState.routerConfig

    val connColor = when (deviceState.routerConnectionStatus) {
        RouterConnectionStatus.CONNECTED -> DevGreen
        RouterConnectionStatus.CONNECTING -> DevBlue
        RouterConnectionStatus.ERROR -> DevRed
        RouterConnectionStatus.DISCONNECTED -> DevSlate
    }
    val connLabel = when (deviceState.routerConnectionStatus) {
        RouterConnectionStatus.CONNECTED -> "TERHUBUNG"
        RouterConnectionStatus.CONNECTING -> "MENGHUBUNGKAN..."
        RouterConnectionStatus.ERROR -> "GAGAL / PERLU CEK"
        RouterConnectionStatus.DISCONNECTED -> "TERPUTUS"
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mode B: Login Administrasi Router", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Adapter khusus per merek • Sandi terenkripsi Android Keystore AES-GCM",
                        fontSize = 11.sp,
                        color = DevGreen
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            // Status Koneksi
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = DevCardBg,
                border = BorderStroke(1.dp, connColor.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when (deviceState.routerConnectionStatus) {
                            RouterConnectionStatus.CONNECTED -> Icons.Rounded.CheckCircle
                            RouterConnectionStatus.ERROR -> Icons.Rounded.Warning
                            else -> Icons.Rounded.Info
                        },
                        contentDescription = null,
                        tint = connColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Status: $connLabel",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = connColor
                        )
                        Text(
                            text = deviceState.routerStatusMessage,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Pilihan Merek Router
            Text("Merek Router", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RouterBrand.entries.forEach { brand ->
                    val selected = cfg.brand == brand
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateConfig(null, null, null, brand, null, null, null, null) },
                        label = {
                            Text(
                                text = brand.displayName,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = DevCardBg,
                            selectedContainerColor = DevBlue.copy(alpha = 0.2f),
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedLabelColor = DevBlue
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = DevBorder,
                            selectedBorderColor = DevBlue
                        )
                    )
                }
            }

            // Saran Model Router
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cfg.brand.suggestedModels.forEach { model ->
                    val active = cfg.modelName == model
                    Surface(
                        onClick = { onUpdateConfig(null, null, null, null, model, null, null, null) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) DevGreen.copy(alpha = 0.16f) else DevElevatedBg,
                        border = BorderStroke(1.dp, if (active) DevGreen else DevBorder)
                    ) {
                        Text(
                            text = model,
                            fontSize = 10.5.sp,
                            color = if (active) DevGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = cfg.modelName,
                onValueChange = { onUpdateConfig(null, null, null, null, it, null, null, null) },
                label = { Text("Model Router", fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DevBlue,
                    unfocusedBorderColor = DevBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = cfg.routerIp,
                    onValueChange = { onUpdateConfig(it, null, null, null, null, null, null, null) },
                    label = { Text("IP Address Router", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DevBlue,
                        unfocusedBorderColor = DevBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
                if (gatewaySuggestion != "-" && cfg.routerIp != gatewaySuggestion) {
                    Surface(
                        onClick = { onUpdateConfig(gatewaySuggestion, null, null, null, null, null, null, null) },
                        shape = RoundedCornerShape(9.dp),
                        color = DevElevatedBg,
                        border = BorderStroke(1.dp, DevBlue.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "Gateway\n$gatewaySuggestion",
                            fontSize = 10.sp,
                            color = DevBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Gunakan HTTPS", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = cfg.useHttps,
                        onCheckedChange = { onUpdateConfig(null, null, null, null, null, it, null, null) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DevBlue)
                    )
                }
                OutlinedTextField(
                    value = cfg.port.toString(),
                    onValueChange = { txt ->
                        val parsed = txt.filter { ch -> ch.isDigit() }.toIntOrNull()
                        if (parsed != null) {
                            onUpdateConfig(null, null, null, null, null, null, parsed, null)
                        }
                    },
                    label = { Text("Port", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DevBlue,
                        unfocusedBorderColor = DevBorder
                    ),
                    modifier = Modifier.width(96.dp)
                )
            }

            OutlinedTextField(
                value = cfg.username,
                onValueChange = { onUpdateConfig(null, it, null, null, null, null, null, null) },
                label = { Text("Username Administrator", fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DevBlue,
                    unfocusedBorderColor = DevBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = cfg.password,
                onValueChange = { onUpdateConfig(null, null, it, null, null, null, null, null) },
                label = { Text("Password Administrator", fontSize = 12.sp) },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Tampilkan/Sembunyikan Sandi",
                            tint = DevSlate
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DevBlue,
                    unfocusedBorderColor = DevBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = DevGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Simpan sandi terenkripsi (Keystore)",
                        fontSize = 11.5.sp
                    )
                }
                Switch(
                    checked = deviceState.saveRouterPassword,
                    onCheckedChange = { onUpdateConfig(null, null, null, null, null, null, null, it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DevGreen)
                )
            }

            if (deviceState.hasSavedEncryptedPassword) {
                TextButton(
                    onClick = onClearPassword,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Hapus Sandi Tersimpan", color = DevRed, fontSize = 11.5.sp)
                }
            }

            HorizontalDivider(color = DevBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConnect,
                    enabled = !deviceState.isDeviceScanning,
                    colors = ButtonDefaults.buttonColors(containerColor = DevGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (deviceState.isDeviceScanning) "Menghubungkan..." else "Connect",
                        color = Color(0xFF031525),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onDisconnect,
                    enabled = deviceState.routerConnectionStatus == RouterConnectionStatus.CONNECTED,
                    border = BorderStroke(1.dp, DevRed.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Disconnect",
                        color = if (deviceState.routerConnectionStatus == RouterConnectionStatus.CONNECTED) DevRed else DevSlate,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ProximityCalibrationDialog(
    currentOffsetDbm: Int,
    onOffsetChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DevElevatedBg,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = DevYellow,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text("Kalibrasi Kedekatan Sinyal", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = String.format(Locale.US, "Offset Kalibrasi RSSI: %+d dBm", currentOffsetDbm),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DevYellow
                )
                Slider(
                    value = currentOffsetDbm.toFloat(),
                    onValueChange = { onOffsetChange(it.toInt()) },
                    valueRange = -20f..20f,
                    colors = SliderDefaults.colors(thumbColor = DevYellow, activeTrackColor = DevYellow)
                )
                Text(
                    text = "Ambang kategori setelah kalibrasi:\n" +
                        "• Sangat Kuat: >= ${-50 - currentOffsetDbm} dBm\n" +
                        "• Kuat: ${-62 - currentOffsetDbm} s/d ${-51 - currentOffsetDbm} dBm\n" +
                        "• Sedang: ${-74 - currentOffsetDbm} s/d ${-63 - currentOffsetDbm} dBm\n" +
                        "• Lemah: ${-85 - currentOffsetDbm} s/d ${-75 - currentOffsetDbm} dBm\n" +
                        "• Sangat Lemah: < ${-85 - currentOffsetDbm} dBm",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onOffsetChange(0) }) {
                    Text("Reset 0 dBm", color = DevBlue)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = DevGreen)
                ) {
                    Text("Selesai", color = Color(0xFF031525), fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}
