package com.mlmvpn.scanner.ui

import android.app.Activity
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import com.mlmvpn.scanner.R
import kotlinx.coroutines.delay

/**
 * Whether the intro has already played in THIS process.
 *
 * It has to live outside the composition. `remember` inside setContent is reset by anything that
 * recreates the activity -- coming back to a backgrounded app the system has since torn down, a
 * configuration change, our own recreate() after a language or theme switch -- so the animation
 * replayed on returns that were not launches at all. A plain object field survives every one of
 * those and is cleared by the only event that should replay it: the process actually ending.
 */
object IntroState {
    @Volatile var played: Boolean = false
}

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val exit = remember { Animatable(1f) }
    val edge = Color(0xFF092A43)

    // Status and navigation bars are away while the intro plays, and come back with the app.
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        bars?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { bars?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    val gif = remember {
        runCatching {
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(context.resources, R.raw.splash))
        }.getOrNull()
    }

    LaunchedEffect(Unit) {
        (gif as? AnimatedImageDrawable)?.apply { repeatCount = 0; start() }
        delay(if (gif == null) 0L else 3400L)
        exit.animateTo(0f, tween(300))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exit.value)
            .background(edge)
            // The app is already composed underneath; its buttons must not take these touches.
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        // The whole frame is shown (cropping 16:9 to a phone would cut the name off), and its top
        // and bottom melt into the background so there is no visible band.
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setImageDrawable(gif)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to edge,
                        0.22f to edge.copy(alpha = 0f),
                        0.88f to edge.copy(alpha = 0f),
                        1f to edge,
                    )
                )
            )
        }
    }
}
