package com.vocab.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val PRAISE = listOf("Верно!", "Отлично!", "Так держать!", "Блестяще!", "Превосходно!", "Именно так!")

fun praise(streak: Int): String =
    if (streak >= 3) "$streak верных подряд!" else PRAISE.random()

fun contentOn(c: Color): Color =
    if (0.299f * c.red + 0.587f * c.green + 0.114f * c.blue > 0.6f) Color(0xFF111111) else Color.White

@Composable
fun QuizScreen(session: Session, onFinish: (SessionResult) -> Unit, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val queue = remember { session.queue.toMutableStateList() }
    var idx by remember { mutableIntStateOf(0) }
    var ok by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var newCount by remember { mutableIntStateOf(0) }
    val blitz = session.limitSec > 0
    var left by remember { mutableIntStateOf(session.limitSec) }
    var count by remember { mutableIntStateOf(if (blitz) 3 else -1) }
    var xpGain by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    val wrong = remember { LinkedHashSet<String>() }
    val retried = remember { HashSet<String>() }
    val oks = remember { HashMap<String, Int>() }
    val bads = remember { HashMap<String, Int>() }
    val newSet = remember { session.queue.filterIsInstance<QCard>().map { it.word.w }.toHashSet() }
    val before = remember { session.queue.flatMap { it.words }.distinct().associateWith { Store.mastery(it) } }
    val lvl0 = remember { Store.level() }
    var settled by remember { mutableStateOf(false) }

    fun settleAll() {
        if (settled) return
        settled = true
        for (w in before.keys) Store.settle(w, oks[w] ?: 0, bads[w] ?: 0, w in newSet)
    }

    BackHandler { confirm = true }

    fun finish() {
        if (finished) return
        finished = true
        settleAll()
        if (!blitz && total > 0) {
            val perfect = wrong.isEmpty()
            Store.lessonDone(perfect)
            val bonus = 10 + (if (perfect && total >= 8) 20 else 0)
            Store.addXp(bonus)
            xpGain += bonus
        }
        val gains = before.map { (w, b) -> WordGain(w, b, Store.mastery(w)) }
            .filter { it.after != 0 || it.before != 0 }
            .sortedByDescending { it.after - it.before }
        Sfx.finish()
        onFinish(
            SessionResult(
                session.title, total, ok, newCount, wrong.toList(), if (blitz) ok else -1,
                xpGain, bestCombo, gains, lvl0, Store.level()
            )
        )
    }

    fun advance() {
        if (idx + 1 >= queue.size) finish() else idx++
    }

    if (blitz) {
        LaunchedEffect(Unit) {
            while (count > 0) {
                delay(850)
                count--
            }
            delay(500)
            count = -1
            while (left > 0) {
                delay(1000)
                left--
            }
            finish()
        }
    }

    fun rec(w: String, good: Boolean) {
        if (good) oks[w] = (oks[w] ?: 0) + 1 else bads[w] = (bads[w] ?: 0) + 1
    }

    fun onChoice(q: Q, correct: Boolean) {
        total++
        if (correct) {
            ok++
            combo++
            if (combo > bestCombo) bestCombo = combo
            if (!blitz) {
                Store.addXp(10)
                xpGain += 10
            }
        } else {
            combo = 0
            q.words.forEach { wrong.add(it) }
        }
        if (q.words.isEmpty()) Store.exercise(correct) else q.words.forEach {
            Store.answer(it, correct)
            rec(it, correct)
        }
        if (!correct && !blitz && q.words.size == 1 && retried.add(q.words[0])) {
            Data.byId[q.words[0]]?.let { queue.add(Quiz.retry(it)) }
        }
        advance()
    }

    fun onIntro(q: QCard) {
        val w = q.word.w
        if (Store.isNew(w)) newCount++
        Store.introduce(w)
        Store.addXp(5)
        xpGain += 5
        advance()
    }

    fun onMatch(q: QMatch, bad: Set<String>) {
        total += q.words.size
        for (w in q.words) {
            val good = w !in bad
            if (good) ok++ else wrong.add(w)
            Store.answer(w, good)
            rec(w, good)
        }
        if (bad.isEmpty()) {
            combo++
            if (combo > bestCombo) bestCombo = combo
            if (!blitz) {
                Store.addXp(15)
                xpGain += 15
            }
        } else {
            combo = 0
        }
        advance()
    }

    val progress = if (blitz) left.toFloat() / session.limitSec.toFloat() else idx.toFloat() / queue.size.toFloat()
    val pAnim by animateFloatAsState(progress, tween(450), label = "p")

    Box(Modifier.fillMaxSize().background(cs.background)) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(onClick = { confirm = true }) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = cs.onSurface)
                }
                Box(Modifier.weight(1f)) {
                    Bar(pAnim, height = 12.dp)
                }
                Text(
                    if (blitz) "${left} с · $ok" else "${minOf(idx + 1, queue.size)}/${queue.size}",
                    fontWeight = FontWeight.Bold, fontSize = 14.sp, color = cs.onSurface
                )
            }

            Box(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = idx,
                    transitionSpec = {
                        (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(200)) { -it / 3 } + fadeOut(tween(160)))
                    },
                    label = "q"
                ) { i ->
                    val q = queue.getOrNull(i)
                    if (q != null) {
                        when (q) {
                            is QChoice -> ChoiceView(q, blitz, combo) { onChoice(q, it) }
                            is QType -> TypeView(q, combo) { onChoice(q, it) }
                            is QCard -> IntroView(q) { onIntro(q) }
                            is QMatch -> MatchView(q) { onMatch(q, it) }
                        }
                    }
                }
            }
        }
        if (blitz && count >= 0) {
            Box(Modifier.fillMaxSize().background(cs.background), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("БЛИЦ", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = 3.sp, color = cs.onSurfaceVariant)
                    AnimatedContent(
                        targetState = count,
                        transitionSpec = { (scaleIn(initialScale = 0.4f) + fadeIn()) togetherWith (scaleOut(targetScale = 1.6f) + fadeOut()) },
                        label = "count"
                    ) { c ->
                        Text(
                            if (c > 0) "$c" else "Поехали!",
                            fontFamily = Serif, fontWeight = FontWeight.ExtraBold,
                            fontSize = if (c > 0) 120.sp else 56.sp, color = cs.primary
                        )
                    }
                    Text("Отвечайте быстро: ${session.limitSec} секунд", fontSize = 15.sp, color = cs.onSurfaceVariant)
                }
            }
        }
    }

    if (confirm) {
        SoftDialog(
            "Выйти из урока?", "Всё, что вы уже выучили в этом уроке, сохранится.",
            "Остаться", "Выйти", "🚪", { confirm = false }, { confirm = false; settleAll(); onClose() }
        )
    }
}

@Composable
fun ModeBanner(mode: Mode) {
    val c = modeColor(mode)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(c)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(mode.banner, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, color = contentOn(c))
        }
        if (Store.tutorial) {
            val tip = when (mode) {
                Mode.CARD -> "Прочитайте слово, значение и пример. Нажмите на слово, чтобы услышать его."
                Mode.MEANING -> "Выберите правильное значение слова."
                Mode.CONTEXT -> "Определите значение слова по предложению."
                Mode.REVERSE -> "Теперь наоборот: по описанию выберите слово."
                Mode.FILL -> "Вставьте подходящее слово в предложение."
                Mode.TYPE -> "Напишите слово сами. Регистр не важен."
                Mode.TF -> "Решите, верно ли утверждение."
                Mode.MATCH -> "Соедините слова с их значениями."
                else -> mode.desc + "."
            }
            Text(
                "Обучающий урок · $tip", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold, lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun OptionRow(text: String, state: Int, enabled: Boolean, centered: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, badge: String? = null) {
    val cs = MaterialTheme.colorScheme
    val okC = okBg()
    val badC = badBg()
    val bg by animateColorAsState(
        when (state) { 1 -> okC; 2 -> badC; else -> cs.surface }, tween(220), label = "bg"
    )
    val bd by animateColorAsState(
        when (state) { 1 -> Green; 2 -> cs.error; else -> cs.outline }, tween(220), label = "bd"
    )
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.98f else if (state == 1) 1.03f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "sc"
    )
    val lift by androidx.compose.animation.core.animateDpAsState(
        if (pressed) 1.dp else 4.dp, spring(dampingRatio = 0.7f, stiffness = 900f), label = "lift"
    )
    val shake = remember { Animatable(0f) }
    LaunchedEffect(state) {
        if (state == 2) {
            repeat(3) {
                shake.animateTo(-10f, tween(50))
                shake.animateTo(10f, tween(50))
            }
            shake.animateTo(0f, tween(60))
        }
    }
    val edgeC by animateColorAsState(
        when (state) { 1 -> Green.copy(alpha = 0.8f); 2 -> cs.error.copy(alpha = 0.8f); else -> bd }, tween(220), label = "edge"
    )
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = shake.value
            }
            .clip(RoundedCornerShape(16.dp))
            .background(edgeC)
            .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
    ) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = lift)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start
    ) {
        if (badge != null && !centered) {
            Box(
                Modifier.padding(end = 12.dp).size(28.dp).clip(RoundedCornerShape(9.dp)).border(2.dp, bd, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) { Text(badge, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant) }
        }
        Text(
            text, modifier = if (centered) Modifier else Modifier.weight(1f),
            fontSize = if (centered) 18.sp else 16.sp, fontWeight = if (centered) FontWeight.Bold else FontWeight.Normal,
            color = cs.onSurface, textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )
        if (state == 1 && !centered) Icon(Icons.Filled.Check, contentDescription = null, tint = Green)
    }
    }
}

@Composable
fun ChoiceView(q: QChoice, fast: Boolean, combo: Int, onNext: (Boolean) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val hap = LocalHapticFeedback.current
    var sel by remember { mutableIntStateOf(-1) }
    val done = sel >= 0
    val good = sel == q.correct
    val said = remember { praise(combo + 1) }
    LaunchedEffect(sel) {
        if (sel >= 0) {
            if (good) {
                Sfx.correct()
                hap.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else {
                Sfx.wrong()
                hap.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            if (fast) {
                delay(450)
                onNext(good)
            }
        }
    }
    val rel = q.mode == Mode.SYNONYM || q.mode == Mode.ANTONYM
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        ModeBanner(q.mode)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                q.prompt,
                modifier = Modifier.weight(1f),
                fontFamily = Serif,
                fontWeight = FontWeight.Bold,
                fontSize = if (q.prompt.length > 40) 22.sp else 36.sp,
                color = cs.onSurface, lineHeight = if (q.prompt.length > 40) 30.sp else 42.sp
            )
            if (q.speak != null && Tts.available()) {
                IconButton(onClick = { Tts.speak(q.speak) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Озвучить", tint = cs.onSurface)
                }
            }
        }
        if (q.sub.isNotEmpty()) {
            Text(
                q.sub,
                color = if (rel) modeColor(q.mode) else cs.onSurfaceVariant,
                fontSize = if (rel) 19.sp else 16.sp,
                fontWeight = if (rel) FontWeight.ExtraBold else FontWeight.SemiBold
            )
        }
        if (q.compact) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                q.options.forEachIndexed { i, o ->
                    val st = when {
                        !done -> 0
                        i == q.correct -> 1
                        i == sel -> 2
                        else -> 0
                    }
                    OptionRow(o, st, !done, true, { sel = i }, Modifier.weight(1f))
                }
            }
        } else {
            q.options.forEachIndexed { i, o ->
                val st = when {
                    !done -> 0
                    i == q.correct -> 1
                    i == sel -> 2
                    else -> 0
                }
                OptionRow(o, st, !done, false, { sel = i }, badge = "${i + 1}")
            }
        }
        AnimatedVisibility(
            visible = done && !fast,
            enter = fadeIn(tween(250)) + slideInVertically(tween(300)) { it / 2 } + expandVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Feedback(good, q.explain, said)
                BigButton("Дальше") { onNext(good) }
            }
        }
    }
}

@Composable
fun Feedback(correct: Boolean, text: String, title: String = "") {
    val cs = MaterialTheme.colorScheme
    val appear = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 300f)) }
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = appear.value.coerceIn(0f, 1f)
                translationY = (1f - appear.value) * 40f
                scaleX = 0.94f + 0.06f * appear.value
                scaleY = 0.94f + 0.06f * appear.value
            }
            .clip(RoundedCornerShape(18.dp))
            .background(if (correct) okBg() else badBg())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            if (correct) (if (title.isEmpty()) "Верно!" else title) else "Почти! Запомним",
            fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
            color = if (correct) okText() else cs.error
        )
        if (text.isNotBlank()) Text(text, fontSize = 14.sp, color = cs.onSurface, lineHeight = 20.sp)
    }
}

@Composable
fun TypeView(q: QType, combo: Int, onNext: (Boolean) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val hap = LocalHapticFeedback.current
    var text by remember { mutableStateOf("") }
    var result by remember { mutableIntStateOf(-1) }
    val said = remember { praise(combo + 1) }
    fun check() {
        if (text.isBlank()) return
        result = if (Quiz.norm(text) == Quiz.norm(q.answer)) 1 else 0
    }
    LaunchedEffect(result) {
        if (result == 1) {
            Sfx.correct()
            hap.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (result == 0) {
            Sfx.wrong()
            hap.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        ModeBanner(q.mode)
        Text(q.prompt, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = cs.onSurface, lineHeight = 31.sp)
        Text(q.sub, color = cs.onSurfaceVariant, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = text,
            onValueChange = { if (result < 0) text = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Ваш ответ") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { check() })
        )
        if (result < 0) {
            BigButton("Проверить", enabled = text.isNotBlank()) { check() }
            TextButton(onClick = { result = 0 }, modifier = Modifier.fillMaxWidth()) {
                Text("Не помню — показать ответ", color = cs.onSurfaceVariant)
            }
        } else {
            Feedback(result == 1, "Ответ: ${q.answer}\n" + q.explain, said)
            BigButton("Дальше") { onNext(result == 1) }
        }
    }
}

@Composable
fun WordDetails(w: Word) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (w.o.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionTitle("Происхождение")
                Text(w.o, fontSize = 15.sp, color = cs.onSurface)
            }
        }
        if (w.u.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionTitle("Где применяется")
                Text(w.u, fontSize = 15.sp, color = cs.onSurface)
            }
        }
        if (w.sy.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionTitle("Синонимы")
                Text(w.sy.joinToString(" · "), fontSize = 15.sp, color = cs.onSurface)
            }
        }
        if (w.an.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionTitle("Антонимы")
                Text(w.an.joinToString(" · "), fontSize = 15.sp, color = cs.onSurface)
            }
        }
    }
}

@Composable
fun IntroView(q: QCard, onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val w = q.word
    val col = blockColor(w.block)
    var more by remember { mutableStateOf(false) }
    val scale = remember { Animatable(0.85f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy))
    }
    LaunchedEffect(Unit) {
        if (Store.autoSpeak) Tts.speak(w.w)
    }
    val extra = Data.extras[w.w]?.firstOrNull()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(col)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    if (Store.isNew(w.w)) "НОВОЕ СЛОВО" else "ПОВТОРЕНИЕ",
                    fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, color = contentOn(col)
                )
            }
            Text(w.p, fontSize = 13.sp, color = cs.onSurfaceVariant)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .clip(RoundedCornerShape(24.dp))
                .background(col.copy(alpha = 0.14f))
                .border(2.dp, col.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                disp(w), fontFamily = Serif, fontWeight = FontWeight.ExtraBold,
                fontSize = if (w.w.length > 14) 32.sp else 46.sp, color = cs.onSurface,
                textAlign = TextAlign.Center
            )
            if (Tts.available()) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(col)
                        .clickable { Tts.speak(w.w) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Озвучить", tint = contentOn(col))
                }
            }
        }
        Text(w.m, fontFamily = Serif, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface, lineHeight = 30.sp)
        if (w.ex.isNotBlank()) {
            Text("«${w.ex}»", fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = cs.onSurfaceVariant, lineHeight = 23.sp)
        }
        if (extra != null) {
            Text("«$extra»", fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = cs.onSurfaceVariant, lineHeight = 23.sp)
        }
        if (more) {
            WordDetails(w)
        } else if (w.o.isNotBlank() || w.u.isNotBlank() || w.sy.isNotEmpty() || w.an.isNotEmpty()) {
            TextButton(onClick = { more = true }) { Text("Подробнее", color = col) }
        }
        Spacer(Modifier.height(4.dp))
        BigButton("Понятно") { Sfx.tap(); onDone() }
    }
}

@Composable
fun MatchView(q: QMatch, onDone: (Set<String>) -> Unit) {
    val cs = MaterialTheme.colorScheme
    var selL by remember { mutableIntStateOf(-1) }
    var selR by remember { mutableIntStateOf(-1) }
    var err by remember { mutableStateOf(false) }
    val matchedL = remember { mutableStateListOf<Int>() }
    val matchedR = remember { mutableStateListOf<Int>() }
    val bad = remember { HashSet<String>() }
    val okC = okBg()
    val badC = badBg()

    LaunchedEffect(err) {
        if (err) {
            delay(500)
            selL = -1
            selR = -1
            err = false
        }
    }

    fun tryPair() {
        if (selL >= 0 && selR >= 0) {
            if (q.correct[selL] == selR) {
                Sfx.correct()
                matchedL.add(selL)
                matchedR.add(selR)
                selL = -1
                selR = -1
            } else {
                Sfx.wrong()
                bad.add(q.words[selL])
                err = true
            }
        }
    }

    val allDone = matchedL.size == q.words.size

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        ModeBanner(q.mode)
        Text("Соедините слово с его значением", fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = cs.onSurface)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(0.42f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                q.words.forEachIndexed { i, id ->
                    val matched = i in matchedL
                    val bg = when {
                        matched -> okC
                        err && i == selL -> badC
                        i == selL -> cs.secondaryContainer
                        else -> cs.surface
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightInMin()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .border(1.5.dp, if (matched) Green else cs.outline, RoundedCornerShape(14.dp))
                            .clickable(enabled = !matched && !err) {
                                selL = i
                                tryPair()
                            }
                            .padding(12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(Data.byId[id]?.let { disp(it) } ?: id, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = cs.onSurface)
                    }
                }
            }
            Column(Modifier.weight(0.58f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                q.meanings.forEachIndexed { j, m ->
                    val matched = j in matchedR
                    val bg = when {
                        matched -> okC
                        err && j == selR -> badC
                        j == selR -> cs.secondaryContainer
                        else -> cs.surface
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightInMin()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .border(1.5.dp, if (matched) Green else cs.outline, RoundedCornerShape(14.dp))
                            .clickable(enabled = !matched && !err) {
                                selR = j
                                tryPair()
                            }
                            .padding(12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(m, fontSize = 13.sp, color = cs.onSurface, lineHeight = 17.sp)
                    }
                }
            }
        }
        if (allDone) {
            Feedback(bad.isEmpty(), if (bad.isEmpty()) "Все пары верные." else "Ошибки в парах: ${bad.size}. Эти слова вернутся на повторение.")
            BigButton("Дальше") { onDone(bad) }
        }
    }
}

private fun Modifier.heightInMin(): Modifier = this.then(Modifier.defaultMinSize(minHeight = 64.dp))
