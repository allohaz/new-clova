package com.vocab.app

import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TopBack(title: String, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = cs.onSurface)
        }
        Text(title, fontFamily = Serif, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
    }
}

// ---------------------------------------------------------------- достижения с уровнями

val TIER_NAMES = listOf("Бронза", "Серебро", "Золото", "Платина", "Алмаз")
val TIER_COLORS = listOf(Color(0xFFB87333), Color(0xFF9AA5B1), Color(0xFFE8B923), Color(0xFF5CC8D6), Color(0xFF6F8CFF))

class Ach(val title: String, val icon: String, val unit: String, val tiers: List<Int>, val value: () -> Int)

fun achList(): List<Ach> = listOf(
    Ach("Без ошибок", "🎯", "уроков без единой ошибки", listOf(3, 10, 25, 50, 100)) { Store.perfects },
    Ach("Огненная серия", "🔥", "дней подряд (рекорд)", listOf(3, 7, 14, 30, 100)) { Store.bestStreak() },
    Ach("Коллекционер", "📚", "выученных слов", listOf(25, 100, 250, 500, 1000)) { Data.words.count { Store.status(it.w) == 2 } },
    Ach("Мастер слова", "🏆", "слов на высшем уровне", listOf(10, 50, 150, 300, 600)) { Data.words.count { Store.mastery(it.w) >= 5 } },
    Ach("Марафонец", "🏃", "пройдено уроков", listOf(5, 25, 75, 150, 300)) { Store.lessons },
    Ach("Меткий глаз", "👁", "верных ответов", listOf(100, 500, 2000, 5000, 10000)) { Store.totalOk() },
    Ach("Молния", "⚡", "лучший результат в блице", listOf(10, 20, 30, 40, 50)) { Store.blitzBest },
    Ach("Автор", "✍️", "своих слов", listOf(1, 5, 15, 30, 60)) { Store.customWords().size },
    Ach("Опыт", "⭐", "набрано XP", listOf(500, 2000, 5000, 10000, 25000)) { Store.xp }
)

@Composable
fun AchCard(a: Ach) {
    val cs = MaterialTheme.colorScheme
    val v = a.value()
    val done = a.tiers.count { v >= it }
    val maxed = done >= a.tiers.size
    val target = if (maxed) a.tiers.last() else a.tiers[done]
    val prev = if (done == 0) 0 else a.tiers[done - 1]
    val col = if (done == 0) cs.outline else TIER_COLORS[done - 1]
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cs.surface)
            .border(1.5.dp, if (done == 0) cs.outline else col, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
            val mid = resIdOf("medal_${done.coerceIn(1, 5)}")
            if (mid != 0) androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(mid), null,
                Modifier.fillMaxSize().graphicsLayer { alpha = if (done == 0) 0.35f else 1f }
            )
            val ga = if (done == 0) 0.5f else 1f
            val eid = resIdOf("emb_" + when (a.icon) {
                "🔥" -> 1; "⭐" -> 2; "🎯" -> 3; "📚" -> 4; "🏃" -> 5; "👁" -> 6; "⚡" -> 7; "✍️" -> 8; else -> 9
            })
            if (eid != 0) androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(eid), null,
                Modifier.size(34.dp).graphicsLayer { alpha = ga }
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(a.title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = cs.onSurface)
                if (done > 0) Text(TIER_NAMES[done - 1], fontSize = 12.sp, fontWeight = FontWeight.Bold, color = col)
            }
            Bar(
                if (maxed) 1f else (v - prev).toFloat() / (target - prev).toFloat(),
                color = if (maxed) col else TIER_COLORS[done.coerceAtMost(4)], height = 8.dp
            )
            Text(
                if (maxed) "Максимум: $v ${a.unit}" else "$v из $target ${a.unit}",
                fontSize = 12.sp, color = cs.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------- профиль

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onAppearance: () -> Unit,
    onPickPhoto: () -> Unit,
    onCamera: () -> Unit
) {
    @Suppress("UNUSED_VARIABLE") val rev = Store.rev
    val cs = MaterialTheme.colorScheme
    var editName by remember { mutableStateOf(false) }
    var pickAvatar by remember { mutableStateOf(false) }
    var showAwards by remember { mutableStateOf(false) }
    val learned = Data.words.count { Store.status(it.w) == 2 }
    val ok = Store.totalOk()
    val bad = Store.totalBad()
    val acc = if (ok + bad == 0) 0 else ok * 100 / (ok + bad)
    val level = Store.level()
    val upcoming = Levels.rewards().filter { it.first > level }.take(4)
    Column(Modifier.fillMaxSize()) {
        TopBack("Профиль", onBack)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Avatar(88.dp, onClick = { pickAvatar = true })
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.clickable { editName = true },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                if (Store.name.isBlank()) "Ваше имя" else Store.name,
                                fontFamily = Serif, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                                color = if (Store.name.isBlank()) cs.onSurfaceVariant else cs.onSurface
                            )
                            Icon(Icons.Filled.Edit, contentDescription = "Изменить имя", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        Text(Levels.title(level), fontSize = 14.sp, color = cs.onSurfaceVariant)
                        TextButton(onClick = { pickAvatar = true }) { Text("Сменить аватар") }
                    }
                }
            }
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.primaryContainer)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Уровень $level", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface, modifier = Modifier.weight(1f))
                        Text("${Store.xp} XP", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                    }
                    Bar(Store.levelProgress(), color = cs.primary, track = cs.surface, height = 10.dp)
                    Text("До уровня ${level + 1}: ${Levels.toNext(Store.xp)} XP", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    Text(
                        "XP даются за верные ответы, знакомство с новыми словами и пройденные уроки. С каждым уровнем открываются темы, цвета и аватарки.",
                        fontSize = 12.sp, color = cs.onSurfaceVariant, lineHeight = 16.sp
                    )
                }
            }
            if (upcoming.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionTitle("Что откроется дальше")
                        for ((lv, name) in upcoming) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cs.surface)
                                    .border(1.dp, cs.outline, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Chip("ур. $lv", cs.surfaceVariant, cs.onSurface)
                                Text(name, color = cs.onSurface, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("$learned", "слов выучено", Modifier.weight(1f))
                    StatBox("${Store.bestStreak()}", "рекорд серии", Modifier.weight(1f))
                    StatBox("$acc%", "точность", Modifier.weight(1f))
                }
            }
            item { SectionTitle("Достижения") }
            for (a in achList()) item { AchCard(a) }
            item { BigButton("Все медали и лиги", filled = false) { showAwards = true } }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton("Оформление", filled = false) { onAppearance() }
                    BigButton("Настройки", filled = false) { onSettings() }
                }
            }
        }
    }
    if (editName) {
        var t by remember { mutableStateOf(Store.name) }
        androidx.compose.ui.window.Dialog(onDismissRequest = { editName = false }) {
            Column(
                Modifier.clip(RoundedCornerShape(28.dp)).background(cs.surface).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Как к вам обращаться?", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                OutlinedTextField(
                    value = t, onValueChange = { t = it.take(20) }, singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { Store.setName(t); editName = false })
                )
                BigButton("Сохранить") { Store.setName(t); editName = false }
                BigButton("Отмена", filled = false) { editName = false }
            }
        }
    }
    if (showAwards) AwardsDialog { showAwards = false }
    if (pickAvatar) {
        AvatarDialog(onPickPhoto = { pickAvatar = false; onPickPhoto() }, onCamera = { pickAvatar = false; onCamera() }, onClose = { pickAvatar = false })
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AvatarDialog(onPickPhoto: () -> Unit, onCamera: () -> Unit, onClose: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val rev = Store.rev
    val cs = MaterialTheme.colorScheme
    val level = Store.level()
    var msg by remember { mutableStateOf("") }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .clip(RoundedCornerShape(26.dp))
                .background(cs.surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Аватар", fontFamily = Serif, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val initialSel = Store.avatar.isEmpty()
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                        .border(if (initialSel) 3.dp else 0.dp, cs.onSurface, CircleShape)
                        .clickable { Store.setAvatar(""); msg = "" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(Store.name.trim().firstOrNull()?.uppercase() ?: "Аб", fontWeight = FontWeight.ExtraBold, color = cs.onPrimary)
                }
                IMG_AVATAR_NAMES.forEachIndexed { i, nm ->
                    val open = level >= IMG_AVATAR_UNLOCK[i]
                    val sel = Store.avatar == "i:${i + 1}"
                    val id = resIdOf("av_${i + 1}")
                    Box(
                        Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .border(if (sel) 3.dp else 0.dp, cs.primary, CircleShape)
                            .clickable {
                                if (open) { Store.setAvatar("i:${i + 1}"); msg = "" }
                                else msg = "«$nm» откроется на уровне ${IMG_AVATAR_UNLOCK[i]}"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (id != 0) androidx.compose.foundation.Image(
                            androidx.compose.ui.res.painterResource(id), null, Modifier.fillMaxSize().graphicsLayer { alpha = if (open) 1f else 0.3f }
                        )
                        if (!open) Text("🔒", fontSize = 20.sp)
                    }
                }
            }
            if (msg.isNotEmpty()) Text(msg, fontSize = 13.sp, color = cs.primary, fontWeight = FontWeight.SemiBold)
            BigButton("Своё фото из галереи", filled = false) { onPickPhoto() }
            BigButton("Сделать фото камерой", filled = false) { onCamera() }
            BigButton("Готово") { onClose() }
        }
    }
}

// ---------------------------------------------------------------- оформление

@Composable
fun ThemeCard(i: Int, modifier: Modifier, onLocked: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val t = if (i == THEME_CUSTOM) customTheme() else THEMES[i]
    val open = Store.level() >= t.unlock
    val sel = Store.theme == i
    val shown = if (i == 0) THEMES[1] else t
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(cs.surface)
            .border(if (sel) 3.dp else 1.dp, if (sel) cs.primary else cs.outline, RoundedCornerShape(18.dp))
            .clickable {
                if (open) Store.setTheme(i) else onLocked("Тема «${t.name}» откроется на уровне ${t.unlock}")
            }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(shown.bg)
                .padding(8.dp)
        ) {
            Row(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(shown.surface)
                    .border(1.dp, shown.outline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(accentColor(Store.accent)))
                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(shown.variant))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = cs.onSurface)
            if (!open) Text("🔒 ур. ${t.unlock}", fontSize = 11.sp, color = cs.onSurfaceVariant)
            else if (sel) Icon(Icons.Filled.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun AppearanceScreen(onBack: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val rev = Store.rev
    val cs = MaterialTheme.colorScheme
    var msg by remember { mutableStateOf("") }
    var bgHue by remember { mutableStateOf(Store.cHue.toFloat()) }
    var acHue by remember { mutableStateOf(Store.aHue.toFloat()) }
    Column(Modifier.fillMaxSize()) {
        TopBack("Оформление", onBack)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cs.primaryContainer)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("ПРИМЕР", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, color = cs.onSurfaceVariant)
                    Text(if (Store.showStress) "ипоте́ка" else "ипотека", fontFamily = Serif, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                    Text("заём под залог недвижимости", fontSize = 15.sp, color = cs.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    BigButton("Кнопка") { }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Тема")
                    for (pair in (0 until THEMES.size).chunked(2)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (i in pair) ThemeCard(i, Modifier.weight(1f)) { msg = it }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    if (msg.isNotEmpty()) Text(msg, fontSize = 13.sp, color = cs.primary, fontWeight = FontWeight.SemiBold)
                }
            }
            if (Store.theme == THEME_CUSTOM) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionTitle("Своя тема")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = Store.cDark == 0, onClick = { Store.setCustom(0, Store.cHue, Store.aHue) }, label = { Text("Светлая") })
                            FilterChip(selected = Store.cDark == 1, onClick = { Store.setCustom(1, Store.cHue, Store.aHue) }, label = { Text("Тёмная") })
                        }
                        Text("Оттенок фона", fontSize = 13.sp, color = cs.onSurfaceVariant)
                        Slider(
                            value = bgHue, onValueChange = { bgHue = it; Store.setCustom(Store.cDark, it.toInt(), Store.aHue) },
                            valueRange = 0f..360f
                        )
                        Text("Оттенок акцента", fontSize = 13.sp, color = cs.onSurfaceVariant)
                        Slider(
                            value = acHue,
                            onValueChange = {
                                acHue = it
                                Store.setCustom(Store.cDark, Store.cHue, it.toInt())
                                Store.setAccent(ACCENTS.size - 1)
                            },
                            valueRange = 0f..360f
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Акцентный цвет")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ACCENTS.forEachIndexed { i, a ->
                            val sel = Store.accent == i
                            val open = Store.level() >= ACCENT_UNLOCK[i]
                            val col = accentColor(i)
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (open) col else cs.surfaceVariant)
                                    .border(if (sel) 3.dp else 0.dp, cs.onSurface, CircleShape)
                                    .clickable {
                                        if (open) { Store.setAccent(i); msg = "" }
                                        else msg = "Цвет «${a.name}» откроется на уровне ${ACCENT_UNLOCK[i]}"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!open) Text("🔒", fontSize = 16.sp)
                                else if (sel) Icon(Icons.Filled.Check, contentDescription = a.name, tint = contentOn(col))
                            }
                        }
                    }
                    Text(ACCENTS[Store.accent.coerceIn(0, ACCENTS.size - 1)].name, fontSize = 13.sp, color = cs.onSurfaceVariant)
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Размер текста")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Мелкий", "Обычный", "Крупный").forEachIndexed { i, n ->
                            FilterChip(selected = Store.fontStep == i, onClick = { Store.setFontStep(i) }, label = { Text(n) })
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Показывать ударения", fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text("Знак ударения над буквой: рефере́ндум", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                    Switch(checked = Store.showStress, onCheckedChange = { Store.setShowStress(it) })
                }
            }
        }
    }
}


@Composable
fun GenderChips() {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Авто", "Он", "Она").forEachIndexed { i, t ->
            val sel = Store.genderSetting == i
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(if (sel) cs.primary else cs.surfaceVariant)
                    .clickable { Store.setGender(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) { Text(t, fontWeight = FontWeight.Bold, color = if (sel) cs.onPrimary else cs.onSurface) }
        }
    }
}


@Composable
fun AwardsDialog(onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val level = Store.level()
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier.fillMaxSize().padding(12.dp).clip(RoundedCornerShape(28.dp)).background(cs.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Лиги и медали", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
            androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { SectionTitle("Лиги: растут вместе с уровнем") }
                items(LEAGUE_NAMES.size) { i ->
                    val open = level >= LEAGUE_START[i]
                    val id = resIdOf("league_${i + 1}")
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surface).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (id != 0) androidx.compose.foundation.Image(
                            androidx.compose.ui.res.painterResource(id), null,
                            Modifier.size(52.dp).graphicsLayer { alpha = if (open) 1f else 0.35f }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(LEAGUE_NAMES[i], fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = cs.onSurface)
                            Text("с ${LEAGUE_START[i]} уровня", fontSize = 13.sp, color = cs.onSurfaceVariant)
                        }
                        Text(if (open) "✓" else "🔒", fontSize = 18.sp, color = if (open) cs.primary else cs.onSurfaceVariant)
                    }
                }
                item { SectionTitle("Медали: пять ступеней у каждой") }
                for (a in achList()) {
                    item {
                        val v = a.value()
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surface).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(a.title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = cs.onSurface)
                            Text("Считается: ${a.unit}. Сейчас: $v", fontSize = 12.sp, color = cs.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                a.tiers.forEachIndexed { t, need ->
                                    val got = v >= need
                                    val mid = resIdOf("medal_${t + 1}")
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                        if (mid != 0) androidx.compose.foundation.Image(
                                            androidx.compose.ui.res.painterResource(mid), null,
                                            Modifier.size(40.dp).graphicsLayer { alpha = if (got) 1f else 0.3f }
                                        )
                                        Text(TIER_NAMES[t], fontSize = 10.sp, color = cs.onSurfaceVariant)
                                        Text("$need", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (got) cs.primary else cs.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            BigButton("Закрыть") { onClose() }
        }
    }
}


/** ближайшая к получению медаль: (достижение, индекс ступени, доля прогресса) */
fun nextAward(): Triple<Ach, Int, Float>? {
    var best: Triple<Ach, Int, Float>? = null
    for (a in achList()) {
        val v = a.value()
        val t = a.tiers.indexOfFirst { v < it }
        if (t < 0) continue
        val base = if (t == 0) 0 else a.tiers[t - 1]
        val f = ((v - base).toFloat() / (a.tiers[t] - base)).coerceIn(0f, 1f)
        if (best == null || f > best.third) best = Triple(a, t, f)
    }
    return best
}

/** сколько медалей уже получено суммарно */
fun medalCount(): Int = achList().sumOf { a -> a.tiers.count { a.value() >= it } }

@Composable
fun NextAwardCard(onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val n = nextAward() ?: return
    val (a, t, f) = n
    val mid = resIdOf("medal_${t + 1}")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cs.surface).pressable(onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (mid != 0) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(mid), null, Modifier.size(48.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Ближайшая медаль · ${TIER_NAMES[t]}", fontSize = 12.sp, color = cs.primary, fontWeight = FontWeight.Bold)
            Text(a.title, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
            Bar(f, Modifier.fillMaxWidth().height(8.dp))
            Text("${a.value()} из ${a.tiers[t]}: ${a.unit}", fontSize = 12.sp, color = cs.onSurfaceVariant)
        }
    }
}

/** поздравление с новой лигой или медалью; показывается один раз */
@Composable
fun AwardCelebration() {
    val level = Store.level()
    val lg = leagueOf(level)
    val medals = medalCount()
    var msg by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    androidx.compose.runtime.LaunchedEffect(level, medals) {
        val seenL = Store.seenLeague
        val seenM = Store.seenMedals
        if (seenL < 0 || seenM < 0) { Store.markAwardsSeen(lg, medals); return@LaunchedEffect }
        if (lg > seenL) msg = Triple("Новая лига: ${LEAGUE_NAMES[lg]}!", "Вы дошли до ${level} уровня и перешли в лигу «${LEAGUE_NAMES[lg]}». Так держать!", "🏅")
        else if (medals > seenM) msg = Triple("Новая медаль!", "Вы получили ещё ${medals - seenM} медаль(и). Загляните в профиль, чтобы посмотреть.", "🥇")
        Store.markAwardsSeen(lg, medals)
    }
    msg?.let { m -> SoftDialog(m.first, m.second, "Отлично", null, m.third, { msg = null }, { msg = null }) }
}


@Composable
fun LeagueDialog(onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val level = Store.level()
    val cur = leagueOf(level)
    val nextStart = LEAGUE_START.getOrNull(cur + 1)
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier.fillMaxSize().padding(12.dp).clip(RoundedCornerShape(28.dp)).background(cs.background).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val id = resIdOf("league_${cur + 1}")
            if (id != 0) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(id), null, Modifier.size(120.dp))
            Text("Лига «${LEAGUE_NAMES[cur]}»", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
            Text("Уровень $level", fontSize = 15.sp, color = cs.onSurfaceVariant)
            if (nextStart != null) {
                val from = LEAGUE_START[cur]
                val f = ((level - from).toFloat() / (nextStart - from)).coerceIn(0f, 1f)
                Bar(f, Modifier.fillMaxWidth().height(10.dp))
                Text(
                    "До лиги «${LEAGUE_NAMES[cur + 1]}»: ${nextStart - level} ур. Уровень растёт от XP: проходите уроки, отвечайте без ошибок, держите серию.",
                    fontSize = 13.sp, color = cs.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            } else Text("Это высшая лига. Вы на вершине!", fontSize = 14.sp, color = cs.primary, fontWeight = FontWeight.Bold)
            androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LEAGUE_NAMES.size) { i ->
                    val open = level >= LEAGUE_START[i]
                    val lid = resIdOf("league_${i + 1}")
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(if (i == cur) cs.primaryContainer else cs.surface).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (lid != 0) androidx.compose.foundation.Image(
                            androidx.compose.ui.res.painterResource(lid), null, Modifier.size(46.dp).graphicsLayer { alpha = if (open) 1f else 0.35f }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(LEAGUE_NAMES[i], fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                            Text("с ${LEAGUE_START[i]} уровня", fontSize = 12.sp, color = cs.onSurfaceVariant)
                        }
                        Text(if (i == cur) "вы здесь" else if (open) "✓" else "🔒", color = if (i == cur) cs.primary else cs.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
            }
            BigButton("Закрыть") { onClose() }
        }
    }
}
