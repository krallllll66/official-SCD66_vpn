// Frosted glass surface adapted from the GPL-3.0 licensed mlmvpn project (see NOTICE.md).
package com.uacspoofer.mobile.ui

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** Size of the app window in pixels, set once at the root so glass panels can sample the wallpaper. */
internal val LocalWindowSizePx = compositionLocalOf { IntSize.Zero }

@Composable
internal fun Modifier.frostedGlass(shape: Shape): Modifier {
    val window = LocalWindowSizePx.current
    val backdrop = rememberFrostedBackdrop(widthPx = window.width, heightPx = window.height)
    val tint = Color.Black.copy(alpha = 0.34f)
    val wash = Color.White.copy(alpha = 0.08f)
    val rim = Color.White.copy(alpha = 0.15f)
    val haze = (Wallpapers.blur / 100f) * 0.42f
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { origin = it.positionInWindow() }
        .clip(shape)
        .drawBehind {
            val image = backdrop
            if (image != null && window.width > 0 && window.height > 0 && image.width > 0 && image.height > 0) {
                val sx = image.width.toFloat() / window.width
                val sy = image.height.toFloat() / window.height
                val srcX = (origin.x * sx).toInt().coerceIn(0, image.width - 1)
                val srcY = (origin.y * sy).toInt().coerceIn(0, image.height - 1)
                val srcW = (size.width * sx).toInt().coerceAtLeast(1).coerceAtMost(image.width - srcX)
                val srcH = (size.height * sy).toInt().coerceAtLeast(1).coerceAtMost(image.height - srcY)
                drawImage(
                    image = image,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(srcW, srcH),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    filterQuality = FilterQuality.High,
                )
                drawRect(tint)
                drawRect(wash)
                if (haze > 0f) drawRect(Color.Black.copy(alpha = haze))
            } else {
                drawRect(Color(0xFF1C1C1E).copy(alpha = 0.92f))
            }
        }
        .border(0.7.dp, rim, shape)
}
