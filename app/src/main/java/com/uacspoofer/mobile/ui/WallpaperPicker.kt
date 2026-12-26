package com.uacspoofer.mobile.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Background chooser: simple colour presets, a photo from the gallery and a blur level. */
@Composable
internal fun WallpaperPickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val font = homeLocalizedFont()
    val persian = LocalHomePersian.current
    var failed by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { CustomWallpaper.save(context, uri) }
            if (ok) { Wallpapers.select(context, Wallpapers.CUSTOM_ID); failed = false } else failed = true
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(26.dp)).background(Color(0xF2141418)).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(if (persian) "پس‌زمینه" else "Background", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, fontFamily = font)
            Wallpapers.PRESETS.chunked(5).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { p ->
                        val on = Wallpapers.current == p.id
                        Box(
                            Modifier.size(52.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(p.blobs.first().color, p.base)))
                                .border(if (on) 3.dp else 1.dp, if (on) Color.White else Color(0x44FFFFFF), CircleShape)
                                .clickable { Wallpapers.select(context, p.id) },
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x22FFFFFF))
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (persian) "انتخاب عکس از گالری" else "Choose a photo from the gallery", color = Color.White, fontSize = 15.sp, fontFamily = font, modifier = Modifier.weight(1f))
            }
            if (failed) Text(if (persian) "عکس باز نشد" else "Could not open the photo", color = Color(0xFFFF6B6B), fontSize = 12.sp, fontFamily = font)
            if (CustomWallpaper.exists(context)) {
                Text(
                    if (persian) "حذف عکس" else "Remove photo", color = Color(0xFFFF8A80), fontSize = 14.sp, fontFamily = font,
                    modifier = Modifier.clickable {
                        CustomWallpaper.clear(context)
                        if (Wallpapers.current == Wallpapers.CUSTOM_ID) Wallpapers.select(context, Wallpapers.DEFAULT_ID)
                    },
                )
            }
            Text(if (persian) "میزان تاری" else "Blur", color = Color.White, fontSize = 14.sp, fontFamily = font)
            Slider(
                value = Wallpapers.blur.toFloat(), valueRange = 0f..100f,
                onValueChange = { Wallpapers.setBlur(context, it.toInt()) },
            )
            Text(
                if (persian) "بستن" else "Close", color = Color(0xFF64B5FF), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = font,
                modifier = Modifier.align(Alignment.End).clickable(onClick = onDismiss).padding(6.dp),
            )
        }
    }
}
