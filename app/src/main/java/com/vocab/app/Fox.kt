package com.vocab.app

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

private const val FOX_N = 93
/** Лис: крутится пальцем и по нажатию, дышит, подпрыгивает при bounceKey. */
@Composable
fun FoxMascot(modifier: Modifier = Modifier, height: Dp = 200.dp, interactive: Boolean = true, bounceKey: Int = 0) {
    val scope = rememberCoroutineScope()
    val angle = remember { Animatable(0f) }
    val jump = remember { Animatable(0f) }
    val inf = rememberInfiniteTransition(label = "fox")
    val breath by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse), label = "b"
    )
    LaunchedEffect(bounceKey) {
        if (bounceKey > 0) {
            jump.snapTo(0f)
            jump.animateTo(1f, tween(170))
            jump.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
        }
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ids = remember { IntArray(FOX_N) { ctx.resources.getIdentifier("fox_r" + it.toString().padStart(2, '0'), "drawable", ctx.packageName) } }
    val ang = ((angle.value % 360f) + 360f) % 360f
    val pos = ang / 360f * FOX_N
    val i0 = pos.toInt() % FOX_N
    val i1 = (i0 + 1) % FOX_N
    val frac = pos - pos.toInt()
    var idleHop by remember { mutableStateOf(0) }
    LaunchedEffect(interactive) {
        if (!interactive) return@LaunchedEffect
        kotlinx.coroutines.delay(4000)
        while (true) {
            if (!angle.isRunning && kotlin.math.abs(angle.value) < 1f) { jump.animateTo(0.4f, tween(180)); jump.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) }
            kotlinx.coroutines.delay(9000L + (idleHop++ % 3) * 1500L)
        }
    }
    val w = height * 0.73f
    Box(
        modifier.size(w, height)
            .then(
                if (interactive) Modifier
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dx ->
                            scope.launch { angle.snapTo(angle.value - dx * 0.5f) }
                        }
                    }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        scope.launch {
                            // возвращаем лиса лицом к зрителю, докручивая вперёд до целого оборота
                            val cur = angle.value
                            val target = (Math.floor((cur - 0.01f) / 360.0) + 1).toFloat() * 360f
                            val dist = (target - cur).coerceAtLeast(40f)
                            angle.animateTo(cur + dist, tween((500 + dist / 360f * 900).toInt(), easing = androidx.compose.animation.core.FastOutSlowInEasing))
                            angle.snapTo(0f)
                        }
                    }
                else Modifier
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            Modifier.align(Alignment.BottomCenter).width(w * 0.55f).height(height * 0.05f)
                .graphicsLayer { alpha = 0.18f - 0.08f * jump.value }
                .clip(CircleShape).background(Color.Black)
        )
        val lay: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {
            transformOrigin = TransformOrigin(0.5f, 1f)
            val b = sin(breath * Math.PI).toFloat()
            scaleY = 1f + 0.025f * b + 0.12f * jump.value
            scaleX = 1f - 0.012f * b - 0.05f * jump.value
            translationY = -size.height * 0.18f * jump.value
        }
        Image(
            painterResource(ids[i0]), null, contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer { lay() }
        )
        if (frac > 0.05f) Image(
            painterResource(ids[i1]), null, contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer { lay(); alpha = frac }
        )
    }
}

/** Лис иногда выглядывает из-за края экрана (отдельные картинки: слева, справа, снизу). */
@Composable
fun FoxPeekOverlay(key: Any, modifier: Modifier = Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ids = remember { listOf("fox_peek_l", "fox_peek_r", "fox_peek_b").map { ctx.resources.getIdentifier(it, "drawable", ctx.packageName) } }
    val slide = remember { Animatable(0f) }
    var spot by remember { mutableStateOf(1) }
    val inf = rememberInfiniteTransition(label = "peek")
    val sway by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1400, easing = androidx.compose.animation.core.FastOutSlowInEasing), RepeatMode.Reverse), label = "s")
    LaunchedEffect(key) {
        slide.snapTo(0f)
        kotlinx.coroutines.delay(12000L)
        var n = 0
        while (true) {
            spot = intArrayOf(1, 0, 2, 1, 2, 0)[n % 6]; n++
            slide.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 140f))
            kotlinx.coroutines.delay(2800L)
            slide.animateTo(0f, tween(500))
            kotlinx.coroutines.delay(45000L + (n % 3) * 15000L)
        }
    }
    val id = ids[spot]
    if (id == 0) return
    val align = when (spot) { 0 -> Alignment.CenterStart; 1 -> Alignment.CenterEnd; else -> Alignment.BottomCenter }
    val w = if (spot == 2) 120.dp else 92.dp
    val pad = 0.dp
    Box(modifier.fillMaxSize(), contentAlignment = align) {
        Image(
            painterResource(id), null,
            modifier = Modifier.padding(bottom = pad).width(w)
                .graphicsLayer {
                    val away = 1f - slide.value
                    when (spot) {
                        0 -> translationX = -away * size.width
                        1 -> translationX = away * size.width
                        else -> translationY = away * size.height
                    }
                    if (spot == 2) translationX = sway * 6f else translationY = sway * 4f
                },
            contentScale = ContentScale.FillWidth
        )
    }
}
