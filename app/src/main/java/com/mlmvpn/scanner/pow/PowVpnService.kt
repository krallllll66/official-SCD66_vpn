package com.mlmvpn.scanner.pow

import com.mlmvpn.scanner.method.PowState
import com.mlmvpn.scanner.method.Snapshot
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.mlmvpn.scanner.R
import com.uacspoofer.mobile.engine.pow.PowConnectionCoordinator
import com.uacspoofer.mobile.engine.pow.PowStatusStore
import com.uacspoofer.mobile.logging.AppLogRepository
import com.uacspoofer.mobile.logging.LogSource
import com.uacspoofer.mobile.settings.AdvancedSettingsData
import com.uacspoofer.mobile.settings.TunBackend
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** PoW as an app of its own: its own VPN service, in its own process, with its own log. */
class PowVpnService : VpnService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var coordinator: PowConnectionCoordinator? = null
    private var connectJob: Job? = null
    private var publishJob: Job? = null
    private var tun: ParcelFileDescriptor? = null
    @Volatile private var failure: String? = null
    @Volatile private var closing = false
    private var lastLogId = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISCONNECT) {
            close(null)
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, notification())
        if (connectJob != null) return START_NOT_STICKY
        closing = false
        PowState.logFile(this).delete()
        publishJob = scope.launch {
            while (isActive) {
                publish()
                delay(1000)
            }
        }
        connectJob = scope.launch {
            try {
                val c = PowConnectionCoordinator(this@PowVpnService)
                coordinator = c
                c.connect(AdvancedSettingsData(), TunBackend.HEV) { address, mtu ->
                    Builder()
                        .setSession("SCD66 PoW")
                        .setBlocking(false)
                        .setMtu(mtu)
                        .addAddress(address.ipAddress, address.prefixLength)
                        .addRoute("0.0.0.0", 0)
                        .addDnsServer(address.router)
                        .addDisallowedApplication(packageName)
                        .establish()
                        .also { tun = it }
                }
                AppLogRepository.success(LogSource.POW, "PoW connected")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                AppLogRepository.error(LogSource.POW, "PoW connect failed", e)
                close(e.message ?: e.javaClass.simpleName)
            }
        }
        return START_NOT_STICKY
    }

    private fun publish() {
        val s = PowStatusStore.status.value
        val failed = failure
        PowState.write(
            this,
            Snapshot(
                phase = if (failed != null) "FAILED" else if (closing) "IDLE" else s.phase.name.let { if (it == "IDLE") "STARTING" else it },
                percent = s.progressPercent,
                detail = failed ?: s.detail,
                outer = s.outerLabel,
                region = s.exitRegion,
                steps = s.steps.map { it.text to it.state.name },
            ),
        )
        val fresh = AppLogRepository.entries.value.filter { it.id > lastLogId }
        if (fresh.isNotEmpty()) {
            lastLogId = fresh.last().id
            runCatching { PowState.logFile(this).appendText(AppLogRepository.snapshotText(fresh) + "\n") }
        }
    }

    private fun close(error: String?) {
        if (closing) return
        closing = true
        failure = error
        scope.launch {
            connectJob?.cancel()
            withTimeoutOrNull(8_000) { runCatching { coordinator?.stop() } }
            runCatching { tun?.close() }
            publishJob?.cancel()
            publish()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            // A fresh process next time: new settings are read and no native state is left over.
            delay(300)
            android.os.Process.killProcess(android.os.Process.myPid())
        }
    }

    override fun onRevoke() = close(null)

    private fun notification(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(CHANNEL, "PoW", NotificationManager.IMPORTANCE_LOW))
        }
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else @Suppress("DEPRECATION") Notification.Builder(this)
        return builder.setContentTitle("SCD66 PoW").setSmallIcon(R.mipmap.ic_launcher).setOngoing(true).build()
    }

    companion object {
        private const val ACTION_DISCONNECT = "scd.pow.DISCONNECT"
        private const val CHANNEL = "scd_pow"
        private const val NOTIFICATION_ID = 4711

        fun connect(context: Context) {
            val i = Intent(context, PowVpnService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
        }

        fun disconnect(context: Context) {
            runCatching { context.startService(Intent(context, PowVpnService::class.java).setAction(ACTION_DISCONNECT)) }
        }
    }
}
