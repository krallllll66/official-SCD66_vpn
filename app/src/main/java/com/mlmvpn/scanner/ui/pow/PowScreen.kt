package com.mlmvpn.scanner.ui.pow

import com.mlmvpn.scanner.method.PowState
import com.mlmvpn.scanner.method.Snapshot
import android.app.Activity
import android.content.Intent
import android.net.VpnService
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mlmvpn.scanner.data.VpnSwitch
import com.mlmvpn.scanner.pow.PowVpnService
import com.mlmvpn.scanner.store.tr
import com.mlmvpn.scanner.ui.settings.Ios
import com.mlmvpn.scanner.ui.settings.IosScreen
import com.mlmvpn.scanner.ui.settings.SettingsActionRow
import com.mlmvpn.scanner.ui.settings.SettingsFooter
import com.mlmvpn.scanner.ui.settings.SettingsGroup
import com.mlmvpn.scanner.ui.settings.SettingsRow
import com.uacspoofer.mobile.engine.pow.PowCoreConfig
import com.uacspoofer.mobile.engine.pow.PowEngineSettings
import com.uacspoofer.mobile.engine.pow.PowEngineStore
import kotlinx.coroutines.delay

private enum class Page { MAIN, SETTINGS, LOG }

@Composable
fun PowScreen(onBack: () -> Unit) {
    var page by remember { mutableStateOf(Page.MAIN) }
    BackHandler(page != Page.MAIN) { page = if (page == Page.LOG) Page.SETTINGS else Page.MAIN }
    when (page) {
        Page.MAIN -> Main(onBack) { page = Page.SETTINGS }
        Page.SETTINGS -> Settings({ page = Page.MAIN }) { page = Page.LOG }
        Page.LOG -> LogPage { page = Page.SETTINGS }
    }
}

@Composable
private fun Main(onBack: () -> Unit, openSettings: () -> Unit) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(PowState.read(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            state = PowState.read(context)
            delay(1000)
        }
    }
    fun start() {
        VpnSwitch.stopAll(context)
        PowState.write(context, Snapshot(phase = "STARTING"))
        PowVpnService.connect(context)
        state = PowState.read(context)
    }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) start()
    }
    val status = when (state.phase) {
        "IDLE" -> tr("قطع", "Disconnected")
        "CONNECTED" -> tr("متصل", "Connected")
        "FAILED" -> tr("ناموفق", "Failed")
        else -> tr("در حال اتصال ${state.percent}٪", "Connecting ${state.percent}%")
    }
    IosScreen(title = "PoW", onBack = onBack) {
        SettingsGroup {
            run { SettingsRow(title = tr("وضعیت", "Status"), value = status, showChevron = false) }
            if (state.outer.isNotBlank()) run { SettingsRow(title = tr("مسیر", "Route"), value = state.outer, showChevron = false) }
            if (state.region.isNotBlank()) run { SettingsRow(title = tr("کشور خروجی", "Exit"), value = state.region, showChevron = false) }
        }
        SettingsGroup {
            run {
                SettingsActionRow(
                    label = if (state.active) tr("قطع اتصال", "Disconnect") else tr("اتصال", "Connect"),
                    icon = Icons.Default.PowerSettingsNew,
                    tint = if (state.active) Ios.Red else Ios.Blue,
                ) {
                    if (state.active) {
                        PowVpnService.disconnect(context)
                    } else {
                        val ask = VpnService.prepare(context)
                        if (ask != null) consent.launch(ask) else start()
                    }
                }
            }
            run { SettingsRow(title = tr("تنظیمات و لاگ", "Settings and log"), icon = Icons.Default.Settings, onClick = openSettings) }
        }
        if (state.detail.isNotBlank()) SettingsFooter(state.detail)
        if (state.steps.isNotEmpty()) {
            SettingsFooter(state.steps.joinToString("\n") { (text, s) ->
                (when (s) { "DONE" -> "✓ "; "FAILED" -> "✗ "; else -> "… " }) + text
            })
        }
    }
}

@Composable
private fun Settings(onBack: () -> Unit, openLog: () -> Unit) {
    val context = LocalContext.current
    val store = remember { PowEngineStore.get(context) }
    var s by remember { mutableStateOf(store.snapshot()) }
    fun save(next: PowEngineSettings) { s = store.save(next) }
    fun <T> next(all: List<T>, now: T): T = all[(all.indexOf(now) + 1) % all.size]
    fun onOff(v: Boolean) = if (v) tr("روشن", "On") else tr("خاموش", "Off")

    IosScreen(title = tr("تنظیمات PoW", "PoW settings"), onBack = onBack) {
        SettingsGroup {
            run {
                val all = listOf(PowCoreConfig.OUTER_AUTO, "h2", PowCoreConfig.NATIVE_H3_STUN, PowCoreConfig.NATIVE_XHOPE, PowCoreConfig.NATIVE_WIREGUARD_C6)
                SettingsRow(title = tr("روش انتقال", "Transport"), value = s.outerTransport, showChevron = false, onClick = { save(s.copy(outerTransport = next(all, s.outerTransport))) })
            }
            run {
                val all = listOf("", "DE", "NL", "FR", "GB", "US", "CA", "FI", "SE", "CH", "AT", "TR", "JP", "SG")
                SettingsRow(title = tr("کشور خروجی", "Exit country"), value = s.exitCountryCode.ifBlank { tr("خودکار", "Auto") }, showChevron = false, onClick = { save(s.copy(exitCountryCode = next(all, s.exitCountryCode))) })
            }
            run { SettingsRow(title = tr("زنجیرهٔ سایفون", "Psiphon chain"), value = onOff(s.chainPsiphon), showChevron = false, onClick = { save(s.copy(chainPsiphon = !s.chainPsiphon)) }) }
            run { SettingsRow(title = tr("تکه‌کردن H2", "H2 fragmentation"), value = onOff(s.h2Fragmentation), showChevron = false, onClick = { save(s.copy(h2Fragmentation = !s.h2Fragmentation)) }) }
            run { SettingsRow(title = tr("تست سرعت در شروع", "Startup speed test"), value = onOff(s.startupSpeedTest), showChevron = false, onClick = { save(s.copy(startupSpeedTest = !s.startupSpeedTest)) }) }
            run {
                val all = listOf(1280, 1400, PowEngineSettings.TUN_MTU_DEFAULT).distinct()
                SettingsRow(title = "MTU", value = s.tunMtu.toString(), showChevron = false, onClick = { save(s.copy(tunMtu = next(all, s.tunMtu))) })
            }
        }
        SettingsFooter(tr("برای تغییر هر گزینه روی آن بزنید؛ از اتصال بعدی اعمال می‌شود.", "Tap a row to change it; applies on the next connect."))
        SettingsGroup {
            run { SettingsRow(title = tr("لاگ و خطاها", "Log and errors"), onClick = openLog) }
        }
    }
}

@Composable
private fun LogPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    fun load() = runCatching { PowState.logFile(context).readLines().takeLast(500).joinToString("\n") }.getOrDefault("")
    LaunchedEffect(Unit) {
        while (true) {
            text = load()
            delay(1500)
        }
    }
    IosScreen(title = tr("لاگ PoW", "PoW log"), onBack = onBack) {
        SettingsGroup {
            run {
                SettingsActionRow(label = tr("اشتراک‌گذاری لاگ", "Share log"), icon = Icons.Default.Share, tint = Ios.Blue) {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(send, "PoW log"))
                }
            }
            run {
                SettingsActionRow(label = tr("پاک کردن", "Clear"), icon = Icons.Default.DeleteOutline, tint = Ios.Red) {
                    PowState.logFile(context).delete()
                    text = ""
                }
            }
        }
        Text(
            text.ifBlank { tr("هنوز چیزی ثبت نشده است.", "Nothing recorded yet.") },
            color = Ios.Label, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
