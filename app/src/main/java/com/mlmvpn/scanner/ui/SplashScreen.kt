package com.mlmvpn.scanner.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
    // The first frame is the bare backdrop of the animation: stretched over the whole screen it
    // carries the picture up to the top and down to the bottom edge.
    val backdrop = remember {
        runCatching {
            context.resources.openRawResource(R.raw.splash).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }

    LaunchedEffect(Unit) {
        (gif as? AnimatedImageDrawable)?.apply { repeatCount = 0; start() }
        delay(if (gif == null) 0L else 3400L)
        exit.animateTo(0f, tween(300))
        onFinished()
    }

    AndroidView(
        factory = { ctx -> IntroView(ctx, gif, backdrop) },
        modifier = Modifier
            .fillMaxSize()
            .alpha(exit.value)
            .background(edge)
            // The app is already composed underneath; its buttons must not take these touches.
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    )
}

/**
 * The animation is 16:9 and the phone is not. Filling the height would cut the name off, so the
 * frame is enlarged only as far as the logo and name stay well inside the width, and its top and
 * bottom dissolve into the backdrop.
 */
private class IntroView(context: Context, private val art: Drawable?, private val backdrop: Bitmap?) : View(context) {
    private val fade = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)

    init { art?.callback = this }

    override fun verifyDrawable(who: Drawable) = who === art || super.verifyDrawable(who)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        backdrop?.let { canvas.drawBitmap(it, null, RectF(0f, 0f, w, h), smooth) }
        val d = art ?: return
        val aw = d.intrinsicWidth.toFloat()
        val ah = d.intrinsicHeight.toFloat()
        if (aw <= 0f || ah <= 0f) return
        // 2.25 x the width keeps the middle 44% of the frame on screen; the logo is 37% of it.
        val scale = if (h > w) minOf(w * 2.25f / aw, h / ah) else maxOf(w / aw, h / ah)
        val dw = aw * scale
        val dh = ah * scale
        val left = (w - dw) / 2f
        val top = (h - dh) / 2f
        val layer = canvas.saveLayer(0f, top, w, top + dh, null)
        d.setBounds(left.toInt(), top.toInt(), (left + dw).toInt(), (top + dh).toInt())
        d.draw(canvas)
        fade.shader = LinearGradient(
            0f, top, 0f, top + dh,
            intArrayOf(0, -1, -1, 0), floatArrayOf(0f, 0.2f, 0.93f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, top, w, top + dh, fade)
        canvas.restoreToCount(layer)
    }
}
