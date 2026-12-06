package com.harissabtulibur.pelacaksinyal

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import android.net.wifi.ScanResult as WifiScanResult
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.pow

enum class SignalType {
    WIFI,
    BLUETOOTH
}

enum class SignalFilter {
    SEMUA,
    WIFI,
    BLUETOOTH
}

enum class DistanceZone {
    SANGAT_DEKAT, // < 2m (Hijau)
    DEKAT,        // 2m - 5m (Biru)
    JAUH          // > 5m (Kuning)
}

enum class SignalTrend {
    MENDEKAT,
    MENJAUH,
    STABIL
}

enum class MagnetometerAccuracy {
    TINGGI,
    SEDANG,
    RENDAH,
    TIDAK_TERKALIBRASI,
    TIDAK_TERSEDIA
}

data class TrackedSignalDevice(
    val id: String,
    val name: String,
    val macAddress: String,
    val type: SignalType,
    val vendor: String,
    val isRandomizedMac: Boolean,
    val bandLabel: String,
    val currentRssi: Int,
    val smoothedRssi: Float,
    val peakRssi: Int,
    val estimatedDistanceMeters: Float,
    val zone: DistanceZone,
    val trend: SignalTrend,
    val bearingDegrees: Float,
    val sampleCount: Int,
    val lastSeenMillis: Long
)

data class PermissionStatusState(
    val hasLocationPermission: Boolean = false,
    val hasBluetoothPermission: Boolean = false,
    val hasNearbyWifiPermission: Boolean = false,
    val isLocationServiceEnabled: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val isWifiEnabled: Boolean = false
) {
    val allPermissionsGranted: Boolean
        get() = hasLocationPermission && hasBluetoothPermission && hasNearbyWifiPermission

    val isReadyForFullScan: Boolean
        get() = allPermissionsGranted && isLocationServiceEnabled
}

data class RadarUiState(
    val isScanning: Boolean = false,
    val is3DMode: Boolean = false,
    val hasGyroscope: Boolean = false,
    val hasMagnetometer: Boolean = false,
    val magnetometerAccuracy: MagnetometerAccuracy = MagnetometerAccuracy.TIDAK_TERSEDIA,
    val useAutoSensors: Boolean = true,
    val azimuthDegrees: Float = 0f,
    val pitchDegrees: Float = 24f,
    val rollDegrees: Float = 0f,
    val tiltSensitivity: Float = 1.0f,
    val txPowerDbm: Float = -59f,
    val pathLossExponent: Float = 2.2f,
    val movingAverageWindow: Int = 5,
    val selectedFilter: SignalFilter = SignalFilter.SEMUA,
    val devices: List<TrackedSignalDevice> = emptyList(),
    val selectedDeviceId: String? = null,
    val permissionState: PermissionStatusState = PermissionStatusState(),
    val showPermissionDialog: Boolean = false,
    val lastWifiUpdateMillis: Long = 0L
) {
    val selectedDevice: TrackedSignalDevice?
        get() = devices.firstOrNull { it.id == selectedDeviceId }

    val filteredDevices: List<TrackedSignalDevice>
        get() = when (selectedFilter) {
            SignalFilter.SEMUA -> devices
            SignalFilter.WIFI -> devices.filter { it.type == SignalType.WIFI }
            SignalFilter.BLUETOOTH -> devices.filter { it.type == SignalType.BLUETOOTH }
        }
}

private data class InternalDeviceRecord(
    val id: String,
    val name: String,
    val macAddress: String,
    val type: SignalType,
    val vendor: String,
    val isRandomizedMac: Boolean,
    val bandLabel: String,
    val rssiHistory: ArrayDeque<Int>,
    var peakRssi: Int,
    val bearingDegrees: Float,
    var lastSeenMillis: Long
)

class RadarViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val appContext: Context = application.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val bluetoothAdapter: BluetoothAdapter? =
        (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private var bleScanner: BluetoothLeScanner? = null
    private var isBleScanning = false
    private var isWifiReceiverRegistered = false
    private var wifiLoopJob: Job? = null
    private var cleanupLoopJob: Job? = null

    private val accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val gyroscopeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val accelValues = FloatArray(3)
    private val magnetValues = FloatArray(3)
    private var hasAccelSample = false
    private var hasMagnetSample = false
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private var smoothedAzimuth = 0f
    private var gyroPitchDeg = 24f
    private var gyroRollDeg = 0f
    private var lastGyroTimestamp = 0L

    private val deviceMap = LinkedHashMap<String, InternalDeviceRecord>()

    private val _uiState = MutableStateFlow(
        RadarUiState(
            hasGyroscope = gyroscopeSensor != null,
            hasMagnetometer = magnetometerSensor != null,
            is3DMode = gyroscopeSensor != null,
            magnetometerAccuracy = if (magnetometerSensor != null) {
                MagnetometerAccuracy.SEDANG
            } else {
                MagnetometerAccuracy.TIDAK_TERSEDIA
            }
        )
    )
    val uiState: StateFlow<RadarUiState> = _uiState.asStateFlow()

    private val wifiScanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) {
                readWifiResults()
            }
        }
    }

    private val bleScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            processBleResult(result)
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach { processBleResult(it) }
        }

        override fun onScanFailed(errorCode: Int) {
            isBleScanning = false
        }
    }

    init {
        refreshSystemStatus()
        registerSensors()
        startCleanupLoop()
    }

    fun getRequiredRuntimePermissions(): Array<String> {
        val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        return perms.toTypedArray()
    }

    fun refreshSystemStatus(autoStartIfReady: Boolean = false) {
        val hasFineLocation = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasBluetooth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
        } else {
            hasFineLocation
        }

        val hasNearbyWifi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.NEARBY_WIFI_DEVICES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val isLocationOn = locationManager != null && LocationManagerCompat.isLocationEnabled(locationManager)
        val isBtOn = try {
            bluetoothAdapter?.isEnabled == true
        } catch (_: SecurityException) {
            false
        }
        val isWifiOn = try {
            wifiManager?.isWifiEnabled == true
        } catch (_: SecurityException) {
            false
        }

        val status = PermissionStatusState(
            hasLocationPermission = hasFineLocation,
            hasBluetoothPermission = hasBluetooth,
            hasNearbyWifiPermission = hasNearbyWifi,
            isLocationServiceEnabled = isLocationOn,
            isBluetoothEnabled = isBtOn,
            isWifiEnabled = isWifiOn
        )

        _uiState.update { state ->
            state.copy(
                permissionState = status,
                showPermissionDialog = if (status.isReadyForFullScan) false else state.showPermissionDialog
            )
        }

        if (autoStartIfReady && status.isReadyForFullScan && !_uiState.value.isScanning) {
            startScanning()
        }
    }

    fun onPermissionsResult() {
        refreshSystemStatus(autoStartIfReady = true)
        if (!_uiState.value.permissionState.isReadyForFullScan) {
            _uiState.update { it.copy(showPermissionDialog = true) }
        }
    }

    fun dismissPermissionDialog() {
        _uiState.update { it.copy(showPermissionDialog = false) }
    }

    fun openPermissionDialog() {
        refreshSystemStatus()
        _uiState.update { it.copy(showPermissionDialog = true) }
    }

    fun toggleScanning() {
        if (_uiState.value.isScanning) {
            stopScanning()
        } else {
            refreshSystemStatus()
            val status = _uiState.value.permissionState
            if (!status.isReadyForFullScan) {
                _uiState.update { it.copy(showPermissionDialog = true) }
                return
            }
            startScanning()
        }
    }

    fun startScanning() {
        refreshSystemStatus()
        val status = _uiState.value.permissionState
        if (!status.isReadyForFullScan) {
            _uiState.update { it.copy(showPermissionDialog = true, isScanning = false) }
            return
        }

        _uiState.update { it.copy(isScanning = true) }
        startBleScan()
        startWifiScanning()
    }

    fun stopScanning() {
        _uiState.update { it.copy(isScanning = false) }
        stopBleScan()
        stopWifiScanning()
    }

    fun toggle3DMode() {
        val hasGyro = _uiState.value.hasGyroscope
        if (!hasGyro) {
            _uiState.update { it.copy(is3DMode = false) }
            return
        }
        _uiState.update { it.copy(is3DMode = !it.is3DMode) }
    }

    fun setAutoSensors(enabled: Boolean) {
        _uiState.update { it.copy(useAutoSensors = enabled) }
    }

    fun adjustManualOrientation(deltaAzimuth: Float, deltaPitch: Float) {
        if (_uiState.value.useAutoSensors) return
        _uiState.update { state ->
            val nextAzimuth = (state.azimuthDegrees + deltaAzimuth + 360f) % 360f
            val nextPitch = (state.pitchDegrees + deltaPitch).coerceIn(5f, 55f)
            state.copy(azimuthDegrees = nextAzimuth, pitchDegrees = nextPitch)
        }
    }

    fun resetManualOrientation() {
        _uiState.update { it.copy(azimuthDegrees = 0f, pitchDegrees = 24f, rollDegrees = 0f) }
    }

    fun updateTiltSensitivity(value: Float) {
        _uiState.update { it.copy(tiltSensitivity = value.coerceIn(0.4f, 1.8f)) }
    }

    fun updateTxPower(value: Float) {
        _uiState.update { it.copy(txPowerDbm = value.coerceIn(-75f, -45f)) }
        publishDeviceList()
    }

    fun updatePathLossExponent(value: Float) {
        _uiState.update { it.copy(pathLossExponent = value.coerceIn(1.8f, 4.0f)) }
        publishDeviceList()
    }

    fun updateMovingAverageWindow(window: Int) {
        _uiState.update { it.copy(movingAverageWindow = window.coerceIn(3, 15)) }
        publishDeviceList()
    }

    fun selectFilter(filter: SignalFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun selectDevice(deviceId: String?) {
        _uiState.update { state ->
            val nextId = if (state.selectedDeviceId == deviceId) null else deviceId
            state.copy(selectedDeviceId = nextId)
        }
    }

    fun resetSelectedPeakRssi() {
        val targetId = _uiState.value.selectedDeviceId ?: return
        synchronized(deviceMap) {
            deviceMap[targetId]?.let { record ->
                val latest = record.rssiHistory.lastOrNull() ?: record.peakRssi
                record.peakRssi = latest
            }
        }
        publishDeviceList()
    }

    private fun registerSensors() {
        accelerometerSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        magnetometerSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gyroscopeSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!_uiState.value.useAutoSensors) return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, accelValues, 0, 3)
                hasAccelSample = true
                updateCompassFromAccelMagnet()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, magnetValues, 0, 3)
                hasMagnetSample = true
                updateCompassFromAccelMagnet()
            }
            Sensor.TYPE_GYROSCOPE -> {
                if (lastGyroTimestamp != 0L) {
                    val dt = (event.timestamp - lastGyroTimestamp) * 1e-9f
                    if (dt in 0.0001f..0.2f) {
                        val sensitivity = _uiState.value.tiltSensitivity
                        val dPitch = Math.toDegrees(event.values[0].toDouble()).toFloat() * dt * sensitivity
                        val dRoll = Math.toDegrees(event.values[1].toDouble()).toFloat() * dt * sensitivity

                        // Complementary damping agar orientasi 3D tetap stabil dan tidak drift
                        gyroPitchDeg = ((gyroPitchDeg + dPitch) * 0.992f + 24f * 0.008f).coerceIn(8f, 52f)
                        gyroRollDeg = ((gyroRollDeg + dRoll) * 0.985f).coerceIn(-25f, 25f)

                        _uiState.update { state ->
                            if (abs(state.pitchDegrees - gyroPitchDeg) > 0.15f ||
                                abs(state.rollDegrees - gyroRollDeg) > 0.15f
                            ) {
                                state.copy(pitchDegrees = gyroPitchDeg, rollDegrees = gyroRollDeg)
                            } else {
                                state
                            }
                        }
                    }
                }
                lastGyroTimestamp = event.timestamp
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
            val mapped = when (accuracy) {
                SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> MagnetometerAccuracy.TINGGI
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> MagnetometerAccuracy.SEDANG
                SensorManager.SENSOR_STATUS_ACCURACY_LOW -> MagnetometerAccuracy.RENDAH
                SensorManager.SENSOR_STATUS_UNRELIABLE -> MagnetometerAccuracy.TIDAK_TERKALIBRASI
                else -> MagnetometerAccuracy.TIDAK_TERKALIBRASI
            }
            _uiState.update { it.copy(magnetometerAccuracy = mapped) }
        }
    }

    private fun updateCompassFromAccelMagnet() {
        if (!hasAccelSample || !hasMagnetSample) return
        val ok = SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magnetValues)
        if (!ok) return

        SensorManager.getOrientation(rotationMatrix, orientationAngles)
        val rawAzimuth = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat()) + 360f) % 360f
        val delta = ((rawAzimuth - smoothedAzimuth + 540f) % 360f) - 180f
        smoothedAzimuth = (smoothedAzimuth + delta * 0.14f + 360f) % 360f

        // Jika HP tidak punya gyroscope, ambil estimasi kemiringan ringan dari pitch/roll akselerometer
        val accelPitch = if (gyroscopeSensor == null) {
            val rawPitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
            (-rawPitch).coerceIn(10f, 45f)
        } else {
            _uiState.value.pitchDegrees
        }

        _uiState.update { state ->
            if (abs(state.azimuthDegrees - smoothedAzimuth) > 0.4f) {
                state.copy(azimuthDegrees = smoothedAzimuth, pitchDegrees = accelPitch)
            } else {
                state
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBleScan() {
        val status = _uiState.value.permissionState
        if (!status.hasBluetoothPermission) return
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return

        val scanner = adapter.bluetoothLeScanner ?: return
        bleScanner = scanner
        if (isBleScanning) return

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            scanner.startScan(null, settings, bleScanCallback)
            isBleScanning = true
        } catch (_: SecurityException) {
            isBleScanning = false
        } catch (_: Exception) {
            isBleScanning = false
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopBleScan() {
        if (!isBleScanning) return
        try {
            bleScanner?.stopScan(bleScanCallback)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        } finally {
            isBleScanning = false
        }
    }

    @SuppressLint("MissingPermission")
    private fun processBleResult(result: ScanResult) {
        val mac = result.device?.address ?: return
        val rssi = result.rssi
        if (rssi < -115 || rssi > 0) return

        val deviceName = try {
            val recordName = result.scanRecord?.deviceName
            val btName = if (_uiState.value.permissionState.hasBluetoothPermission) {
                result.device?.name
            } else {
                null
            }
            recordName?.takeIf { it.isNotBlank() }
                ?: btName?.takeIf { it.isNotBlank() }
                ?: "Perangkat BLE"
        } catch (_: SecurityException) {
            result.scanRecord?.deviceName?.takeIf { it.isNotBlank() } ?: "Perangkat BLE"
        }

        recordSignalSample(
            id = "BLE_$mac",
            name = deviceName,
            macAddress = mac,
            type = SignalType.BLUETOOTH,
            bandLabel = "BLE",
            rssi = rssi
        )
    }

    private fun startWifiScanning() {
        val manager = wifiManager ?: return
        if (!isWifiReceiverRegistered) {
            val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            ContextCompat.registerReceiver(
                appContext,
                wifiScanReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            isWifiReceiverRegistered = true
        }

        readWifiResults()
        wifiLoopJob?.cancel()
        wifiLoopJob = viewModelScope.launch {
            while (isActive && _uiState.value.isScanning) {
                try {
                    @Suppress("DEPRECATION")
                    manager.startScan()
                } catch (_: SecurityException) {
                } catch (_: Exception) {
                }
                delay(12_000L)
            }
        }
    }

    private fun stopWifiScanning() {
        wifiLoopJob?.cancel()
        wifiLoopJob = null
        if (isWifiReceiverRegistered) {
            try {
                appContext.unregisterReceiver(wifiScanReceiver)
            } catch (_: IllegalArgumentException) {
            } finally {
                isWifiReceiverRegistered = false
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun readWifiResults() {
        val manager = wifiManager ?: return
        val status = _uiState.value.permissionState
        if (!status.hasLocationPermission || !status.hasNearbyWifiPermission) return

        val results: List<WifiScanResult> = try {
            manager.scanResults ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        if (results.isEmpty()) return

        val now = System.currentTimeMillis()
        results.forEach { scan ->
            val bssid = scan.BSSID ?: return@forEach
            val ssid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                scan.wifiSsid?.toString()?.removeSurrounding("\"")?.takeIf { it.isNotBlank() }
                    ?: "SSID Tersembunyi"
            } else {
                @Suppress("DEPRECATION")
                scan.SSID?.takeIf { it.isNotBlank() } ?: "SSID Tersembunyi"
            }

            val band = when (scan.frequency) {
                in 2400..2500 -> "2.4 GHz"
                in 4900..5900 -> "5 GHz"
                in 5925..7125 -> "6 GHz"
                else -> "${scan.frequency} MHz"
            }

            recordSignalSample(
                id = "WIFI_$bssid",
                name = ssid,
                macAddress = bssid,
                type = SignalType.WIFI,
                bandLabel = band,
                rssi = scan.level
            )
        }

        _uiState.update { it.copy(lastWifiUpdateMillis = now) }
    }

    private fun recordSignalSample(
        id: String,
        name: String,
        macAddress: String,
        type: SignalType,
        bandLabel: String,
        rssi: Int
    ) {
        val now = System.currentTimeMillis()
        val vendorInfo = OuiLookup.lookup(macAddress)

        synchronized(deviceMap) {
            val existing = deviceMap[id]
            if (existing == null) {
                val deterministicBearing = ((id.hashCode() and 0x7FFFFFFF) % 360).toFloat()
                val queue = ArrayDeque<Int>(20)
                queue.addLast(rssi)
                deviceMap[id] = InternalDeviceRecord(
                    id = id,
                    name = name,
                    macAddress = macAddress.uppercase(),
                    type = type,
                    vendor = vendorInfo.vendorName,
                    isRandomizedMac = vendorInfo.isRandomizedMac,
                    bandLabel = bandLabel,
                    rssiHistory = queue,
                    peakRssi = rssi,
                    bearingDegrees = deterministicBearing,
                    lastSeenMillis = now
                )
            } else {
                val updatedName = if (name != "Perangkat BLE" && name != "SSID Tersembunyi") {
                    name
                } else {
                    existing.name
                }
                if (existing.rssiHistory.size >= 20) {
                    existing.rssiHistory.removeFirst()
                }
                existing.rssiHistory.addLast(rssi)
                val updatedPeak = maxOf(existing.peakRssi, rssi)
                deviceMap[id] = existing.copy(
                    name = updatedName,
                    bandLabel = bandLabel,
                    peakRssi = updatedPeak,
                    lastSeenMillis = now
                )
            }
        }

        publishDeviceList()
    }

    private fun startCleanupLoop() {
        cleanupLoopJob?.cancel()
        cleanupLoopJob = viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                val now = System.currentTimeMillis()
                val selectedId = _uiState.value.selectedDeviceId
                var removedAny = false
                synchronized(deviceMap) {
                    val iterator = deviceMap.entries.iterator()
                    while (iterator.hasNext()) {
                        val entry = iterator.next()
                        val ageMs = now - entry.value.lastSeenMillis
                        if (ageMs > 45_000L && entry.key != selectedId) {
                            iterator.remove()
                            removedAny = true
                        }
                    }
                }
                if (removedAny) {
                    publishDeviceList()
                }
            }
        }
    }

    private fun publishDeviceList() {
        val stateSnapshot = _uiState.value
        val windowSize = stateSnapshot.movingAverageWindow
        val txPower = stateSnapshot.txPowerDbm
        val pathLoss = stateSnapshot.pathLossExponent

        val mappedDevices = synchronized(deviceMap) {
            deviceMap.values.map { record ->
                val recentSamples = record.rssiHistory.takeLast(windowSize)
                val avgRssi = if (recentSamples.isNotEmpty()) {
                    recentSamples.average().toFloat()
                } else {
                    record.peakRssi.toFloat()
                }
                val currentRssi = record.rssiHistory.lastOrNull() ?: record.peakRssi

                val trend = computeTrend(recentSamples)
                val exponent = (txPower - avgRssi) / (10.0 * pathLoss)
                val distance = 10.0.pow(exponent).toFloat().coerceIn(0.2f, 60.0f)
                val zone = when {
                    distance < 2.0f -> DistanceZone.SANGAT_DEKAT
                    distance <= 5.0f -> DistanceZone.DEKAT
                    else -> DistanceZone.JAUH
                }

                TrackedSignalDevice(
                    id = record.id,
                    name = record.name,
                    macAddress = record.macAddress,
                    type = record.type,
                    vendor = record.vendor,
                    isRandomizedMac = record.isRandomizedMac,
                    bandLabel = record.bandLabel,
                    currentRssi = currentRssi,
                    smoothedRssi = avgRssi,
                    peakRssi = record.peakRssi,
                    estimatedDistanceMeters = distance,
                    zone = zone,
                    trend = trend,
                    bearingDegrees = record.bearingDegrees,
                    sampleCount = recentSamples.size,
                    lastSeenMillis = record.lastSeenMillis
                )
            }
        }.sortedBy { it.estimatedDistanceMeters }

        _uiState.update { it.copy(devices = mappedDevices) }
    }

    private fun computeTrend(samples: List<Int>): SignalTrend {
        if (samples.size < 4) return SignalTrend.STABIL
        val splitIndex = samples.size / 2
        val olderAvg = samples.subList(0, splitIndex).average()
        val newerAvg = samples.subList(splitIndex, samples.size).average()
        val diff = newerAvg - olderAvg
        return when {
            diff >= 2.0 -> SignalTrend.MENDEKAT
            diff <= -2.0 -> SignalTrend.MENJAUH
            else -> SignalTrend.STABIL
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopScanning()
        cleanupLoopJob?.cancel()
        sensorManager.unregisterListener(this)
    }
}
