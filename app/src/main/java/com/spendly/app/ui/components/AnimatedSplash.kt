package com.spendly.app.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.spendly.app.R
import kotlinx.coroutines.delay

/** Exact background colour of the splash artwork, so the GIF has no visible edges. */
val SplashBackground = Color(0xFF0E1726)

private const val FULL_ANIMATION_MS = 3_100L
private const val SHORT_HOLD_MS = 350L

/**
 * Pana's animated splash (coins drop and stack, the "Pana" wordmark fades in).
 *
 * - [full] = true (first launch): plays the whole 3 s animation once; tap anywhere to skip.
 * - [full] = false (every later launch): shows only the final frame while the app loads,
 *   so daily opens stay fast (~1 s).
 * - Android 8.0–8.1 can't decode animated GIFs natively, so they always get the final frame.
 *
 * Calls [onFinished] once, after the animation (or hold) AND when [ready] (data loaded).
 */
@Composable
fun AnimatedSplash(full: Boolean, ready: Boolean, onFinished: () -> Unit) {
    val canAnimate = full && Build.VERSION.SDK_INT >= 28
    val finish by rememberUpdatedState(onFinished)
    var skipped by remember { mutableStateOf(false) }
    var minTimeDone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(if (canAnimate) FULL_ANIMATION_MS else SHORT_HOLD_MS)
        minTimeDone = true
    }
    LaunchedEffect(ready, minTimeDone, skipped) {
        if (ready && (minTimeDone || skipped)) finish()
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(SplashBackground)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { skipped = true },
        contentAlignment = Alignment.Center,
    ) {
        // 9:16 artwork shown at its natural proportions, no wider than 420dp so it stays sharp on tablets.
        val w = if (maxWidth < 420.dp) maxWidth else 420.dp
        val frame = Modifier.width(w).aspectRatio(360f / 640f)
        if (canAnimate) {
            AndroidView(
                modifier = frame,
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        val drawable = runCatching {
                            ImageDecoder.decodeDrawable(ImageDecoder.createSource(ctx.resources, R.raw.splash_anim))
                        }.getOrNull()
                        if (drawable is AnimatedImageDrawable) {
                            drawable.repeatCount = 0 // play once, then rest on the last frame
                            setImageDrawable(drawable)
                            drawable.start()
                        } else {
                            setImageResource(R.drawable.splash_final)
                        }
                    }
                },
            )
        } else {
            Box(frame) { Image(painterResource(R.drawable.splash_final), contentDescription = "Pana", modifier = Modifier.fillMaxSize()) }
        }
    }
}
