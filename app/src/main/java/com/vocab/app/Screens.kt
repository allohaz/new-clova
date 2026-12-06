package com.vocab.app

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------- Главная

fun daysWord(n: Int): String {
    val m100 = n % 100
    val m10 = n % 10
    return when {
        m100 in 11..14 -> "дней"
        m10 == 1 -> "день"
        m10 in 2..4 -> "дня"
        else -> "дней"
    }
}

/** текущая неделя с понедельника: буква, занимались ли, сегодня ли, будущий ли день */
private class DayDot(val letter: String, val done: Boolean, val today: Boolean, val future: Boolean)

private fun weekDots(): List<DayDot> {
    val letters = listOf("П", "В", "С", "Ч", "П", "С", "В")
    val t = (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7
    return (0..6).map { i ->
        val off = t - i
        DayDot(letters[i], off >= 0 && Store.dayCount(off) > 0, i == t, off < 0)
    }
}

@Composable
fun FunDialog(
    emoji: String,
    title: String,
    text: String,
    okText: String,
    cancelText: String,
    onOk: () -> Unit,
    onCancel: () -> Unit
) {
    SoftDialog(title, text, okText, cancelText, emoji, onOk, onCancel)
}

@Composable
fun HomeScreen(
    onLesson: () -> Unit,
    onReview: () -> Unit,
    onBlitz: () -> Unit,
    onSetup: () -> Unit,
    onDetail: (String) -> Unit,
    onSettings: () -> Unit,
    onProfile: () -> Unit
) {
    @Suppress("UNUSED_VARIABLE") val rev = Store.rev
    val cs = MaterialTheme.colorScheme
    AwardCelebration()
    var showLeague by remember { mutableStateOf(false) }
    if (showLeague) LeagueDialog { showLeague = false }
    val now = System.currentTimeMillis()
    val due = remember(rev) { Data.words.count { Store.isDue(it.w, now) } }
    val wod = remember { Data.wordOfDay() }
    val streak = Store.streak()
    val doneToday = Store.today() > 0
    val level = Store.level()
    val next = Levels.nextReward(level)
    var dlg by remember { mutableStateOf(0) }
    val lp by androidx.compose.animation.core.animateFloatAsState(
        Store.levelProgress(), androidx.compose.animation.core.tween(700), label = "lp"
    )

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(46.dp, onProfile, Modifier.tourTarget(0))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (Store.name.isBlank()) "Слова" else "Привет, ${Store.name}!",
                        fontFamily = Serif, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface
                    )
                }
                IconButton(onClick = onSettings, modifier = Modifier.tourTarget(1)) {
                    Icon(Icons.Filled.Settings, contentDescription = "Настройки", tint = cs.onSurface)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FoxMascot(height = 150.dp)
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(cs.surface)
                        .border(2.dp, cs.outline, RoundedCornerShape(20.dp)).padding(14.dp)
                ) {
                    Text(
                        when {
                            !doneToday && streak > 0 -> "Пора пройти урок — серия $streak ${daysWord(streak)} ждёт"
                            !doneToday && due > 0 -> "Накопилось слов на повтор: $due"
                            doneToday -> Store.g("Сегодня ты уже молодец", "Сегодня ты уже умница")
                            else -> "Начнём с короткого урока"
                        },
                        fontSize = 15.sp, color = cs.onSurface, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp
                    )
                }
            }
        }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .tourTarget(2)
                    .background(if (streak > 0) Coral.copy(alpha = 0.14f) else cs.surface)
                    .border(1.5.dp, if (streak > 0) Coral.copy(alpha = 0.55f) else cs.outline, RoundedCornerShape(24.dp))
                    .pressable { if (streak > 0) dlg = 3 else onLesson() }
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    androidx.compose.foundation.Image(
                        androidx.compose.ui.res.painterResource(resIdOf(if (streak > 0) "streak_on" else "streak_off")), null, Modifier.size(44.dp)
                    )
                    Column {
                        Text(
                            if (streak > 0) "$streak ${daysWord(streak)} подряд" else "Серия не начата",
                            fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface
                        )
                        Text(
                            when {
                                doneToday -> "Сегодня уже засчитано. Так держать!"
                                streak > 0 -> "Позанимайтесь сегодня, чтобы не потерять серию"
                                else -> "Пройдите урок, и серия начнётся"
                            },
                            fontSize = 13.sp, color = cs.onSurfaceVariant
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (d in weekDots()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (d.done) Coral else cs.surfaceVariant.copy(alpha = if (d.future) 0.5f else 1f))
                                    .border(if (d.today) 2.dp else 0.dp, cs.onSurface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (d.done) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Text(d.letter, fontSize = 11.sp, color = cs.onSurfaceVariant, fontWeight = if (d.today) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .tourTarget(3)
                    .background(cs.primaryContainer)
                    .clickable(onClick = onProfile)
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(Modifier.pressable { showLeague = true }) {
                    Ring(lp, 78.dp, cs.primary, cs.surface, 9.dp) {
                        val lg = resIdOf("league_${leagueOf(level) + 1}")
                        if (lg != 0) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(lg), null, Modifier.size(44.dp))
                        else Text("$level", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("${Levels.title(level)} · ур. $level · ${LEAGUE_NAMES[leagueOf(level)]}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = cs.onSurface)
                    Text(
                        "До уровня ${level + 1}: ${Levels.toNext(Store.xp)} XP",
                        fontSize = 13.sp, color = cs.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.clickable { dlg = 4 }) {
                        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(resIdOf("xp_coin")), null, Modifier.size(16.dp))
                        Text("Что такое XP?", fontSize = 12.sp, color = cs.primary)
                    }
                    if (next != null) {
                        Text("Откроется: ${next.second}", fontSize = 12.sp, color = cs.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
        if (Store.tutorial) item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(cs.primary.copy(alpha = 0.14f)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("🎓", fontSize = 30.sp)
                Column {
                    Text("Обучающий урок", fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                    Text("Два слова и подсказки к каждому заданию. Займёт пару минут.", fontSize = 13.sp, color = cs.onSurfaceVariant)
                }
            }
        }
        item { BigButton(if (Store.tutorial) "Начать обучающий урок" else "Начать урок", Modifier.tourTarget(4)) { onLesson() } }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeTile("Повторить", if (due > 0) "$due" else "—", Color(0xFFF2A93B), "ic_mode_review", Modifier.weight(1f).tourTarget(8)) { dlg = 1 }
                HomeTile("Блиц", "${Store.blitzBest}", Color(0xFFEF6C3A), "ic_mode_blitz", Modifier.weight(1f).tourTarget(9)) { dlg = 2 }
                HomeTile("Режимы", "", Color(0xFFB0713F), "ic_mode_modes", Modifier.weight(1f).tourTarget(10), onSetup)
            }
        }
        item { NextAwardCard(onProfile) }
        if (wod != null) {
            item {
                val col = blockColor(wod.block)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.surface)
                        .border(1.dp, cs.outline, RoundedCornerShape(22.dp))
                        .clickable { onDetail(wod.w) }
                ) {
                    Box(Modifier.width(8.dp).height(88.dp).background(col))
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("СЛОВО ДНЯ", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, color = col)
                        Text(disp(wod), fontFamily = Serif, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                        Text(wod.m, fontSize = 14.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    if (dlg == 3) StreakCalendar { dlg = 0 }
    if (dlg == 4) SoftDialog(
        "Зачем нужен XP", "XP — очки опыта: +10 за верный ответ, +5 за новое слово, бонус за урок без ошибок.\n\nС ростом уровня открываются цвета, аватарки, лиги и звания. На повторения слов XP не влияет.",
        "Понятно", null, "✨", { dlg = 0 }, { dlg = 0 }
    )
    if (dlg == 1) {
        FunDialog(
            "🔁", "Повторим слова?",
            if (due > 0) "Пора освежить слов: $due. Пара минут сейчас — и они запомнятся надолго."
            else "Срочных слов нет, но можно освежить уже выученное.",
            "Давай!", "Не сейчас", { dlg = 0; onReview() }, { dlg = 0 }
        )
    }
    if (dlg == 2) {
        FunDialog(
            "⚡", "Блиц на 60 секунд",
            "Отвечайте на вопросы как можно быстрее. Ваш рекорд: ${Store.blitzBest}. Готовы побить его?",
            "Поехали!", "Позже", { dlg = 0; onBlitz() }, { dlg = 0 }
        )
    }
}

@Composable
fun HomeTile(title: String, value: String, color: Color, icon: String, modifier: Modifier, onClick: () -> Unit) {
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed = src.collectIsPressedAsState().value
    val sc by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) 0.96f else 1f, androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 650f), label = "tsc"
    )
    val lift by androidx.compose.animation.core.animateDpAsState(
        if (pressed) 1.dp else 5.dp, androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 800f), label = "tl"
    )
    val edge = Color(color.red * 0.7f, color.green * 0.7f, color.blue * 0.7f)
    Box(
        modifier
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .clip(RoundedCornerShape(20.dp))
            .background(edge)
            .clickable(interactionSource = src, indication = null) { Sfx.tap(); onClick() }
    ) {
        Column(
            Modifier.fillMaxWidth().padding(bottom = lift).clip(RoundedCornerShape(20.dp)).background(color)
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val iid = resIdOf(icon)
            if (iid != 0) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(iid), null, Modifier.size(44.dp))
            if (value.isNotEmpty()) Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, softWrap = false)
            Text(
                title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.92f),
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatBox(value: String, label: String, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surface)
            .border(1.dp, cs.outline, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(value, fontFamily = Serif, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
        Text(label, fontSize = 12.sp, color = cs.onSurfaceVariant)
    }
}


// ---------------------------------------------------------------- Темы

@Composable
fun ThemesScreen(onOpen: (Set<String>) -> Unit, onLearn: (Set<String>) -> Unit) {
    @Suppress("UNUSED_VARIABLE") val rev = Store.rev
    val cs = MaterialTheme.colorScheme
    val now = System.currentTimeMillis()
    val byBlock = remember(Data.words.size) { Data.words.groupBy { it.block } }
    val ids = remember(byBlock) { Blocks.order.filter { byBlock.containsKey(it) } }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Темы", fontFamily = Serif, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                Text(
                    "${Data.words.size} слов · ${ids.size} тем. Выберите тему или учите всё сразу.",
                    fontSize = 14.sp, color = cs.onSurfaceVariant
                )
            }
        }
        item {
            BlockCard("Все темы", Data.words, now, MaterialTheme.colorScheme.primary, { onOpen(ids.toSet()) }, { onLearn(ids.toSet()) }, "🌈", "all")
        }
        items(ids, key = { it }) { id ->
            val list = byBlock[id] ?: emptyList()
            BlockCard(Blocks.name(id), list, now, blockColor(id), { onOpen(setOf(id)) }, { onLearn(setOf(id)) }, BLOCK_ICONS[id] ?: "✨", id)
        }
    }
}

val BLOCK_ICONS = mapOf(
    "literature" to "📖", "science" to "🔬", "it" to "💻", "talk" to "💬", "business" to "💼",
    "mind" to "🧠", "art" to "🎨", "law" to "⚖️", "health" to "🩺", "rare" to "💎",
    "old" to "🏺", "world" to "🌍", "life" to "🏠", "my" to "⭐"
)

@Composable
fun BlockCard(title: String, list: List<Word>, now: Long, col: Color, onOpen: () -> Unit, onLearn: () -> Unit, icon: String = "✨", iconKey: String = "") {
    val cs = MaterialTheme.colorScheme
    val revNow = Store.rev
    val learned = remember(list, revNow) { list.count { Store.status(it.w) == 2 } }
    val due = remember(list, revNow) { list.count { Store.isDue(it.w, now) } }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cs.surface)
            .border(2.dp, col.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .pressable(onOpen)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val bid = resIdOf("b_$iconKey")
        if (bid != 0) {
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(bid), null, Modifier.size(60.dp))
        } else Box(Modifier.size(56.dp).clip(CircleShape).background(col.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Text(icon, fontSize = 28.sp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
            Bar(if (list.isEmpty()) 0f else learned.toFloat() / list.size, color = col, track = col.copy(alpha = 0.15f))
            Text(
                "$learned из ${list.size}" + if (due > 0) " · повтор: $due" else "",
                fontSize = 12.sp, color = cs.onSurfaceVariant
            )
        }
        TextButton(onClick = onLearn) { Text("Учить", fontWeight = FontWeight.ExtraBold, color = col) }
    }
}

// ---------------------------------------------------------------- Словарь

@Composable
fun DictionaryScreen(onDetail: (String) -> Unit, onAdd: () -> Unit) {
    val rev = Store.rev
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) }
    var cat by remember { mutableStateOf("") }
    val catIds = remember(Data.words.size) { Blocks.order.filter { id -> Data.words.any { it.block == id } } }
    val filters = listOf("Все", "Новые", "Учу", "Выучено", "Ошибки", "Избранное", "Мои")
    val list = remember(query, filter, cat, rev, Data.words) {
        val q = query.trim().lowercase()
        Data.words.filter { w ->
            val okF = when (filter) {
                1 -> Store.isNew(w.w)
                2 -> Store.status(w.w) == 1
                3 -> Store.status(w.w) == 2
                4 -> Store.isTrouble(w.w)
                5 -> Store.isFav(w.w)
                6 -> w.block == "my"
                else -> true
            }
            okF && (cat.isEmpty() || w.block == cat) && (q.isEmpty() || w.w.contains(q) || w.m.lowercase().contains(q) || w.sy.any { it.contains(q) })
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Словарь", fontFamily = Serif, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Поиск по ${Data.words.size} словам") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters.size) { i ->
                    FilterChip(selected = filter == i, onClick = { filter = i }, label = { Text(filters[i]) })
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { FilterChip(selected = cat.isEmpty(), onClick = { cat = "" }, label = { Text("Все темы") }) }
                items(catIds.size) { i ->
                    val id = catIds[i]
                    FilterChip(selected = cat == id, onClick = { cat = if (cat == id) "" else id }, label = { Text((BLOCK_ICONS[id] ?: "") + " " + Blocks.name(id)) })
                }
            }
            Text("Слов: ${list.size}", modifier = Modifier.padding(start = 20.dp, top = 6.dp), color = cs.onSurfaceVariant, fontSize = 12.sp)
            if (list.isEmpty()) {
                Text(
                    "Ничего не найдено", modifier = Modifier.padding(20.dp),
                    color = cs.onSurfaceVariant, fontSize = 15.sp
                )
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 90.dp)) {
                items(list, key = { it.w }) { w ->
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onDetail(w.w) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MasteryDots(Store.mastery(w.w), if (Store.status(w.w) == 2) Green else Amber)
                            Column(Modifier.weight(1f)) {
                                Text(disp(w), fontFamily = Serif, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                                Text(w.m, fontSize = 13.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(Blocks.name(w.block), fontSize = 11.sp, color = blockColor(w.block), maxLines = 1)
                            }
                            if (Store.isFav(w.w)) {
                                Icon(Icons.Filled.Favorite, contentDescription = "В избранном", tint = cs.error, modifier = Modifier.size(18.dp))
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(cs.outline.copy(alpha = 0.4f))
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = cs.secondary,
            contentColor = cs.onSecondary
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Добавить слово")
        }
    }
}

// ---------------------------------------------------------------- Прогресс

@Composable
fun ProgressScreen(onDetail: (String) -> Unit, onFixMistakes: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val rev = Store.rev
    val cs = MaterialTheme.colorScheme
    val words = Data.words
    val total = words.size
    val learned = words.count { Store.status(it.w) == 2 }
    val learning = words.count { Store.status(it.w) == 1 }
    val fresh = total - learned - learning
    val ok = Store.totalOk()
    val bad = Store.totalBad()
    val acc = if (ok + bad == 0) 0 else ok * 100 / (ok + bad)
    val mistakes = words.filter { Store.isTrouble(it.w) }
        .sortedByDescending { Store.bad(it.w) }.take(10)
    val byBlock = words.groupBy { it.block }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Прогресс", fontFamily = Serif, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("$learned", fontFamily = Serif, fontSize = 60.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                    Text("из $total слов выучено", fontSize = 15.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(cs.surfaceVariant)
                ) {
                    if (learned > 0) Box(Modifier.weight(learned.toFloat()).fillMaxSize().background(Green))
                    if (learning > 0) Box(Modifier.weight(learning.toFloat()).fillMaxSize().background(Amber))
                    if (fresh > 0) Box(Modifier.weight(fresh.toFloat()).fillMaxSize())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Legend(Green, "Выучено $learned")
                    Legend(Amber, "Учу $learning")
                    Legend(cs.outline, "Новые $fresh")
                }
                Text(
                    "Слово считается выученным, когда вы вспомнили его 4 раза подряд с растущими интервалами. Выученные слова всё равно возвращаются на повторение: через 7, 14, 30 и 60 дней.",
                    fontSize = 12.sp, color = cs.onSurfaceVariant, lineHeight = 17.sp
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("${Store.streak()}", "серия, дней", Modifier.weight(1f))
                StatBox("${Store.bestStreak()}", "лучшая серия", Modifier.weight(1f))
                StatBox("$acc%", "точность", Modifier.weight(1f))
            }
        }
        item {
            val xs = (6 downTo 0).map { Store.xpDay(it) }
            val mx = (xs.maxOrNull() ?: 0).coerceAtLeast(1)
            val letters = listOf("П", "В", "С", "Ч", "П", "С", "В")
            val dow = (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cs.surface)
                    .border(2.dp, cs.outline, RoundedCornerShape(24.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Неделя: ${xs.sum()} XP", fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    xs.forEachIndexed { i, v ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.weight(1f)) {
                            Box(
                                Modifier.width(22.dp).height((6 + 60 * v / mx).dp).clip(RoundedCornerShape(8.dp))
                                    .background(if (v > 0) cs.primary else cs.surfaceVariant)
                            )
                            Text(letters[(dow - 6 + i + 7) % 7], fontSize = 11.sp, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Активность за 5 недель")
                Heatmap()
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("По темам")
                for (id in Blocks.order) {
                    val list = byBlock[id] ?: continue
                    val l = list.count { Store.status(it.w) == 2 }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            Text(Blocks.name(id), modifier = Modifier.weight(1f), fontSize = 14.sp, color = cs.onSurface)
                            Text("$l/${list.size}", fontSize = 13.sp, color = cs.onSurfaceVariant)
                        }
                        Bar(l.toFloat() / list.size, color = Green, height = 6.dp)
                    }
                }
            }
        }
        if (mistakes.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Слова, в которых вы ошибались")
                    for (w in mistakes) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onDetail(w.w) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(disp(w), modifier = Modifier.weight(1f), fontFamily = Serif, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                            Text("ошибок: ${Store.bad(w.w)}", fontSize = 13.sp, color = cs.error)
                        }
                    }
                    BigButton("Учить ошибки") { onFixMistakes() }
                }
            }
        }
    }
}

@Composable
fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun Heatmap() {
    val cs = MaterialTheme.colorScheme
    val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    val wd = (dow + 5) % 7
    val todayPos = 28 + wd
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (n in listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")) {
                Text(n, Modifier.weight(1f), fontSize = 11.sp, color = cs.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        for (week in 0 until 5) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (d in 0 until 7) {
                    val pos = week * 7 + d
                    val offset = todayPos - pos
                    val c = if (offset < 0) 0 else Store.dayCount(offset)
                    val color = when {
                        offset < 0 -> Color.Transparent
                        c == 0 -> cs.surfaceVariant
                        c < 5 -> Color(0xFFFFF0A0)
                        c < 15 -> Yellow
                        else -> Green
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(color)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Настройка урока

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    preBlocks: Set<String>,
    onBack: () -> Unit,
    onStart: (Set<Mode>, Set<String>, Int, Source, String) -> Unit
) {
    @Suppress("UNUSED_VARIABLE") val rev = Store.rev
    val cs = MaterialTheme.colorScheme
    val ids = Blocks.order.filter { id -> Data.words.any { it.block == id } }
    val fixed = preBlocks.isNotEmpty()
    val allModes = Mode.values().filter { it != Mode.CARD }
    var modes by remember { mutableStateOf((Quiz.WORD_MODES + Mode.MATCH).toSet()) }
    var blocks by remember { mutableStateOf(if (fixed) preBlocks else ids.toSet()) }
    var len by remember { mutableStateOf(Store.lessonLen.let { if (it < 10) 10 else it }) }
    var source by remember { mutableStateOf(Source.SMART) }
    val now = System.currentTimeMillis()
    val pool = Data.words.filter { it.block in blocks }
    val due = pool.count { Store.isDue(it.w, now) }
    val fresh = pool.count { Store.isNew(it.w) }
    val accent = if (fixed && preBlocks.size == 1) blockColor(preBlocks.first()) else cs.primary
    val title = if (fixed && preBlocks.size == 1) Blocks.name(preBlocks.first()) else "Тренировка"

    Column(Modifier.fillMaxSize()) {
        TopBack(title, onBack)
        androidx.compose.foundation.rememberScrollState().let { sc ->
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(sc)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("новых слов: $fresh", accent.copy(alpha = 0.18f), cs.onSurface)
                    Chip("к повторению: $due", cs.surfaceVariant, cs.onSurface)
                }
                if (!fixed) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionTitle("Темы", Modifier.weight(1f))
                            TextButton(onClick = { blocks = ids.toSet() }) { Text("Все") }
                        }
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (id in ids) {
                                val on = id in blocks
                                val c = blockColor(id)
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (on) c else c.copy(alpha = 0.12f))
                                        .border(1.5.dp, c, RoundedCornerShape(50))
                                        .clickable { blocks = if (on) blocks - id else blocks + id }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(Blocks.name(id), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) contentOn(c) else cs.onSurface)
                                }
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Размер урока")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for ((n, name, sub) in listOf(
                            Triple(10, "Короткий", "2 новых слова"),
                            Triple(15, "Обычный", "3 новых слова"),
                            Triple(20, "Длинный", "4 новых слова")
                        )) {
                            val on = len == n
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (on) accent.copy(alpha = 0.2f) else cs.surface)
                                    .border(2.dp, if (on) accent else cs.outline, RoundedCornerShape(18.dp))
                                    .clickable { len = n }
                                    .padding(vertical = 14.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = cs.onSurface)
                                Text(sub, fontSize = 11.sp, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Какие слова брать")
                    for (s in Source.values()) {
                        val on = source == s
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (on) accent.copy(alpha = 0.2f) else cs.surface)
                                .border(2.dp, if (on) accent else cs.outline, RoundedCornerShape(16.dp))
                                .clickable { source = s }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(s.title, fontWeight = FontWeight.Bold, color = cs.onSurface)
                                Text(s.desc, fontSize = 12.sp, color = cs.onSurfaceVariant)
                            }
                            if (on) Icon(Icons.Filled.Check, contentDescription = null, tint = accent)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle("Типы заданий", Modifier.weight(1f))
                        TextButton(onClick = { modes = allModes.toSet() }) { Text("Все") }
                    }
                    for (pair in allModes.chunked(2)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (m in pair) {
                                val on = m in modes
                                val c = modeColor(m)
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .heightIn(min = 76.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (on) c.copy(alpha = 0.18f) else cs.surface)
                                        .border(2.dp, if (on) c else cs.outline, RoundedCornerShape(16.dp))
                                        .clickable { modes = if (on) modes - m else modes + m }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(m.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = cs.onSurface)
                                    Text(m.desc, fontSize = 11.sp, color = cs.onSurfaceVariant, lineHeight = 14.sp)
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        Box(Modifier.padding(20.dp)) {
            BigButton("Начать", enabled = modes.isNotEmpty() && blocks.isNotEmpty()) {
                onStart(modes, blocks, len, source, title)
            }
        }
    }
}


// ---------------------------------------------------------------- Карточка слова

@Composable
fun DetailScreen(id: String, onBack: () -> Unit, onLearn: (Word) -> Unit) {
    @Suppress("UNUSED_VARIABLE") val rev = Store.rev
    val cs = MaterialTheme.colorScheme
    val w = Data.byId[id]
    if (w == null) {
        LaunchedEffect(id) { onBack() }
        return
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmWordReset by remember { mutableStateOf(false) }
    val st = Store.status(w.w)
    val p = Store.peek(w.w)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = cs.onSurface)
            }
            Box(Modifier.weight(1f))
            if (Tts.available()) {
                IconButton(onClick = { Tts.speak(w.w) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Озвучить", tint = cs.onSurface)
                }
            }
            IconButton(onClick = { Store.toggleFav(w.w) }) {
                if (Store.isFav(w.w)) Icon(Icons.Filled.Favorite, contentDescription = "Убрать из избранного", tint = cs.error)
                else Icon(Icons.Filled.FavoriteBorder, contentDescription = "В избранное", tint = cs.onSurface)
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(disp(w), fontFamily = Serif, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tag(w.p)
                        Tag(LANG_NAMES[w.l] ?: w.l)
                        Tag(Blocks.name(w.block))
                    }
                }
            }
            item { WordDetails(w) }
            item {
                Panel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusDot(st)
                        Text(
                            when (st) {
                                2 -> "Выучено"
                                1 -> "Учу"
                                else -> "Новое слово"
                            },
                            fontWeight = FontWeight.Bold, color = cs.onSurface
                        )
                    }
                    Text(
                        "Верных ответов: ${p?.ok ?: 0} · ошибок: ${p?.bad ?: 0}. Повтор: ${Store.dueLabel(w.w)}.",
                        fontSize = 13.sp, color = cs.onSurfaceVariant
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton("Учить это слово") { onLearn(w) }
                    BigButton("Я уже знаю это слово", filled = false) { Store.markLearned(w.w) }
                    TextButton(onClick = { Store.report(w.w) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (Store.isReported(w.w)) "✓ Отмечено: ошибка в слове" else "Сообщить об ошибке (ударение, значение)", color = cs.onSurfaceVariant)
                    }
                    TextButton(onClick = { confirmWordReset = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Сбросить прогресс по слову", color = cs.onSurfaceVariant)
                    }
                    if (Store.hasUndo) TextButton(onClick = { Store.undoReset() }, modifier = Modifier.fillMaxWidth()) {
                        Text("↩ Отменить последний сброс", color = cs.primary)
                    }
                    if (w.block == "my") {
                        TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Удалить слово", color = cs.error)
                        }
                    }
                }
            }
        }
    }
    if (confirmWordReset) SoftDialog(
        "Сбросить слово?", "Прогресс по «${w.w}» обнулится, слово снова станет новым. Это можно отменить кнопкой «Отменить последний сброс».",
        "Сбросить", "Отмена", "🔄", { confirmWordReset = false; Store.resetWord(w.w) }, { confirmWordReset = false }
    )
    if (confirmDelete) SoftDialog(
        "Удалить слово?", "«${w.w}» удалится из ваших слов навсегда. Вернуть его не получится.",
        "Удалить", "Отмена", "🗑️", { confirmDelete = false; Store.removeCustom(w.w); onBack() }, { confirmDelete = false }
    )
}

// ---------------------------------------------------------------- Своё слово

@Composable
fun AddWordScreen(onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var w by remember { mutableStateOf("") }
    var m by remember { mutableStateOf("") }
    var ex by remember { mutableStateOf("") }
    var u by remember { mutableStateOf("") }
    val eW = Validate.word(w)
    val eM = Validate.meaning(m, w)
    val eE = Validate.example(ex, w)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = cs.onSurface)
            }
            Text("Своё слово", fontFamily = Serif, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Встретили незнакомое слово? Добавьте его, и оно попадёт в уроки вместе с остальными.",
                    fontSize = 14.sp, color = cs.onSurfaceVariant
                )
            }
            item {
                OutlinedTextField(value = w, onValueChange = { w = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Слово (одно)") },
                    isError = eW != null, supportingText = { if (eW != null) Text(eW) })
            }
            item {
                OutlinedTextField(value = m, onValueChange = { m = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Значение") },
                    isError = eM != null, supportingText = { if (eM != null) Text(eM) })
            }
            item {
                OutlinedTextField(value = ex, onValueChange = { ex = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Пример (необязательно)") },
                    supportingText = { if (eE != null) Text(eE) })
            }
            item {
                OutlinedTextField(value = u, onValueChange = { u = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Где применяется (необязательно)") })
            }
            item {
                BigButton("Сохранить", enabled = w.isNotBlank() && m.isNotBlank() && eW == null && eM == null) {
                    Store.addCustom(w.trim().lowercase(), m.trim(), ex.trim(), u.trim())
                    onBack()
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Итог урока

@Composable
fun MasteryDots(level: Int, color: Color = Green) {
    val cs = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        for (i in 1..5) {
            Box(
                Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (i <= level) color else cs.outline)
            )
        }
    }
}

@Composable
fun ResultScreen(
    res: SessionResult,
    onClose: () -> Unit,
    onRetryWrong: (List<String>) -> Unit,
    onDetail: (String) -> Unit,
    onNext: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val blitz = res.score >= 0
    val acc = if (res.total == 0) 0 else res.correct * 100 / res.total
    val anim = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        anim.animateTo(
            (if (blitz) res.score else acc).toFloat(),
            androidx.compose.animation.core.tween(900)
        )
    }
    val lvAnim by androidx.compose.animation.core.animateFloatAsState(
        Store.levelProgress(), androidx.compose.animation.core.tween(900), label = "lv"
    )
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                FoxMascot(height = 180.dp, bounceKey = 1)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (blitz) "Блиц завершён" else if (res.wrong.isEmpty()) "Безупречно!" else "Урок пройден",
                    fontSize = 15.sp, color = cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (blitz) "${anim.value.toInt()}" else "${anim.value.toInt()}%",
                    fontFamily = Serif, fontSize = 72.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface
                )
                Text(
                    if (blitz) "правильных ответов за минуту. Рекорд: ${Store.blitzBest}"
                    else "${res.correct} из ${res.total} верно" + if (res.newWords > 0) " · новых слов: ${res.newWords}" else "",
                    fontSize = 15.sp, color = cs.onSurfaceVariant
                )
                if (!blitz && res.xp > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("+${res.xp} XP", cs.primary, cs.onPrimary)
                    }
                }
            }
        }
        if (!blitz) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ResultTile("xp_coin", "+${res.xp}", "XP", Amber, Modifier.weight(1f))
                    ResultTile("emb_3", "$acc%", "точность", Green, Modifier.weight(1f))
                    ResultTile("emb_1", "${res.bestCombo}", "подряд верно", Coral, Modifier.weight(1f))
                }
            }
        }
        if (!blitz && res.xp > 0) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cs.primaryContainer)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (res.levelTo > res.levelFrom) {
                        Text("🎉 Новый уровень: ${res.levelTo}", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = cs.onSurface)
                        Text(Levels.title(res.levelTo), color = cs.onSurfaceVariant, fontSize = 14.sp)
                        val rw = Levels.rewardsAt(res.levelTo)
                        if (rw.isNotEmpty()) {
                            Text("Открыто: " + rw.joinToString(", "), fontWeight = FontWeight.SemiBold, color = cs.onSurface, fontSize = 14.sp)
                        }
                    } else {
                        Text("Уровень ${Store.level()} · ${Levels.title(Store.level())}", fontWeight = FontWeight.Bold, color = cs.onSurface)
                    }
                    Bar(lvAnim, color = cs.primary, track = cs.surface, height = 10.dp)
                    Text("До следующего уровня: ${Levels.toNext(Store.xp)} XP", fontSize = 12.sp, color = cs.onSurfaceVariant)
                }
            }
        }
        if (res.gains.isNotEmpty() && !blitz) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Как идёт запоминание")
                    for (g in res.gains.take(8)) {
                        val w = Data.byId[g.w] ?: continue
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs.surface)
                                .border(1.dp, cs.outline, RoundedCornerShape(14.dp))
                                .clickable { onDetail(g.w) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(disp(w), Modifier.weight(1f), fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = cs.onSurface)
                            if (g.before == 0 && g.after > 0) Text("новое", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Sky)
                            else if (g.after > g.before) Text("лучше", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Green)
                            else if (g.after < g.before) Text("повторим", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = cs.error)
                            MasteryDots(g.after, if (g.after >= 4) Green else Amber)
                        }
                    }
                }
            }
        }
        if (res.wrong.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Стоит повторить")
                    for (id in res.wrong) {
                        val w = Data.byId[id] ?: continue
                        Panel(Modifier.fillMaxWidth(), onClick = { onDetail(id) }) {
                            Text(disp(w), fontFamily = Serif, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                            Text(w.m, fontSize = 13.sp, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!blitz && onNext != null) BigButton("Следующий урок") { onNext() }
                if (res.wrong.isNotEmpty() && !blitz) {
                    BigButton("Повторить ошибки", filled = false) { onRetryWrong(res.wrong) }
                }
                BigButton("Готово", filled = blitz || onNext == null) { onClose() }
            }
        }
    }
}


// ---------------------------------------------------------------- Настройки

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onRemindChange: (Boolean) -> Unit,
    onReplayTour: () -> Unit = {},
    onExportFile: () -> Unit = {},
    onImportFile: () -> Unit = {}
) {
    @Suppress("UNUSED_VARIABLE") val rev = Store.rev
    val ctxS = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val cs = MaterialTheme.colorScheme
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    val ctx0 = androidx.compose.ui.platform.LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf<String?>(null) }
    var showTime by remember { mutableStateOf(false) }
    var backupMsg by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf(Store.ttsRate.toFloat()) }
    val voices = remember { Tts.voices() }
    var customDlg by remember { mutableStateOf(false) }
    var customPitch by remember { mutableStateOf(Store.ttsPitch.toFloat()) }
    val lenNames = mapOf(10 to "Короткий", 15 to "Обычный", 20 to "Длинный")
    val lenSub = mapOf(
        10 to "4 новых слова, они перемешаны с повторением, около 16 вопросов",
        15 to "5 новых слов, около 22 вопросов",
        20 to "6 новых слов, около 28 вопросов"
    )
    Column(Modifier.fillMaxSize()) {
        TopBack("Настройки", onBack)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item { SectionTitle("Обучение") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Размер урока", fontWeight = FontWeight.Bold, color = cs.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (n in listOf(10, 15, 20)) {
                            FilterChip(
                                selected = Store.lessonLen == n || (n == 10 && Store.lessonLen < 10),
                                onClick = { Store.setLessonLen(n) },
                                label = { Text(lenNames[n] ?: "") }
                            )
                        }
                    }
                    Text(lenSub[Store.lessonLen.coerceIn(10, 20).let { if (it <= 10) 10 else if (it <= 15) 15 else 20 }] ?: "", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    Text("Уроков можно проходить сколько угодно. Каждое новое слово проходит 6 разных заданий.", fontSize = 13.sp, color = cs.onSurfaceVariant)
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Ежедневное напоминание", fontWeight = FontWeight.Bold, color = cs.onSurface)
                            Text("Тихое уведомление без звука", fontSize = 13.sp, color = cs.onSurfaceVariant)
                        }
                        Switch(checked = Store.remind, onCheckedChange = onRemindChange)
                    }
                    if (Store.remind) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(cs.primaryContainer)
                                .clickable { showTime = true }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Время напоминания", Modifier.weight(1f), color = cs.onSurface)
                            Text("%02d:%02d".format(Store.rHour, Store.rMin), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = cs.onSurface)
                        }
                    }
                }
            }
            item { SectionTitle("Звук") }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Звуки ответов", fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text("Короткие сигналы за верный и неверный ответ", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                    Switch(checked = Store.sound, onCheckedChange = { Store.setSound(it) })
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Иконка по состоянию серии", fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text("Лис на иконке меняется: радуется, волнуется, грустит. На некоторых телефонах ярлык на рабочем столе может пропасть, тогда добавьте его заново.", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                    Switch(checked = Store.dynIcon, onCheckedChange = { Store.setDynIcon(it); StreakWidget.refresh(ctxS) })
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { Sfx.correct() }) { Text("▶ Верно") }
                    OutlinedButton(onClick = { Sfx.wrong() }) { Text("▶ Ошибка") }
                    OutlinedButton(onClick = { Sfx.finish() }) { Text("▶ Финиш") }
                }
                Text("Громкость регулируется кнопками громкости телефона (медиа).", fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Озвучка слов", fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text(
                            if (Tts.ready) "Голос телефона" else "Русский голос на телефоне не найден",
                            fontSize = 13.sp, color = cs.onSurfaceVariant
                        )
                    }
                    Switch(checked = Store.tts, onCheckedChange = { Store.setTts(it) })
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Читать новое слово вслух", fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text("Сразу при знакомстве со словом", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                    Switch(checked = Store.autoSpeak, onCheckedChange = { Store.setAutoSpeak(it) })
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Скорость речи: ${rate.toInt()}%", fontWeight = FontWeight.Bold, color = cs.onSurface)
                    androidx.compose.material3.Slider(
                        value = rate,
                        onValueChange = { rate = it },
                        onValueChangeFinished = { Store.setTtsRate(rate.toInt()); Tts.applyVoice() },
                        valueRange = 60f..120f
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Голос", fontWeight = FontWeight.Bold, color = cs.onSurface)
                    for ((name, slot) in listOf("Женский" to 0, "Мужской" to 1, "Свой" to 2)) {
                        val sel = Store.ttsSlot == slot
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) cs.primaryContainer else cs.surface)
                                .border(2.dp, if (sel) cs.primary else cs.outline, RoundedCornerShape(14.dp))
                                .clickable {
                                    if (slot == 2) customDlg = true
                                    else {
                                        Store.setVoiceSlot(slot, "", 100)
                                        Tts.applyVoice()
                                    }
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(name, color = cs.onSurface, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                                if (slot == 2) Text("Выбрать любой голос, установленный на телефоне", fontSize = 12.sp, color = cs.onSurfaceVariant)
                            }
                            if (sel) Icon(Icons.Filled.Check, contentDescription = null, tint = cs.primary)
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton("Проверить голос", filled = false, enabled = Tts.ready) { Tts.test() }
                    BigButton("Голоса в настройках телефона", filled = false) { Tts.openPhoneSettings(ctx) }
                    Text(
                        "Живее всего звучат голоса «Служб речи Google»: в настройках телефона скачайте русский голос высокого качества. Приложение использует лучший голос, который есть на устройстве.",
                        fontSize = 13.sp, color = cs.onSurfaceVariant, lineHeight = 18.sp
                    )
                }
            }
            item { SectionTitle("Помощь") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton("Добавить виджет серии на экран", filled = false) { pinStreakWidget(ctx0) }
                    BigButton("Показать обучение заново", filled = false) { onReplayTour() }
                }
            }
            item { SectionTitle("Данные") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Резервная копия нужна при переустановке приложения: тогда прогресс стирается.",
                        fontSize = 13.sp, color = cs.onSurfaceVariant, lineHeight = 18.sp
                    )
                    BigButton("Сохранить резервную копию в файл", filled = false) { onExportFile() }
                    BigButton("Восстановить из файла", filled = false) { onImportFile() }
                    BigButton("Скопировать резервную копию", filled = false) {
                        clip.setText(androidx.compose.ui.text.AnnotatedString(Store.exportBackup()))
                        backupMsg = "Скопировано. Вставьте в заметки или отправьте себе в мессенджер."
                    }
                    BigButton("Восстановить из буфера обмена", filled = false) {
                        val t = clip.getText()?.text ?: ""
                        if (t.trim().startsWith("VOCAB1:")) confirmImport = t else backupMsg = "В буфере нет резервной копии."
                    }
                    if (backupMsg.isNotEmpty()) Text(backupMsg, fontSize = 13.sp, color = cs.primary, fontWeight = FontWeight.SemiBold)
                    Text("Всего слов: ${Data.words.size}", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    BigButton("Скопировать список ошибок в словах (${Store.reportCount})", filled = false) {
                        clip.setText(androidx.compose.ui.text.AnnotatedString("Ошибки в словах:\n" + Store.reportsText()))
                        backupMsg = if (Store.reportCount == 0) "Список пуст: отмечайте слова кнопкой «Сообщить об ошибке» в карточке слова." else "Список скопирован. Отправьте его мне."
                    }
                    BigButton("Скопировать отчёт для разработчика", filled = false) {
                        val r = "Модель: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}, " +
                            "плотность ${ctx0.resources.displayMetrics.density}, шрифт ${ctx0.resources.configuration.fontScale}, " +
                            "слов ${Data.words.size}, уроков ${Store.lessons}, серия ${Store.streak()}"
                        clip.setText(androidx.compose.ui.text.AnnotatedString(r))
                        backupMsg = "Отчёт скопирован. Отправьте его разработчику."
                    }
                    TextButton(onClick = { confirmReset = true }) {
                        Text("Сбросить весь прогресс", color = cs.error)
                    }
                    if (Store.hasUndo) TextButton(onClick = { if (Store.undoReset()) backupMsg = "Сброс отменён." }) {
                        Text("↩ Отменить последний сброс", color = cs.primary)
                    }
                }
            }
        }
    }
    if (customDlg) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { customDlg = false }) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(cs.surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Свой голос", fontFamily = Serif, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                if (voices.isEmpty()) {
                    Text("Русские голоса не найдены. Установите «Службы речи Google» и скачайте русский голос.", fontSize = 14.sp, color = cs.onSurfaceVariant)
                    BigButton("Открыть настройки голосов", filled = false) { Tts.openPhoneSettings(ctx) }
                } else {
                    for (v in voices.take(8)) {
                        val sel = Store.ttsSlot == 2 && Store.ttsVoice == v.name
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) cs.primaryContainer else cs.surfaceVariant)
                                .clickable {
                                    Store.setVoiceSlot(2, v.name, customPitch.toInt())
                                    Tts.applyVoice()
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(Tts.voiceLabel(v), Modifier.weight(1f), fontSize = 14.sp, color = cs.onSurface)
                            if (sel) Icon(Icons.Filled.Check, contentDescription = null, tint = cs.primary)
                        }
                    }
                    Text("Тон голоса: ${customPitch.toInt()}%", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    androidx.compose.material3.Slider(
                        value = customPitch,
                        onValueChange = { customPitch = it },
                        onValueChangeFinished = {
                            Store.setVoiceSlot(2, if (Store.ttsVoice.isEmpty()) voices.first().name else Store.ttsVoice, customPitch.toInt())
                            Tts.applyVoice()
                        },
                        valueRange = 50f..150f
                    )
                }
                BigButton("Готово") { customDlg = false }
            }
        }
    }
    if (showTime) {
        val ts = androidx.compose.material3.rememberTimePickerState(Store.rHour, Store.rMin, true)
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showTime = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                Modifier
                    .padding(20.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Когда напоминать?", fontFamily = Serif, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                androidx.compose.material3.TimePicker(state = ts)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton("Отмена", Modifier.weight(1f), filled = false) { showTime = false }
                    BigButton("Готово", Modifier.weight(1f)) {
                        Store.setRemindTime(ts.hour, ts.minute)
                        Reminder.schedule(ctx)
                        showTime = false
                    }
                }
            }
        }
    }
    if (confirmReset) SoftDialog(
        "Сбросить прогресс?", "Обнулятся слова, XP, серия и статистика. Свои слова останутся. Можно вернуть кнопкой «Отменить сброс» в настройках.",
        "Сбросить", "Отмена", "⚠️", { confirmReset = false; Store.resetAll() }, { confirmReset = false }
    )
    if (confirmImport != null) SoftDialog(
        "Восстановить копию?", "Текущий прогресс заменится данными из копии. Это можно отменить кнопкой «Отменить сброс».",
        "Восстановить", "Отмена", "📥",
        { val t = confirmImport ?: ""; confirmImport = null; backupMsg = if (Store.importBackup(t)) "Прогресс восстановлен." else "Не удалось: это не резервная копия." },
        { confirmImport = null }
    )
}


@Composable
fun StreakCalendar(onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var off by remember { mutableStateOf(0) }
    val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, off) }
    val months = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH)
    val lead = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val len = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val todayCal = Calendar.getInstance()
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.clip(RoundedCornerShape(24.dp)).background(cs.surface).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { off-- }) { Text("‹", fontSize = 22.sp) }
                Text("${months[m]} $y", Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                TextButton(onClick = { if (off < 0) off++ }, enabled = off < 0) { Text("›", fontSize = 22.sp) }
            }
            Row(Modifier.fillMaxWidth()) {
                for (l in listOf("П", "В", "С", "Ч", "П", "С", "В")) Text(l, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
            val rows = (lead + len + 6) / 7
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val d = r * 7 + c - lead + 1
                        Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                            if (d in 1..len) {
                                val key = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                val act = Store.activeOn(key)
                                val isToday = off == 0 && d == todayCal.get(Calendar.DAY_OF_MONTH)
                                Box(
                                    Modifier.fillMaxSize().clip(CircleShape)
                                        .background(if (act) Coral else Color.Transparent)
                                        .border(if (isToday) 2.dp else 0.dp, cs.onSurface, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$d", fontSize = 13.sp, color = if (act) Color.White else cs.onSurface, fontWeight = if (act) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }
            Text("🔥 Серия: ${Store.streak()} · рекорд: ${Store.bestStreak()}", fontSize = 13.sp, color = cs.onSurfaceVariant)
            TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text("Закрыть") }
        }
    }
}


@Composable
fun ResultTile(icon: String, value: String, label: String, color: Color, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(color.copy(alpha = 0.9f)).padding(2.dp)
            .clip(RoundedCornerShape(16.dp)).background(cs.surface).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val id = resIdOf(icon)
        if (id != 0) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(id), null, Modifier.size(34.dp))
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1)
    }
}
