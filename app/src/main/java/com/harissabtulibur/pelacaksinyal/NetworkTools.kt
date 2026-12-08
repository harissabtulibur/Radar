package com.harissabtulibur.pelacaksinyal

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

data class NetworkInterfaceSummary(
    val transportLabel: String = "Tidak Terhubung",
    val isEthernetConnected: Boolean = false,
    val isWifiConnected: Boolean = false,
    val interfaceName: String = "-",
    val localIpv4: String = "-",
    val localIpv6: String = "-",
    val gatewayIp: String = "-",
    val subnetPrefix: String = "",
    val prefixLength: Int = 24,
    val dnsServers: List<String> = emptyList(),
    val wifiSsid: String = "-",
    val linkSpeedMbps: Int? = null,
    val frequencyMhz: Int? = null
)

data class PingLineResult(
    val seq: Int,
    val ttl: Int?,
    val timeMs: Float?,
    val rawLine: String,
    val isSuccess: Boolean
)

data class TracerouteHop(
    val hopNumber: Int,
    val ipAddress: String?,
    val hostname: String?,
    val rttMs: Float?,
    val isTimedOut: Boolean,
    val isDestination: Boolean,
    val rawMessage: String
)

data class DnsLookupResult(
    val query: String,
    val canonicalHost: String?,
    val ipv4List: List<String>,
    val ipv6List: List<String>,
    val latencyMs: Long,
    val error: String? = null
)

data class PortScanResult(
    val port: Int,
    val serviceName: String,
    val isOpen: Boolean,
    val latencyMs: Long
)

data class LanHostResult(
    val ipAddress: String,
    val hostname: String?,
    val macAddress: String?,
    val vendor: String,
    val rttMs: Long
)

object NetworkTools {

    private val hostSanitizeRegex = Regex("[^a-zA-Z0-9.:\\-_]")
    private val pingTimeRegex = Regex("time=([0-9.]+)\\s*ms", RegexOption.IGNORE_CASE)
    private val pingTtlRegex = Regex("ttl=([0-9]+)", RegexOption.IGNORE_CASE)
    private val pingSeqRegex = Regex("icmp_seq=([0-9]+)", RegexOption.IGNORE_CASE)
    private val fromIpRegex = Regex("From\\s+([0-9a-fA-F.:]+)", RegexOption.IGNORE_CASE)
    private val bytesFromIpRegex = Regex("from\\s+([0-9a-fA-F.:]+)", RegexOption.IGNORE_CASE)
    private val macRegex = Regex("([0-9a-fA-F]{2}:){5}[0-9a-fA-F]{2}")

    val commonPorts: List<Pair<Int, String>> = listOf(
        21 to "FTP",
        22 to "SSH",
        23 to "Telnet",
        53 to "DNS",
        80 to "HTTP",
        443 to "HTTPS",
        445 to "SMB",
        554 to "RTSP (CCTV)",
        1883 to "MQTT (IoT)",
        3306 to "MySQL",
        3389 to "RDP",
        5000 to "UPnP / API",
        8000 to "HTTP Alt",
        8080 to "HTTP Proxy",
        8443 to "HTTPS Alt",
        9100 to "Printer"
    )

    fun sanitizeHost(raw: String): String {
        return raw.trim().replace(hostSanitizeRegex, "")
    }

    @SuppressLint("MissingPermission")
    suspend fun getNetworkSummary(context: Context): NetworkInterfaceSummary = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNet = cm?.activeNetwork
        val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
        val linkProps: LinkProperties? = activeNet?.let { cm.getLinkProperties(it) }

        val isEth = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val transportLabel = when {
            caps == null -> "Tidak Terhubung"
            isEth -> "Ethernet / LAN (USB-C)"
            isWifi -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Data Seluler"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Jaringan Aktif"
        }

        val linkAddresses = linkProps?.linkAddresses.orEmpty()
        val ipv4Link = linkAddresses.firstOrNull { it.address is Inet4Address && !it.address.isLoopbackAddress }
        var ipv4 = ipv4Link?.address?.hostAddress
        val prefixLen = ipv4Link?.prefixLength ?: 24

        val ipv6 = linkAddresses
            .map { it.address }
            .firstOrNull { it is Inet6Address && !it.isLoopbackAddress }
            ?.hostAddress
            ?.substringBefore("%")

        if (ipv4 == null) {
            ipv4 = findLocalInterfaceIpv4()
        }

        val gateway = linkProps?.routes
            ?.firstOrNull { route ->
                route.isDefaultRoute && route.gateway != null && route.gateway is Inet4Address
            }?.gateway?.hostAddress
            ?: linkProps?.routes?.firstOrNull { it.gateway is Inet4Address }?.gateway?.hostAddress
            ?: "-"

        val prefix = ipv4?.let { ip ->
            val parts = ip.split(".")
            if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}" else ""
        } ?: ""

        val dnsList = linkProps?.dnsServers
            ?.mapNotNull { it.hostAddress }
            ?.distinct()
            ?: emptyList()

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        var ssid = "-"
        var linkSpeed: Int? = null
        var freqMhz: Int? = null

        if (isWifi && wifiManager != null) {
            try {
                @Suppress("DEPRECATION")
                val info = wifiManager.connectionInfo
                if (info != null) {
                    val rawSsid = info.ssid?.removeSurrounding("\"")
                    if (!rawSsid.isNullOrBlank() && rawSsid != "<unknown ssid>") {
                        ssid = rawSsid
                    }
                    if (info.linkSpeed > 0) linkSpeed = info.linkSpeed
                    if (info.frequency > 0) freqMhz = info.frequency
                }
            } catch (_: Exception) {
            }
        }

        NetworkInterfaceSummary(
            transportLabel = transportLabel,
            isEthernetConnected = isEth,
            isWifiConnected = isWifi,
            interfaceName = linkProps?.interfaceName ?: "-",
            localIpv4 = ipv4 ?: "-",
            localIpv6 = ipv6 ?: "-",
            gatewayIp = gateway,
            subnetPrefix = prefix,
            prefixLength = prefixLen,
            dnsServers = dnsList,
            wifiSsid = ssid,
            linkSpeedMbps = linkSpeed,
            frequencyMhz = freqMhz
        )
    }

    private fun findLocalInterfaceIpv4(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun runPing(
        hostInput: String,
        count: Int,
        onLogLine: (PingLineResult) -> Unit
    ) = withContext(Dispatchers.IO) {
        val host = sanitizeHost(hostInput)
        if (host.isBlank()) return@withContext

        var seqCounter = 0
        var processSucceeded = false

        try {
            val process = ProcessBuilder(
                "/system/bin/ping",
                "-c",
                count.coerceIn(1, 50).toString(),
                "-W",
                "2",
                host
            )
                .redirectErrorStream(true)
                .start()

            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                while (currentCoroutineContext().isActive) {
                    val line = reader.readLine() ?: break
                    val trimmed = line.trim()
                    if (trimmed.isEmpty()) continue

                    val timeMatch = pingTimeRegex.find(trimmed)
                    if (timeMatch != null) {
                        seqCounter++
                        val timeMs = timeMatch.groupValues[1].toFloatOrNull()
                        val ttl = pingTtlRegex.find(trimmed)?.groupValues?.get(1)?.toIntOrNull()
                        val seq = pingSeqRegex.find(trimmed)?.groupValues?.get(1)?.toIntOrNull() ?: seqCounter
                        processSucceeded = true
                        onLogLine(
                            PingLineResult(
                                seq = seq,
                                ttl = ttl,
                                timeMs = timeMs,
                                rawLine = trimmed,
                                isSuccess = true
                            )
                        )
                    } else if (
                        trimmed.contains("Unreachable", ignoreCase = true) ||
                        trimmed.contains("timeout", ignoreCase = true) ||
                        trimmed.contains("unknown host", ignoreCase = true) ||
                        trimmed.contains("packets transmitted", ignoreCase = true) ||
                        trimmed.contains("PING ", ignoreCase = false) ||
                        trimmed.contains("rtt ", ignoreCase = true)
                    ) {
                        onLogLine(
                            PingLineResult(
                                seq = seqCounter,
                                ttl = null,
                                timeMs = null,
                                rawLine = trimmed,
                                isSuccess = false
                            )
                        )
                    }
                }
            }
            process.waitFor()
        } catch (_: Exception) {
        }

        // Fallback TCP ping jika /system/bin/ping diblokir oleh kebijakan perangkat/ROM
        if (!processSucceeded && currentCoroutineContext().isActive) {
            onLogLine(
                PingLineResult(
                    seq = 0,
                    ttl = null,
                    timeMs = null,
                    rawLine = "Beralih ke probe TCP (port 80/443)...",
                    isSuccess = false
                )
            )
            for (i in 1..count.coerceIn(1, 20)) {
                if (!currentCoroutineContext().isActive) break
                val startNs = System.nanoTime()
                val reachable = tryTcpConnect(host, 443, 1500) || tryTcpConnect(host, 80, 1500)
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000f
                onLogLine(
                    PingLineResult(
                        seq = i,
                        ttl = null,
                        timeMs = if (reachable) elapsedMs else null,
                        rawLine = if (reachable) {
                            String.format("TCP reply from %s: seq=%d time=%.1f ms", host, i, elapsedMs)
                        } else {
                            "Request timeout for seq=$i"
                        },
                        isSuccess = reachable
                    )
                )
                kotlinx.coroutines.delay(450L)
            }
        }
    }

    suspend fun runTraceroute(
        hostInput: String,
        maxHops: Int = 24,
        onHop: (TracerouteHop) -> Unit
    ) = withContext(Dispatchers.IO) {
        val host = sanitizeHost(hostInput)
        if (host.isBlank()) return@withContext

        val destinationIp = try {
            InetAddress.getByName(host).hostAddress ?: host
        } catch (e: Exception) {
            onHop(
                TracerouteHop(
                    hopNumber = 1,
                    ipAddress = null,
                    hostname = null,
                    rttMs = null,
                    isTimedOut = true,
                    isDestination = false,
                    rawMessage = "Gagal resolve host '$host': ${e.localizedMessage ?: "Unknown host"}"
                )
            )
            return@withContext
        }

        for (ttl in 1..maxHops.coerceIn(1, 30)) {
            if (!currentCoroutineContext().isActive) break

            val startNs = System.nanoTime()
            var hopIp: String? = null
            var rttMs: Float? = null
            var isDest = false
            var rawOut = ""

            try {
                val process = ProcessBuilder(
                    "/system/bin/ping",
                    "-n",
                    "-t",
                    ttl.toString(),
                    "-c",
                    "1",
                    "-W",
                    "2",
                    destinationIp
                )
                    .redirectErrorStream(true)
                    .start()

                val outputLines = BufferedReader(InputStreamReader(process.inputStream)).readLines()
                process.waitFor()
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000f
                rawOut = outputLines.joinToString(" | ")

                for (line in outputLines) {
                    val timeMatch = pingTimeRegex.find(line)
                    if (timeMatch != null) {
                        rttMs = timeMatch.groupValues[1].toFloatOrNull() ?: elapsedMs
                        val destMatch = bytesFromIpRegex.find(line)
                        hopIp = destMatch?.groupValues?.get(1)?.trimEnd(':') ?: destinationIp
                        isDest = true
                        break
                    }
                    if (line.contains("Time to live exceeded", ignoreCase = true) ||
                        line.contains("From ", ignoreCase = true)
                    ) {
                        val fromMatch = fromIpRegex.find(line)
                        if (fromMatch != null) {
                            hopIp = fromMatch.groupValues[1].trimEnd(':')
                            rttMs = elapsedMs
                            break
                        }
                    }
                }
            } catch (e: Exception) {
                rawOut = e.localizedMessage ?: "Error"
            }

            val resolvedHostname = hopIp?.let { ip ->
                try {
                    val name = InetAddress.getByName(ip).canonicalHostName
                    if (name != ip) name else null
                } catch (_: Exception) {
                    null
                }
            }

            onHop(
                TracerouteHop(
                    hopNumber = ttl,
                    ipAddress = hopIp,
                    hostname = resolvedHostname,
                    rttMs = rttMs,
                    isTimedOut = hopIp == null,
                    isDestination = isDest || hopIp == destinationIp,
                    rawMessage = if (hopIp != null) rawOut else "* * * (Timeout)"
                )
            )

            if (isDest || hopIp == destinationIp) {
                break
            }
        }
    }

    suspend fun runDnsLookup(hostInput: String): DnsLookupResult = withContext(Dispatchers.IO) {
        val host = sanitizeHost(hostInput)
        if (host.isBlank()) {
            return@withContext DnsLookupResult(
                query = hostInput,
                canonicalHost = null,
                ipv4List = emptyList(),
                ipv6List = emptyList(),
                latencyMs = 0L,
                error = "Host kosong"
            )
        }

        val startNs = System.nanoTime()
        try {
            val addresses = InetAddress.getAllByName(host)
            val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
            val canonical = addresses.firstOrNull()?.canonicalHostName
            val v4 = addresses.filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress }.distinct()
            val v6 = addresses.filterIsInstance<Inet6Address>()
                .mapNotNull { it.hostAddress?.substringBefore("%") }
                .distinct()

            DnsLookupResult(
                query = host,
                canonicalHost = canonical,
                ipv4List = v4,
                ipv6List = v6,
                latencyMs = latencyMs
            )
        } catch (e: Exception) {
            val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
            DnsLookupResult(
                query = host,
                canonicalHost = null,
                ipv4List = emptyList(),
                ipv6List = emptyList(),
                latencyMs = latencyMs,
                error = e.localizedMessage ?: "DNS lookup gagal"
            )
        }
    }

    suspend fun runPortScan(
        hostInput: String,
        ports: List<Pair<Int, String>> = commonPorts,
        onResult: (PortScanResult) -> Unit
    ) = withContext(Dispatchers.IO) {
        val host = sanitizeHost(hostInput)
        if (host.isBlank()) return@withContext

        val semaphore = Semaphore(8)
        coroutineScope {
            ports.map { (port, service) ->
                async {
                    semaphore.withPermit {
                        if (!isActive) return@withPermit
                        val startNs = System.nanoTime()
                        val open = tryTcpConnect(host, port, 450)
                        val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                        onResult(
                            PortScanResult(
                                port = port,
                                serviceName = service,
                                isOpen = open,
                                latencyMs = latencyMs
                            )
                        )
                    }
                }
            }.awaitAll()
        }
    }

    suspend fun runLanScan(
        subnetPrefix: String,
        onHostFound: (LanHostResult) -> Unit,
        onProgress: (Float) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (subnetPrefix.isBlank()) return@withContext

        val semaphore = Semaphore(24)
        var completed = 0
        val total = 254

        coroutineScope {
            (1..254).map { octet ->
                async {
                    semaphore.withPermit {
                        if (!isActive) return@withPermit
                        val ip = "$subnetPrefix.$octet"
                        val (reachable, rtt) = probeHostReachability(ip)

                        if (reachable) {
                            val neighborMap = readNeighborTable()
                            val mac = neighborMap[ip]
                            val vendor = if (mac != null) {
                                OuiLookup.lookup(mac).vendorName
                            } else {
                                "Host Lokal"
                            }
                            val hostName = resolveHostnameSafe(ip)
                            onHostFound(
                                LanHostResult(
                                    ipAddress = ip,
                                    hostname = hostName,
                                    macAddress = mac,
                                    vendor = vendor,
                                    rttMs = rtt
                                )
                            )
                        }

                        synchronized(semaphore) {
                            completed++
                            onProgress(completed.toFloat() / total.toFloat())
                        }
                    }
                }
            }.awaitAll()
        }
    }

    fun probeHostReachability(ip: String): Pair<Boolean, Long> {
        val startNs = System.nanoTime()
        val reachable = try {
            val addr = InetAddress.getByName(ip)
            addr.isReachable(350) ||
                tryTcpConnect(ip, 80, 220) ||
                tryTcpConnect(ip, 443, 220) ||
                tryTcpConnect(ip, 22, 220) ||
                tryTcpConnect(ip, 445, 180) ||
                tryTcpConnect(ip, 53, 180) ||
                tryTcpConnect(ip, 8080, 180) ||
                tryPingCommandOnce(ip)
        } catch (_: Exception) {
            false
        }
        val rtt = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return reachable to rtt
    }

    fun resolveHostnameSafe(ip: String): String? {
        return try {
            val name = InetAddress.getByName(ip).canonicalHostName
            if (name != ip && name.isNotBlank()) name else null
        } catch (_: Exception) {
            null
        }
    }

    private fun tryPingCommandOnce(ip: String): Boolean {
        return try {
            val process = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "1", ip)
                .redirectErrorStream(true)
                .start()
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (_: Exception) {
            false
        }
    }

    private fun tryTcpConnect(host: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun readNeighborTable(): Map<String, String> {
        val map = HashMap<String, String>()
        // 1. /proc/net/arp (sering tersedia pada Android lama / beberapa vendor)
        try {
            val arpFile = File("/proc/net/arp")
            if (arpFile.exists() && arpFile.canRead()) {
                arpFile.readLines().drop(1).forEach { line ->
                    val parts = line.trim().split(Regex("\\s+"))
                    if (parts.size >= 4) {
                        val ip = parts[0]
                        val mac = parts[3].uppercase()
                        if (mac != "00:00:00:00:00:00" && macRegex.matches(mac)) {
                            map[ip] = mac
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 2. Fallback `ip neigh` (aman tanpa root pada sejumlah perangkat Android)
        try {
            val process = ProcessBuilder("ip", "neigh", "show")
                .redirectErrorStream(true)
                .start()
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val trimmed = line?.trim() ?: continue
                    val parts = trimmed.split(Regex("\\s+"))
                    if (parts.isEmpty()) continue
                    val ip = parts[0]
                    if (!ip.contains(".")) continue
                    val macMatch = macRegex.find(trimmed)
                    if (macMatch != null) {
                        val mac = macMatch.value.uppercase()
                        if (mac != "00:00:00:00:00:00" && !map.containsKey(ip)) {
                            map[ip] = mac
                        }
                    }
                }
            }
            process.waitFor()
        } catch (_: Exception) {
        }
        return map
    }
}
