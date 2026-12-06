package com.vocab.app

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class Page(val title: String, val text: String)

private val PAGES = listOf(
    Page("Привет! Я лис 🦊", "Помогу выучить редкие и красивые слова. Без зубрёжки: по чуть-чуть каждый день."),
    Page("Короткие уроки", "Пара минут: выбираешь значение, собираешь слово, ищешь пару. Что повторять — решаю я."),
    Page("Растём вместе", "За верные ответы идёт XP. Он открывает уровни, аватарки и награды.")
)

@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
fun OnboardingScreen(onDone: (Boolean) -> Unit) {
    val cs = MaterialTheme.colorScheme
    var i by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf(Store.name) }
    val last = i == PAGES.size
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FoxMascot(height = if (last) 170.dp else 210.dp, bounceKey = i)
        Spacer(Modifier.height(16.dp))
        androidx.compose.animation.AnimatedContent(
            i,
            transitionSpec = {
                (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(380)) +
                    androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(380)) { it / 6 }) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(220))
            },
            label = "page"
        ) { k ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (k < PAGES.size) {
                    val p = PAGES[k]
                    Text(p.title, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(p.text, fontSize = 16.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center, lineHeight = 23.sp)
                } else {
                    Text("Как тебя зовут?", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(name, { name = it.take(20) }, singleLine = true, label = { Text("Имя") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Дальше короткий пробный урок.", fontSize = 14.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            for (k in 0..PAGES.size) {
                val w by androidx.compose.animation.core.animateDpAsState(if (k == i) 24.dp else 8.dp, androidx.compose.animation.core.tween(300), label = "dot")
                Spacer(Modifier.size(w, 8.dp).clip(CircleShape).background(if (k == i) cs.primary else cs.outline))
            }
        }
        Spacer(Modifier.height(24.dp))
        BigButton(if (last) "Начать" else "Дальше") {
            if (last) { Store.setName(name); Store.finishOnboarding(); onDone(true) } else i++
        }
        TextButton(onClick = { if (last) { Store.setName(name) }; Store.finishOnboarding(); onDone(false) }) {
            Text("Пропустить", color = cs.onSurfaceVariant)
        }
    }
}
