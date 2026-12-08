package com.harissabtulibur.pelacaksinyal

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

enum class RouterBrand(
    val displayName: String,
    val suggestedModels: List<String>
) {
    ZTE("ZTE", listOf("ZTE F609", "ZTE F670L", "ZTE F660", "ZXHN H108N")),
    HUAWEI("Huawei", listOf("HG8245H", "HG8245H5", "EG8145V5", "HG8145V5")),
    FIBERHOME("Fiberhome", listOf("HG6145F", "AN5506-04", "HG6243C")),
    TPLINK("TP-Link", listOf("Archer C6 / AX", "TL-WR840N", "Router TP-Link Web")),
    MIKROTIK("MikroTik", listOf("RouterOS v7 REST API", "hAP / RB Series")),
    OTHER_ISP("Router ISP Lainnya", listOf("OpenWrt / LuCI", "Generic Router Web/JSON"))
}

enum class RouterConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class RouterConfig(
    val routerIp: String = "192.168.1.1",
    val username: String = "",
    val password: String = "",
    val brand: RouterBrand = RouterBrand.ZTE,
    val modelName: String = "ZTE F609",
    val useHttps: Boolean = false,
    val port: Int = 80
)

data class RouterClientInfo(
    val ipAddress: String,
    val macAddress: String? = null,
    val hostname: String? = null,
    val isOnline: Boolean = true,
    val rssiDbm: Int? = null,
    val bandLabel: String? = null,
    val connectionMedium: String? = null,
    val interfaceLabel: String? = null,
    val sourceDetail: String = "Router API"
)

data class RouterSessionResult(
    val success: Boolean,
    val message: String,
    val clients: List<RouterClientInfo> = emptyList(),
    val routerModelDetected: String? = null
)

interface RouterAdapter {
    val brand: RouterBrand
    suspend fun connectAndFetchClients(config: RouterConfig): RouterSessionResult
    suspend fun fetchClients(config: RouterConfig): RouterSessionResult
    suspend fun disconnect(config: RouterConfig)
}

object RouterAdapterRegistry {
    private val adapters: Map<RouterBrand, RouterAdapter> = mapOf(
        RouterBrand.ZTE to ZteRouterAdapter(),
        RouterBrand.HUAWEI to HuaweiRouterAdapter(),
        RouterBrand.FIBERHOME to FiberhomeRouterAdapter(),
        RouterBrand.TPLINK to TpLinkRouterAdapter(),
        RouterBrand.MIKROTIK to MikroTikRouterAdapter(),
        RouterBrand.OTHER_ISP to GenericIspRouterAdapter()
    )

    fun forBrand(brand: RouterBrand): RouterAdapter {
        return adapters[brand] ?: GenericIspRouterAdapter()
    }
}

private data class HttpResponsePayload(
    val code: Int,
    val body: String,
    val headers: Map<String, List<String>>
)

/**
 * Klien HTTP/HTTPS ringan khusus koneksi jaringan lokal administrator router.
 * Tidak menyimpan cookie secara global dan hanya mengizinkan sertifikat lokal self-signed
 * untuk alamat IP privat/LAN ketika HTTPS diaktifkan oleh pengguna.
 */
private class LocalRouterHttpClient {

    private val cookieJar = ConcurrentHashMap<String, String>()

    fun buildBaseUrl(config: RouterConfig): String? {
        val cleanHost = config.routerIp.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .trim()
        if (cleanHost.isBlank() || !HOST_REGEX.matches(cleanHost)) return null
        val scheme = if (config.useHttps) "https" else "http"
        val port = config.port.coerceIn(1, 65535)
        val portSuffix = if ((config.useHttps && port == 443) || (!config.useHttps && port == 80)) {
            ""
        } else {
            ":$port"
        }
        return "$scheme://$cleanHost$portSuffix"
    }

    fun clearCookies() {
        cookieJar.clear()
    }

    fun get(
        urlString: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 5500
    ): HttpResponsePayload {
        return execute("GET", urlString, null, headers, timeoutMs)
    }

    fun postForm(
        urlString: String,
        params: Map<String, String>,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 5500
    ): HttpResponsePayload {
        val formBody = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val mergedHeaders = HashMap(headers)
        mergedHeaders.putIfAbsent("Content-Type", "application/x-www-form-urlencoded")
        return execute("POST", urlString, formBody, mergedHeaders, timeoutMs)
    }

    fun postJson(
        urlString: String,
        jsonBody: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 5500
    ): HttpResponsePayload {
        val mergedHeaders = HashMap(headers)
        mergedHeaders.putIfAbsent("Content-Type", "application/json")
        return execute("POST", urlString, jsonBody, mergedHeaders, timeoutMs)
    }

    private fun execute(
        method: String,
        urlString: String,
        body: String?,
        headers: Map<String, String>,
        timeoutMs: Int
    ): HttpResponsePayload {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = false
            useCaches = false

            if (this is HttpsURLConnection && isPrivateOrLocalHost(url.host)) {
                configureLocalHttps(this)
            }

            if (cookieJar.isNotEmpty()) {
                val cookieHeader = cookieJar.entries.joinToString("; ") { "${it.key}=${it.value}" }
                setRequestProperty("Cookie", cookieHeader)
            }
            setRequestProperty("Accept", "application/json, text/plain, text/html, */*")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }

            if (body != null && (method == "POST" || method == "PUT")) {
                doOutput = true
                OutputStreamWriter(outputStream, StandardCharsets.UTF_8).use { writer ->
                    writer.write(body)
                    writer.flush()
                }
            }
        }

        return try {
            val code = conn.responseCode
            val stream = if (code in 200..399) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val responseText = stream?.let {
                BufferedReader(InputStreamReader(it, StandardCharsets.UTF_8)).use { r -> r.readText() }
            } ?: ""

            val setCookies = conn.headerFields["Set-Cookie"] ?: conn.headerFields["set-cookie"]
            setCookies?.forEach { rawCookie ->
                val pair = rawCookie.substringBefore(";").trim()
                val eqIdx = pair.indexOf('=')
                if (eqIdx > 0) {
                    val cName = pair.substring(0, eqIdx).trim()
                    val cVal = pair.substring(eqIdx + 1).trim()
                    if (cName.isNotEmpty()) {
                        cookieJar[cName] = cVal
                    }
                }
            }

            HttpResponsePayload(
                code = code,
                body = responseText,
                headers = conn.headerFields ?: emptyMap()
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun isPrivateOrLocalHost(host: String): Boolean {
        return try {
            val addr = InetAddress.getByName(host)
            addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isLoopbackAddress
        } catch (_: Exception) {
            false
        }
    }

    private fun configureLocalHttps(conn: HttpsURLConnection) {
        try {
            val localTrustManager = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, arrayOf<TrustManager>(localTrustManager), SecureRandom())
            conn.sslSocketFactory = sslContext.socketFactory
            conn.hostnameVerifier = HostnameVerifier { hostname, _ -> isPrivateOrLocalHost(hostname) }
        } catch (_: Exception) {
        }
    }

    companion object {
        private val HOST_REGEX = Regex("^[a-zA-Z0-9._\\-]+$")
    }
}

private object RouterParsingHelpers {
    val ipRegex = Regex("\\b((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\b")
    val macRegex = Regex("\\b([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}\\b")

    fun normalizeMac(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val match = macRegex.find(raw.trim()) ?: return null
        return match.value.replace("-", ":").uppercase()
    }

    fun decodeHuaweiHexString(raw: String): String {
        return raw.replace(Regex("\\\\x([0-9A-Fa-f]{2})")) { m ->
            val charCode = m.groupValues[1].toIntOrNull(16) ?: return@replace m.value
            charCode.toChar().toString()
        }
    }

    fun mergeClients(lists: List<RouterClientInfo>): List<RouterClientInfo> {
        val byKey = LinkedHashMap<String, RouterClientInfo>()
        lists.forEach { item ->
            val key = item.macAddress?.uppercase() ?: item.ipAddress
            val prev = byKey[key]
            if (prev == null) {
                byKey[key] = item
            } else {
                byKey[key] = prev.copy(
                    ipAddress = if (prev.ipAddress.isNotBlank() && prev.ipAddress != "-") prev.ipAddress else item.ipAddress,
                    macAddress = prev.macAddress ?: item.macAddress,
                    hostname = prev.hostname ?: item.hostname,
                    isOnline = prev.isOnline || item.isOnline,
                    rssiDbm = item.rssiDbm ?: prev.rssiDbm,
                    bandLabel = item.bandLabel ?: prev.bandLabel,
                    connectionMedium = if (item.rssiDbm != null || item.connectionMedium?.contains("Wi-Fi", true) == true) {
                        item.connectionMedium
                    } else {
                        prev.connectionMedium ?: item.connectionMedium
                    },
                    interfaceLabel = item.interfaceLabel ?: prev.interfaceLabel,
                    sourceDetail = "${prev.sourceDetail} + ${item.sourceDetail}"
                )
            }
        }
        return byKey.values.toList()
    }

    fun extractClientsFromGenericHtmlOrJson(body: String, sourceLabel: String): List<RouterClientInfo> {
        val found = mutableListOf<RouterClientInfo>()
        val trimmed = body.trim()
        if (trimmed.startsWith("[")) {
            try {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    extractClientFromJsonObject(obj, sourceLabel)?.let { found.add(it) }
                }
                if (found.isNotEmpty()) return found
            } catch (_: Exception) {
            }
        } else if (trimmed.startsWith("{")) {
            try {
                val root = JSONObject(trimmed)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val arr = root.optJSONArray(k)
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            extractClientFromJsonObject(obj, sourceLabel)?.let { found.add(it) }
                        }
                    }
                }
                if (found.isNotEmpty()) return found
            } catch (_: Exception) {
            }
        }

        // Fallback parsing baris HTML/JS yang mengandung pasangan IP + MAC dalam satu baris/blok
        val lines = body.lines()
        for (line in lines) {
            val ip = ipRegex.find(line)?.value ?: continue
            val mac = normalizeMac(line)
            if (mac != null) {
                val isWlan = line.contains("wlan", true) || line.contains("wifi", true) || line.contains("5g", true) || line.contains("2.4", true)
                val band = when {
                    line.contains("5G", true) || line.contains("5 GHz", true) -> "5 GHz"
                    line.contains("2.4", true) -> "2.4 GHz"
                    else -> null
                }
                val rssi = Regex("(-[3-9][0-9]|-10[0-9])\\s*(dBm)?", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()
                found.add(
                    RouterClientInfo(
                        ipAddress = ip,
                        macAddress = mac,
                        hostname = null,
                        isOnline = !line.contains("offline", true) && !line.contains("inactive", true),
                        rssiDbm = rssi,
                        bandLabel = band,
                        connectionMedium = if (isWlan || rssi != null) "Wi-Fi" else "LAN / DHCP",
                        sourceDetail = sourceLabel
                    )
                )
            }
        }
        return found
    }

    private fun extractClientFromJsonObject(obj: JSONObject, sourceLabel: String): RouterClientInfo? {
        val ip = listOf("ip", "ipAddress", "ip_address", "address", "IPAddress", "HostIP", "clientIp")
            .firstNotNullOfOrNull { k -> obj.optString(k).takeIf { ipRegex.matches(it) } }
        val mac = listOf("mac", "macAddress", "mac_address", "MACAddress", "hwaddr", "physAddress")
            .firstNotNullOfOrNull { k -> normalizeMac(obj.optString(k)) }
        if (ip == null && mac == null) return null

        val hostname = listOf("hostname", "hostName", "HostName", "name", "deviceName", "comment")
            .firstNotNullOfOrNull { k -> obj.optString(k).takeIf { it.isNotBlank() && it != "*" && it != "null" } }
        val rssi = listOf("rssi", "RSSI", "signal", "signalStrength", "signal-strength")
            .firstNotNullOfOrNull { k ->
                val raw = obj.optString(k)
                Regex("-?\\d+").find(raw)?.value?.toIntOrNull()?.takeIf { it in -115..-10 }
            }
        val bandRaw = listOf("band", "freq", "frequency", "radio", "interface").firstNotNullOfOrNull { k ->
            obj.optString(k).takeIf { it.isNotBlank() && it != "null" }
        }
        val band = when {
            bandRaw == null -> null
            bandRaw.contains("5") -> "5 GHz"
            bandRaw.contains("2.4") || bandRaw.contains("2G", true) -> "2.4 GHz"
            else -> bandRaw
        }
        val statusStr = listOf("status", "state", "active", "online").firstNotNullOfOrNull { k ->
            if (obj.has(k)) obj.optString(k) else null
        }
        val isOnline = when {
            statusStr == null -> true
            statusStr.equals("false", true) || statusStr.equals("offline", true) || statusStr.equals("inactive", true) || statusStr == "0" -> false
            else -> true
        }

        return RouterClientInfo(
            ipAddress = ip ?: "-",
            macAddress = mac,
            hostname = hostname,
            isOnline = isOnline,
            rssiDbm = rssi,
            bandLabel = band,
            connectionMedium = if (rssi != null || band != null) "Wi-Fi" else "LAN / DHCP",
            sourceDetail = sourceLabel
        )
    }
}

/**
 * Adapter MikroTik RouterOS v7+ (REST API resmi: /rest/...).
 */
class MikroTikRouterAdapter : RouterAdapter {
    override val brand: RouterBrand = RouterBrand.MIKROTIK
    private val http = LocalRouterHttpClient()

    override suspend fun connectAndFetchClients(config: RouterConfig): RouterSessionResult {
        return fetchInternal(config)
    }

    override suspend fun fetchClients(config: RouterConfig): RouterSessionResult {
        return fetchInternal(config)
    }

    override suspend fun disconnect(config: RouterConfig) {
        http.clearCookies()
    }

    private suspend fun fetchInternal(config: RouterConfig): RouterSessionResult = withContext(Dispatchers.IO) {
        val baseUrl = http.buildBaseUrl(config)
            ?: return@withContext RouterSessionResult(false, "IP/Host router tidak valid.")
        if (config.username.isBlank() || config.password.isEmpty()) {
            return@withContext RouterSessionResult(false, "Masukkan username dan password administrator MikroTik.")
        }

        val token = Base64.encodeToString(
            "${config.username}:${config.password}".toByteArray(StandardCharsets.UTF_8),
            Base64.NO_WRAP
        )
        val headers = mapOf("Authorization" to "Basic $token")

        try {
            val sysRes = http.get("$baseUrl/rest/system/resource", headers)
            if (sysRes.code == 401 || sysRes.code == 403) {
                return@withContext RouterSessionResult(false, "Autentikasi MikroTik ditolak (HTTP ${sysRes.code}). Periksa username/password.")
            }
            if (sysRes.code !in 200..299) {
                return@withContext RouterSessionResult(
                    false,
                    "REST API MikroTik merespons HTTP ${sysRes.code}. Pastikan layanan www/www-ssl aktif (RouterOS v7.1+)."
                )
            }

            val modelDetected = try {
                val obj = JSONObject(sysRes.body)
                obj.optString("board-name").takeIf { it.isNotBlank() }
                    ?: obj.optString("platform").takeIf { it.isNotBlank() }
            } catch (_: Exception) {
                null
            }

            val collected = mutableListOf<RouterClientInfo>()

            // 1. DHCP Server Leases
            try {
                val dhcpRes = http.get("$baseUrl/rest/ip/dhcp-server/lease", headers)
                if (dhcpRes.code in 200..299 && dhcpRes.body.trim().startsWith("[")) {
                    val arr = JSONArray(dhcpRes.body)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val ip = obj.optString("active-address").ifBlank { obj.optString("address") }
                        val mac = RouterParsingHelpers.normalizeMac(obj.optString("mac-address"))
                        if (ip.isBlank() && mac == null) continue
                        val host = obj.optString("host-name").ifBlank { obj.optString("comment") }
                            .takeIf { it.isNotBlank() }
                        val status = obj.optString("status")
                        val online = status.equals("bound", true) || obj.optString("active-address").isNotBlank()
                        collected.add(
                            RouterClientInfo(
                                ipAddress = ip.ifBlank { "-" },
                                macAddress = mac,
                                hostname = host,
                                isOnline = online,
                                connectionMedium = "DHCP Lease",
                                interfaceLabel = obj.optString("server").takeIf { it.isNotBlank() },
                                sourceDetail = "MikroTik DHCP"
                            )
                        )
                    }
                }
            } catch (_: Exception) {
            }

            // 2. ARP Table
            try {
                val arpRes = http.get("$baseUrl/rest/ip/arp", headers)
                if (arpRes.code in 200..299 && arpRes.body.trim().startsWith("[")) {
                    val arr = JSONArray(arpRes.body)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val ip = obj.optString("address")
                        val mac = RouterParsingHelpers.normalizeMac(obj.optString("mac-address"))
                        val iface = obj.optString("interface").takeIf { it.isNotBlank() }
                        val complete = obj.optString("complete").equals("true", true)
                        if (ip.isBlank() && mac == null) continue
                        val isEth = iface?.contains("ether", true) == true
                        collected.add(
                            RouterClientInfo(
                                ipAddress = ip.ifBlank { "-" },
                                macAddress = mac,
                                isOnline = complete || mac != null,
                                connectionMedium = if (isEth) "LAN Kabel ($iface)" else "ARP ($iface)",
                                interfaceLabel = iface,
                                sourceDetail = "MikroTik ARP"
                            )
                        )
                    }
                }
            } catch (_: Exception) {
            }

            // 3. Wireless Registration Table (legacy wireless & RouterOS wifiwave2/wifi)
            val wirelessEndpoints = listOf(
                "$baseUrl/rest/interface/wireless/registration-table",
                "$baseUrl/rest/interface/wifi/registration-table",
                "$baseUrl/rest/interface/wifiwave2/registration-table"
            )
            wirelessEndpoints.forEach { ep ->
                try {
                    val wRes = http.get(ep, headers)
                    if (wRes.code in 200..299 && wRes.body.trim().startsWith("[")) {
                        val arr = JSONArray(wRes.body)
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val mac = RouterParsingHelpers.normalizeMac(obj.optString("mac-address"))
                            val iface = obj.optString("interface").takeIf { it.isNotBlank() }
                            val rawSignal = obj.optString("signal-strength")
                                .ifBlank { obj.optString("signal") }
                            val rssi = Regex("-?\\d+").find(rawSignal)?.value?.toIntOrNull()
                                ?.takeIf { it in -115..-10 }
                            val bandHint = obj.optString("band").ifBlank { iface ?: "" }
                            val band = when {
                                bandHint.contains("5", true) -> "5 GHz"
                                bandHint.contains("2", true) || bandHint.contains("bgn", true) -> "2.4 GHz"
                                else -> null
                            }
                            if (mac != null) {
                                collected.add(
                                    RouterClientInfo(
                                        ipAddress = obj.optString("last-ip").ifBlank { "-" },
                                        macAddress = mac,
                                        hostname = obj.optString("comment").takeIf { it.isNotBlank() },
                                        isOnline = true,
                                        rssiDbm = rssi,
                                        bandLabel = band,
                                        connectionMedium = "Wi-Fi Klien",
                                        interfaceLabel = iface,
                                        sourceDetail = "MikroTik Wireless"
                                    )
                                )
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }

            val merged = RouterParsingHelpers.mergeClients(collected)
            RouterSessionResult(
                success = true,
                message = "Terhubung ke MikroTik (${modelDetected ?: config.modelName}) • ${merged.size} klien ditemukan.",
                clients = merged,
                routerModelDetected = modelDetected
            )
        } catch (e: Exception) {
            RouterSessionResult(
                success = false,
                message = "Gagal menghubungi MikroTik: ${e.localizedMessage ?: "Koneksi terputus"}"
            )
        }
    }
}

/**
 * Adapter router ZTE (F609 / F660 / F670L) via sesi web lokal standar.
 */
class ZteRouterAdapter : RouterAdapter {
    override val brand: RouterBrand = RouterBrand.ZTE
    private val http = LocalRouterHttpClient()

    override suspend fun connectAndFetchClients(config: RouterConfig): RouterSessionResult = withContext(Dispatchers.IO) {
        val baseUrl = http.buildBaseUrl(config)
            ?: return@withContext RouterSessionResult(false, "IP/Host router tidak valid.")
        if (config.username.isBlank() || config.password.isEmpty()) {
            return@withContext RouterSessionResult(false, "Masukkan username dan password administrator ZTE.")
        }

        try {
            http.clearCookies()
            val landing = http.get("$baseUrl/")
            if (landing.code >= 500 || landing.code == 0) {
                return@withContext RouterSessionResult(false, "Router ZTE tidak merespons di $baseUrl (HTTP ${landing.code}).")
            }

            val tokenMatch = Regex("Frm_Logintoken[\"']?\\s*[:=]\\s*[\"']?(\\d+)")
                .find(landing.body)?.groupValues?.getOrNull(1)
            val loginParams = LinkedHashMap<String, String>().apply {
                put("Username", config.username)
                put("Password", config.password)
                put("action", "login")
                if (tokenMatch != null) put("Frm_Logintoken", tokenMatch)
            }

            val loginTargets = listOf(
                "$baseUrl/common_page/login.lua",
                "$baseUrl/login.cgi",
                "$baseUrl/"
            )
            var authenticated = false
            for (target in loginTargets) {
                val res = http.postForm(target, loginParams)
                if (res.code in 200..302 &&
                    !res.body.contains("Username or Password error", true) &&
                    !res.body.contains("login_error", true)
                ) {
                    authenticated = true
                    break
                }
            }

            if (!authenticated) {
                return@withContext RouterSessionResult(
                    false,
                    "Login web ZTE tidak berhasil atau model ini memakai enkripsi sesi khusus di browser."
                )
            }

            fetchClientsInternal(baseUrl)
        } catch (e: Exception) {
            RouterSessionResult(false, "Gagal terhubung ke router ZTE: ${e.localizedMessage ?: "Timeout"}")
        }
    }

    override suspend fun fetchClients(config: RouterConfig): RouterSessionResult = withContext(Dispatchers.IO) {
        val baseUrl = http.buildBaseUrl(config)
            ?: return@withContext RouterSessionResult(false, "IP/Host router tidak valid.")
        try {
            fetchClientsInternal(baseUrl)
        } catch (e: Exception) {
            RouterSessionResult(false, "Gagal membaca data klien ZTE: ${e.localizedMessage ?: "Error"}")
        }
    }

    override suspend fun disconnect(config: RouterConfig) {
        withContext(Dispatchers.IO) {
            val baseUrl = http.buildBaseUrl(config)
            if (baseUrl != null) {
                try {
                    http.postForm("$baseUrl/logout.cgi", mapOf("action" to "logout"))
                } catch (_: Exception) {
                }
            }
            http.clearCookies()
        }
    }

    private fun fetchClientsInternal(baseUrl: String): RouterSessionResult {
        val endpoints = listOf(
            "$baseUrl/common_page/lan_dhcp_info_lua.lua",
            "$baseUrl/common_page/wlan_client_info_lua.lua",
            "$baseUrl/getpage.lua?pid=123&nextpage=net_dhcp_dynamic_t.lp",
            "$baseUrl/getpage.lua?pid=123&nextpage=net_wlan_assoc_t.lp"
        )
        val collected = mutableListOf<RouterClientInfo>()
        endpoints.forEach { ep ->
            try {
                val res = http.get(ep)
                if (res.code in 200..299 && res.body.isNotBlank()) {
                    collected.addAll(RouterParsingHelpers.extractClientsFromGenericHtmlOrJson(res.body, "ZTE Web"))
                }
            } catch (_: Exception) {
            }
        }
        val merged = RouterParsingHelpers.mergeClients(collected)
        return if (merged.isEmpty()) {
            RouterSessionResult(
                success = false,
                message = "Sesi ZTE terbuka, namun endpoint daftar klien pada firmware model ini memerlukan akses halaman web native / berbeda struktur."
            )
        } else {
            RouterSessionResult(
                success = true,
                message = "Terhubung ke router ZTE • ${merged.size} klien berhasil diambil.",
                clients = merged
            )
        }
    }
}

/**
 * Adapter router Huawei ONT (HG8245H / HG8245H5 / EG8145V5).
 */
class HuaweiRouterAdapter : RouterAdapter {
    override val brand: RouterBrand = RouterBrand.HUAWEI
    private val http = LocalRouterHttpClient()

    override suspend fun connectAndFetchClients(config: RouterConfig): RouterSessionResult = withContext(Dispatchers.IO) {
        val baseUrl = http.buildBaseUrl(config)
            ?: return@withContext RouterSessionResult(false, "IP/Host router tidak valid.")
        if (config.username.isBlank() || config.password.isEmpty()) {
            return@withContext RouterSessionResult(false, "Masukkan username dan password administrator Huawei.")
        }

        try {
            http.clearCookies()
            val randRes = http.postForm("$baseUrl/asp/GetRandCount.asp", emptyMap())
            val token = randRes.body.trim().replace("\uFEFF", "")
            if (randRes.code !in 200..299) {
                return@withContext RouterSessionResult(
                    false,
                    "Endpoint sesi Huawei (/asp/GetRandCount.asp) tidak ditemukan (HTTP ${randRes.code})."
                )
            }

            val encodedPass = Base64.encodeToString(
                config.password.toByteArray(StandardCharsets.UTF_8),
                Base64.NO_WRAP
            )
            val loginRes = http.postForm(
                "$baseUrl/login.cgi",
                mapOf(
                    "UserName" to config.username,
                    "PassWord" to encodedPass,
                    "Language" to "english",
                    "x.X_HW_Token" to token
                ),
                headers = mapOf("Referer" to "$baseUrl/")
            )

            if (loginRes.code !in 200..302 || loginRes.body.contains("login_err", true)) {
                return@withContext RouterSessionResult(
                    false,
                    "Autentikasi Huawei ditolak atau token sesi tidak cocok. Periksa username/password."
                )
            }

            fetchClientsInternal(baseUrl)
        } catch (e: Exception) {
            RouterSessionResult(false, "Gagal terhubung ke Huawei ONT: ${e.localizedMessage ?: "Timeout"}")
        }
    }

    override suspend fun fetchClients(config: RouterConfig): RouterSessionResult = withContext(Dispatchers.IO) {
        val baseUrl = http.buildBaseUrl(config)
            ?: return@withContext RouterSessionResult(false, "IP/Host router tidak valid.")
        try {
            fetchClientsInternal(baseUrl)
        } catch (e: Exception) {
            RouterSessionResult(false, "Gagal membaca klien Huawei: ${e.localizedMessage ?: "Error"}")
        }
    }

    override suspend fun disconnect(config: RouterConfig) {
        withContext(Dispatchers.IO) {
            val baseUrl = http.buildBaseUrl(config)
            if (baseUrl != null) {
                try {
                    http.postForm("$baseUrl/logout.cgi", emptyMap())
                } catch (_: Exception) {
                }
            }
            http.clearCookies()
        }
    }

    private fun fetchClientsInternal(baseUrl: String): RouterSessionResult {
        val collected = mutableListOf<RouterClientInfo>()
        try {
            val lanRes = http.get("$baseUrl/html/bbsp/common/GetLanUserDevInfo.asp")
            if (lanRes.code in 200..299) {
                val decoded = RouterParsingHelpers.decodeHuaweiHexString(lanRes.body)
                val constructorRegex = Regex("USERDevice\\(([^)]+)\\)")
                constructorRegex.findAll(decoded).forEach { m ->
                    val args = m.groupValues[1].split(",").map { it.trim().trim('"', '\'') }
                    val ip = args.firstOrNull { RouterParsingHelpers.ipRegex.matches(it) } ?: return@forEach
                    val mac = args.firstNotNullOfOrNull { RouterParsingHelpers.normalizeMac(it) }
                    val host = args.lastOrNull { it.isNotBlank() && it != "--" && !it.equals("LAN", true) && !it.equals("WIFI", true) }
                    val isOnline = args.any { it.equals("ONLINE", true) } || !args.any { it.equals("OFFLINE", true) }
                    val isWifi = args.any { it.contains("WIFI", true) || it.contains("SSID", true) }
                    collected.add(
                        RouterClientInfo(
                            ipAddress = ip,
                            macAddress = mac,
                            hostname = host,
                            isOnline = isOnline,
                            connectionMedium = if (isWifi) "Wi-Fi" else "LAN Kabel",
                            sourceDetail = "Huawei LAN/Dev"
                        )
                    )
                }
                if (collected.isEmpty()) {
                    collected.addAll(RouterParsingHelpers.extractClientsFromGenericHtmlOrJson(decoded, "Huawei LAN"))
                }
            }
        } catch (_: Exception) {
        }

        try {
            val wlanRes = http.get("$baseUrl/html/amp/wlaninfo/getassociateddevinfo.asp")
            if (wlanRes.code in 200..299) {
                val decoded = RouterParsingHelpers.decodeHuaweiHexString(wlanRes.body)
                val staRegex = Regex("stAssociatedDev\\(([^)]+)\\)")
                staRegex.findAll(decoded).forEach { m ->
                    val args = m.groupValues[1].split(",").map { it.trim().trim('"', '\'') }
                    val mac = args.firstNotNullOfOrNull { RouterParsingHelpers.normalizeMac(it) } ?: return@forEach
                    val rssi = args.firstNotNullOfOrNull { arg ->
                        arg.toIntOrNull()?.takeIf { it in -115..-10 }
                    }
                    val band = when {
                        args.any { it.contains("5G", true) } -> "5 GHz"
                        args.any { it.contains("2.4", true) } -> "2.4 GHz"
                        else -> null
                    }
                    collected.add(
                        RouterClientInfo(
                            ipAddress = "-",
                            macAddress = mac,
                            isOnline = true,
                            rssiDbm = rssi,
                            bandLabel = band,
                            connectionMedium = "Wi-Fi Klien",
                            sourceDetail = "Huawei WLAN"
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }

        val merged = RouterParsingHelpers.mergeClients(collected)
        return if (merged.isEmpty()) {
            RouterSessionResult(
                success = false,
                message = "Tidak berhasil mengekstrak daftar klien Huawei. Pastikan akun admin dan firmware mendukung GetLanUserDevInfo."
            )
        } else {
            RouterSessionResult(
                success = true,
                message = "Terhubung ke router Huawei • ${merged.size} klien ditemukan.",
                clients = merged
            )
        }
    }
}

/**
 * Adapter router Fiberhome (HG6145F / AN5506).
 */
class FiberhomeRouterAdapter : RouterAdapter {
    override val brand: RouterBrand = RouterBrand.FIBERHOME
    private val http = LocalRouterHttpClient()

    override suspend fun connectAndFetchClients(config: RouterConfig): RouterSessionResult = withContext(Dispatchers.IO) {
        val baseUrl = http.buildBaseUrl(config)
            ?: return@withContext RouterSessionResult(false, "IP/Host router tidak valid.")
        if (config.username.isBlank() || config.password.isEmpty()) {
            return@withContext RouterSessionResult(false, "Masukkan username dan password administrator Fiberhome.")
        }

        try {
            http.clearCookies()
            val ajaxLogin = http.postForm(
                "$baseUrl/cgi-bin/ajax",
                mapOf(
                    "ajaxmethod" to "do_login",
                    "username" to config.username,
                    "loginpd" to config.password
                )
            )
            val boaLogin = if (ajaxLogin.code !in 200..302) {
                http.postForm(
                    "$baseUrl/boaform/admin/formLogin",
                    mapOf(
                        "username" to config.username,
                        "psd" to config.password
                    )
                )
            } else {
                ajaxLogin
            }

            if (boaLogin.code !in 200..302 || boaLogin.body.contains("error", true) && boaLogin.body.contains("login", true)) {
                return@withContext RouterSessionResult(
                    false,
                    "Autentikasi Fiberhome gagal atau model ini memakai token login terenkripsi khusus."
                )
            }

            fetchClientsInternal(baseUrl)
        } catch (e: Exception) {
            RouterSessionResult(false, "Gagal menghubungi router Fiberhome: ${e.localizedMessage ?: "Timeout"}")
        }
    }

    override suspend fun fetchClients(config: RouterConfig): RouterSessionResult = withContext(Dispatchers.IO) {
        val baseUrl = http.buildBaseUrl(config)
            ?: return@withContext RouterSessionResult(false, "IP/Host router tidak valid.")
        try {
            fetchClientsInternal(baseUrl)
        } catch (e: Exception) {
            RouterSessionResult(false, "Gagal mengambil data klien Fiberhome: ${e.localizedMessage ?: "Error"}")
        }
    }

    override suspend fun disconnect(config: RouterConfig) {
        withContext(Dispatchers.IO) {
            http.clearCookies()
        }
    }

    private fun fetchClientsInternal(baseUrl: String): RouterSessionResult {
        val collected = mutableListOf<RouterClientInfo>()
        val queries = listOf(
            "$baseUrl/cgi-bin/ajax?ajaxmethod=get_lan_status",
            "$baseUrl/cgi-bin/ajax?ajaxmethod=get_wlan_sta_info",
            "$baseUrl/dhcpd.asp",
            "$baseUrl/wlstatbl.asp"
        )
        queries.forEach { ep ->
            try {
                val res = http.get(ep)
                if (res.code in 200..299 && res.body.isNotBlank()) {
                    collected.addAll(RouterParsingHelpers.extractClientsFromGenericHtmlOrJson(res.body, "Fiberhome"))
                }
            } catch (_: Exception) {
            }
        }
        val merged = RouterParsingHelpers.mergeClients(collected)
        return if (merged.isEmpty()) {
            RouterSessionResult(
                success = false,
                message = "Sesi Fiberhome dibuka, namun daftar klien tidak tersedia pada endpoint standar firmware ini."
            )
        } else {
            RouterSessionResult(
                success = true,
                message = "Terhubung ke router Fiberhome • ${merged.size} klien ditemukan.",
                clients = merged
            )
        }
    }
}

/**
 * Adapter router TP-Link (Archer / TL-WR / Web UI).
 */
class TpLinkRouterAdapter : RouterAdapter {
    override val brand: RouterBrand = RouterBrand.TPLINK
    private val http = LocalRouterHttpClient()

    override suspend fun connectAndFetchClients(config: RouterConfig): RouterSessionResult = withContext(Dispatchers.IO) {
        val baseUrl = http.buildBaseUrl(config)
            ?: return@withContext RouterSessionResult(false, "IP/Host router tidak valid.")
        if (config.username.isBlank() || config.password.isEmpty()) {
            return@withContext RouterSessionResult(false, "Masukkan username dan password administrator TP-Link.")
        }

        try {
            http.clearCookies()
            val basicAuth = Base64.encodeToString(
                "${config.username}:${config.password}".toByteArray(StandardCharsets.UTF_8),
                Base64.NO_WRAP
            )
            val headers = mapOf(
                "Authorization" to "Basic $basicAuth",
                "Referer" to "$baseUrl/"
            )
            val collected = mutableListOf<RouterClientInfo>()
            val endpoints = listOf(
                "$baseUrl/userRpm/AssignedIpAddrListRpm.htm",
                "$baseUrl/userRpm/WlanStationRpm.htm",
                "$baseUrl/data/lan.json",
                "$baseUrl/data/wireless.json"
            )
            endpoints.forEach { ep ->
                try {
                    val res = http.get(ep, headers)
                    if (res.code == 401 || res.code == 403) {
                        return@withContext RouterSessionResult(false, "Autentikasi TP-Link ditolak (HTTP ${res.code}).")
                    }
                    if (res.code in 200..299 && res.body.isNotBlank()) {
                        collected.addAll(RouterParsingHelpers.extractClientsFromGenericHtmlOrJson(res.body, "TP-Link"))
                    }
                } catch (_: Exception) {
                }
            }

            val merged = RouterParsingHelpers.mergeClients(collected)
            if (merged.isEmpty()) {
                RouterSessionResult(
                    success = false,
                    message = "Router TP-Link modern menggunakan sesi terenkripsi RSA/AES khusus di browser atau endpoint berbeda."
                )
            } else {
                RouterSessionResult(
                    success = true,
                    message = "Terhubung ke TP-Link • ${merged.size} klien ditemukan.",
                    clients = merged
                )
            }
        } catch (e: Exception) {
            RouterSessionResult(false, "Gagal menghubungi TP-Link: ${e.localizedMessage ?: "Timeout"}")
        }
    }

    override suspend fun fetchClients(config: RouterConfig): RouterSessionResult {
        return connectAndFetchClients(config)
    }

    override suspend fun disconnect(config: RouterConfig) {
        withContext(Dispatchers.IO) { http.clearCookies() }
    }
}

/**
 * Adapter generic untuk router ISP lainnya / OpenWrt LuCI RPC.
 */
class GenericIspRouterAdapter : RouterAdapter {
    override val brand: RouterBrand = RouterBrand.OTHER_ISP
    private val http = LocalRouterHttpClient()

    override suspend fun connectAndFetchClients(config: RouterConfig): RouterSessionResult = withContext(Dispatchers.IO) {
        val baseUrl = http.buildBaseUrl(config)
            ?: return@withContext RouterSessionResult(false, "IP/Host router tidak valid.")
        if (config.username.isBlank() || config.password.isEmpty()) {
            return@withContext RouterSessionResult(false, "Masukkan username dan password administrator router.")
        }

        try {
            http.clearCookies()
            val collected = mutableListOf<RouterClientInfo>()

            // 1. Coba OpenWrt LuCI JSON-RPC jika tersedia
            try {
                val loginPayload = JSONObject().apply {
                    put("id", 1)
                    put("method", "login")
                    put("params", JSONArray().apply {
                        put(config.username)
                        put(config.password)
                    })
                }.toString()
                val authRes = http.postJson("$baseUrl/cgi-bin/luci/rpc/auth", loginPayload)
                if (authRes.code in 200..299 && authRes.body.trim().startsWith("{")) {
                    val token = JSONObject(authRes.body).optString("result").takeIf { it.isNotBlank() && it != "null" }
                    if (token != null) {
                        val arpReq = JSONObject().apply {
                            put("id", 2)
                            put("method", "net.arptable")
                        }.toString()
                        val arpRes = http.postJson("$baseUrl/cgi-bin/luci/rpc/sys?auth=$token", arpReq)
                        if (arpRes.code in 200..299) {
                            collected.addAll(RouterParsingHelpers.extractClientsFromGenericHtmlOrJson(arpRes.body, "LuCI RPC"))
                        }
                    }
                }
            } catch (_: Exception) {
            }

            // 2. Fallback Basic Auth pada endpoint JSON/HTML lokal umum
            if (collected.isEmpty()) {
                val basicAuth = Base64.encodeToString(
                    "${config.username}:${config.password}".toByteArray(StandardCharsets.UTF_8),
                    Base64.NO_WRAP
                )
                val headers = mapOf("Authorization" to "Basic $basicAuth")
                val commonEndpoints = listOf(
                    "$baseUrl/api/clients",
                    "$baseUrl/api/dhcp/leases",
                    "$baseUrl/status.json"
                )
                commonEndpoints.forEach { ep ->
                    try {
                        val res = http.get(ep, headers)
                        if (res.code in 200..299 && res.body.isNotBlank()) {
                            collected.addAll(RouterParsingHelpers.extractClientsFromGenericHtmlOrJson(res.body, "Router API"))
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            val merged = RouterParsingHelpers.mergeClients(collected)
            if (merged.isEmpty()) {
                RouterSessionResult(
                    success = false,
                    message = "Router tidak menyediakan endpoint API standar yang dikenali. Gunakan Mode A (Basic Scan) untuk pemindaian jaringan lokal."
                )
            } else {
                RouterSessionResult(
                    success = true,
                    message = "Terhubung ke router • ${merged.size} klien ditemukan.",
                    clients = merged
                )
            }
        } catch (e: Exception) {
            RouterSessionResult(false, "Gagal terhubung ke router: ${e.localizedMessage ?: "Timeout"}")
        }
    }

    override suspend fun fetchClients(config: RouterConfig): RouterSessionResult {
        return connectAndFetchClients(config)
    }

    override suspend fun disconnect(config: RouterConfig) {
        withContext(Dispatchers.IO) { http.clearCookies() }
    }
}
