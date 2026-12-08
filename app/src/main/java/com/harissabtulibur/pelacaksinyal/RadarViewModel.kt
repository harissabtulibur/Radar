package com.harissabtulibur.pelacaksinyal

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject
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

data class SavedPointEdit(
    val deviceId: String,
    val customName: String? = null,
    val bearingDegrees: Float,
    val txPowerOffsetDbm: Float = 0f,
    val manualDistanceMeters: Float? = null
)

data class ChannelUsageInfo(
    val band: String,
    val channelNumber: Int,
    val frequencyMhz: Int,
    val widthLabel: String,
    val deviceCount: Int,
    val strongestRssi: Int,
    val deviceNames: List<String>
)

data class TrackedSignalDevice(
    val id: String,
    val name: String,
    val originalName: String,
    val macAddress: String,
    val type: SignalType,
    val vendor: String,
    val isRandomizedMac: Boolean,
    val bandLabel: String,
    val channelNumber: Int?,
    val frequencyMhz: Int?,
    val channelWidthLabel: String,
    val currentRssi: Int,
    val smoothedRssi: Float,
    val peakRssi: Int,
    val estimatedDistanceMeters: Float,
    val zone: DistanceZone,
    val trend: SignalTrend,
    val bearingDegrees: Float,
    val isEditedPoint: Boolean,
    val txPowerOffsetDbm: Float,
    val manualDistanceMeters: Float?,
    val sampleCount: Int,
    val lastSeenMillis: Long
)

data class PermissionStatusState(
    val hasLocationPermission: Boolean = false,
    val hasCoarseLocationPermission: Boolean = false,
    val hasBluetoothScanPermission: Boolean = false,
    val hasBluetoothConnectPermission: Boolean = false,
    val hasNearbyWifiPermission: Boolean = false,
    val isLocationServiceEnabled: Boolean = false,
    val isBluetoothSupported: Boolean = true,
    val isBluetoothEnabled: Boolean = false,
    val isWifiEnabled: Boolean = false
) {
    val hasBluetoothPermission: Boolean
        get() = hasBluetoothScanPermission && hasBluetoothConnectPermission

    val allPermissionsGranted: Boolean
        get() = hasLocationPermission && hasBluetoothPermission && hasNearbyWifiPermission

    val canScanBle: Boolean
        get() = isBluetoothSupported && hasBluetoothPermission && isBluetoothEnabled

    val canScanWifi: Boolean
        get() = hasLocationPermission && hasNearbyWifiPermission && isLocationServiceEnabled && isWifiEnabled

    val canScanAny: Boolean
        get() = canScanBle || canScanWifi

    val isReadyForFullScan: Boolean
        get() = canScanBle && canScanWifi
}

data class NetworkToolsUiState(
    val targetHost: String = "8.8.8.8",
    val pingCount: Int = 5,
    val networkSummary: NetworkInterfaceSummary = NetworkInterfaceSummary(),
    val isPinging: Boolean = false,
    val pingLines: List<PingLineResult> = emptyList(),
    val pingSent: Int = 0,
    val pingReceived: Int = 0,
    val pingMinMs: Float? = null,
    val pingAvgMs: Float? = null,
    val pingMaxMs: Float? = null,
    val isTracing: Boolean = false,
    val tracerouteHops: List<TracerouteHop> = emptyList(),
    val isDnsLoading: Boolean = false,
    val dnsResult: DnsLookupResult? = null,
    val isPortScanning: Boolean = false,
    val portResults: List<PortScanResult> = emptyList(),
    val isLanScanning: Boolean = false,
    val lanProgress: Float = 0f,
    val lanHosts: List<LanHostResult> = emptyList()
)

enum class AppRadarTab {
    RF_RADAR,
    WIFI_DEVICE_RADAR
}

enum class DeviceScanMode {
    BASIC_SCAN,
    ROUTER_LOGIN
}

enum class DeviceRadarPositionMode {
    LOGICAL_POSITION,
    SIGNAL_PROXIMITY
}

enum class DeviceReachabilityStatus {
    RESPONSIVE,
    NO_RESPONSE,
    OFFLINE
}

enum class DeviceCategory(val label: String) {
    ROUTER_GATEWAY("Gateway / Router"),
    WIRED_LAN("LAN Kabel"),
    WIFI_CLIENT("Klien Wi-Fi"),
    OTHER_NETWORK("Jaringan Lokal")
}

enum class SignalProximityLevel(val label: String, val ringFactor: Float) {
    SANGAT_KUAT("Sangat Kuat", 0.22f),
    KUAT("Kuat", 0.40f),
    SEDANG("Sedang", 0.58f),
    LEMAH("Lemah", 0.76f),
    SANGAT_LEMAH("Sangat Lemah", 0.92f),
    TANPA_RSSI("Tanpa Data RSSI", 0.86f)
}

data class TrackedNetworkDevice(
    val id: String,
    val displayName: String,
    val ipAddress: String,
    val macAddress: String?,
    val hostname: String?,
    val vendor: String,
    val category: DeviceCategory,
    val connectionMedium: String,
    val bandLabel: String?,
    val rssiDbm: Int?,
    val proximityLevel: SignalProximityLevel,
    val status: DeviceReachabilityStatus,
    val isNewDevice: Boolean,
    val isLocalHost: Boolean,
    val rttMs: Long?,
    val sourceLabel: String,
    val logicalAngleDeg: Float,
    val proximityAngleDeg: Float,
    val firstSeenMillis: Long,
    val lastSeenMillis: Long
)

data class DeviceRadarUiState(
    val activeTab: AppRadarTab = AppRadarTab.RF_RADAR,
    val scanMode: DeviceScanMode = DeviceScanMode.BASIC_SCAN,
    val positionMode: DeviceRadarPositionMode = DeviceRadarPositionMode.LOGICAL_POSITION,
    val isDeviceScanning: Boolean = false,
    val scanProgress: Float = 0f,
    val deviceRadarZoom: Float = 1.0f,
    val statusMessage: String = "Siap memindai jaringan lokal (Wi-Fi atau USB-C Ethernet)",
    val lastScanMillis: Long = 0L,
    val devices: List<TrackedNetworkDevice> = emptyList(),
    val selectedNetworkDeviceId: String? = null,
    val proximityCalibrationDbm: Int = 0,
    val routerConfig: RouterConfig = RouterConfig(),
    val saveRouterPassword: Boolean = true,
    val hasSavedEncryptedPassword: Boolean = false,
    val routerConnectionStatus: RouterConnectionStatus = RouterConnectionStatus.DISCONNECTED,
    val routerStatusMessage: String = "Belum terhubung ke halaman administrasi router",
    val routerModelDetected: String? = null
) {
    val selectedNetworkDevice: TrackedNetworkDevice?
        get() = devices.firstOrNull { it.id == selectedNetworkDeviceId }

    val responsiveCount: Int
        get() = devices.count { it.status == DeviceReachabilityStatus.RESPONSIVE }

    val noResponseCount: Int
        get() = devices.count { it.status == DeviceReachabilityStatus.NO_RESPONSE }

    val offlineCount: Int
        get() = devices.count { it.status == DeviceReachabilityStatus.OFFLINE }

    val newDeviceCount: Int
        get() = devices.count { it.isNewDevice }
}

data class RadarUiState(
    val isScanning: Boolean = false,
    val is3DMode: Boolean = false,
    val isRadarExpanded: Boolean = false,
    val radarZoom: Float = 1.0f,
    val isEditPointMode: Boolean = false,
    val editingLiveBearing: Float? = null,
    val savedPointCount: Int = 0,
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
    val refreshRateHz: Int = 5,
    val selectedFilter: SignalFilter = SignalFilter.SEMUA,
    val devices: List<TrackedSignalDevice> = emptyList(),
    val wifiChannelSummaries: List<ChannelUsageInfo> = emptyList(),
    val selectedDeviceId: String? = null,
    val permissionState: PermissionStatusState = PermissionStatusState(),
    val showPermissionDialog: Boolean = false,
    val lastWifiUpdateMillis: Long = 0L,
    val lastBleUpdateMillis: Long = 0L,
    val lastPublishMillis: Long = 0L,
    val blePacketCount: Long = 0L,
    val bleStatusMessage: String = "Siap memindai BLE"
) {
    val refreshIntervalMs: Long
        get() = (1000L / refreshRateHz.coerceIn(1, 20))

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
    val channelNumber: Int?,
    val frequencyMhz: Int?,
    val channelWidthLabel: String,
    val rssiHistory: ArrayDeque<Int>,
    var peakRssi: Int,
    val bearingDegrees: Float,
    var lastSeenMillis: Long
)

class RadarViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val appContext: Context = application.applicationContext
    private val prefs = appContext.getSharedPreferences("pelacak_saved_points", Context.MODE_PRIVATE)
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private var bleScanner: BluetoothLeScanner? = null
    private var isBleScanning = false
    private var isWifiReceiverRegistered = false
    private var isRadioStateReceiverRegistered = false
    private var wifiLoopJob: Job? = null
    private var realtimePublishJob: Job? = null
    private var cleanupLoopJob: Job? = null
    private var pingJob: Job? = null
    private var tracerouteJob: Job? = null
    private var portScanJob: Job? = null
    private var lanScanJob: Job? = null
    private var deviceRadarJob: Job? = null
    private var blePacketCounter: Long = 0L
    private var lastPublishAtMillis: Long = 0L

    private val credentialStore = SecureCredentialStore(appContext)
    private val networkDeviceMap = LinkedHashMap<String, TrackedNetworkDevice>()
    private var hasCompletedInitialDeviceScan = false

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
    private val savedPointEdits = LinkedHashMap<String, SavedPointEdit>()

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

    private val _networkState = MutableStateFlow(NetworkToolsUiState())
    val networkState: StateFlow<NetworkToolsUiState> = _networkState.asStateFlow()

    private val _deviceRadarState = MutableStateFlow(DeviceRadarUiState())
    val deviceRadarState: StateFlow<DeviceRadarUiState> = _deviceRadarState.asStateFlow()

    private val wifiScanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) {
                readWifiResults()
            }
        }
    }

    private val radioStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == BluetoothAdapter.ACTION_STATE_CHANGED ||
                action == WifiManager.WIFI_STATE_CHANGED_ACTION ||
                action == LocationManager.PROVIDERS_CHANGED_ACTION
            ) {
                refreshSystemStatus(autoStartIfReady = false)
                if (_uiState.value.isScanning) {
                    val status = _uiState.value.permissionState
                    if (status.canScanBle && !isBleScanning) {
                        startBleScan()
                    } else if (!status.canScanBle && isBleScanning) {
                        stopBleScan()
                    }
                    if (status.canScanWifi && wifiLoopJob?.isActive != true) {
                        startWifiScanning()
                    }
                }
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
            if (errorCode == SCAN_FAILED_ALREADY_STARTED) {
                isBleScanning = true
                _uiState.update { it.copy(bleStatusMessage = "Pemindaian BLE aktif") }
                return
            }
            isBleScanning = false
            val reason = when (errorCode) {
                SCAN_FAILED_APPLICATION_REGISTRATION_FAILED ->
                    "Gagal mendaftar pemindai BLE (coba matikan/nyalakan Bluetooth)"
                SCAN_FAILED_INTERNAL_ERROR ->
                    "Kesalahan internal adaptor Bluetooth"
                SCAN_FAILED_FEATURE_UNSUPPORTED ->
                    "Fitur BLE Scan tidak didukung perangkat ini"
                5 -> "Terlalu banyak pemindaian BLE bersamaan di sistem"
                6 -> "Pemindaian BLE terlalu sering — jeda sebentar"
                else -> "Pemindaian BLE gagal (kode $errorCode)"
            }
            _uiState.update { it.copy(bleStatusMessage = reason) }
        }
    }

    init {
        loadSavedPointEdits()
        loadSavedRouterConfig()
        registerRadioStateReceiver()
        refreshSystemStatus()
        registerSensors()
        startCleanupLoop()
        startRealtimePublishLoop()
        refreshNetworkSummary()
    }

    private fun loadSavedPointEdits() {
        val rawJson = prefs.getString("points_json", null) ?: return
        try {
            val array = JSONArray(rawJson)
            synchronized(savedPointEdits) {
                savedPointEdits.clear()
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("deviceId")
                    if (id.isBlank()) continue
                    val customName = obj.optString("customName").takeIf { it.isNotBlank() }
                    val bearing = obj.optDouble("bearingDegrees", 0.0).toFloat()
                    val offset = obj.optDouble("txPowerOffsetDbm", 0.0).toFloat()
                    val manualDist = if (obj.has("manualDistanceMeters") && !obj.isNull("manualDistanceMeters")) {
                        obj.optDouble("manualDistanceMeters").toFloat()
                    } else {
                        null
                    }
                    savedPointEdits[id] = SavedPointEdit(
                        deviceId = id,
                        customName = customName,
                        bearingDegrees = ((bearing % 360f) + 360f) % 360f,
                        txPowerOffsetDbm = offset.coerceIn(-15f, 15f),
                        manualDistanceMeters = manualDist?.coerceIn(0.2f, 60.0f)
                    )
                }
            }
            _uiState.update { it.copy(savedPointCount = savedPointEdits.size) }
        } catch (_: Exception) {
        }
    }

    private fun persistSavedPointEdits() {
        val array = JSONArray()
        val count: Int
        synchronized(savedPointEdits) {
            count = savedPointEdits.size
            savedPointEdits.values.forEach { edit ->
                val obj = JSONObject().apply {
                    put("deviceId", edit.deviceId)
                    put("customName", edit.customName ?: "")
                    put("bearingDegrees", edit.bearingDegrees.toDouble())
                    put("txPowerOffsetDbm", edit.txPowerOffsetDbm.toDouble())
                    if (edit.manualDistanceMeters != null) {
                        put("manualDistanceMeters", edit.manualDistanceMeters.toDouble())
                    } else {
                        put("manualDistanceMeters", JSONObject.NULL)
                    }
                }
                array.put(obj)
            }
        }
        prefs.edit().putString("points_json", array.toString()).apply()
        _uiState.update { it.copy(savedPointCount = count) }
    }

    fun setEditPointMode(enabled: Boolean) {
        val currentSelected = _uiState.value.selectedDevice
        _uiState.update {
            it.copy(
                isEditPointMode = enabled && currentSelected != null,
                editingLiveBearing = if (enabled) currentSelected?.bearingDegrees else null
            )
        }
    }

    fun updateEditingLiveBearing(bearingDegrees: Float) {
        val normalized = ((bearingDegrees % 360f) + 360f) % 360f
        _uiState.update { it.copy(editingLiveBearing = normalized) }
    }

    fun commitLiveRadarDragEdit() {
        val selected = _uiState.value.selectedDevice ?: return
        val newBearing = _uiState.value.editingLiveBearing ?: selected.bearingDegrees
        saveDevicePointEdit(
            deviceId = selected.id,
            customName = if (selected.isEditedPoint && selected.name != selected.originalName) selected.name else null,
            bearingDegrees = newBearing,
            txPowerOffsetDbm = selected.txPowerOffsetDbm,
            manualDistanceMeters = selected.manualDistanceMeters
        )
        _uiState.update { it.copy(isEditPointMode = false, editingLiveBearing = null) }
    }

    fun cancelLiveRadarDragEdit() {
        _uiState.update { it.copy(isEditPointMode = false, editingLiveBearing = null) }
    }

    fun saveDevicePointEdit(
        deviceId: String,
        customName: String?,
        bearingDegrees: Float,
        txPowerOffsetDbm: Float,
        manualDistanceMeters: Float?
    ) {
        val normalizedBearing = ((bearingDegrees % 360f) + 360f) % 360f
        val cleanedName = customName?.trim()?.takeIf { it.isNotBlank() }
        synchronized(savedPointEdits) {
            savedPointEdits[deviceId] = SavedPointEdit(
                deviceId = deviceId,
                customName = cleanedName,
                bearingDegrees = normalizedBearing,
                txPowerOffsetDbm = txPowerOffsetDbm.coerceIn(-15f, 15f),
                manualDistanceMeters = manualDistanceMeters?.coerceIn(0.2f, 60.0f)
            )
        }
        persistSavedPointEdits()
        publishDeviceList()
    }

    fun resetDevicePointEdit(deviceId: String) {
        synchronized(savedPointEdits) {
            savedPointEdits.remove(deviceId)
        }
        persistSavedPointEdits()
        _uiState.update { it.copy(isEditPointMode = false, editingLiveBearing = null) }
        publishDeviceList()
    }

    fun setRadarZoom(zoom: Float) {
        _uiState.update { it.copy(radarZoom = zoom.coerceIn(0.5f, 4.0f)) }
    }

    fun zoomInRadar() {
        setRadarZoom(_uiState.value.radarZoom + 0.35f)
    }

    fun zoomOutRadar() {
        setRadarZoom(_uiState.value.radarZoom - 0.35f)
    }

    fun resetRadarZoom() {
        setRadarZoom(1.0f)
    }

    fun toggleRadarExpanded() {
        _uiState.update { it.copy(isRadarExpanded = !it.isRadarExpanded) }
    }

    private fun getBluetoothAdapter(): BluetoothAdapter? {
        return (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    }

    fun getRequiredRuntimePermissions(): Array<String> {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        return perms.toTypedArray()
    }

    fun getBluetoothRuntimePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }
    }

    fun refreshSystemStatus(autoStartIfReady: Boolean = false) {
        val hasFineLocation = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarseLocation = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasBtScan = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            hasFineLocation || hasCoarseLocation
        }

        val hasBtConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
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

        val btAdapter = getBluetoothAdapter()
        val isBtSupported = btAdapter != null
        val isBtOn = try {
            btAdapter?.isEnabled == true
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
            hasCoarseLocationPermission = hasCoarseLocation,
            hasBluetoothScanPermission = hasBtScan,
            hasBluetoothConnectPermission = hasBtConnect,
            hasNearbyWifiPermission = hasNearbyWifi,
            isLocationServiceEnabled = isLocationOn,
            isBluetoothSupported = isBtSupported,
            isBluetoothEnabled = isBtOn,
            isWifiEnabled = isWifiOn
        )

        val bleMsg = when {
            !isBtSupported -> "Perangkat tidak memiliki adaptor Bluetooth"
            !status.hasBluetoothPermission -> "Izin Bluetooth Scan / Connect belum diberikan"
            !isBtOn -> "Bluetooth mati — aktifkan Bluetooth untuk memindai BLE"
            isBleScanning -> "Pemindaian BLE aktif (${blePacketCounter} paket)"
            else -> "Bluetooth siap dipindai"
        }

        _uiState.update { state ->
            state.copy(
                permissionState = status,
                bleStatusMessage = bleMsg,
                showPermissionDialog = if (status.isReadyForFullScan) false else state.showPermissionDialog
            )
        }

        if (autoStartIfReady && status.canScanAny && !_uiState.value.isScanning) {
            startScanning()
        }
    }

    fun onPermissionsResult() {
        refreshSystemStatus(autoStartIfReady = true)
        val status = _uiState.value.permissionState
        if (!status.canScanAny) {
            _uiState.update { it.copy(showPermissionDialog = true) }
        } else if (_uiState.value.isScanning) {
            if (status.canScanBle && !isBleScanning) startBleScan()
            if (status.canScanWifi && wifiLoopJob?.isActive != true) startWifiScanning()
        }
    }

    fun onBluetoothEnableResult() {
        refreshSystemStatus(autoStartIfReady = false)
        val status = _uiState.value.permissionState
        if (status.canScanBle) {
            if (!_uiState.value.isScanning) {
                startScanning()
            } else if (!isBleScanning) {
                startBleScan()
            }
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
            if (!status.canScanAny) {
                _uiState.update { it.copy(showPermissionDialog = true) }
                return
            }
            startScanning()
        }
    }

    fun startScanning() {
        refreshSystemStatus()
        val status = _uiState.value.permissionState
        if (!status.canScanAny) {
            _uiState.update { it.copy(showPermissionDialog = true, isScanning = false) }
            return
        }

        _uiState.update { it.copy(isScanning = true) }
        if (status.canScanBle) {
            startBleScan()
        }
        if (status.canScanWifi) {
            startWifiScanning()
        }
        startRealtimePublishLoop()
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

    fun updateRefreshRateHz(hz: Int) {
        val clamped = hz.coerceIn(1, 20)
        _uiState.update { it.copy(refreshRateHz = clamped) }
        startRealtimePublishLoop()
        publishDeviceList()
    }

    fun selectFilter(filter: SignalFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun selectDevice(deviceId: String?) {
        _uiState.update { state ->
            val nextId = if (state.selectedDeviceId == deviceId) null else deviceId
            state.copy(
                selectedDeviceId = nextId,
                isEditPointMode = false,
                editingLiveBearing = null
            )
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

    // --- Networking Tools Controls ---

    fun refreshNetworkSummary() {
        viewModelScope.launch {
            val summary = NetworkTools.getNetworkSummary(appContext)
            _networkState.update { state ->
                val defaultTarget = if (state.targetHost == "8.8.8.8" && summary.gatewayIp != "-") {
                    state.targetHost
                } else {
                    state.targetHost
                }
                state.copy(networkSummary = summary, targetHost = defaultTarget)
            }
            _deviceRadarState.update { dState ->
                val updatedIp = if (dState.routerConfig.routerIp.isBlank() ||
                    (dState.routerConfig.routerIp == "192.168.1.1" && summary.gatewayIp != "-")
                ) {
                    summary.gatewayIp
                } else {
                    dState.routerConfig.routerIp
                }
                dState.copy(routerConfig = dState.routerConfig.copy(routerIp = updatedIp))
            }
        }
    }

    // --- Wi-Fi Device Radar Controls (Mode A Basic Scan & Mode B Router Login) ---

    private fun loadSavedRouterConfig() {
        val profile = credentialStore.loadRouterProfile()
        val decryptedPw = if (profile.hasEncryptedPassword) {
            credentialStore.decryptSavedPassword().orEmpty()
        } else {
            ""
        }
        _deviceRadarState.update { state ->
            state.copy(
                routerConfig = RouterConfig(
                    routerIp = profile.routerIp.ifBlank { "192.168.1.1" },
                    username = profile.username,
                    password = decryptedPw,
                    brand = profile.brand,
                    modelName = profile.modelName,
                    useHttps = profile.useHttps,
                    port = profile.port
                ),
                hasSavedEncryptedPassword = profile.hasEncryptedPassword
            )
        }
    }

    fun setAppRadarTab(tab: AppRadarTab) {
        _deviceRadarState.update { it.copy(activeTab = tab) }
        if (tab == AppRadarTab.WIFI_DEVICE_RADAR) {
            refreshNetworkSummary()
        }
    }

    fun setDeviceScanMode(mode: DeviceScanMode) {
        _deviceRadarState.update { it.copy(scanMode = mode) }
    }

    fun setDeviceRadarPositionMode(mode: DeviceRadarPositionMode) {
        _deviceRadarState.update { it.copy(positionMode = mode) }
    }

    fun setDeviceRadarZoom(zoom: Float) {
        _deviceRadarState.update { it.copy(deviceRadarZoom = zoom.coerceIn(0.6f, 3.0f)) }
    }

    fun zoomInDeviceRadar() {
        setDeviceRadarZoom(_deviceRadarState.value.deviceRadarZoom + 0.25f)
    }

    fun zoomOutDeviceRadar() {
        setDeviceRadarZoom(_deviceRadarState.value.deviceRadarZoom - 0.25f)
    }

    fun resetDeviceRadarZoom() {
        setDeviceRadarZoom(1.0f)
    }

    fun selectNetworkDevice(deviceId: String?) {
        _deviceRadarState.update { state ->
            val nextId = if (state.selectedNetworkDeviceId == deviceId) null else deviceId
            state.copy(selectedNetworkDeviceId = nextId)
        }
    }

    fun updateProximityCalibrationDbm(offsetDbm: Int) {
        val clamped = offsetDbm.coerceIn(-20, 20)
        synchronized(networkDeviceMap) {
            networkDeviceMap.entries.forEach { (key, dev) ->
                networkDeviceMap[key] = dev.copy(
                    proximityLevel = classifySignalProximity(dev.rssiDbm, clamped)
                )
            }
        }
        _deviceRadarState.update { it.copy(proximityCalibrationDbm = clamped) }
        publishNetworkDeviceList()
    }

    fun clearNewDeviceMarkers() {
        synchronized(networkDeviceMap) {
            networkDeviceMap.entries.forEach { (key, dev) ->
                if (dev.isNewDevice) {
                    networkDeviceMap[key] = dev.copy(isNewDevice = false)
                }
            }
        }
        publishNetworkDeviceList()
    }

    fun clearDiscoveredNetworkDevices() {
        synchronized(networkDeviceMap) {
            networkDeviceMap.clear()
        }
        hasCompletedInitialDeviceScan = false
        _deviceRadarState.update {
            it.copy(
                devices = emptyList(),
                selectedNetworkDeviceId = null,
                statusMessage = "Daftar perangkat jaringan dibersihkan."
            )
        }
    }

    fun startBasicDeviceScan() {
        deviceRadarJob?.cancel()
        deviceRadarJob = viewModelScope.launch {
            val summary = NetworkTools.getNetworkSummary(appContext)
            _networkState.update { it.copy(networkSummary = summary) }

            val prefix = summary.subnetPrefix
            if (prefix.isBlank() || (!summary.isWifiConnected && !summary.isEthernetConnected)) {
                _deviceRadarState.update {
                    it.copy(
                        isDeviceScanning = false,
                        statusMessage = "Hubungkan HP ke Wi-Fi atau Adapter Ethernet USB-C untuk memindai LAN."
                    )
                }
                return@launch
            }

            _deviceRadarState.update {
                it.copy(
                    scanMode = DeviceScanMode.BASIC_SCAN,
                    isDeviceScanning = true,
                    scanProgress = 0.02f,
                    statusMessage = "Memindai ${summary.transportLabel} ($prefix.0/${summary.prefixLength})..."
                )
            }

            val nowStart = System.currentTimeMillis()
            val respondedKeysThisRun = HashSet<String>()
            val existingKeysSnapshot = synchronized(networkDeviceMap) { networkDeviceMap.keys.toSet() }

            // 1. Catat Gateway/Router utama jika ada
            if (summary.gatewayIp != "-") {
                val gwProbe = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    NetworkTools.probeHostReachability(summary.gatewayIp)
                }
                val neighbors = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    NetworkTools.readNeighborTable()
                }
                val gwMac = neighbors[summary.gatewayIp]
                val gwKey = gwMac ?: summary.gatewayIp
                respondedKeysThisRun.add(gwKey)
                upsertNetworkDevice(
                    key = gwKey,
                    ip = summary.gatewayIp,
                    mac = gwMac,
                    hostname = "Router / Gateway (${summary.gatewayIp})",
                    category = DeviceCategory.ROUTER_GATEWAY,
                    medium = "Gateway (${summary.transportLabel})",
                    bandLabel = null,
                    rssiDbm = null,
                    status = if (gwProbe.first) DeviceReachabilityStatus.RESPONSIVE else DeviceReachabilityStatus.NO_RESPONSE,
                    isLocalHost = false,
                    rttMs = if (gwProbe.first) gwProbe.second else null,
                    sourceLabel = "Gateway Aktif",
                    markNewIfAbsentIn = if (hasCompletedInitialDeviceScan) existingKeysSnapshot else null
                )
                publishNetworkDeviceList()
            }

            // 2. Catat perangkat ini (HP lokal)
            if (summary.localIpv4 != "-") {
                val localKey = "LOCAL_${summary.localIpv4}"
                respondedKeysThisRun.add(localKey)
                upsertNetworkDevice(
                    key = localKey,
                    ip = summary.localIpv4,
                    mac = null,
                    hostname = "Perangkat Ini (${Build.MODEL})",
                    category = if (summary.isEthernetConnected) DeviceCategory.WIRED_LAN else DeviceCategory.WIFI_CLIENT,
                    medium = summary.transportLabel,
                    bandLabel = summary.frequencyMhz?.let { if (it >= 4900) "5 GHz" else "2.4 GHz" },
                    rssiDbm = null,
                    status = DeviceReachabilityStatus.RESPONSIVE,
                    isLocalHost = true,
                    rttMs = 0L,
                    sourceLabel = "Interface Lokal (${summary.interfaceName})",
                    markNewIfAbsentIn = null
                )
            }

            // 3. Baca neighbor/ARP table yang sudah tersedia
            val initialNeighbors = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                NetworkTools.readNeighborTable()
            }
            initialNeighbors.forEach { (ip, mac) ->
                if (ip != summary.gatewayIp && ip != summary.localIpv4) {
                    val key = mac
                    val (reachable, rtt) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        NetworkTools.probeHostReachability(ip)
                    }
                    val host = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        NetworkTools.resolveHostnameSafe(ip)
                    }
                    respondedKeysThisRun.add(key)
                    upsertNetworkDevice(
                        key = key,
                        ip = ip,
                        mac = mac,
                        hostname = host,
                        category = DeviceCategory.OTHER_NETWORK,
                        medium = "ARP / Neighbor Cache",
                        bandLabel = null,
                        rssiDbm = null,
                        status = if (reachable) DeviceReachabilityStatus.RESPONSIVE else DeviceReachabilityStatus.NO_RESPONSE,
                        isLocalHost = false,
                        rttMs = if (reachable) rtt else null,
                        sourceLabel = "Neighbor Table",
                        markNewIfAbsentIn = if (hasCompletedInitialDeviceScan) existingKeysSnapshot else null
                    )
                }
            }
            publishNetworkDeviceList()

            // 4. Pemindaian subnet aktif (1..254) secara paralel aman
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val semaphore = Semaphore(24)
                var completed = 0
                coroutineScope {
                    (1..254).map { octet ->
                        async {
                            semaphore.withPermit {
                                if (!isActive) return@withPermit
                                val ip = "$prefix.$octet"
                                if (ip != summary.localIpv4 && ip != summary.gatewayIp) {
                                    val (reachable, rtt) = NetworkTools.probeHostReachability(ip)
                                    if (reachable) {
                                        val neighborMap = NetworkTools.readNeighborTable()
                                        val mac = neighborMap[ip]
                                        val host = NetworkTools.resolveHostnameSafe(ip)
                                        val key = mac ?: ip
                                        synchronized(respondedKeysThisRun) {
                                            respondedKeysThisRun.add(key)
                                        }
                                        upsertNetworkDevice(
                                            key = key,
                                            ip = ip,
                                            mac = mac,
                                            hostname = host,
                                            category = DeviceCategory.OTHER_NETWORK,
                                            medium = "LAN / Subnet Aktif",
                                            bandLabel = null,
                                            rssiDbm = null,
                                            status = DeviceReachabilityStatus.RESPONSIVE,
                                            isLocalHost = false,
                                            rttMs = rtt,
                                            sourceLabel = "Mode A Basic Scan",
                                            markNewIfAbsentIn = if (hasCompletedInitialDeviceScan) existingKeysSnapshot else null
                                        )
                                        publishNetworkDeviceList()
                                    }
                                }
                                synchronized(semaphore) {
                                    completed++
                                    if (completed % 12 == 0 || completed == 254) {
                                        _deviceRadarState.update {
                                            it.copy(scanProgress = (completed.toFloat() / 254f).coerceIn(0f, 1f))
                                        }
                                    }
                                }
                            }
                        }
                    }.awaitAll()
                }
            }

            // 5. Tandai perangkat sebelumnya yang tidak merespons kali ini sebagai NO_RESPONSE (jangan klaim offline!)
            synchronized(networkDeviceMap) {
                networkDeviceMap.entries.forEach { (key, dev) ->
                    if (!respondedKeysThisRun.contains(key) &&
                        !dev.isLocalHost &&
                        dev.status == DeviceReachabilityStatus.RESPONSIVE
                    ) {
                        networkDeviceMap[key] = dev.copy(
                            status = DeviceReachabilityStatus.NO_RESPONSE,
                            isNewDevice = false
                        )
                    }
                }
            }

            hasCompletedInitialDeviceScan = true
            val endTime = System.currentTimeMillis()
            publishNetworkDeviceList()
            val totalFound = _deviceRadarState.value.devices.size
            val noResp = _deviceRadarState.value.noResponseCount
            _deviceRadarState.update {
                it.copy(
                    isDeviceScanning = false,
                    scanProgress = 1f,
                    lastScanMillis = endTime,
                    statusMessage = "Mode A selesai (${(endTime - nowStart) / 1000.0}s) • $totalFound perangkat ($noResp tidak merespons)"
                )
            }
        }
    }

    fun stopBasicDeviceScan() {
        deviceRadarJob?.cancel()
        deviceRadarJob = null
        _deviceRadarState.update {
            it.copy(
                isDeviceScanning = false,
                statusMessage = "Pemindaian jaringan lokal dihentikan."
            )
        }
    }

    fun updateRouterConfig(
        routerIp: String? = null,
        username: String? = null,
        password: String? = null,
        brand: RouterBrand? = null,
        modelName: String? = null,
        useHttps: Boolean? = null,
        port: Int? = null,
        savePassword: Boolean? = null
    ) {
        _deviceRadarState.update { state ->
            val current = state.routerConfig
            val nextBrand = brand ?: current.brand
            val nextHttps = useHttps ?: current.useHttps
            val nextModel = modelName ?: if (brand != null && brand != current.brand) {
                brand.suggestedModels.first()
            } else {
                current.modelName
            }
            val nextPort = port ?: if (useHttps != null && useHttps != current.useHttps) {
                if (useHttps) 443 else 80
            } else {
                current.port
            }
            state.copy(
                routerConfig = current.copy(
                    routerIp = routerIp ?: current.routerIp,
                    username = username ?: current.username,
                    password = password ?: current.password,
                    brand = nextBrand,
                    modelName = nextModel,
                    useHttps = nextHttps,
                    port = nextPort.coerceIn(1, 65535)
                ),
                saveRouterPassword = savePassword ?: state.saveRouterPassword
            )
        }
    }

    fun clearSavedRouterPassword() {
        credentialStore.clearSavedPassword()
        _deviceRadarState.update { state ->
            state.copy(
                routerConfig = state.routerConfig.copy(password = ""),
                hasSavedEncryptedPassword = false,
                routerStatusMessage = "Password terenkripsi dihapus dari Keystore."
            )
        }
    }

    fun connectAndScanRouter() {
        val snapshot = _deviceRadarState.value
        val config = snapshot.routerConfig
        val savePw = snapshot.saveRouterPassword
        credentialStore.saveRouterProfile(config, savePassword = savePw)

        deviceRadarJob?.cancel()
        deviceRadarJob = viewModelScope.launch {
            _deviceRadarState.update {
                it.copy(
                    scanMode = DeviceScanMode.ROUTER_LOGIN,
                    isDeviceScanning = true,
                    routerConnectionStatus = RouterConnectionStatus.CONNECTING,
                    routerStatusMessage = "Menghubungkan ke ${config.brand.displayName} (${config.routerIp})...",
                    hasSavedEncryptedPassword = savePw && config.password.isNotEmpty()
                )
            }

            val adapter = RouterAdapterRegistry.forBrand(config.brand)
            val result = adapter.connectAndFetchClients(config)

            if (!result.success) {
                _deviceRadarState.update {
                    it.copy(
                        isDeviceScanning = false,
                        routerConnectionStatus = RouterConnectionStatus.ERROR,
                        routerStatusMessage = result.message,
                        statusMessage = result.message
                    )
                }
                return@launch
            }

            applyRouterClientsToMap(result.clients, config.routerIp)
            val now = System.currentTimeMillis()
            _deviceRadarState.update {
                it.copy(
                    isDeviceScanning = false,
                    lastScanMillis = now,
                    routerConnectionStatus = RouterConnectionStatus.CONNECTED,
                    routerStatusMessage = result.message,
                    routerModelDetected = result.routerModelDetected ?: config.modelName,
                    statusMessage = result.message
                )
            }
        }
    }

    fun refreshRouterClients() {
        val snapshot = _deviceRadarState.value
        val config = snapshot.routerConfig
        deviceRadarJob?.cancel()
        deviceRadarJob = viewModelScope.launch {
            _deviceRadarState.update {
                it.copy(
                    isDeviceScanning = true,
                    routerStatusMessage = "Menyegarkan daftar klien dari ${config.brand.displayName}..."
                )
            }
            val adapter = RouterAdapterRegistry.forBrand(config.brand)
            val result = adapter.fetchClients(config)
            if (result.success) {
                applyRouterClientsToMap(result.clients, config.routerIp)
                _deviceRadarState.update {
                    it.copy(
                        isDeviceScanning = false,
                        lastScanMillis = System.currentTimeMillis(),
                        routerConnectionStatus = RouterConnectionStatus.CONNECTED,
                        routerStatusMessage = result.message,
                        statusMessage = result.message
                    )
                }
            } else {
                _deviceRadarState.update {
                    it.copy(
                        isDeviceScanning = false,
                        routerConnectionStatus = RouterConnectionStatus.ERROR,
                        routerStatusMessage = result.message,
                        statusMessage = result.message
                    )
                }
            }
        }
    }

    fun disconnectRouter() {
        val config = _deviceRadarState.value.routerConfig
        viewModelScope.launch {
            RouterAdapterRegistry.forBrand(config.brand).disconnect(config)
            _deviceRadarState.update {
                it.copy(
                    routerConnectionStatus = RouterConnectionStatus.DISCONNECTED,
                    routerStatusMessage = "Koneksi administrasi router diputuskan.",
                    statusMessage = "Mode B terputus dari router."
                )
            }
        }
    }

    private fun applyRouterClientsToMap(clients: List<RouterClientInfo>, routerIp: String) {
        val existingKeysSnapshot = synchronized(networkDeviceMap) { networkDeviceMap.keys.toSet() }
        val seenKeys = HashSet<String>()

        // Pastikan titik Gateway Router hadir di peta
        if (routerIp.isNotBlank() && routerIp != "-") {
            seenKeys.add(routerIp)
            upsertNetworkDevice(
                key = routerIp,
                ip = routerIp,
                mac = null,
                hostname = "Router ${_deviceRadarState.value.routerConfig.brand.displayName}",
                category = DeviceCategory.ROUTER_GATEWAY,
                medium = "Router Utama",
                bandLabel = null,
                rssiDbm = null,
                status = DeviceReachabilityStatus.RESPONSIVE,
                isLocalHost = false,
                rttMs = null,
                sourceLabel = "Mode B Gateway",
                markNewIfAbsentIn = null
            )
        }

        clients.forEach { client ->
            val key = client.macAddress?.uppercase() ?: client.ipAddress
            seenKeys.add(key)
            val isWireless = client.rssiDbm != null ||
                client.bandLabel != null ||
                client.connectionMedium?.contains("Wi-Fi", true) == true
            val isWired = client.connectionMedium?.contains("LAN", true) == true ||
                client.connectionMedium?.contains("ether", true) == true
            val category = when {
                isWireless -> DeviceCategory.WIFI_CLIENT
                isWired -> DeviceCategory.WIRED_LAN
                else -> DeviceCategory.OTHER_NETWORK
            }
            val status = if (client.isOnline) {
                DeviceReachabilityStatus.RESPONSIVE
            } else {
                DeviceReachabilityStatus.OFFLINE
            }

            upsertNetworkDevice(
                key = key,
                ip = client.ipAddress,
                mac = client.macAddress,
                hostname = client.hostname,
                category = category,
                medium = client.connectionMedium ?: category.label,
                bandLabel = client.bandLabel,
                rssiDbm = client.rssiDbm,
                status = status,
                isLocalHost = false,
                rttMs = null,
                sourceLabel = client.sourceDetail,
                markNewIfAbsentIn = if (hasCompletedInitialDeviceScan) existingKeysSnapshot else null
            )
        }

        hasCompletedInitialDeviceScan = true
        publishNetworkDeviceList()
    }

    private fun upsertNetworkDevice(
        key: String,
        ip: String,
        mac: String?,
        hostname: String?,
        category: DeviceCategory,
        medium: String,
        bandLabel: String?,
        rssiDbm: Int?,
        status: DeviceReachabilityStatus,
        isLocalHost: Boolean,
        rttMs: Long?,
        sourceLabel: String,
        markNewIfAbsentIn: Set<String>?
    ) {
        val now = System.currentTimeMillis()
        val calOffset = _deviceRadarState.value.proximityCalibrationDbm
        val normalizedMac = mac?.uppercase()
        val vendorInfo = normalizedMac?.let { OuiLookup.lookup(it) }
        val vendorName = vendorInfo?.vendorName ?: when (category) {
            DeviceCategory.ROUTER_GATEWAY -> "Gateway Router"
            else -> "Host Jaringan"
        }

        synchronized(networkDeviceMap) {
            val prev = networkDeviceMap[key]
            val finalMac = normalizedMac ?: prev?.macAddress
            val finalIp = if (ip.isNotBlank() && ip != "-") ip else (prev?.ipAddress ?: "-")
            val finalHostname = hostname?.takeIf { it.isNotBlank() } ?: prev?.hostname
            val finalDisplayName = finalHostname
                ?: vendorName.takeIf { it != "Host Jaringan" && !it.contains("Tidak Dikenal", true) }
                ?: finalIp
            val finalRssi = rssiDbm ?: prev?.rssiDbm
            val finalBand = bandLabel ?: prev?.bandLabel
            val finalCategory = if (prev != null && prev.category == DeviceCategory.ROUTER_GATEWAY) {
                DeviceCategory.ROUTER_GATEWAY
            } else {
                category
            }

            val isNew = if (prev == null) {
                markNewIfAbsentIn != null && !markNewIfAbsentIn.contains(key)
            } else {
                prev.isNewDevice
            }

            val logicalAngle = computeLogicalSectorAngle(key, finalCategory)
            val proxAngle = ((key.hashCode() and 0x7FFFFFFF) % 360).toFloat()

            networkDeviceMap[key] = TrackedNetworkDevice(
                id = key,
                displayName = finalDisplayName,
                ipAddress = finalIp,
                macAddress = finalMac,
                hostname = finalHostname,
                vendor = if (finalMac != null) OuiLookup.lookup(finalMac).vendorName else vendorName,
                category = finalCategory,
                connectionMedium = medium,
                bandLabel = finalBand,
                rssiDbm = finalRssi,
                proximityLevel = classifySignalProximity(finalRssi, calOffset),
                status = status,
                isNewDevice = isNew,
                isLocalHost = isLocalHost || (prev?.isLocalHost == true),
                rttMs = rttMs ?: prev?.rttMs,
                sourceLabel = sourceLabel,
                logicalAngleDeg = prev?.logicalAngleDeg ?: logicalAngle,
                proximityAngleDeg = prev?.proximityAngleDeg ?: proxAngle,
                firstSeenMillis = prev?.firstSeenMillis ?: now,
                lastSeenMillis = now
            )
        }
    }

    private fun computeLogicalSectorAngle(key: String, category: DeviceCategory): Float {
        val hashOffset = ((key.hashCode() and 0x7FFFFFFF) % 90).toFloat()
        return when (category) {
            DeviceCategory.ROUTER_GATEWAY -> 0f
            DeviceCategory.WIFI_CLIENT -> (315f + hashOffset) % 360f // Sektor atas-kanan/kiri
            DeviceCategory.WIRED_LAN -> (75f + hashOffset) % 360f   // Sektor kanan-bawah
            DeviceCategory.OTHER_NETWORK -> (195f + hashOffset) % 360f // Sektor kiri-bawah
        }
    }

    private fun classifySignalProximity(rssiDbm: Int?, calibrationOffsetDbm: Int): SignalProximityLevel {
        if (rssiDbm == null) return SignalProximityLevel.TANPA_RSSI
        val adjusted = rssiDbm + calibrationOffsetDbm
        return when {
            adjusted >= -50 -> SignalProximityLevel.SANGAT_KUAT
            adjusted >= -62 -> SignalProximityLevel.KUAT
            adjusted >= -74 -> SignalProximityLevel.SEDANG
            adjusted >= -85 -> SignalProximityLevel.LEMAH
            else -> SignalProximityLevel.SANGAT_LEMAH
        }
    }

    private fun publishNetworkDeviceList() {
        val sorted = synchronized(networkDeviceMap) {
            networkDeviceMap.values.sortedWith(
                compareBy<TrackedNetworkDevice> { it.category.ordinal }
                    .thenByDescending { it.status == DeviceReachabilityStatus.RESPONSIVE }
                    .thenBy { it.ipAddress.substringAfterLast(".").toIntOrNull() ?: 999 }
            )
        }
        _deviceRadarState.update { it.copy(devices = sorted) }
    }

    fun updateNetworkTargetHost(host: String) {
        _networkState.update { it.copy(targetHost = host) }
    }

    fun updatePingCount(count: Int) {
        _networkState.update { it.copy(pingCount = count.coerceIn(1, 50)) }
    }

    fun startPing() {
        val host = _networkState.value.targetHost.trim()
        if (host.isBlank()) return
        val count = _networkState.value.pingCount

        pingJob?.cancel()
        _networkState.update {
            it.copy(
                isPinging = true,
                pingLines = emptyList(),
                pingSent = 0,
                pingReceived = 0,
                pingMinMs = null,
                pingAvgMs = null,
                pingMaxMs = null
            )
        }

        pingJob = viewModelScope.launch {
            val times = mutableListOf<Float>()
            var sent = 0
            NetworkTools.runPing(host, count) { line ->
                if (line.seq > 0) {
                    sent = maxOf(sent, line.seq)
                }
                if (line.isSuccess && line.timeMs != null) {
                    times.add(line.timeMs)
                }
                val minV = times.minOrNull()
                val maxV = times.maxOrNull()
                val avgV = if (times.isNotEmpty()) times.average().toFloat() else null
                _networkState.update { st ->
                    st.copy(
                        pingLines = (st.pingLines + line).takeLast(80),
                        pingSent = maxOf(sent, times.size),
                        pingReceived = times.size,
                        pingMinMs = minV,
                        pingAvgMs = avgV,
                        pingMaxMs = maxV
                    )
                }
            }
            _networkState.update { it.copy(isPinging = false) }
        }
    }

    fun stopPing() {
        pingJob?.cancel()
        pingJob = null
        _networkState.update { it.copy(isPinging = false) }
    }

    fun startTraceroute() {
        val host = _networkState.value.targetHost.trim()
        if (host.isBlank()) return

        tracerouteJob?.cancel()
        _networkState.update {
            it.copy(
                isTracing = true,
                tracerouteHops = emptyList()
            )
        }

        tracerouteJob = viewModelScope.launch {
            NetworkTools.runTraceroute(host, maxHops = 24) { hop ->
                _networkState.update { st ->
                    st.copy(tracerouteHops = st.tracerouteHops + hop)
                }
            }
            _networkState.update { it.copy(isTracing = false) }
        }
    }

    fun stopTraceroute() {
        tracerouteJob?.cancel()
        tracerouteJob = null
        _networkState.update { it.copy(isTracing = false) }
    }

    fun runDnsLookup() {
        val host = _networkState.value.targetHost.trim()
        if (host.isBlank()) return

        _networkState.update { it.copy(isDnsLoading = true) }
        viewModelScope.launch {
            val result = NetworkTools.runDnsLookup(host)
            _networkState.update { it.copy(isDnsLoading = false, dnsResult = result) }
        }
    }

    fun startPortScan() {
        val host = _networkState.value.targetHost.trim()
        if (host.isBlank()) return

        portScanJob?.cancel()
        _networkState.update { it.copy(isPortScanning = true, portResults = emptyList()) }
        portScanJob = viewModelScope.launch {
            NetworkTools.runPortScan(host) { res ->
                _networkState.update { st ->
                    val nextList = (st.portResults + res).sortedWith(
                        compareByDescending<PortScanResult> { it.isOpen }.thenBy { it.port }
                    )
                    st.copy(portResults = nextList)
                }
            }
            _networkState.update { it.copy(isPortScanning = false) }
        }
    }

    fun stopPortScan() {
        portScanJob?.cancel()
        portScanJob = null
        _networkState.update { it.copy(isPortScanning = false) }
    }

    fun startLanScan() {
        viewModelScope.launch {
            val summary = NetworkTools.getNetworkSummary(appContext)
            _networkState.update { it.copy(networkSummary = summary) }
            val prefix = summary.subnetPrefix
            if (prefix.isBlank()) return@launch

            lanScanJob?.cancel()
            _networkState.update {
                it.copy(isLanScanning = true, lanProgress = 0f, lanHosts = emptyList())
            }

            lanScanJob = viewModelScope.launch {
                NetworkTools.runLanScan(
                    subnetPrefix = prefix,
                    onHostFound = { found ->
                        _networkState.update { st ->
                            val updated = (st.lanHosts + found)
                                .distinctBy { it.ipAddress }
                                .sortedBy { it.ipAddress.substringAfterLast(".").toIntOrNull() ?: 999 }
                            st.copy(lanHosts = updated)
                        }
                    },
                    onProgress = { prog ->
                        _networkState.update { it.copy(lanProgress = prog) }
                    }
                )
                _networkState.update { it.copy(isLanScanning = false, lanProgress = 1f) }
            }
        }
    }

    fun stopLanScan() {
        lanScanJob?.cancel()
        lanScanJob = null
        _networkState.update { it.copy(isLanScanning = false) }
    }

    private fun registerRadioStateReceiver() {
        if (isRadioStateReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(
            appContext,
            radioStateReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        isRadioStateReceiverRegistered = true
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
        if (!status.hasBluetoothPermission) {
            _uiState.update { it.copy(bleStatusMessage = "Izin Bluetooth Scan / Connect belum aktif") }
            return
        }
        val adapter = getBluetoothAdapter()
        if (adapter == null) {
            _uiState.update { it.copy(bleStatusMessage = "Perangkat tidak mendukung Bluetooth") }
            return
        }
        if (!adapter.isEnabled) {
            _uiState.update { it.copy(bleStatusMessage = "Bluetooth mati — nyalakan Bluetooth terlebih dahulu") }
            return
        }

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _uiState.update { it.copy(bleStatusMessage = "BLE Scanner belum siap (coba restart Bluetooth)") }
            return
        }
        bleScanner = scanner
        if (isBleScanning) return

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
            .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
            .setReportDelay(0L)
            .build()

        try {
            scanner.startScan(emptyList<ScanFilter>(), settings, bleScanCallback)
            isBleScanning = true
            _uiState.update { it.copy(bleStatusMessage = "Pemindaian BLE aktif (menunggu perangkat...)") }
        } catch (e: SecurityException) {
            isBleScanning = false
            _uiState.update { it.copy(bleStatusMessage = "Izin Bluetooth ditolak sistem: ${e.message ?: "SecurityException"}") }
        } catch (e: Exception) {
            isBleScanning = false
            _uiState.update { it.copy(bleStatusMessage = "Gagal memulai BLE: ${e.localizedMessage ?: "Error"}") }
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
            _uiState.update { it.copy(bleStatusMessage = "Pemindaian BLE dijeda") }
        }
    }

    @SuppressLint("MissingPermission")
    private fun processBleResult(result: ScanResult) {
        val mac = result.device?.address ?: return
        val rssi = result.rssi
        if (rssi < -120 || rssi > 0) return

        val deviceName = try {
            val recordName = result.scanRecord?.deviceName
            val btName = if (_uiState.value.permissionState.hasBluetoothConnectPermission) {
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

        val phyLabel = when (result.primaryPhy) {
            BluetoothDevice.PHY_LE_1M -> "1M PHY"
            BluetoothDevice.PHY_LE_2M -> "2M PHY"
            BluetoothDevice.PHY_LE_CODED -> "Coded PHY"
            else -> "BLE PHY"
        }

        val txHint = if (result.txPower != ScanResult.TX_POWER_NOT_PRESENT) {
            " • Tx ${result.txPower} dBm"
        } else {
            ""
        }

        blePacketCounter++
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                blePacketCount = blePacketCounter,
                lastBleUpdateMillis = now,
                bleStatusMessage = "Pemindaian BLE aktif ($blePacketCounter paket)"
            )
        }

        recordSignalSample(
            id = "BLE_$mac",
            name = deviceName,
            macAddress = mac,
            type = SignalType.BLUETOOTH,
            bandLabel = "BLE 2.4 GHz • Adv Ch 37–39",
            channelNumber = null,
            frequencyMhz = 2402,
            channelWidthLabel = "$phyLabel$txHint",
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
            var tick = 0
            while (isActive && _uiState.value.isScanning) {
                if (tick % 5 == 0) {
                    try {
                        @Suppress("DEPRECATION")
                        manager.startScan()
                    } catch (_: SecurityException) {
                    } catch (_: Exception) {
                    }
                }
                readWifiResults()
                tick++
                delay(2_000L)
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

            val freq = scan.frequency
            val channel = wifiFrequencyToChannel(freq)
            val widthLabel = wifiChannelWidthLabel(scan)
            val bandShort = when (freq) {
                in 2400..2500 -> "2.4 GHz"
                in 4900..5900 -> "5 GHz"
                in 5925..7125 -> "6 GHz"
                else -> "$freq MHz"
            }
            val bandWithChannel = if (channel != null) {
                "$bandShort • Ch $channel"
            } else {
                bandShort
            }

            recordSignalSample(
                id = "WIFI_$bssid",
                name = ssid,
                macAddress = bssid,
                type = SignalType.WIFI,
                bandLabel = bandWithChannel,
                channelNumber = channel,
                frequencyMhz = freq,
                channelWidthLabel = widthLabel,
                rssi = scan.level
            )
        }

        _uiState.update { it.copy(lastWifiUpdateMillis = now) }
    }

    private fun wifiFrequencyToChannel(freqMhz: Int): Int? {
        return when {
            freqMhz == 2484 -> 14
            freqMhz in 2412..2472 -> (freqMhz - 2407) / 5
            freqMhz in 5160..5885 -> (freqMhz - 5000) / 5
            freqMhz == 5935 -> 2
            freqMhz in 5955..7115 -> (freqMhz - 5950) / 5
            else -> null
        }
    }

    private fun wifiChannelWidthLabel(scan: WifiScanResult): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            scan.channelWidth == WifiScanResult.CHANNEL_WIDTH_320MHZ
        ) {
            return "320 MHz"
        }
        return when (scan.channelWidth) {
            WifiScanResult.CHANNEL_WIDTH_20MHZ -> "20 MHz"
            WifiScanResult.CHANNEL_WIDTH_40MHZ -> "40 MHz"
            WifiScanResult.CHANNEL_WIDTH_80MHZ -> "80 MHz"
            WifiScanResult.CHANNEL_WIDTH_160MHZ -> "160 MHz"
            WifiScanResult.CHANNEL_WIDTH_80MHZ_PLUS_MHZ -> "80+80 MHz"
            else -> "20 MHz"
        }
    }

    private fun recordSignalSample(
        id: String,
        name: String,
        macAddress: String,
        type: SignalType,
        bandLabel: String,
        channelNumber: Int?,
        frequencyMhz: Int?,
        channelWidthLabel: String,
        rssi: Int
    ) {
        val now = System.currentTimeMillis()
        val vendorInfo = OuiLookup.lookup(macAddress)
        var isNewDevice = false

        synchronized(deviceMap) {
            val existing = deviceMap[id]
            if (existing == null) {
                isNewDevice = true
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
                    channelNumber = channelNumber,
                    frequencyMhz = frequencyMhz,
                    channelWidthLabel = channelWidthLabel,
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
                    channelNumber = channelNumber,
                    frequencyMhz = frequencyMhz,
                    channelWidthLabel = channelWidthLabel,
                    peakRssi = updatedPeak,
                    lastSeenMillis = now
                )
            }
        }

        val intervalMs = _uiState.value.refreshIntervalMs
        if (isNewDevice || (now - lastPublishAtMillis >= intervalMs)) {
            publishDeviceList()
        }
    }

    private fun startRealtimePublishLoop() {
        realtimePublishJob?.cancel()
        realtimePublishJob = viewModelScope.launch {
            while (isActive) {
                val intervalMs = _uiState.value.refreshIntervalMs
                delay(intervalMs)
                if (_uiState.value.isScanning || deviceMap.isNotEmpty()) {
                    publishDeviceList()
                }
            }
        }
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
        lastPublishAtMillis = System.currentTimeMillis()
        val stateSnapshot = _uiState.value
        val windowSize = stateSnapshot.movingAverageWindow
        val txPower = stateSnapshot.txPowerDbm
        val pathLoss = stateSnapshot.pathLossExponent

        val editsSnapshot = synchronized(savedPointEdits) {
            savedPointEdits.toMap()
        }

        val mappedDevices = synchronized(deviceMap) {
            deviceMap.values.map { record ->
                val edit = editsSnapshot[record.id]
                val recentSamples = record.rssiHistory.takeLast(windowSize)
                val avgRssi = if (recentSamples.isNotEmpty()) {
                    recentSamples.average().toFloat()
                } else {
                    record.peakRssi.toFloat()
                }
                val currentRssi = record.rssiHistory.lastOrNull() ?: record.peakRssi

                val trend = computeTrend(recentSamples)
                val effectiveTxPower = txPower + (edit?.txPowerOffsetDbm ?: 0f)
                val exponent = (effectiveTxPower - avgRssi) / (10.0 * pathLoss)
                val calculatedDistance = 10.0.pow(exponent).toFloat().coerceIn(0.2f, 60.0f)
                val finalDistance = edit?.manualDistanceMeters ?: calculatedDistance
                val zone = when {
                    finalDistance < 2.0f -> DistanceZone.SANGAT_DEKAT
                    finalDistance <= 5.0f -> DistanceZone.DEKAT
                    else -> DistanceZone.JAUH
                }

                TrackedSignalDevice(
                    id = record.id,
                    name = edit?.customName ?: record.name,
                    originalName = record.name,
                    macAddress = record.macAddress,
                    type = record.type,
                    vendor = record.vendor,
                    isRandomizedMac = record.isRandomizedMac,
                    bandLabel = record.bandLabel,
                    channelNumber = record.channelNumber,
                    frequencyMhz = record.frequencyMhz,
                    channelWidthLabel = record.channelWidthLabel,
                    currentRssi = currentRssi,
                    smoothedRssi = avgRssi,
                    peakRssi = record.peakRssi,
                    estimatedDistanceMeters = finalDistance,
                    zone = zone,
                    trend = trend,
                    bearingDegrees = edit?.bearingDegrees ?: record.bearingDegrees,
                    isEditedPoint = edit != null,
                    txPowerOffsetDbm = edit?.txPowerOffsetDbm ?: 0f,
                    manualDistanceMeters = edit?.manualDistanceMeters,
                    sampleCount = recentSamples.size,
                    lastSeenMillis = record.lastSeenMillis
                )
            }
        }.sortedBy { it.estimatedDistanceMeters }

        val wifiChannels = mappedDevices
            .filter { it.type == SignalType.WIFI && it.channelNumber != null && it.frequencyMhz != null }
            .groupBy { it.frequencyMhz!! }
            .map { (freq, list) ->
                val band = when (freq) {
                    in 2400..2500 -> "2.4 GHz"
                    in 4900..5900 -> "5 GHz"
                    in 5925..7125 -> "6 GHz"
                    else -> "$freq MHz"
                }
                val ch = list.first().channelNumber ?: 0
                val width = list.first().channelWidthLabel
                ChannelUsageInfo(
                    band = band,
                    channelNumber = ch,
                    frequencyMhz = freq,
                    widthLabel = width,
                    deviceCount = list.size,
                    strongestRssi = list.maxOf { it.currentRssi },
                    deviceNames = list.map { it.name }.distinct().take(4)
                )
            }
            .sortedWith(compareBy<ChannelUsageInfo> { it.frequencyMhz }.thenByDescending { it.deviceCount })

        _uiState.update {
            it.copy(
                devices = mappedDevices,
                wifiChannelSummaries = wifiChannels,
                lastPublishMillis = lastPublishAtMillis
            )
        }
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
        realtimePublishJob?.cancel()
        cleanupLoopJob?.cancel()
        pingJob?.cancel()
        tracerouteJob?.cancel()
        portScanJob?.cancel()
        lanScanJob?.cancel()
        deviceRadarJob?.cancel()
        sensorManager.unregisterListener(this)
        if (isRadioStateReceiverRegistered) {
            try {
                appContext.unregisterReceiver(radioStateReceiver)
            } catch (_: IllegalArgumentException) {
            } finally {
                isRadioStateReceiverRegistered = false
            }
        }
    }
}
