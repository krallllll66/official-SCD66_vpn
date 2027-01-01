package com.mlmvpn.scanner.foxy

import com.mlmvpn.scanner.method.FoxyState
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
import com.uacspoofer.mobile.engine.foxy.FoxyConnectionCoordinator
import com.uacspoofer.mobile.engine.foxy.FoxySettings
import com.uacspoofer.mobile.engine.foxy.FoxyStatusStore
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

/** Foxy: its own VPN service, in its own process, with its own log. */
class FoxyVpnService : VpnService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var coordinator: FoxyConnectionCoordinator? = null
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
        FoxyState.logFile(this).delete()
        publishJob = scope.launch {
            while (isActive) {
                publish()
                delay(1000)
            }
        }
        connectJob = scope.launch {
            try {
                val c = FoxyConnectionCoordinator(this@FoxyVpnService)
                coordinator = c
                FoxyStatusStore.begin()
                val settings = AdvancedSettingsData(tunMtu = FoxySettings.mtu(this@FoxyVpnService))
                c.connect(settings, TunBackend.HEV) { s ->
                    Builder()
                        .setSession("SCD66 Foxy")
                        .setBlocking(false)
                        .setMtu(s.tunMtu)
                        .addAddress(s.tunAddress, 32)
                        .addRoute("0.0.0.0", 0)
                        .addDnsServer("198.18.0.2")
                        .addDisallowedApplication(packageName)
                        .establish()
                        .also { tun = it }
                }
                AppLogRepository.success(LogSource.FOXY, "Foxy connected")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                AppLogRepository.error(LogSource.FOXY, "Foxy connect failed", e)
                close(e.message ?: e.javaClass.simpleName)
            }
        }
        return START_NOT_STICKY
    }

    private fun publish() {
        val s = FoxyStatusStore.status.value
        val failed = failure
        val connected = s.index == FoxyStatusStore.DONE_INDEX && !s.failed
        FoxyState.write(
            this,
            Snapshot(
                phase = if (failed != null || s.failed) "FAILED" else if (closing) "IDLE" else if (connected) "CONNECTED" else "STARTING",
                percent = s.index * 100 / FoxyStatusStore.DONE_INDEX,
                detail = failed ?: s.detail,
                region = FoxyStatusStore.country.value,
                steps = s.log.map { it to "DONE" },
            ),
        )
        val fresh = AppLogRepository.entries.value.filter { it.id > lastLogId }
        if (fresh.isNotEmpty()) {
            lastLogId = fresh.last().id
            runCatching { FoxyState.logFile(this).appendText(AppLogRepository.snapshotText(fresh) + "\n") }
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
                .createNotificationChannel(NotificationChannel(CHANNEL, "Foxy", NotificationManager.IMPORTANCE_LOW))
        }
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else @Suppress("DEPRECATION") Notification.Builder(this)
        return builder.setContentTitle("SCD66 Foxy").setSmallIcon(R.mipmap.ic_launcher).setOngoing(true).build()
    }

    companion object {
        private const val ACTION_DISCONNECT = "scd.foxy.DISCONNECT"
        private const val CHANNEL = "scd_foxy"
        private const val NOTIFICATION_ID = 4712

        fun connect(context: Context) {
            val i = Intent(context, FoxyVpnService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
        }

        fun disconnect(context: Context) {
            runCatching { context.startService(Intent(context, FoxyVpnService::class.java).setAction(ACTION_DISCONNECT)) }
        }
    }
}
