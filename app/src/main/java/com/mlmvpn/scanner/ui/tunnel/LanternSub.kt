package com.mlmvpn.scanner.ui.tunnel

import com.mlmvpn.scanner.engines.flux.core.compile.FluxConfigCompiler
import com.mlmvpn.scanner.engines.flux.core.model.Family
import com.mlmvpn.scanner.engines.flux.core.model.FluxCandidate
import com.mlmvpn.scanner.engines.flux.core.model.IpMode
import com.mlmvpn.scanner.engines.flux.core.parse.FluxLinkParser
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL

/**
 * The Lantern tile's subscription: Hysteria2 and Shadowsocks servers published by a Worker, run on
 * the app's own Xray core. Used while the Lantern core itself is not installed.
 */
object LanternSub {

    private const val URL_SUB = "https://lantern.darkpx.workers.dev/sub"
    private const val PREFS = "lantern_sub"

    /**
     * What [com.mlmvpn.scanner.MyVpnService] can be handed, in the order to try them. The last list
     * that was downloaded is kept, for a line on which the Worker is not reachable.
     */
    fun configs(context: android.content.Context, localPort: Int): List<String> {
        val prefs = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        val fresh = runCatching {
            val conn = URL(URL_SUB).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.inputStream.bufferedReader().use { it.readText().take(200_000) }
        }.getOrNull()?.let { FluxLinkParser.decodeBodyIfBase64(it) }?.takeIf { "://" in it }
        if (fresh != null) prefs.edit().putString("body", fresh).apply()
        val body = fresh ?: prefs.getString("body", null) ?: return emptyList()
        return body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { link ->
            if (link.startsWith("ss://", ignoreCase = true)) return@mapNotNull link
            val node = (FluxLinkParser.parse(link, PREFS) as? FluxLinkParser.Result.Ok)?.node
                ?: return@mapNotNull null
            val ip = runCatching {
                InetAddress.getAllByName(node.server).firstOrNull { it is Inet4Address }?.hostAddress
            }.getOrNull() ?: return@mapNotNull null
            FluxConfigCompiler.tunnel(
                listOf(FluxCandidate(node = node, family = Family.V4, dialAddress = ip)), IpMode.V4, localPort
            )
        }.take(12).toList()
    }

    /** Whether the running core really carries a request. */
    fun carries(localPort: Int): Boolean = runCatching {
        val proxy = Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", localPort))
        val conn = URL("https://www.gstatic.com/generate_204").openConnection(proxy) as HttpURLConnection
        conn.connectTimeout = 8_000
        conn.readTimeout = 8_000
        try { conn.responseCode == 204 } finally { conn.disconnect() }
    }.getOrDefault(false)
}
