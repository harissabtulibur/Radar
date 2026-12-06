package com.harissabtulibur.pelacaksinyal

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionsResult()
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
        } else if (permState.isLocationServiceEnabled) {
            viewModel.startScanning()
        } else {
            viewModel.openPermissionDialog()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CompactTopBar(
                isScanning = uiState.isScanning,
                is3DMode = uiState.is3DMode && uiState.hasGyroscope,
                hasGyroscope = uiState.hasGyroscope,
                onToggleScan = {
                    if (!uiState.permissionState.isReadyForFullScan) {
                        permissionLauncher.launch(viewModel.getRequiredRuntimePermissions())
                    } else {
                        viewModel.toggleScanning()
                    }
                },
                onToggle3D = { viewModel.toggle3DMode() },
                onOpenSettings = { showSettingsSheet = true },
                onOpenAbout = { showAboutDialog = true }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Peringatan cepat bila izin / GPS belum aktif
            if (!uiState.permissionState.isReadyForFullScan) {
                PermissionWarningBanner(
                    permissionState = uiState.permissionState,
                    onResolveClick = { viewModel.openPermissionDialog() }
                )
            }

            // Radar Interaktif 2D & 3D
            SignalRadarCard(
                uiState = uiState,
                onSelectDevice = { id -> viewModel.selectDevice(id) },
                onManualDrag = { dx, dy ->
                    viewModel.adjustManualOrientation(deltaAzimuth = dx * 0.45f, deltaPitch = dy * 0.2f)
                }
            )

            // Kartu Pelacak Target (Muncul Saat Perangkat Dipilih)
            AnimatedVisibility(
                visible = uiState.selectedDevice != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                uiState.selectedDevice?.let { target ->
                    TargetTrackerCard(
                        device = target,
                        windowSize = uiState.movingAverageWindow,
                        onResetPeak = { viewModel.resetSelectedPeakRssi() },
                        onClose = { viewModel.selectDevice(null) }
                    )
                }
            }

            // Filter Tab & Daftar Perangkat Ringkas
            FilterTabRow(
                selectedFilter = uiState.selectedFilter,
                totalCount = uiState.devices.size,
                wifiCount = uiState.devices.count { it.type == SignalType.WIFI },
                bleCount = uiState.devices.count { it.type == SignalType.BLUETOOTH },
                onSelectFilter = { viewModel.selectFilter(it) }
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

    if (showSettingsSheet) {
        CollapsibleSettingsSheet(
            uiState = uiState,
            onDismiss = { showSettingsSheet = false },
            onToggleAutoSensors = { viewModel.setAutoSensors(it) },
            onResetOrientation = { viewModel.resetManualOrientation() },
            onTiltSensitivityChange = { viewModel.updateTiltSensitivity(it) },
            onTxPowerChange = { viewModel.updateTxPower(it) },
            onPathLossChange = { viewModel.updatePathLossExponent(it) },
            onMovingAverageChange = { viewModel.updateMovingAverageWindow(it) },
            onRequestPermissions = {
                permissionLauncher.launch(viewModel.getRequiredRuntimePermissions())
            },
            onOpenAppSettings = { openAppSettings(context) },
            onOpenLocationSettings = { openLocationSettings(context) },
            onOpenDeveloperSettings = { openDeveloperSettings(context) },
            onOpenFullAbout = {
                showSettingsSheet = false
                showAboutDialog = true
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
    onToggleScan: () -> Unit,
    onToggle3D: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, start = 14.dp, end = 10.dp, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ZoneBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = "Radar",
                        tint = ZoneBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column {
                    Text(
                        text = "Pelacak Sinyal Sekitar",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onToggleScan)
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isScanning) ZoneGreen else Color(0xFF64748B))
                        )
                        Text(
                            text = if (isScanning) "Pemindaian Aktif" else "Jeda (Ketuk Mulai)",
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
                // Tombol Toggle Mulai / Jeda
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
                            .size(19.dp)
                    )
                }

                // Tombol Toggle Cepat 2D / 3D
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
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = "Mode 2D atau 3D",
                            tint = if (is3DMode) ZoneBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (!hasGyroscope) "2D" else if (is3DMode) "3D" else "2D",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (is3DMode) ZoneBlue else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Tombol Pengaturan Collapsible
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Pengaturan",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Tombol Tentang
                IconButton(
                    onClick = onOpenAbout,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Tentang Aplikasi",
                        tint = ZoneBlue
                    )
                }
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
        !permissionState.allPermissionsGranted ->
            "Izin Lokasi, Bluetooth, atau Wi-Fi diperlukan untuk memindai sinyal sekitar."
        !permissionState.isLocationServiceEnabled ->
            "Layanan Lokasi (GPS) mati. Android mewajibkan GPS aktif untuk scan Wi-Fi & BLE."
        else -> "Persiapan izin diperlukan."
    }

    Surface(
        onClick = onResolveClick,
        shape = RoundedCornerShape(12.dp),
        color = AlertRed.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = AlertRed,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = reason,
                fontSize = 12.sp,
                color = Color(0xFFFEE2E2),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Atur",
                fontSize = 12.sp,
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
    onManualDrag: (Float, Float) -> Unit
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

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header status sensor radar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.useAutoSensors) Icons.Rounded.Explore else Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = ZoneBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (uiState.useAutoSensors) {
                            "Kompas ${uiState.azimuthDegrees.toInt()}°"
                        } else {
                            "Geser Manual ${uiState.azimuthDegrees.toInt()}°"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = if (!uiState.hasGyroscope) {
                        "Gyroscope Tidak Tersedia — Mode 2D Aktif"
                    } else if (active3D) {
                        "Mode 3D Gyroscope"
                    } else {
                        "Mode 2D Datar"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!uiState.hasGyroscope) ZoneYellow else ZoneBlue
                )
            }

            // Canvas Radar 2D & 3D
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF0A162B), Color(0xFF050A16))
                        )
                    )
                    .pointerInput(uiState.useAutoSensors) {
                        if (!uiState.useAutoSensors) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onManualDrag(dragAmount.x, dragAmount.y)
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { tapOffset ->
                            val hit = projectedDots.minByOrNull { dot ->
                                hypot(dot.x - tapOffset.x, dot.y - tapOffset.y)
                            }
                            if (hit != null && hypot(hit.x - tapOffset.x, hit.y - tapOffset.y) <= 44f) {
                                onSelectDevice(hit.device.id)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val centerX = size.width / 2f
                    val centerY = if (active3D) size.height * 0.56f else size.height * 0.5f
                    val maxRadius = min(size.width, size.height) * 0.41f
                    val tiltScaleY = animatedTiltFactor
                    val rollRad = Math.toRadians(animatedRoll.toDouble())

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

                    // 3 Zona Lingkaran Jarak (Kuning >5m, Biru 2-5m, Hijau <2m)
                    val zones = listOf(
                        Triple(1.0f, ZoneYellow, "5m+"),
                        Triple(0.66f, ZoneBlue, "5m"),
                        Triple(0.33f, ZoneGreen, "2m")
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

                    // Garis silang & kedalaman 3D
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
                        // Sumbu Z vertikal 3D di tengah radar
                        drawLine(
                            color = ZoneBlue.copy(alpha = 0.45f),
                            start = Offset(centerX, centerY),
                            end = Offset(centerX, centerY - maxRadius * 0.55f),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    // Label arah kompas U, T, S, B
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

                    // Efek sapuan radar saat aktif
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

                    // Titik pusat pengguna
                    drawCircle(
                        color = Color.White,
                        radius = 4.5.dp.toPx(),
                        center = Offset(centerX, centerY)
                    )

                    // Plot seluruh perangkat yang terfilter
                    projectedDots.clear()
                    uiState.filteredDevices.take(45).forEach { device ->
                        val normalizedDist = when {
                            device.estimatedDistanceMeters < 2.0f ->
                                (device.estimatedDistanceMeters / 2.0f) * 0.33f
                            device.estimatedDistanceMeters <= 5.0f ->
                                0.33f + ((device.estimatedDistanceMeters - 2.0f) / 3.0f) * 0.33f
                            else ->
                                0.66f + ((device.estimatedDistanceMeters - 5.0f) / 25.0f).coerceIn(0f, 0.32f)
                        }.coerceIn(0.08f, 0.98f)

                        // Pada Mode 3D, sinyal lebih kuat/dekat melayang lebih tinggi di sumbu Z
                        val elevation = if (active3D) {
                            ((1.0f - normalizedDist) * 44.dp.toPx() + 10.dp.toPx())
                        } else {
                            0f
                        }

                        val (basePos, topPos) = projectPoint(device.bearingDegrees, normalizedDist, elevation)
                        val dotColor = zoneColor(device.zone)
                        val isSelected = device.id == uiState.selectedDeviceId
                        val depthScale = if (active3D) {
                            (0.82f + ((topPos.y - (centerY - maxRadius)) / (maxRadius * 2f)) * 0.35f)
                                .coerceIn(0.75f, 1.25f)
                        } else {
                            1.0f
                        }
                        val dotRadius = (if (isSelected) 7.5.dp.toPx() else 5.0.dp.toPx()) * depthScale

                        if (active3D) {
                            // Bayangan di bidang dasar + garis elevasi Z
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

                        if (isSelected) {
                            drawCircle(
                                color = dotColor.copy(alpha = 0.28f),
                                radius = dotRadius * 2.1f,
                                center = topPos
                            )
                            drawCircle(
                                color = Color.White,
                                radius = dotRadius + 2.dp.toPx(),
                                center = topPos,
                                style = Stroke(width = 1.6.dp.toPx())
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
            }

            // Legenda 3 Zona Warna
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZoneLegendDot(color = ZoneGreen, label = "Sangat Dekat (< 2m)")
                ZoneLegendDot(color = ZoneBlue, label = "Dekat (2m – 5m)")
                ZoneLegendDot(color = ZoneYellow, label = "Jauh (> 5m)")
            }
        }
    }
}

private val ZoneRedAccent = Color(0xFFF87171)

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
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TargetTrackerCard(
    device: TrackedSignalDevice,
    windowSize: Int,
    onResetPeak: () -> Unit,
    onClose: () -> Unit
) {
    val accentColor = zoneColor(device.zone)
    val trendText = when (device.trend) {
        SignalTrend.MENDEKAT -> "🔥 MENDEKAT"
        SignalTrend.MENJAUH -> "❄️ MENJAUH"
        SignalTrend.STABIL -> "Stabil"
    }
    val trendColor = when (device.trend) {
        SignalTrend.MENDEKAT -> ZoneGreen
        SignalTrend.MENJAUH -> ZoneBlue
        SignalTrend.STABIL -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardElevatedBg),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${device.vendor} • ${device.bandLabel}",
                        fontSize = 12.sp,
                        color = if (device.isRandomizedMac) ZoneYellow else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = device.macAddress,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp)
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
                        text = String.format(Locale.US, "%.1f m", device.estimatedDistanceMeters),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                    Text(
                        text = "Moving Avg ($windowSize sampel)",
                        fontSize = 11.sp,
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = trendColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Peak: ${device.peakRssi} dBm",
                            fontSize = 13.sp,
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
                        text = "Saat ini: ${device.currentRssi} dBm",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterTabRow(
    selectedFilter: SignalFilter,
    totalCount: Int,
    wifiCount: Int,
    bleCount: Int,
    onSelectFilter: (SignalFilter) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val tabs = listOf(
            Triple(SignalFilter.SEMUA, "Semua ($totalCount)", Icons.Rounded.SignalCellularAlt),
            Triple(SignalFilter.WIFI, "Wi-Fi ($wifiCount)", Icons.Rounded.Wifi),
            Triple(SignalFilter.BLUETOOTH, "Bluetooth ($bleCount)", Icons.Rounded.Bluetooth)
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
            contentPadding = PaddingValues(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(devices, key = { it.id }) { device ->
                val isSelected = device.id == selectedDeviceId
                val zoneClr = zoneColor(device.zone)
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
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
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
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = device.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${device.vendor} • ${device.bandLabel}",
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
                                text = String.format(Locale.US, "~%.1f m", device.estimatedDistanceMeters),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = zoneClr
                            )
                            Text(
                                text = "${device.smoothedRssi.toInt()} dBm",
                                fontSize = 11.sp,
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
private fun CollapsibleSettingsSheet(
    uiState: RadarUiState,
    onDismiss: () -> Unit,
    onToggleAutoSensors: (Boolean) -> Unit,
    onResetOrientation: () -> Unit,
    onTiltSensitivityChange: (Float) -> Unit,
    onTxPowerChange: (Float) -> Unit,
    onPathLossChange: (Float) -> Unit,
    onMovingAverageChange: (Int) -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenFullAbout: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expandSensors by remember { mutableStateOf(true) }
    var expandCalibration by remember { mutableStateOf(false) }
    var expandPermissions by remember { mutableStateOf(false) }
    var expandAbout by remember { mutableStateOf(false) }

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
                text = "Pengaturan Lanjutan",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Ketuk setiap bagian untuk membuka atau menutup pengaturan teknis.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Bagian Collapsible 1 — Sensor Kompas, Magnetometer & Gyroscope
            CollapsibleSectionCard(
                title = "1. Sensor Kompas, Magnetometer & Gyroscope",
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

            // Bagian Collapsible 2 — Kalibrasi Jarak & Filter Sinyal
            CollapsibleSectionCard(
                title = "2. Kalibrasi Jarak & Filter Sinyal",
                subtitle = "TxPower ${uiState.txPowerDbm.toInt()} dBm • Avg ${uiState.movingAverageWindow} sampel",
                icon = Icons.Rounded.Tune,
                expanded = expandCalibration,
                onToggle = { expandCalibration = !expandCalibration }
            ) {
                Text(
                    text = "TxPower Referensi 1m: ${uiState.txPowerDbm.toInt()} dBm",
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
                    text = String.format(Locale.US, "Konstanta Path Loss (n): %.2f", uiState.pathLossExponent),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = uiState.pathLossExponent,
                    onValueChange = onPathLossChange,
                    valueRange = 1.8f..4.0f,
                    colors = SliderDefaults.colors(thumbColor = ZoneBlue, activeTrackColor = ZoneBlue)
                )

                Text(
                    text = "Sampel Moving Average: ${uiState.movingAverageWindow} sampel terakhir",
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

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ZoneYellow.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, ZoneYellow.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Catatan Wi-Fi Scan Throttling Android: Sejak Android 9+, sistem membatasi pemindaian Wi-Fi aplikasi maksimal 4 kali setiap 2 menit. Jika pembaruan Wi-Fi terasa jeda, itu adalah pembatasan sistem Android (bukan bug). Anda dapat menonaktifkan 'Pembatasan pemindaian Wi-Fi' di Opsi Pengembang.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Color(0xFFFEF08A),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Bagian Collapsible 3 — Izin Sistem & Pintasan Setelan
            CollapsibleSectionCard(
                title = "3. Izin Sistem & Pintasan Setelan",
                subtitle = if (uiState.permissionState.isReadyForFullScan) {
                    "Semua Izin Aktif"
                } else {
                    "Perlu Tindakan Izin / Lokasi"
                },
                icon = Icons.Rounded.Security,
                expanded = expandPermissions,
                onToggle = { expandPermissions = !expandPermissions }
            ) {
                StatusRow(
                    label = "Izin Lokasi Presisi",
                    value = if (uiState.permissionState.hasLocationPermission) "Diizinkan" else "Ditolak",
                    valueColor = if (uiState.permissionState.hasLocationPermission) ZoneGreen else AlertRed
                )
                StatusRow(
                    label = "Izin Bluetooth (BLE)",
                    value = if (uiState.permissionState.hasBluetoothPermission) "Diizinkan" else "Ditolak",
                    valueColor = if (uiState.permissionState.hasBluetoothPermission) ZoneGreen else AlertRed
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

                if (!uiState.permissionState.allPermissionsGranted) {
                    Button(
                        onClick = onRequestPermissions,
                        colors = ButtonDefaults.buttonColors(containerColor = ZoneBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Minta Izin Runtime", color = Color(0xFF031525), fontWeight = FontWeight.Bold)
                    }
                }

                ShortcutButton(
                    icon = Icons.Rounded.Settings,
                    label = "Buka Setelan Aplikasi",
                    onClick = onOpenAppSettings
                )
                ShortcutButton(
                    icon = Icons.Rounded.LocationOn,
                    label = "Buka Setelan Lokasi",
                    onClick = onOpenLocationSettings
                )
                ShortcutButton(
                    icon = Icons.Rounded.DeveloperMode,
                    label = "Buka Setelan Pengembang",
                    onClick = onOpenDeveloperSettings
                )
            }

            // Bagian Collapsible 4 — Tentang Aplikasi
            CollapsibleSectionCard(
                title = "4. Tentang Aplikasi",
                subtitle = "Versi ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • harissabtulibur",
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
                StatusRow(label = "Author", value = "harissabtulibur", valueColor = ZoneGreen)
                Text(
                    text = "Radar sinyal Wi-Fi & Bluetooth Low Energy (BLE) real-time dengan visualisasi 2D/3D berbasis gyroscope dan magnetometer, estimasi jarak Moving Average RSSI, indikator mendekat/menjauh, serta deteksi vendor & privasi MAC Address.",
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
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                text = "Izin & Lokasi Diperlukan",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pelacak Sinyal Sekitar membutuhkan izin berikut agar pemindaian Wi-Fi dan Bluetooth BLE dapat berjalan:",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PermissionChecklistItem("Izin Lokasi Presisi", permissionState.hasLocationPermission)
                PermissionChecklistItem("Izin Bluetooth Terdekat", permissionState.hasBluetoothPermission)
                PermissionChecklistItem("Izin Perangkat Wi-Fi Sekitar", permissionState.hasNearbyWifiPermission)
                PermissionChecklistItem("Layanan Lokasi (GPS) Aktif", permissionState.isLocationServiceEnabled)
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onOpenAppSettings,
                    colors = ButtonDefaults.buttonColors(containerColor = ZoneBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Buka Setelan Aplikasi",
                        color = Color(0xFF031525),
                        fontWeight = FontWeight.Bold
                    )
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
                        Text("Minta Izin Lagi", color = ZoneGreen)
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
                    text = "Aplikasi radar sinyal Wi-Fi & Bluetooth Low Energy (BLE) dengan tampilan 2D/3D interaktif menggunakan sensor gyroscope dan magnetometer. Dilengkapi estimasi jarak berbasis Moving Average RSSI, indikator tren mendekat/menjauh, Peak RSSI, serta deteksi vendor perangkat dan MAC Acak (privasi HP).",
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
