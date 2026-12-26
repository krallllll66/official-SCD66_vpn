// Home as a launcher: connect bar on top, every connection method as a tile below.
package com.uacspoofer.mobile.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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

private fun EngineMode.tileIcon(): ImageVector = when (this) {
    EngineMode.XRAY_CF -> Icons.Filled.Bolt
    EngineMode.TOR_WEBTUNNEL -> Icons.Filled.Security
    EngineMode.UAC_POW -> Icons.Filled.Speed
    EngineMode.UAC_DIRECT -> Icons.Filled.Route
    EngineMode.FOXY -> Icons.Filled.Pets
    EngineMode.URNETWORK -> Icons.Filled.Public
}

private fun EngineMode.tileColor(): Color = when (this) {
    EngineMode.XRAY_CF -> Color(0xFF0A84FF)
    EngineMode.TOR_WEBTUNNEL -> Color(0xFFBF5AF2)
    EngineMode.UAC_POW -> Color(0xFF32D74B)
    EngineMode.UAC_DIRECT -> Color(0xFFFF9F0A)
    EngineMode.FOXY -> Color(0xFFFF6B3D)
    EngineMode.URNETWORK -> Color(0xFF5E7CFF)
}

private fun EngineMode.settingsPage(): DrawerDestination = when (this) {
    EngineMode.XRAY_CF -> DrawerDestination.ADVANCED_SETTINGS
    EngineMode.TOR_WEBTUNNEL -> DrawerDestination.TOR_SETTINGS
    EngineMode.UAC_POW -> DrawerDestination.POW_SETTINGS
    EngineMode.UAC_DIRECT -> DrawerDestination.DIRECT_SETTINGS
    EngineMode.FOXY -> DrawerDestination.FOXY_SETTINGS
    EngineMode.URNETWORK -> DrawerDestination.URNETWORK_SETTINGS
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LauncherHome(
    state: ConnectionState,
    onPrimaryAction: () -> Unit,
    onMenuClick: () -> Unit,
    onOpenSettings: (DrawerDestination) -> Unit,
) {
    val accent = colorsFor(state).accent
    val switcher = rememberEngineSwitcher()
    val font = homeLocalizedFont()
    Box(Modifier.fillMaxSize().background(Color(0xFF000000))) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(WindowInsets.safeDrawing.asPaddingValues())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(21.dp)).clickable(onClick = onMenuClick),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Menu, null, tint = UacColors.TextPrimary) }
                Text(
                    "SCD66_vpn", Modifier.weight(1f), color = UacColors.TextPrimary, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontFamily = font,
                )
                Spacer(Modifier.size(42.dp))
            }

            // Connect bar
            val label = when (state) {
                ConnectionState.DISCONNECTED, ConnectionState.ERROR -> homeText("Connect", "اتصال")
                ConnectionState.CONNECTING -> homeText("Connecting… tap to cancel", "در حال اتصال… برای لغو بزن")
                ConnectionState.CONNECTED -> homeText("Connected · tap to disconnect", "وصل است · برای قطع بزن")
                ConnectionState.DISCONNECTING -> homeText("Disconnecting…", "در حال قطع…")
            }
            val barShape = RoundedCornerShape(22.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(barShape)
                    .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.10f))))
                    .border(1.dp, accent.copy(alpha = 0.6f), barShape)
                    .clickable(onClick = onPrimaryAction)
                    .padding(vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(label, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = font)
                Text(
                    homeText("Method: ", "روش: ") + switcher.selected.displayName(),
                    color = UacColors.TextSecondary, fontSize = 12.sp, fontFamily = font,
                )
            }

            ConnectionStatus(state = state, accent = accent)

            if (state != ConnectionState.DISCONNECTED) {
                when {
                    switcher.selected.isFoxy -> FoxyConnectDetails(accent, state == ConnectionState.CONNECTING, Modifier.fillMaxWidth())
                    switcher.selected.isUrnetwork -> UrnetworkConnectDetails(accent, Modifier.fillMaxWidth())
                }
            }
            if (state == ConnectionState.CONNECTED) {
                TrafficStatsRow(accent = accent, compact = false, modifier = Modifier.fillMaxWidth())
            }

            Text(
                homeText("Methods", "روش‌ها"), color = UacColors.TextPrimary, fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold, fontFamily = font, modifier = Modifier.padding(top = 4.dp),
            )
            EngineMode.entries.chunked(3).forEach { rowModes ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowModes.forEach { mode ->
                        val on = mode == switcher.selected
                        val tint = mode.tileColor()
                        val shape = RoundedCornerShape(20.dp)
                        Column(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(shape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(tint.copy(alpha = if (on) 0.38f else 0.16f), Color(0xFF0B0F14)),
                                    ),
                                )
                                .border(if (on) 2.dp else 1.dp, if (on) tint else tint.copy(alpha = 0.35f), shape)
                                .combinedClickable(
                                    onClick = { switcher.request(mode) },
                                    onLongClick = { onOpenSettings(mode.settingsPage()) },
                                )
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(tint.copy(alpha = if (on) 0.30f else 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) { Icon(mode.tileIcon(), null, tint = tint, modifier = Modifier.size(26.dp)) }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                mode.displayName(), color = UacColors.TextPrimary, fontSize = 12.sp,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center, fontFamily = font, maxLines = 2,
                            )
                            if (on) {
                                Spacer(Modifier.height(4.dp))
                                Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
                            }
                        }
                    }
                    repeat(3 - rowModes.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Text(
                homeText("Tap to choose · hold for the method's settings", "برای انتخاب بزن · برای تنظیمات روش نگه دار"),
                color = UacColors.TextSecondary, fontSize = 11.sp, fontFamily = font,
                modifier = Modifier.padding(bottom = 24.dp),
            )
        }
    }
}
