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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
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
internal fun GradientMethodIcon(mode: EngineMode, size: Dp, modifier: Modifier = Modifier) {
    val tint = mode.tileColor()
    val shape = RoundedCornerShape(percent = 26)
    Box(
        modifier
            .size(size)
            .shadow(6.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(tint, Color.White, 0.18f), lerp(tint, Color.Black, 0.14f)))),
        contentAlignment = Alignment.Center,
    ) { Icon(mode.tileIcon(), null, tint = Color.White, modifier = Modifier.size(size * 0.54f)) }
}

@Composable
private fun DockIcon(icon: ImageVector, tint: Color, size: Dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(percent = 26)
    Box(
        Modifier.size(size).shadow(6.dp, shape, clip = false).clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(tint, Color.White, 0.18f), lerp(tint, Color.Black, 0.14f))))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.5f)) }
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
    val switcher = rememberEngineSwitcher()
    val font = homeLocalizedFont()
    val pickerState = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (pickerState.value) WallpaperPickerDialog { pickerState.value = false }
    val connected = state == ConnectionState.CONNECTED
    val busy = state == ConnectionState.CONNECTING || state == ConnectionState.DISCONNECTING
    val sel = switcher.selected
    val glowColor = if (connected) Color(0xFF34C759) else if (busy) Color(0xFFFF9F0A) else Color(0xFF0A84FF)
    val widgetShape = RoundedCornerShape(26.dp)
    Column(
        Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).frostedGlass(CircleShape).clickable(onClick = onMenuClick),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Menu, null, tint = Color.White) }
            Spacer(Modifier.weight(1f))
            Text("SCD66_vpn", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = font)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(38.dp))
        }

        // Connection widget
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(10.dp, widgetShape, clip = false)
                .frostedGlass(widgetShape)
                .background(Brush.radialGradient(listOf(glowColor.copy(alpha = if (connected) 0.28f else 0.12f), Color.Transparent), radius = 700f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GradientMethodIcon(sel, 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(sel.displayName(), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, fontFamily = font)
                    Text(
                        if (connected) homeText("Connected", "متصل") else if (busy) homeText("Connecting", "در حال اتصال") else homeText("Last method used", "آخرین روش استفاده‌شده"),
                        color = Color.White.copy(alpha = 0.72f), fontSize = 12.5.sp, fontFamily = font,
                    )
                }
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (connected) Color(0xFF34C759) else if (busy) Color(0xFFFF9F0A) else Color(0xFF8E8E93)))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (connected) homeText("Connected", "متصل") else if (busy) homeText("Connecting", "در حال اتصال") else homeText("Off", "قطع"),
                        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = font,
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    if (connected) {
                        TrafficStatsRow(accent = glowColor, compact = true, modifier = Modifier.fillMaxWidth())
                    } else {
                        Text(
                            if (busy) homeText("Connecting…", "در حال برقراری اتصال…") else homeText("Your last method is ready; one tap connects it.", "آخرین روش شما آماده است؛ با یک لمس وصل شوید."),
                            color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp, lineHeight = 20.sp, fontFamily = font,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier.size(64.dp).shadow(8.dp, CircleShape, clip = false).clip(CircleShape)
                        .background(Brush.verticalGradient(if (connected) listOf(Color(0xFF3DDC6B), Color(0xFF1FA44A)) else if (busy) listOf(Color(0xFFFFB340), Color(0xFFE08600)) else listOf(Color(0xFF3AA0FF), Color(0xFF0A62E8))))
                        .clickable(enabled = state != ConnectionState.DISCONNECTING, onClick = onPrimaryAction),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            }
        }

        // Method icons
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 18.dp)) {
            val cols = 4
            val gap = 10.dp
            val cell = (maxWidth - gap * (cols - 1)) / cols
            val tile = cell * 0.80f
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                EngineMode.entries.chunked(cols).forEach { rowModes ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        rowModes.forEach { mode ->
                            val on = mode == sel && connected
                            Column(
                                Modifier.width(cell).clip(RoundedCornerShape(16.dp)).clickable { onOpenMethod(mode) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box {
                                    GradientMethodIcon(mode, tile)
                                    if (on) Box(
                                        Modifier.align(Alignment.TopStart).size(12.dp).clip(CircleShape)
                                            .background(Color(0xFF0B0B0C)).padding(2.dp).clip(CircleShape).background(Color(0xFF34C759)),
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    mode.displayName(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center, fontFamily = font, maxLines = 2,
                                    style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.65f), androidx.compose.ui.geometry.Offset(0f, 1f), 4f)),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dock
        val dockShape = RoundedCornerShape(30.dp)
        Row(
            Modifier.padding(bottom = 8.dp, top = 6.dp).fillMaxWidth().frostedGlass(dockShape).padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
        ) {
            DockIcon(Icons.Filled.Settings, Color(0xFF8E8E93), 54.dp) { onOpenDestination(DrawerDestination.SETTINGS) }
            DockIcon(Icons.Filled.Description, Color(0xFF30B0C7), 54.dp) { onOpenDestination(DrawerDestination.LIVE_LOGS) }
            DockIcon(Icons.Filled.Palette, Color(0xFFAF52DE), 54.dp) { pickerState.value = true }
            DockIcon(Icons.Filled.Favorite, Color(0xFFFF375F), 54.dp) { onOpenDestination(DrawerDestination.SUPPORT) }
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
                Modifier.fillMaxWidth().frostedGlass(shape)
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
