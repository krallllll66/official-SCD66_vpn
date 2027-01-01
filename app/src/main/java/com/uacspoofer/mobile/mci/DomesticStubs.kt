package com.uacspoofer.mobile.mci

import android.content.Context
import java.net.Socket

/** Iran-direct split is not part of this app: the hooks stay so the PoW sources compile unchanged. */
internal object DomesticDirect {
    fun ensure(context: Context) = Unit
    fun applyEnabled(enabled: Boolean) = Unit
    fun isDomesticHost(host: String): Boolean = false
}

internal class DomesticConnect {
    fun forget() = Unit
    fun open(host: String, port: Int): Socket? = null
}
