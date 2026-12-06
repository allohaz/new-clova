package com.vocab.app

import androidx.compose.ui.composed
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun okBg(): Color = if (LocalDark.current) Color(0xFF1F4D36) else Color(0xFFCDEFD9)

@Composable
fun badBg(): Color = if (LocalDark.current) Color(0xFF5A2A22) else Color(0xFFF6D3CB)

@Composable
fun okText(): Color = if (LocalDark.current) Color(0xFF6FD39B) else Color(0xFF1F7A4C)

fun statusColor(st: Int, outline: Color): Color = when (st) {
    2 -> Green
    1 -> Amber
    else -> outline
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), modifier,
        fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun Tag(text: String) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(cs.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
    }
}

@Composable
fun BigButton(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val edge = if (filled) cs.primary.copy(red = cs.primary.red * 0.72f, green = cs.primary.green * 0.72f, blue = cs.primary.blue * 0.72f) else cs.outline
    val shape = RoundedCornerShape(18.dp)
    val src = remember { MutableInteractionSource() }
    val pressed = src.collectIsPressedAsState().value
    val sc = animateFloatAsState(if (pressed) 0.965f else 1f, spring(dampingRatio = 0.55f, stiffness = 650f), label = "bs").value
    val lift = animateDpAsState(if (pressed) 1.dp else 4.dp, spring(dampingRatio = 0.7f, stiffness = 800f), label = "bl").value
    Box(
        modifier.fillMaxWidth()
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .clip(shape)
            .background(if (enabled) edge else cs.outline.copy(alpha = 0.6f))
    ) {
        if (filled) {
            Button(
                { Sfx.tap(); onClick() },
                Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(bottom = lift),
                enabled = enabled,
                shape = shape,
                interactionSource = src,
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
            ) {
                Text(text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        } else {
            OutlinedButton(
                { Sfx.tap(); onClick() },
                Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(bottom = lift),
                enabled = enabled,
                shape = shape,
                interactionSource = src,
                border = BorderStroke(2.dp, cs.outline),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = cs.surface, contentColor = cs.onSurface)
            ) {
                Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Мягкое диалоговое окно с кнопками в нашем стиле. */
@Composable
fun SoftDialog(
    title: String,
    text: String,
    okText: String,
    cancelText: String? = "Отмена",
    emoji: String? = null,
    onOk: () -> Unit,
    onCancel: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    androidx.compose.ui.window.Dialog(onDismissRequest = onCancel) {
        androidx.compose.foundation.layout.Column(
            Modifier.clip(RoundedCornerShape(28.dp)).background(cs.surface).padding(22.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (emoji != null) Text(emoji, fontSize = 44.sp)
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(text, fontSize = 15.sp, color = cs.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 21.sp)
            BigButton(okText) { onOk() }
            if (cancelText != null) BigButton(cancelText, filled = false) { onCancel() }
        }
    }
}

@Composable
fun resIdOf(name: String): Int {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    return remember(name) { ctx.resources.getIdentifier(name, "drawable", ctx.packageName) }
}

@Composable
fun Bar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    height: Dp = 8.dp
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(color)
        )
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var m = modifier
        .clip(RoundedCornerShape(22.dp))
        .background(cs.surface)
        .border(2.dp, cs.outline, RoundedCornerShape(22.dp))
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        content()
    }
}

@Composable
fun StatusDot(st: Int) {
    Box(
        Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(statusColor(st, MaterialTheme.colorScheme.outline))
    )
}

@Composable
fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
}

fun disp(w: Word): String = if (Store.showStress) w.s else w.w

fun pluralWords(n: Int): String = Reminder.plural(n)


@Composable
fun Ring(
    progress: Float,
    diameter: Dp,
    color: Color,
    track: Color,
    stroke: Dp = 10.dp,
    content: @Composable () -> Unit
) {
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter)) {
            val sw = stroke.toPx()
            val arc = Size(this.size.width - sw, this.size.height - sw)
            val off = Offset(sw / 2, sw / 2)
            drawArc(track, 0f, 360f, false, off, arc, style = Stroke(sw, cap = StrokeCap.Round))
            val sweep = 360f * progress.coerceIn(0f, 1f)
            if (sweep > 0f) drawArc(color, -90f, sweep, false, off, arc, style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

fun loadPhoto(ctx: android.content.Context): androidx.compose.ui.graphics.ImageBitmap? = try {
    android.graphics.BitmapFactory.decodeFile(java.io.File(ctx.filesDir, "avatar.jpg").path)?.asImageBitmap()
} catch (e: Exception) {
    null
}

fun savePhoto(ctx: android.content.Context, uri: android.net.Uri): Boolean {
    try {
        val opts = android.graphics.BitmapFactory.Options()
        opts.inJustDecodeBounds = true
        ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > 800) sample *= 2
        val o2 = android.graphics.BitmapFactory.Options()
        o2.inSampleSize = sample
        val bmp = ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o2) }
            ?: return false
        val side = minOf(bmp.width, bmp.height)
        val sq = android.graphics.Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
        val out = android.graphics.Bitmap.createScaledBitmap(sq, 384, 384, true)
        java.io.FileOutputStream(java.io.File(ctx.filesDir, "avatar.jpg")).use {
            out.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it)
        }
        return true
    } catch (e: Exception) {
        return false
    }
}

@Composable
fun Avatar(diameter: Dp, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val av = Store.avatar
    val rv = Store.photoRev
    val bmp = remember(av, rv) { if (av == "photo") loadPhoto(ctx) else null }
    var m = modifier.size(diameter).clip(CircleShape).background(cs.primary)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m, contentAlignment = Alignment.Center) {
        if (bmp != null) {
            androidx.compose.foundation.Image(
                bmp, contentDescription = null, modifier = Modifier.size(diameter),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        } else if (av.startsWith("i:")) {
            val id = resIdOf("av_" + av.substring(2))
            if (id != 0) Image(painterResource(id), null, Modifier.size(diameter), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        } else if (av.startsWith("e:")) {
            Text(av.substring(2), fontSize = (diameter.value * 0.52f).sp)
        } else {
            val ch = Store.name.trim().firstOrNull()?.uppercase() ?: "☺"
            Text(ch, fontWeight = FontWeight.ExtraBold, fontSize = (diameter.value * 0.45f).sp, color = cs.onPrimary)
        }
    }
}

@Composable
fun Chip(text: String, bg: Color, fg: Color) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = fg)
    }
}


/** Нажимаемый элемент, который слегка проседает под пальцем. */
fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed = src.collectIsPressedAsState().value
    val sc = animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.6f, stiffness = 700f), label = "pr").value
    this
        .graphicsLayer { scaleX = sc; scaleY = sc }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}
