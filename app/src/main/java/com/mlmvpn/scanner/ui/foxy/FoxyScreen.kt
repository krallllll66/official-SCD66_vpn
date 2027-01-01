package com.mlmvpn.scanner.ui.foxy

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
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
import com.mlmvpn.scanner.foxy.FoxyVpnService
import com.mlmvpn.scanner.method.FoxyState
import com.mlmvpn.scanner.method.Snapshot
import com.mlmvpn.scanner.store.tr
import com.mlmvpn.scanner.ui.settings.Ios
import com.mlmvpn.scanner.ui.settings.IosScreen
import com.mlmvpn.scanner.ui.settings.SettingsActionRow
import com.mlmvpn.scanner.ui.settings.SettingsFooter
import com.mlmvpn.scanner.ui.settings.SettingsGroup
import com.mlmvpn.scanner.ui.settings.SettingsRow
import com.uacspoofer.mobile.engine.foxy.FoxyBrowserLogin
import com.uacspoofer.mobile.engine.foxy.FoxySettings
import com.uacspoofer.mobile.engine.foxy.FxoTokenStore
import kotlinx.coroutines.delay

private enum class Page { MAIN, SETTINGS, LOG }

@Composable
fun FoxyScreen(onBack: () -> Unit) {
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
    var state by remember { mutableStateOf(FoxyState.read(context)) }
    val tokens = remember { runCatching { FxoTokenStore(context) }.getOrNull() }
    var signedIn by remember { mutableStateOf(runCatching { tokens?.hasStoredSession() == true }.getOrDefault(false)) }
    var signInError by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            state = FoxyState.read(context)
            delay(1000)
        }
    }
    BackHandler { if (!FoxyBrowserLogin.handleBack()) onBack() }
    fun start() {
        VpnSwitch.stopAll(context)
        FoxyState.write(context, Snapshot(phase = "STARTING"))
        FoxyVpnService.connect(context)
        state = FoxyState.read(context)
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
    IosScreen(title = "Foxy", onBack = onBack) {
        SettingsGroup {
            SettingsRow(title = tr("وضعیت", "Status"), value = status, showChevron = false)
            if (state.region.isNotBlank()) SettingsRow(title = tr("کشور خروجی", "Exit"), value = state.region, showChevron = false)
        }
        SettingsGroup {
            if (signedIn) {
                SettingsActionRow(
                    label = if (state.active) tr("قطع اتصال", "Disconnect") else tr("اتصال", "Connect"),
                    icon = Icons.Default.PowerSettingsNew,
                    tint = if (state.active) Ios.Red else Ios.Blue,
                ) {
                    if (state.active) {
                        FoxyVpnService.disconnect(context)
                    } else {
                        val ask = VpnService.prepare(context)
                        if (ask != null) consent.launch(ask) else start()
                    }
                }
                SettingsActionRow(label = tr("خروج از حساب", "Sign out"), icon = Icons.Default.Person, tint = Ios.Red, enabled = !state.active) {
                    runCatching { tokens?.clear() }
                    signedIn = false
                }
            } else {
                SettingsActionRow(label = tr("ورود با حساب فایرفاکس", "Sign in with Firefox"), icon = Icons.Default.Person, tint = Ios.Blue) {
                    (context as? Activity)?.let { activity ->
                        FoxyBrowserLogin.show(activity) { result ->
                            signedIn = result.isSuccess
                            signInError = result.exceptionOrNull()?.message.orEmpty()
                        }
                    }
                }
            }
            SettingsRow(title = tr("تنظیمات و لاگ", "Settings and log"), icon = Icons.Default.Settings, onClick = openSettings)
        }
        if (signInError.isNotBlank()) SettingsFooter(signInError)
        if (state.detail.isNotBlank()) SettingsFooter(state.detail)
        if (state.steps.isNotEmpty()) SettingsFooter(state.steps.joinToString("\n") { it.first })
    }
}

@Composable
private fun Settings(onBack: () -> Unit, openLog: () -> Unit) {
    val context = LocalContext.current
    var version by remember { mutableStateOf(0) }
    fun <T> next(all: List<T>, now: T): T = all[(all.indexOf(now) + 1) % all.size]
    IosScreen(title = tr("تنظیمات Foxy", "Foxy settings"), onBack = onBack) {
        key(version) {
            val country = FoxySettings.selectedCountryCode(context).orEmpty()
            val mtu = FoxySettings.mtu(context)
            val attempts = FoxySettings.edgeAttempts(context)
            val streams = FoxySettings.multiplexStreams(context)
            SettingsGroup {
                SettingsRow(title = tr("کشور خروجی", "Exit country"), value = country.ifBlank { tr("خودکار", "Auto") }, showChevron = false, onClick = {
                    val all = listOf("", "DE", "NL", "FR", "GB", "US", "CA", "FI", "SE", "CH", "AT", "TR", "JP", "SG")
                    FoxySettings.saveSelectedCountryCode(context, next(all, country).ifBlank { null }); version++
                })
                SettingsRow(title = "MTU", value = mtu.toString(), showChevron = false, onClick = {
                    FoxySettings.saveMtu(context, next(listOf(1280, 1400, 1500), mtu)); version++
                })
                SettingsRow(title = tr("تلاش برای سرور", "Server attempts"), value = attempts.toString(), showChevron = false, onClick = {
                    FoxySettings.saveEdgeAttempts(context, next(listOf(3, 6, 9, 12), attempts)); version++
                })
                SettingsRow(title = tr("جریان‌های همزمان", "Multiplex streams"), value = streams.toString(), showChevron = false, onClick = {
                    FoxySettings.saveMultiplexStreams(context, next(listOf(8, 16, 32, 64), streams)); version++
                })
            }
        }
        SettingsFooter(tr("برای تغییر هر گزینه روی آن بزنید؛ از اتصال بعدی اعمال می‌شود.", "Tap a row to change it; applies on the next connect."))
        SettingsGroup { SettingsRow(title = tr("لاگ و خطاها", "Log and errors"), onClick = openLog) }
    }
}

@Composable
private fun LogPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    fun load() = runCatching { FoxyState.logFile(context).readLines().takeLast(500).joinToString("\n") }.getOrDefault("")
    LaunchedEffect(Unit) {
        while (true) {
            text = load()
            delay(1500)
        }
    }
    IosScreen(title = tr("لاگ Foxy", "Foxy log"), onBack = onBack) {
        SettingsGroup {
            SettingsActionRow(label = tr("اشتراک‌گذاری لاگ", "Share log"), icon = Icons.Default.Share, tint = Ios.Blue) {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(send, "Foxy log"))
            }
            SettingsActionRow(label = tr("پاک کردن", "Clear"), icon = Icons.Default.DeleteOutline, tint = Ios.Red) {
                FoxyState.logFile(context).delete()
                text = ""
            }
        }
        Text(
            text.ifBlank { tr("هنوز چیزی ثبت نشده است.", "Nothing recorded yet.") },
            color = Ios.Label, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
