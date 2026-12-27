// Home in the launcher style: a big status widget on top, every connection method as an app-like icon below.
package com.uacspoofer.mobile.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Palette
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uacspoofer.mobile.core.ConnectionState
import com.uacspoofer.mobile.engine.EngineMode
import com.uacspoofer.mobile.ui.theme.UacColors
import com.uacspoofer.mobile.ui.theme.colorsFor

internal fun EngineMode.tileIcon(): ImageVector = when (this) {
    EngineMode.XRAY_CF -> Icons.Filled.Bolt
    EngineMode.TOR_WEBTUNNEL -> Icons.Filled.Security
    EngineMode.UAC_POW -> Icons.Filled.Speed
    EngineMode.UAC_DIRECT -> Icons.Filled.Route
    EngineMode.FOXY -> Icons.Filled.Pets
    EngineMode.URNETWORK -> Icons.Filled.Public
}

internal fun EngineMode.tileColor(): Color = when (this) {
    EngineMode.XRAY_CF -> Color(0xFF0A84FF)
    EngineMode.TOR_WEBTUNNEL -> Color(0xFFBF5AF2)
    EngineMode.UAC_POW -> Color(0xFF32D74B)
    EngineMode.UAC_DIRECT -> Color(0xFFFF9F0A)
    EngineMode.FOXY -> Color(0xFFFF6B3D)
    EngineMode.URNETWORK -> Color(0xFF5E7CFF)
}

internal fun EngineMode.settingsPage(): DrawerDestination = when (this) {
    EngineMode.XRAY_CF -> DrawerDestination.ADVANCED_SETTINGS
    EngineMode.TOR_WEBTUNNEL -> DrawerDestination.TOR_SETTINGS
    EngineMode.UAC_POW -> DrawerDestination.POW_SETTINGS
    EngineMode.UAC_DIRECT -> DrawerDestination.DIRECT_SETTINGS
    EngineMode.FOXY -> DrawerDestination.FOXY_SETTINGS
    EngineMode.URNETWORK -> DrawerDestination.URNETWORK_SETTINGS
}


@Composable
internal fun GradientMethodIcon(mode: EngineMode, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val tint = mode.tileColor()
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
            .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.95f), tint.copy(alpha = 0.55f), Color(0xFF101722)))),
        contentAlignment = Alignment.Center,
    ) { Icon(mode.tileIcon(), null, tint = Color.White, modifier = Modifier.size(size * 0.52f)) }
}

@Composable
internal fun EngineMode.subtitle(): String = when (this) {
    EngineMode.XRAY_CF -> homeText("Config + SNI", "کانفیگ و SNI")
    EngineMode.TOR_WEBTUNNEL -> homeText("Tor bridges", "پل‌های تور")
    EngineMode.UAC_POW -> homeText("Proof of work", "اتصال هوشمند")
    EngineMode.UAC_DIRECT -> homeText("Direct lane", "مسیر مستقیم")
    EngineMode.FOXY -> homeText("Foxy tunnel", "تونل فاکسی")
    EngineMode.URNETWORK -> homeText("Provider network", "شبکه ارائه‌دهندگان")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LauncherHome(
    state: ConnectionState,
    onPrimaryAction: () -> Unit,
    onMenuClick: () -> Unit,
    onOpenMethod: (EngineMode) -> Unit,
    onOpenDestination: (DrawerDestination) -> Unit,
) {
    val accent = colorsFor(state).accent
    val switcher = rememberEngineSwitcher()
    val font = homeLocalizedFont()
    val pickerState = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (pickerState.value) WallpaperPickerDialog { pickerState.value = false }
    val connected = state == ConnectionState.CONNECTED
    val busy = state == ConnectionState.CONNECTING || state == ConnectionState.DISCONNECTING
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(WindowInsets.safeDrawing.asPaddingValues())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color(0x33FFFFFF)).clickable(onClick = onMenuClick),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Menu, null, tint = UacColors.TextPrimary) }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color(0x33FFFFFF)).clickable { pickerState.value = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Palette, null, tint = UacColors.TextPrimary) }
                Spacer(Modifier.width(8.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x33FFFFFF))
                        .clickable { onOpenDestination(DrawerDestination.SUPPORT) }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(homeText("Support", "حمایت"), color = UacColors.TextPrimary, fontSize = 15.sp, fontFamily = font, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Text("♥", color = Color(0xFFFF3B5C), fontSize = 16.sp)
                }
            }

            // Big widget
            val shape = RoundedCornerShape(30.dp)
            val sel = switcher.selected
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color(0x40FFFFFF))
                    .border(1.dp, Color(0x33FFFFFF), shape)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GradientMethodIcon(sel, 58.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sel.displayName(), color = UacColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = font)
                        Text(
                            if (connected) homeText("Connected", "متصل") else homeText("Last used method", "آخرین روش استفاده‌شده"),
                            color = UacColors.TextSecondary, fontSize = 13.sp, fontFamily = font,
                        )
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0x33000000)).padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            when (state) {
                                ConnectionState.CONNECTED -> homeText("Connected", "وصل")
                                ConnectionState.CONNECTING -> homeText("Connecting", "در حال اتصال")
                                ConnectionState.DISCONNECTING -> homeText("Stopping", "در حال قطع")
                                else -> homeText("Off", "قطع")
                            },
                            color = UacColors.TextPrimary, fontSize = 13.sp, fontFamily = font, fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (connected) Color(0xFF32D74B) else if (busy) Color(0xFFFFC857) else Color(0xFF8E8E93)))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.clickable(enabled = state != ConnectionState.DISCONNECTING, onClick = onPrimaryAction),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(84.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF3AA0FF), Color(0xFF0A62E8)))),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(44.dp)) }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (state == ConnectionState.DISCONNECTED || state == ConnectionState.ERROR) homeText("Connect", "اتصال") else homeText("Disconnect", "قطع"),
                            color = UacColors.TextPrimary, fontSize = 15.sp, fontFamily = font, fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(
                        if (connected) homeText("Protected through ${sel.displayName()}", "از طریق ${sel.displayName()} محافظت می‌شوی")
                        else homeText("Your last method is ready; connect with one tap.", "آخرین روش شما آماده است؛ با یک لمس وصل شوید."),
                        color = UacColors.TextPrimary.copy(alpha = 0.85f), fontSize = 15.sp, fontFamily = font, modifier = Modifier.weight(1f),
                    )
                }
                if (state != ConnectionState.DISCONNECTED) {
                    when {
                        sel.isFoxy -> FoxyConnectDetails(accent, state == ConnectionState.CONNECTING, Modifier.fillMaxWidth())
                        sel.isUrnetwork -> UrnetworkConnectDetails(accent, Modifier.fillMaxWidth())
                    }
                }
                if (connected) TrafficStatsRow(accent = accent, compact = true, modifier = Modifier.fillMaxWidth())
            }

            // Method icons, 4 per row like a launcher
            EngineMode.entries.chunked(4).forEach { rowModes ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowModes.forEach { mode ->
                        val on = mode == sel && connected
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onOpenMethod(mode) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box {
                                GradientMethodIcon(mode, 72.dp)
                                if (on) Box(
                                    Modifier.align(Alignment.TopEnd).size(14.dp).clip(CircleShape)
                                        .background(Color(0xFF32D74B)).border(2.dp, Color(0xFF0C0A08), CircleShape),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                mode.displayName(), color = UacColors.TextPrimary, fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, fontFamily = font, maxLines = 2,
                            )
                        }
                    }
                    repeat(4 - rowModes.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** One method as its own mini app: header, its own connect button, and a door to its settings. */
@Composable
internal fun MethodPage(
    mode: EngineMode,
    state: ConnectionState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: (DrawerDestination) -> Unit,
) {
    val switcher = rememberEngineSwitcher()
    val font = homeLocalizedFont()
    val tint = mode.tileColor()
    val active = switcher.selected == mode
    val connectedHere = active && state == ConnectionState.CONNECTED
    val connectingHere = active && state == ConnectionState.CONNECTING
    val accent = colorsFor(state).accent
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.22f), Color.Transparent)))) {
        Column(
            Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues())
                .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color(0x33FFFFFF)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.ArrowBack, null, tint = UacColors.TextPrimary) }
                Spacer(Modifier.weight(1f))
            }
            GradientMethodIcon(mode, 112.dp)
            Text(mode.displayName(), color = UacColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = font)
            Text(mode.subtitle(), color = UacColors.TextSecondary, fontSize = 14.sp, fontFamily = font)
            Text(
                when {
                    connectedHere -> homeText("Connected", "متصل")
                    connectingHere -> homeText("Connecting…", "در حال اتصال…")
                    state == ConnectionState.CONNECTED -> homeText("Another method is connected", "روش دیگری وصل است")
                    else -> homeText("Not connected", "متصل نیست")
                },
                color = if (connectedHere) Color(0xFF32D74B) else UacColors.TextSecondary, fontSize = 15.sp, fontFamily = font,
            )
            Box(
                Modifier.padding(top = 8.dp).size(112.dp).clip(CircleShape)
                    .background(Brush.linearGradient(if (connectedHere) listOf(Color(0xFFFF5A5F), Color(0xFFC81E3A)) else listOf(Color(0xFF3AA0FF), Color(0xFF0A62E8))))
                    .clickable(enabled = state != ConnectionState.DISCONNECTING) {
                        when {
                            connectedHere || connectingHere -> onDisconnect()
                            else -> {
                                switcher.request(mode)
                                if (state == ConnectionState.DISCONNECTED || state == ConnectionState.ERROR) onConnect()
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(56.dp)) }
            Text(
                if (connectedHere || connectingHere) homeText("Disconnect", "قطع اتصال") else homeText("Connect with ${mode.displayName()}", "اتصال با ${mode.displayName()}"),
                color = UacColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = font,
            )
            if (connectedHere) {
                when {
                    mode.isFoxy -> FoxyConnectDetails(accent, false, Modifier.fillMaxWidth())
                    mode.isUrnetwork -> UrnetworkConnectDetails(accent, Modifier.fillMaxWidth())
                }
                TrafficStatsRow(accent = accent, compact = true, modifier = Modifier.fillMaxWidth())
            }
            val shape = RoundedCornerShape(22.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(Color(0x33FFFFFF)).border(1.dp, Color(0x22FFFFFF), shape)
                    .clickable { onOpenSettings(mode.settingsPage()) }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Settings, null, tint = tint, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(homeText("${mode.displayName()} settings", "تنظیمات ${mode.displayName()}"), color = UacColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = font)
                    Text(homeText("Everything for this method", "همه تنظیمات این روش"), color = UacColors.TextSecondary, fontSize = 12.sp, fontFamily = font)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
