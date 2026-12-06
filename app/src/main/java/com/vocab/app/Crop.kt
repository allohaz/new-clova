package com.vocab.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

fun decodeBitmap(ctx: Context, uri: Uri): Bitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
    var sample = 1
    while (o.outWidth / sample > 1400) sample *= 2
    val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
} catch (e: Exception) { null }

fun saveAvatarBitmap(ctx: Context, bmp: Bitmap): Boolean = try {
    val out = Bitmap.createScaledBitmap(bmp, 384, 384, true)
    java.io.FileOutputStream(java.io.File(ctx.filesDir, "avatar.jpg")).use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    true
} catch (e: Exception) { false }

@Composable
fun CropDialog(bmp: Bitmap, onDone: (Bitmap) -> Unit, onCancel: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val vp = 280.dp
    val v = with(LocalDensity.current) { vp.toPx() }
    val base = v / minOf(bmp.width, bmp.height)
    var zoom by remember { mutableStateOf(1f) }
    var ox by remember { mutableStateOf(0f) }
    var oy by remember { mutableStateOf(0f) }
    val img = remember(bmp) { bmp.asImageBitmap() }
    fun clamp() {
        val sc = base * zoom
        val mx = maxOf(0f, (bmp.width * sc - v) / 2)
        val my = maxOf(0f, (bmp.height * sc - v) / 2)
        ox = ox.coerceIn(-mx, mx)
        oy = oy.coerceIn(-my, my)
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier.clip(RoundedCornerShape(24.dp)).background(cs.surface).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            Text("Выберите область", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = cs.onSurface)
            Text("Двигайте и масштабируйте двумя пальцами", fontSize = 12.sp, color = cs.onSurfaceVariant)
            Canvas(
                Modifier.size(vp).clip(RoundedCornerShape(12.dp)).background(Color.Black)
                    .pointerInput(bmp) {
                        detectTransformGestures { _, pan, z, _ ->
                            zoom = (zoom * z).coerceIn(1f, 5f)
                            ox += pan.x; oy += pan.y
                            clamp()
                        }
                    }
            ) {
                val sc = base * zoom
                val dw = (bmp.width * sc).toInt()
                val dh = (bmp.height * sc).toInt()
                drawImage(
                    img,
                    dstOffset = IntOffset(((size.width - dw) / 2 + ox).toInt(), ((size.height - dh) / 2 + oy).toInt()),
                    dstSize = IntSize(dw, dh)
                )
                val path = androidx.compose.ui.graphics.Path().apply {
                    fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                    addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                    addOval(androidx.compose.ui.geometry.Rect(Offset(0f, 0f), size))
                }
                drawPath(path, Color.Black.copy(alpha = 0.55f))
                drawCircle(Color.White, radius = size.width / 2, style = Stroke(3f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCancel) { Text("Отмена") }
                TextButton(onClick = {
                    val sc = base * zoom
                    val side = (v / sc).toInt().coerceAtMost(minOf(bmp.width, bmp.height)).coerceAtLeast(16)
                    val cx = bmp.width / 2f - ox / sc
                    val cy = bmp.height / 2f - oy / sc
                    val x = (cx - side / 2f).toInt().coerceIn(0, bmp.width - side)
                    val y = (cy - side / 2f).toInt().coerceIn(0, bmp.height - side)
                    onDone(Bitmap.createBitmap(bmp, x, y, side, side))
                }) { Text("Готово", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
