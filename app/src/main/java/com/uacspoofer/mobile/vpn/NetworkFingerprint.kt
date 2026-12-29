package com.uacspoofer.mobile.vpn
import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.uacspoofer.mobile.auto.withoutWaiting
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
data class NetworkFingerprint(
    val key: String,
    val networkHandle: Long,
    val transport: String,
    val carrier: String,
    val carrierClass: String,
    val networkAsn: String,
    val networkProvider: String,
    val dataSubscriptionId: Int,
    val metered: Boolean,
    val roaming: Boolean,
    val validated: Boolean,
    val captivePortal: Boolean,
    val mtu: Int,
    val hasIpv4: Boolean,
    val hasIpv6: Boolean,
    val dnsCount: Int,
    val downstreamKbps: Int,
    val upstreamKbps: Int,
    val powNetworkId: String = "",
) {
    fun powStorageKey(): String? {
        if (networkHandle <= 0L || transport == "unknown") return null
        val scope = when {
            transport == "cellular" && powNetworkId.isNotBlank() -> "$powNetworkId|$dataSubscriptionId"
            transport == "wifi" && powNetworkId.isNotBlank() -> "$powNetworkId|$key"
            else -> "$networkHandle|$key"
        }
        return sha256("pow-h2-v1|$transport|$scope").take(20)
    }

    fun summary(): String =
        "id=$key transport=$transport carrier=$carrier class=$carrierClass asn=$networkAsn provider=$networkProvider " +
            "dataSub=$dataSubscriptionId metered=$metered " +
            "roaming=$roaming validated=$validated captive=$captivePortal mtu=$mtu " +
            "ip4=$hasIpv4 ip6=$hasIpv6 dns=$dnsCount downKbps=$downstreamKbps upKbps=$upstreamKbps"

    fun isSameUnderlyingNetwork(other: NetworkFingerprint): Boolean = when {
        networkHandle >= 0L && other.networkHandle >= 0L -> networkHandle == other.networkHandle
        else -> transport == other.transport && key == other.key
    }

    fun learningKey(): String = sha256(
        if (networkAsn.isNotBlank() && networkAsn != "unknown") {
            "$transport|asn:$networkAsn|class:$carrierClass"
        } else {
            "$transport|class:$carrierClass|fallback:$key"
        },
    ).take(20)

    fun exactStorageKey(): String = sha256(
        "offline-network-v1|$transport|$key",
    ).take(20)

    fun learningKeys(): List<String> = listOf(learningKey(), exactStorageKey()).distinct()
}

data class UnderlyingNetworkSnapshot(
    val fingerprint: NetworkFingerprint,
    val network: Network?,
)

class NetworkFingerprintResolver(context: Context) {
    private val connectivity = context.applicationContext
        .getSystemService(ConnectivityManager::class.java)
    private val telephony = context.applicationContext
        .getSystemService(TelephonyManager::class.java)
    @Volatile private var preferredNetworkHandle = -1L
    @Volatile private var identityCache: IdentityCache? = null
    @Volatile private var identityFailure: Pair<Long, Long>? = null
    @Volatile private var fingerprintKeyCache: FingerprintKeyCache? = null

    fun capture(): NetworkFingerprint = captureSelected(selectUnderlyingNetwork())

    private fun captureSelected(selected: Network?): NetworkFingerprint {
        val capabilities = selected?.let(connectivity::getNetworkCapabilities)
        val links = selected?.let(connectivity::getLinkProperties)
        val transport = transportName(capabilities)
        val cellular = transport == "cellular"
        val dataSubscriptionId = when {
            !cellular -> -1
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                runCatching { capabilities?.subscriptionIds?.singleOrNull()?.takeIf { it >= 0 } }.getOrNull()
                    ?: resolveActiveDataSubscriptionId()
            }
            else -> resolveActiveDataSubscriptionId()
        }
        val carrierTelephony = if (dataSubscriptionId >= 0) {
            runCatching { telephony?.createForSubscriptionId(dataSubscriptionId) }.getOrNull() ?: telephony
        } else {
            telephony
        }
        val operatorCode = if (cellular) {
            runCatching { carrierTelephony?.networkOperator.orEmpty() }.getOrDefault("")
        } else {
            ""
        }
        val operatorName = if (cellular) {
            runCatching { carrierTelephony?.networkOperatorName.orEmpty() }.getOrDefault("")
                .ifBlank { runCatching { carrierTelephony?.simOperatorName.orEmpty() }.getOrDefault("") }
                .trim()
                .take(40)
        } else {
            ""
        }
        val carrierClass = when {
            cellular -> classifyCarrier(operatorCode, operatorName)
            transport == "wifi" || transport == "ethernet" -> "fixed"
            else -> "unknown"
        }
        val descriptor = buildDescriptor(transport, operatorCode, carrierClass, capabilities, links)
        val routeIdentity = when {
            cellular -> operatorCode.ifBlank { operatorName.lowercase(Locale.ROOT) }
            transport == "wifi" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val info = capabilities?.transportInfo as? android.net.wifi.WifiInfo
                info?.ssid?.trim('"')?.takeUnless { it == "<unknown ssid>" }.orEmpty()
            }
            else -> ""
        }
        return NetworkFingerprint(
            key = sha256(descriptor).take(20),
            networkHandle = selected?.networkHandle ?: -1L,
            transport = transport,
            carrier = operatorName.ifBlank { operatorCode.ifBlank { carrierClass } },
            carrierClass = carrierClass,
            networkAsn = "unknown",
            networkProvider = operatorName.ifBlank { carrierClass },
            dataSubscriptionId = dataSubscriptionId,
            metered = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false,
            roaming = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING) == false,
            validated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
            captivePortal = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true,
            mtu = links.mtuOrZero(),
            hasIpv4 = links?.linkAddresses?.any { it.address.address.size == 4 } == true,
            hasIpv6 = links?.linkAddresses?.any { it.address.address.size == 16 } == true,
            dnsCount = links?.dnsServers?.size ?: 0,
            downstreamKbps = capabilities?.linkDownstreamBandwidthKbps ?: 0,
            upstreamKbps = capabilities?.linkUpstreamBandwidthKbps ?: 0,
            powNetworkId = routeIdentity.takeIf { it.isNotBlank() }?.let { sha256(it).take(20) }.orEmpty(),
        )
    }

    suspend fun captureAdaptive(): NetworkFingerprint = captureAdaptiveContext().fingerprint

    suspend fun captureAdaptiveContext(): UnderlyingNetworkSnapshot {
        val selected = selectUnderlyingNetwork()
        val base = captureSelected(selected)
        if (base.networkHandle < 0L) return UnderlyingNetworkSnapshot(base, selected)
        val offlineKey = pinFingerprintKey(base.networkHandle, base.key)
        val offline = base.copy(key = offlineKey)
        if (base.transport == "cellular" && base.carrierClass != "unknown") {
            return UnderlyingNetworkSnapshot(offline, selected)
        }
        val identity = resolveNetworkIdentity(base.networkHandle)
            ?: return UnderlyingNetworkSnapshot(offline, selected)
        val detectedClass = classifyProvider(identity.provider).takeIf { it != "unknown" } ?: base.carrierClass
        return UnderlyingNetworkSnapshot(
            offline.copy(
                carrier = identity.provider.ifBlank { base.carrier },
                carrierClass = detectedClass,
                networkAsn = identity.asn,
                networkProvider = identity.provider,
            ),
            selected,
        )
    }

    @Suppress("DEPRECATION")
    @Synchronized
    private fun selectUnderlyingNetwork(): Network? {
        val active = connectivity.activeNetwork
        val activeCapabilities = active?.let(connectivity::getNetworkCapabilities)
        if (active != null && activeCapabilities != null &&
            !activeCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        ) {
            preferredNetworkHandle = active.networkHandle
            return active
        }
        val candidates = connectivity.allNetworks.mapNotNull { network ->
            val capabilities = connectivity.getNetworkCapabilities(network) ?: return@mapNotNull null
            if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return@mapNotNull null
            val score = when {
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) -> 3
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> 2
                else -> 1
            }
            Triple(network, capabilities, score)
        }
        val topScore = candidates.maxOfOrNull { it.third } ?: 0
        val preferred = candidates.firstOrNull {
            it.first.networkHandle == preferredNetworkHandle && it.third >= topScore
        }
        val selected = preferred ?: candidates.maxWithOrNull(
            compareBy<Triple<Network, NetworkCapabilities, Int>> { it.third }
                .thenBy { it.second.linkDownstreamBandwidthKbps },
        )
        selected?.first?.let { preferredNetworkHandle = it.networkHandle }
        return selected?.first
    }

    private fun transportName(capabilities: NetworkCapabilities?): String = when {
        capabilities == null -> "unknown"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
        else -> "other"
    }

    private fun resolveActiveDataSubscriptionId(): Int {
        val active = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { SubscriptionManager.getActiveDataSubscriptionId() }.getOrDefault(-1)
        } else {
            -1
        }
        if (active >= 0) return active
        return runCatching { SubscriptionManager.getDefaultDataSubscriptionId() }.getOrDefault(-1)
            .takeIf { it >= 0 }
            ?: -1
    }

    private fun classifyCarrier(code: String, name: String): String {
        val normalized = name.lowercase(Locale.ROOT)
        return when {
            code == "43211" || normalized.contains("mci") || normalized.contains("ir-mci") ||
                normalized.contains("hamrah") -> "mci"
            code == "43235" || normalized.contains("irancell") || normalized.contains("mtn") -> "irancell"
            else -> "unknown"
        }
    }

    private fun classifyProvider(provider: String): String {
        val normalized = provider.lowercase(Locale.ROOT)
        return when {
            listOf("mci", "ir-mci", "hamrah", "mobile communication company of iran")
                .any(normalized::contains) -> "mci"
            listOf("irancell", "iran cell", "mtn irancell").any(normalized::contains) -> "irancell"
            normalized.contains("rightel") || normalized.contains("right tel") -> "rightel"
            normalized.contains("mobinnet") -> "mobinnet"
            normalized.contains("shatel") -> "shatel"
            normalized.contains("pishgaman") -> "pishgaman"
            normalized.contains("asiatech") -> "asiatech"
            normalized.contains("hiweb") || normalized.contains("hi web") -> "hiweb"
            normalized.contains("pars online") || normalized.contains("parsonline") -> "parsonline"
            normalized.contains("telecommunication company of iran") || normalized.contains("tci") -> "tci"
            else -> "unknown"
        }
    }

    private suspend fun resolveNetworkIdentity(networkHandle: Long): NetworkIdentity? =
        withTimeoutOrNull(IDENTITY_TOTAL_TIMEOUT_MS) {
            identityCache?.takeIf {
                it.networkHandle == networkHandle && System.currentTimeMillis() - it.updatedAtMs < IDENTITY_CACHE_TTL_MS
            }?.let { return@withTimeoutOrNull it.identity }
            identityFailure?.takeIf {
                it.first == networkHandle && System.currentTimeMillis() - it.second < IDENTITY_CACHE_TTL_MS
            }?.let { return@withTimeoutOrNull null }
            val network = connectivity.allNetworks.firstOrNull { it.networkHandle == networkHandle }
                ?: return@withTimeoutOrNull null
            for (endpoint in IDENTITY_ENDPOINTS) {
                val identity = try {
                    withoutWaiting { fetchNetworkIdentity(network, endpoint) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                if (identity != null && (identity.asn.isNotBlank() || identity.provider.isNotBlank())) {
                    identityCache = IdentityCache(networkHandle, identity, System.currentTimeMillis())
                    return@withTimeoutOrNull identity
                }
            }
            identityFailure = networkHandle to System.currentTimeMillis()
            null
        } ?: run {
            if (identityFailure?.first != networkHandle) identityFailure = networkHandle to System.currentTimeMillis()
            null
        }

    private fun fetchNetworkIdentity(network: Network, endpoint: String): NetworkIdentity {
        val connection = network.openConnection(URL(endpoint)) as HttpsURLConnection
        try {
            connection.connectTimeout = IDENTITY_SOCKET_TIMEOUT_MS
            connection.readTimeout = IDENTITY_SOCKET_TIMEOUT_MS
            connection.instanceFollowRedirects = true
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "UAC-SNI-Spoofer-Android/1")
            check(connection.responseCode in 200..299) { "identity HTTP ${connection.responseCode}" }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText().take(32_768) })
            val nested = json.optJSONObject("connection")
            val asn = nested?.optString("asn").orEmpty()
                .ifBlank { json.optString("asn") }
                .removePrefix("AS")
                .trim()
            val provider = listOf(
                nested?.optString("isp").orEmpty(),
                nested?.optString("org").orEmpty(),
                json.optString("org"),
                json.optString("isp"),
            ).firstOrNull { it.isNotBlank() }.orEmpty().trim().take(80)
            return NetworkIdentity(asn = asn.ifBlank { "unknown" }, provider = provider.ifBlank { "unknown" })
        } finally {
            connection.disconnect()
        }
    }

    @Synchronized
    private fun pinFingerprintKey(networkHandle: Long, proposedKey: String): String {
        fingerprintKeyCache?.takeIf { it.networkHandle == networkHandle }?.let { return it.key }
        fingerprintKeyCache = FingerprintKeyCache(networkHandle, proposedKey)
        return proposedKey
    }

    private fun buildDescriptor(
        transport: String,
        operatorCode: String,
        carrierClass: String,
        capabilities: NetworkCapabilities?,
        links: LinkProperties?,
    ): String {
        val families = links?.linkAddresses.orEmpty()
            .map { "${it.address.address.size}:${it.prefixLength}" }
            .sorted()
            .joinToString(",")
        val dns = links?.dnsServers.orEmpty()
            .map { sha256(it.hostAddress.orEmpty()).take(8) }
            .sorted()
            .joinToString(",")
        return listOf(
            transport,
            operatorCode,
            carrierClass,
            links.mtuOrZero(),
            families,
            dns,
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true,
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING) == true,
        ).joinToString("|")
    }

    private fun LinkProperties?.mtuOrZero(): Int =
        runCatching { this@mtuOrZero?.mtu }.getOrNull() ?: 0

    private data class NetworkIdentity(val asn: String, val provider: String)
    private data class IdentityCache(
        val networkHandle: Long,
        val identity: NetworkIdentity,
        val updatedAtMs: Long,
    )
    private data class FingerprintKeyCache(val networkHandle: Long, val key: String)

    companion object {
        private const val IDENTITY_SOCKET_TIMEOUT_MS = 1_500
        private const val IDENTITY_TOTAL_TIMEOUT_MS = 3_200L
        private const val IDENTITY_CACHE_TTL_MS = 2L * 60L * 1_000L
        private val IDENTITY_ENDPOINTS = listOf(
            "https://ipwho.is/?fields=success,connection",
            "https://ipapi.co/json/",
        )
    }
}

private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
    .digest(value.toByteArray(StandardCharsets.UTF_8))
    .joinToString("") { byte -> "%02x".format(Locale.US, byte.toInt() and 0xff) }
