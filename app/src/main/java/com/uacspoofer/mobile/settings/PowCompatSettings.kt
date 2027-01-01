package com.uacspoofer.mobile.settings

import android.content.Context
import com.uacspoofer.mobile.engine.DEFAULT_MASQUE_SNI

const val CONNECTION_MODE_TUNNEL = "tunnel"
const val CONNECTION_MODE_PROXY = "proxy"

data class AdvancedSettingsData(
    val connectionMode: String = CONNECTION_MODE_TUNNEL,
    val socksPort: Int = 10808,
    val tunMtu: Int = 1400,
    val tunAddress: String = "10.44.0.2",
)

internal data class NetworkGuardSettings(val iranDirect: Boolean = false)

internal class NetworkGuardStore private constructor() {
    fun snapshot(): NetworkGuardSettings = NetworkGuardSettings()
    companion object {
        private val instance = NetworkGuardStore()
        fun get(context: Context): NetworkGuardStore = instance
    }
}

internal object SniCatalog {
    val all: List<String> = listOf(DEFAULT_MASQUE_SNI)
}
