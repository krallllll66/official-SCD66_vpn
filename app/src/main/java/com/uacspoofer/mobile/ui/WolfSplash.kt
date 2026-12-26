// Opening animation: the wolf runs toward the screen, then the app shows its home.
package com.uacspoofer.mobile.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val FRAME_COUNT = 30
private const val FRAME_MS = 95L

@Composable
internal fun WolfSplash(onFinished: () -> Unit) {
    val context = LocalContext.current
    var frames by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    var index by remember { mutableStateOf(0) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        frames = withContext(Dispatchers.IO) {
            (0 until FRAME_COUNT).mapNotNull { i ->
                val id = context.resources.getIdentifier("splash_f%02d".format(i), "drawable", context.packageName)
                if (id == 0) null else runCatching { BitmapFactory.decodeResource(context.resources, id)?.asImageBitmap() }.getOrNull()
            }
        }
        if (frames.isEmpty()) { onFinished(); return@LaunchedEffect }
        for (i in frames.indices) { index = i; delay(FRAME_MS) }
        delay(450)
        fade.animateTo(0f, androidx.compose.animation.core.tween(350))
        onFinished()
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF05020A)).alpha(fade.value), contentAlignment = Alignment.Center) {
        frames.getOrNull(index)?.let {
            Image(it, null, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
        }
    }
}
