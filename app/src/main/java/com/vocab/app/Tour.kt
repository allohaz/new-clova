package com.vocab.app

import androidx.compose.animation.core.tween
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

object Tour {
    val rects = mutableStateMapOf<Int, Rect>()
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    val req = HashMap<Int, androidx.compose.foundation.relocation.BringIntoViewRequester>()
    var step by mutableStateOf(-1)
    var inner by mutableStateOf(-1)
    fun start() { step = 0 }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun Modifier.tourTarget(id: Int): Modifier = composed {
    val r = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    androidx.compose.runtime.DisposableEffect(r) {
        Tour.req[id] = r
        onDispose { if (Tour.req[id] === r) Tour.req.remove(id) }
    }
    this
        .bringIntoViewRequester(r)
        .onGloballyPositioned { Tour.rects[id] = it.boundsInWindow() }
}

private class TStep(val id: Int, val title: String, val text: String)

private val STEPS = listOf(
    TStep(0, "Профиль", "Ваш аватар. Нажмите — откроются уровень, награды и смена аватарки."),
    TStep(1, "Настройки", "Размер урока, напоминание, голос и резервная копия."),
    TStep(2, "Серия", "Сколько дней подряд вы учитесь. Нажмите — откроется календарь."),
    TStep(3, "Уровень", "За верные ответы идёт XP. Растёте в уровне — открываете награды."),
    TStep(4, "Урок", "Главная кнопка. Слова и повторения подберутся сами."),
    TStep(8, "Повторить", "Слова, которые пора освежить. Число на плитке показывает, сколько их накопилось."),
    TStep(9, "Блиц", "Минута на быстрые ответы. Побейте свой рекорд, слова при этом не теряются."),
    TStep(10, "Режимы", "Свой урок: выберите типы заданий и источник слов, например только ошибки."),
    TStep(5, "Темы", "Слова по темам: можно учить всё сразу или одну тему."),
    TStep(6, "Словарь", "Все слова с примерами. Здесь можно искать и добавлять свои."),
    TStep(7, "Прогресс", "Что уже выучено и где бывают ошибки. Серия засчитывается только за пройденный урок.")
)

fun pinStreakWidget(ctx: android.content.Context) {
    try {
        val mgr = AppWidgetManager.getInstance(ctx)
        if (Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(ctx, StreakWidget::class.java), null, null)
        } else {
            Toast.makeText(ctx, "Задержите палец на рабочем столе → Виджеты → «Слова»", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(ctx, "Задержите палец на рабочем столе → Виджеты → «Слова»", Toast.LENGTH_LONG).show()
    }
}

@Composable
fun TourOverlay(onLesson: () -> Unit, onOpen: (Int) -> Unit = {}) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val st = Tour.step
    if (st < 0) return
    if (st >= STEPS.size) {
        SoftDialog(
            "Всё готово!", "Добавьте виджет на главный экран: лисёнок будет напоминать про урок. Место выберете сами.",
            "Добавить виджет", "Позже", "🦊",
            { Tour.step = -1; Store.finishTour(); pinStreakWidget(ctx) },
            { Tour.step = -1; Store.finishTour() }
        )
        return
    }
    val step = STEPS[st]
    var origin by remember { mutableStateOf(Offset.Zero) }
    var h by remember { mutableStateOf(0f) }
    val target = Tour.rects[step.id]
    val dens = LocalDensity.current
    androidx.compose.runtime.LaunchedEffect(st) {
        kotlinx.coroutines.delay(150)
        try { Tour.req[step.id]?.bringIntoView() } catch (e: Exception) { }
    }
    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow(); h = it.size.height.toFloat() }
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        val pad = with(dens) { (if (step.id in 5..7) 1.dp else 8.dp).toPx() }
        val tl by androidx.compose.animation.core.animateFloatAsState((target?.left ?: 0f) - origin.x - pad, tween(380), label = "l")
        val tt by androidx.compose.animation.core.animateFloatAsState((target?.top ?: 0f) - origin.y - pad, tween(380), label = "t")
        val tr by androidx.compose.animation.core.animateFloatAsState((target?.right ?: 0f) - origin.x + pad, tween(380), label = "r")
        val tb by androidx.compose.animation.core.animateFloatAsState((target?.bottom ?: 0f) - origin.y + pad, tween(380), label = "b")
        Canvas(Modifier.fillMaxSize()) {
            val path = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                if (target != null) {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(tl, tt, tr, tb), androidx.compose.ui.geometry.CornerRadius(20.dp.toPx())))
                }
            }
            drawPath(path, Color.Black.copy(alpha = 0.7f))
        }
        val below = target == null || (target.center.y - origin.y) < h / 2
        val gap = with(dens) { 14.dp.toPx() }
        val topPad = if (below && target != null) with(dens) { (tb + gap).toDp() }.coerceAtLeast(0.dp) else 0.dp
        val botPad = if (!below && target != null) with(dens) { (h - tt + gap).toDp() }.coerceAtLeast(0.dp) else 0.dp
        Column(
            Modifier
                .align(if (below) Alignment.TopCenter else Alignment.BottomCenter)
                .padding(top = topPad, bottom = botPad)
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(cs.surface)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            androidx.compose.animation.Crossfade(st, animationSpec = tween(250), label = "tc") { s ->
                val sp = STEPS[s.coerceIn(0, STEPS.size - 1)]
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${s + 1} из ${STEPS.size}", fontSize = 12.sp, color = cs.primary, fontWeight = FontWeight.Bold)
                    Text(sp.title, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = cs.onSurface)
                    Text(sp.text, fontSize = 15.sp, color = cs.onSurfaceVariant, lineHeight = 21.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { Tour.step = -1; Store.finishTour() }) { Text("Пропустить") }
                Box(Modifier.weight(1f)) {
                    BigButton(if (st == STEPS.size - 1) "Готово" else "Дальше") { Tour.step = st + 1 }
                }
            }
        }
    }
}

private val INNER = listOf(
    "Это профиль. Сверху аватарка (нажмите, чтобы выбрать эмодзи, фото из галереи или снимок камерой), ниже уровень, ближайшие награды, достижения с уровнями от бронзы до алмаза и статистика.",
    "Это настройки. Здесь размер урока, напоминание со своим временем, звуки с пробой, голос озвучки (женский, мужской, свой), резервная копия в файл, оформление и сброс, который можно отменить."
)

@Composable
fun InnerTourBanner(kind: Int, onNext: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }.background(Color.Black.copy(alpha = 0.55f))) {
        Column(
            modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth()
                .clip(RoundedCornerShape(22.dp)).background(cs.surface).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(if (kind == 0) "Профиль" else "Настройки", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = cs.onSurface)
            Text(INNER[kind.coerceIn(0, 1)], fontSize = 15.sp, color = cs.onSurfaceVariant, lineHeight = 21.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onNext) { Text("Понятно, дальше", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
