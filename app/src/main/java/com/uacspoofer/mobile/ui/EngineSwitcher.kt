// Choosing a connection method: switches at once when idle, otherwise disconnects, switches and reconnects.
package com.uacspoofer.mobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uacspoofer.mobile.core.ConnectionState
import com.uacspoofer.mobile.core.ConnectionStateStore
import com.uacspoofer.mobile.core.VpnController
import com.uacspoofer.mobile.engine.EngineMode
import com.uacspoofer.mobile.engine.EngineModeChangeResult
import com.uacspoofer.mobile.engine.EngineModeStore
import com.uacspoofer.mobile.engine.canChangeEngineMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

internal class EngineSwitcher(
    val selected: EngineMode,
    val request: (EngineMode) -> Unit,
)

@Composable
internal fun rememberEngineSwitcher(): EngineSwitcher {
    val context = LocalContext.current.applicationContext
    val store = remember(context) { EngineModeStore.get(context) }
    val selected by store.mode.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf<EngineMode?>(null) }

    LaunchedEffect(pending) {
        val target = pending ?: return@LaunchedEffect
        if (target == store.snapshot()) {
            pending = null
            return@LaunchedEffect
        }
        val state = ConnectionStateStore.state.value
        val reconnect = state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING
        if (reconnect) {
            ConnectionStateStore.tryBeginDisconnect()
            runCatching { VpnController.stop(context) }
            val settled = withTimeoutOrNull(15_000L) {
                ConnectionStateStore.state.first { canChangeEngineMode(it) }
            }
            if (settled == null) {
                pending = null
                return@LaunchedEffect
            }
        }
        if (store.setMode(target) == EngineModeChangeResult.APPLIED && reconnect) {
            delay(250)
            VpnController.start(context)
        }
        pending = null
    }

    return EngineSwitcher(selected) { mode ->
        if (pending == null && mode != store.snapshot()) {
            if (canChangeEngineMode(ConnectionStateStore.state.value)) store.setMode(mode) else pending = mode
        }
    }
}
