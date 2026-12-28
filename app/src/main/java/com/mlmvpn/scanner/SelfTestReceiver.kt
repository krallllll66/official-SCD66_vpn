package com.mlmvpn.scanner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.mlmvpn.scanner.engines.cfdoctor.NativeProbe
import kotlinx.coroutines.runBlocking

/**
 * CI only (not exported: `adb root` is needed to reach it): starts the Iran profiles in the Xray
 * core the way the app's two testers do, and writes what happened to logcat.
 */
class SelfTestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        Thread {
            runCatching {
                runBlocking {
                    val arr = org.json.JSONArray(app.assets.open("iran_profiles.json").bufferedReader().use { it.readText() })
                    for (i in 0 until minOf(arr.length(), 4)) {
                        val o = arr.getJSONObject(i)
                        val config = o.getString("config")
                        val (code, ms) = NativeProbe(app).withCore(config, keepRouting = true) { 1 }
                        Log.i(TAG, "probe ${o.optString("id")}: $code $ms")
                        val core = com.mlmvpn.core.warp.VlessXrayInjector(0)
                        Log.i(TAG, "host ${o.optString("id")}: ${core.start(app, config, 0)}")
                        core.stop()
                    }
                }
            }.onFailure { Log.e(TAG, "self test failed", it) }
            runCatching { aether(app) }.onFailure { Log.e(TAG, "aether test failed", it) }
            Log.i(TAG, "done")
        }.start()
    }

    /** MASQUE and WireGuard for real: says whether the core connects and whether a page comes through it. */
    private fun aether(app: Context) {
        val engine = com.mlmvpn.core.aether.AetherEngine.get(app)
        for (protocol in listOf(com.mlmvpn.core.aether.AetherProtocol.MASQUE, com.mlmvpn.core.aether.AetherProtocol.WG)) {
            val started = engine.start(com.mlmvpn.core.aether.AetherOptions(protocol = protocol, verbose = true))
            var waited = 0
            while (started && waited < 90 && !engine.state.value.connected && engine.state.value.running) {
                Thread.sleep(1000); waited++
            }
            val page = runCatching {
                val proxy = java.net.Proxy(java.net.Proxy.Type.SOCKS,
                    java.net.InetSocketAddress("127.0.0.1", com.mlmvpn.core.aether.AetherEngine.AETHER_SOCKS_PORT))
                val c = java.net.URL("https://www.cloudflare.com/cdn-cgi/trace").openConnection(proxy) as java.net.HttpURLConnection
                c.connectTimeout = 15_000; c.readTimeout = 15_000
                c.inputStream.bufferedReader().use { it.readText() }.lines().filter { it.startsWith("warp=") || it.startsWith("loc=") }.joinToString()
            }.getOrElse { it.toString() }
            Log.i(TAG, "aether ${protocol.name}: started=$started connected=${engine.state.value.connected} after=${waited}s error=${engine.state.value.error} page=$page")
            engine.stop()
            Thread.sleep(3000)
        }
    }

    private companion object { const val TAG = "ScdSelfTest" }
}
