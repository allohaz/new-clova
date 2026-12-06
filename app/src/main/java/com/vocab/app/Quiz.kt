package com.vocab.app

import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

enum class Mode(val title: String, val desc: String, val banner: String) {
    CARD("Знакомство", "Новое слово: значение и примеры", "НОВОЕ СЛОВО"),
    MEANING("Значение", "Выбрать значение слова", "ЗНАЧЕНИЕ"),
    CONTEXT("В контексте", "Понять слово по предложению", "СЛОВО В ТЕКСТЕ"),
    REVERSE("Слово по значению", "Выбрать слово по описанию", "НАЙДИ СЛОВО"),
    MATCH("Пары", "Соединить слова и значения", "НАЙДИ ПАРЫ"),
    FILL("В предложение", "Вставить слово в нужной форме", "ВСТАВЬ СЛОВО"),
    SYNONYM("Синонимы", "Найти слово, близкое по смыслу", "СИНОНИМ"),
    ANTONYM("Антонимы", "Найти слово с обратным смыслом", "АНТОНИМ"),
    TYPE("Напиши слово", "Вспомнить и написать слово", "НАПИШИ СЛОВО"),
    TF("Верно или нет", "Проверить утверждение", "ВЕРНО ИЛИ НЕТ?"),
    ACCENT("Ударение", "Поставить ударение в слове", "ГДЕ УДАРЕНИЕ?"),
    PARONYM("Паронимы", "Не путать похожие слова", "НЕ ПУТАЙ"),
    STRESS("Трудные ударения", "Верное ударение в сложных словах", "ГДЕ УДАРЕНИЕ?"),
    ETYM("Происхождение", "Из какого языка пришло слово", "ОТКУДА СЛОВО?"),
    USAGE("Употребление", "Найти предложение по значению слова", "НАЙДИ ПРЕДЛОЖЕНИЕ")
}

enum class Source(val title: String, val desc: String) {
    SMART("Умный урок", "Новые слова и повторение"),
    NEW("Новые слова", "Знакомство и закрепление"),
    REVIEW("Повторение", "Освежить выученное"),
    MISTAKES("Мои ошибки", "Слова, в которых ошибались"),
    ANY("Любые слова", "Случайный набор")
}

sealed class Q {
    abstract val mode: Mode
    abstract val words: List<String>
}

class QChoice(
    override val mode: Mode,
    val prompt: String,
    val sub: String,
    val options: List<String>,
    val correct: Int,
    val explain: String,
    override val words: List<String>,
    val speak: String? = null,
    val compact: Boolean = false
) : Q()

class QType(
    override val mode: Mode,
    val prompt: String,
    val sub: String,
    val answer: String,
    val explain: String,
    override val words: List<String>
) : Q()

class QMatch(
    override val mode: Mode,
    override val words: List<String>,
    val meanings: List<String>,
    val correct: List<Int>
) : Q()

class QCard(val word: Word) : Q() {
    override val mode: Mode = Mode.CARD
    override val words: List<String> = listOf(word.w)
}

class Session(val title: String, val queue: List<Q>, val limitSec: Int = 0)

class WordGain(val w: String, val before: Int, val after: Int)

class SessionResult(
    val title: String,
    val total: Int,
    val correct: Int,
    val newWords: Int,
    val wrong: List<String>,
    val score: Int = -1,
    val xp: Int = 0,
    val bestCombo: Int = 0,
    val gains: List<WordGain> = emptyList(),
    val levelFrom: Int = 0,
    val levelTo: Int = 0
)

object Quiz {
    private val rnd = Random.Default
    private const val VOWELS = "аеёиоуыэюя"

    val WORD_MODES = listOf(
        Mode.MEANING, Mode.CONTEXT, Mode.REVERSE, Mode.FILL, Mode.SYNONYM,
        Mode.ANTONYM, Mode.TYPE, Mode.TF, Mode.ACCENT
    )

    fun norm(s: String): String =
        s.lowercase()
            .replace("́", "")
            .replace('ё', 'е')
            .replace(Regex("[^а-яa-z0-9 ]"), "")
            .trim()

    fun explain(w: Word): String {
        val sb = StringBuilder()
        sb.append(disp(w)).append(" — ").append(w.m)
        if (w.ex.isNotBlank()) sb.append("\nПример: ").append(w.ex)
        return sb.toString()
    }

    // ---------- похожесть: чтобы неверные варианты были правдоподобными ----------
    private val TOK_RE = Regex("[^а-яё]+")
    private val tokCache = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()
    private fun toks(m: String): Set<String> =
        tokCache.getOrPut(m) { m.lowercase().split(TOK_RE).filter { it.length > 4 }.map { it.take(5) }.toHashSet() }

    private fun wsim(a: Word, b: Word): Int {
        var s = 0
        if (a.p == b.p) s += 5
        if (a.block == b.block) s += 2
        if (a.l == b.l) s += 1
        s -= abs(a.w.length - b.w.length) / 2
        if (a.w.take(2) == b.w.take(2)) s += 2
        if (a.w.takeLast(2) == b.w.takeLast(2)) s += 2
        if (a.u.isNotBlank() && a.u == b.u) s += 3
        if (a.w.length >= 4 && b.w.length >= 4 && a.w.takeLast(3) == b.w.takeLast(3)) s += 2
        s -= abs(a.w.length - b.w.length) / 2
        return s
    }

    private fun msim(a: Word, b: Word): Int {
        var s = if (a.p == b.p) 4 else 0
        if (a.block == b.block) s += 2
        s -= abs(a.m.length - b.m.length) / 15
        val ta = toks(a.m)
        val tb = toks(b.m)
        s += ta.count { it in tb } * 3
        s += ta.count { x -> x.length >= 5 && tb.any { y -> y.length >= 5 && y.take(5) == x.take(5) } } * 2
        if (a.u.isNotBlank() && a.u == b.u) s += 3
        s -= abs(a.m.length - b.m.length) / 15
        return s
    }

    private fun pickDistractors(
        w: Word,
        n: Int,
        key: (Word) -> String,
        score: (Word, Word) -> Int = { a, b -> wsim(a, b) },
        filter: (Word) -> Boolean = { true }
    ): List<Word> {
        val seenKeys = hashSetOf(key(w))
        val res = ArrayList<Word>()
        val cands = Data.words
            .filter { it.w != w.w && filter(it) }
            .map { it to score(w, it) + rnd.nextInt(3) }
            .sortedByDescending { it.second }
        for ((c, _) in cands) {
            if (res.size >= n) break
            if (seenKeys.add(key(c))) res.add(c)
        }
        return res
    }

    // ---------- примеры в предложениях ----------
    private class Found(val sentence: String, val start: Int, val end: Int) {
        val token: String get() = sentence.substring(start, end)
    }

    private fun stemOf(base: String): String {
        val k = when {
            base.length <= 4 -> 0
            base.length <= 6 -> 1
            base.length <= 9 -> 2
            else -> 3
        }
        return base.dropLast(k)
    }

    private fun isLetter(c: Char) = c in 'а'..'я' || c in 'А'..'Я' || c == 'ё' || c == 'Ё'

    private fun findToken(w: Word, s: String, useForm: Boolean): IntRange? {
        if (useForm && w.f.isNotBlank()) {
            var i = s.indexOf(w.f, ignoreCase = true)
            while (i >= 0) {
                val e = i + w.f.length
                val okL = i == 0 || !isLetter(s[i - 1])
                val okR = e >= s.length || !isLetter(s[e])
                if (okL && okR) return i until e
                i = s.indexOf(w.f, i + 1, ignoreCase = true)
            }
        }
        if (w.w.contains(' ') || w.w.contains('-')) return null
        val base = norm(w.w)
        val stem = stemOf(base)
        for (m in Regex("[А-Яа-яЁё]+").findAll(s)) {
            val t = norm(m.value)
            if (t.startsWith(stem) && t.length <= base.length + 4 && t.length >= stem.length) return m.range
        }
        return null
    }

    private fun exampleOf(w: Word): Found? {
        val list = ArrayList<Pair<String, Boolean>>()
        if (w.ex.isNotBlank()) list.add(w.ex to true)
        Data.extras[w.w]?.forEach { list.add(it to false) }
        for ((s, form) in list.shuffled()) {
            val r = findToken(w, s, form)
            if (r != null) return Found(s, r.first, r.last + 1)
        }
        return null
    }

    private fun capFirst(s: String) = if (s.isEmpty()) s else s.substring(0, 1).uppercase() + s.substring(1)

    // ---------- вопросы ----------
    private fun nOpt(): Int = if (Store.tutorial) 3 else 5

    fun qMeaning(w: Word): Q? {
        val ds = pickDistractors(w, nOpt(), { it.m }, { a, b -> msim(a, b) })
        if (ds.size < 2) return null
        val opts = (ds.map { it.m } + w.m).shuffled()
        return QChoice(
            Mode.MEANING, disp(w), "Что означает это слово?", opts, opts.indexOf(w.m),
            explain(w), listOf(w.w), speak = w.w
        )
    }

    fun qContext(w: Word): Q? {
        val f = exampleOf(w) ?: return null
        val ds = pickDistractors(w, nOpt(), { it.m }, { a, b -> msim(a, b) })
        if (ds.size < 2) return null
        val opts = (ds.map { it.m } + w.m).shuffled()
        return QChoice(
            Mode.CONTEXT, f.sentence, "Что означает «${f.token}» в этом предложении?", opts, opts.indexOf(w.m),
            explain(w), listOf(w.w)
        )
    }

    fun qReverse(w: Word): Q? {
        val ds = pickDistractors(w, nOpt(), { disp(it) })
        if (ds.size < 2) return null
        val opts = (ds.map { disp(it) } + disp(w)).shuffled()
        return QChoice(
            Mode.REVERSE, w.m, "Какое слово подходит к этому значению?", opts, opts.indexOf(disp(w)),
            explain(w), listOf(w.w)
        )
    }

    private fun lastIsVowel(s: String) = s.isNotEmpty() && s.last() in VOWELS

    fun qFill(w: Word): Q? {
        val f = exampleOf(w) ?: return null
        val tok = f.token
        val single = !w.w.contains(' ') && !w.w.contains('-')
        val base = w.w.lowercase()
        val t = tok.lowercase()
        val forms = ArrayList<Pair<Word, String>>()
        if (single) {
            var cp = 0
            while (cp < base.length && cp < t.length && base[cp] == t[cp]) cp++
            val tailW = base.substring(cp)
            val tailT = t.substring(cp)
            val cands = Data.words
                .filter { it.w != w.w && it.p == w.p && !it.w.contains(' ') && !it.w.contains('-') && it.w.length >= 4 }
                .map { it to wsim(w, it) + rnd.nextInt(3) }
                .sortedByDescending { it.second }
            for ((d, _) in cands) {
                val dl = d.w.lowercase()
                val form: String = if (tailW.isNotEmpty()) {
                    if (!dl.endsWith(tailW)) continue
                    dl.dropLast(tailW.length) + tailT
                } else {
                    if (dl.last() != base.last()) continue
                    dl + tailT
                }
                if (form == t || forms.any { it.second == form }) continue
                forms.add(d to form)
                if (forms.size >= 4) break
            }
        } else {
            if (t != base) return null
            val cands = Data.words
                .filter { it.w != w.w && it.p == w.p && it.w.contains(' ') }
                .map { it to wsim(w, it) + rnd.nextInt(3) }
                .sortedByDescending { it.second }
            for ((d, _) in cands) {
                forms.add(d to d.w.lowercase())
                if (forms.size >= 4) break
            }
        }
        if (forms.size < 3) return null
        val keepCap = tok[0].isUpperCase()
        fun fix(x: String) = if (keepCap) capFirst(x) else x
        val correct = tok
        val opts = (forms.map { fix(it.second) } + correct).shuffled()
        val sentence = f.sentence.substring(0, f.start) + "_____" + f.sentence.substring(f.end)
        return QChoice(
            Mode.FILL, sentence, "Какое слово подходит по смыслу и по форме?", opts, opts.indexOf(correct),
            explain(w), listOf(w.w)
        )
    }

    fun qRel(w: Word, anto: Boolean): Q? {
        val list = if (anto) w.an else w.sy
        if (list.isEmpty()) return null
        val ans = list[rnd.nextInt(list.size)]
        val ds = pickDistractors(w, 3, { it.w }, { a, b -> wsim(a, b) }) { o ->
            o.w != ans && o.w !in w.sy && o.w !in w.an && w.w !in o.sy &&
                o.sy.none { it in w.sy } && o.an.none { it == w.w }
        }
        if (ds.size < 3) return null
        val opts = (ds.map { it.w } + ans).shuffled()
        val tail = (if (anto) "\nАнтонимы: " else "\nСинонимы: ") + list.joinToString(", ")
        return QChoice(
            if (anto) Mode.ANTONYM else Mode.SYNONYM, disp(w),
            if (anto) "Найдите слово с ПРОТИВОПОЛОЖНЫМ смыслом" else "Найдите слово, БЛИЗКОЕ по смыслу",
            opts, opts.indexOf(ans), explain(w) + tail, listOf(w.w), speak = w.w
        )
    }

    fun qTF(w: Word): Q? {
        val truth = rnd.nextBoolean()
        val shown = if (truth) w.m else (pickDistractors(w, 1, { it.m }, { a, b -> msim(a, b) }).firstOrNull()?.m ?: return null)
        return QChoice(
            Mode.TF, disp(w), "Значение: «$shown»",
            listOf("Верно", "Неверно"), if (truth) 0 else 1, explain(w), listOf(w.w), speak = w.w, compact = true
        )
    }

    fun qUsage(w: Word): Q? {
        if (w.ex.isBlank()) return null
        val ds = pickDistractors(w, 3, { it.ex }, { a, b -> wsim(a, b) + msim(a, b) }, { it.ex.isNotBlank() && it.ex.length < 170 })
        if (ds.size < 3) return null
        val opts = (ds.map { it.ex } + w.ex).shuffled()
        return QChoice(
            Mode.USAGE, w.m, "В каком предложении есть слово с этим значением?", opts, opts.indexOf(w.ex),
            explain(w), listOf(w.w)
        )
    }

    fun qEtym(w: Word): Q? {
        val langs = LANG_NAMES.filterKeys { it != "др" }
        val right = langs[w.l] ?: return null
        val opts = (langs.values.filter { it != right }.shuffled().take(3) + right).shuffled()
        return QChoice(
            Mode.ETYM, "«${w.w}»", "Из какого языка пришло слово?", opts, opts.indexOf(right),
            if (w.o.isNotBlank()) w.o.replaceFirstChar { it.uppercase() } + "." else explain(w), listOf(w.w), speak = w.w
        )
    }

    fun qAccent(w: Word): Q? {
        if (w.w.contains(' ') || w.w.contains('-') || w.w.contains('ё') || w.w.contains('Ё')) return null
        val s = w.s
        if (s.count { it == '́' } != 1) return null
        val bare = s.replace("́", "")
        val vs = bare.indices.filter { bare[it].lowercaseChar() in VOWELS }
        if (vs.size < 2) return null
        val cpos = s.indexOf('́') - 1
        if (cpos !in vs) return null
        val chosen = (vs.filter { it != cpos }.shuffled().take(3) + cpos).sorted()
        val opts = chosen.map { bare.substring(0, it + 1) + "́" + bare.substring(it + 1) }
        return QChoice(
            Mode.ACCENT, bare, "Выберите вариант с верным ударением", opts, chosen.indexOf(cpos),
            explain(w), listOf(w.w), speak = w.w
        )
    }

    fun qType(w: Word): Q? {
        if (w.p == "выраж." || w.w.contains(' ') || w.w.contains('-')) return null
        val sub = when ((0..2).random()) {
            0 -> "Подсказка: «${w.w.first()}…», ${w.w.length} букв"
            1 -> {
                var sh = w.w.toList().shuffled().joinToString(" ")
                var t = 0
                while (sh.replace(" ", "") == w.w && t++ < 5) sh = w.w.toList().shuffled().joinToString(" ")
                "Соберите слово из букв: $sh"
            }
            else -> {
                val keep = w.w.indices.shuffled().take((w.w.length + 1) / 2).toSet()
                "Слово: " + w.w.indices.joinToString(" ") { if (it in keep) w.w[it].toString() else "_" }
            }
        }
        return QType(
            Mode.TYPE, w.m,
            sub,
            w.w, explain(w), listOf(w.w)
        )
    }

    fun qMatch(ws: List<Word>): Q? {
        val list = ws.distinctBy { it.m }.take(5)
        if (list.size < 4) return null
        val ms = list.map { it.m }.shuffled()
        return QMatch(Mode.MATCH, list.map { it.w }, ms, list.map { ms.indexOf(it.m) })
    }

    fun qParonym(e: ParonymEx): Q {
        val idx = e.options.indices.shuffled()
        val opts = idx.map { e.options[it] }
        return QChoice(
            Mode.PARONYM, e.t, "Выберите подходящее слово", opts, idx.indexOf(e.c),
            e.e, emptyList()
        )
    }

    fun qStress(e: StressEx): Q {
        val idx = e.options.indices.shuffled()
        val opts = idx.map { e.options[it] }
        return QChoice(
            Mode.STRESS, "Как правильно?", "Выберите верное ударение", opts, idx.indexOf(e.c),
            e.e, emptyList()
        )
    }

    private fun gen(m: Mode, w: Word): Q? = when (m) {
        Mode.MEANING -> qMeaning(w)
        Mode.CONTEXT -> qContext(w)
        Mode.REVERSE -> qReverse(w)
        Mode.FILL -> qFill(w)
        Mode.SYNONYM -> qRel(w, false)
        Mode.ANTONYM -> qRel(w, true)
        Mode.TYPE -> qType(w)
        Mode.TF -> qTF(w)
        Mode.ACCENT -> qAccent(w)
        Mode.ETYM -> qEtym(w)
        Mode.USAGE -> qUsage(w)
        else -> null
    }

    fun testFor(w: Word, modes: List<Mode>): Q? {
        for (m in modes.shuffled()) {
            val q = gen(m, w)
            if (q != null) return q
        }
        return qMeaning(w) ?: qReverse(w)
    }

    /** повторный вопрос по слову после ошибки — другим способом */
    fun retry(w: Word): Q = testFor(w, listOf(Mode.MEANING, Mode.CONTEXT, Mode.REVERSE, Mode.TF)) ?: QCard(w)

    // ---------- «лесенка» для нового слова: знакомство + 6 разных заданий ----------
    private fun ladder(w: Word, allowed: Set<Mode>?): List<Q> {
        val out = ArrayList<Q>()
        fun add(q: Q?) { if (q != null) out.add(q) }
        add(qMeaning(w))
        add(qReverse(w) ?: qContext(w))
        add(qType(w) ?: qFill(w) ?: qReverse(w))
        add(qFill(w) ?: qContext(w) ?: qTF(w))
        add(listOf(qUsage(w), qEtym(w), qAccent(w), qRel(w, true), qRel(w, false)).filterNotNull().randomOrNull() ?: qContext(w) ?: qTF(w))
        add(qType(w) ?: qReverse(w))
        if (allowed == null) return out
        val f = out.filter { it.mode in allowed }
        return if (f.isEmpty()) listOfNotNull(qMeaning(w)) else f
    }

    private fun reviewQ(w: Word, allowed: Set<Mode>?): Q? {
        val box = Store.peek(w.w)?.box ?: 0
        val pref = when {
            box <= 1 -> listOf(Mode.REVERSE, Mode.FILL, Mode.CONTEXT, Mode.TYPE)
            box <= 3 -> listOf(Mode.TYPE, Mode.TYPE, Mode.REVERSE, Mode.FILL, Mode.SYNONYM, Mode.ANTONYM, Mode.USAGE, Mode.ETYM, Mode.ACCENT)
            else -> listOf(Mode.TYPE, Mode.USAGE, Mode.FILL, Mode.SYNONYM, Mode.ETYM, Mode.ACCENT)
        }
        val modes = pref.filter { allowed == null || it in allowed }.ifEmpty { listOf(Mode.MEANING) }
        for (m in modes.shuffled()) {
            val q = gen(m, w)
            if (q != null) return q
        }
        return qMeaning(w)
    }

    private fun assemble(newWs: List<Word>, revWs: List<Word>, allowed: Set<Mode>?): List<Q> {
        val rounds = if (newWs.size >= 4) 3 else 6
        val ladders = HashMap<String, List<Q>>()
        for (w in newWs) ladders[w.w] = ladder(w, allowed)
        val rev = ArrayList<Q>()
        for (w in revWs) {
            val box = Store.peek(w.w)?.box ?: 0
            val n = if (box >= 3) 1 else 2
            val used = HashSet<Mode>()
            repeat(n) {
                val q = reviewQ(w, allowed)
                if (q != null && used.add(q.mode)) rev.add(q)
            }
        }
        rev.shuffle()
        val queue = ArrayList<Q>()
        val match = if (allowed == null || Mode.MATCH in allowed) qMatch((newWs + revWs).distinct()) else null
        if (newWs.isEmpty()) {
            queue.addAll(rev)
            if (match != null) queue.add(queue.size / 2, match)
            return queue
        }
        val per = (rev.size + rounds - 1) / rounds
        var ri = 0
        for (r in 0 until rounds) {
            if (r == 0) for (w in newWs) queue.add(QCard(w))
            // порядок слов в каждом раунде другой, а проверка идёт не сразу после карточки
            var order = newWs.shuffled()
            if (r == 0 && order.size > 1 && order.first() == newWs.last()) order = order.reversed()
            for (w in order) ladders[w.w]?.getOrNull(r)?.let { queue.add(it) }
            var k = 0
            while (k < per && ri < rev.size) {
                queue.add(rev[ri++]); k++
            }
            if (r == 2 && match != null) queue.add(match)
        }
        while (ri < rev.size) queue.add(rev[ri++])
        return queue
    }

    fun build(allowed: Set<Mode>?, blocks: Set<String>, len: Int, source: Source): List<Q> {
        val now = System.currentTimeMillis()
        val pool = Data.words.filter { it.block in blocks }
        val newCount = when {
            len <= 6 -> 2
            len <= 10 -> 4
            len <= 15 -> 5
            else -> 6
        }
        val fresh = pool.filter { Store.isNew(it.w) }
            .map { it to (it.lv + rnd.nextInt(3)) }
            .sortedBy { it.second }
            .map { it.first }
        val due = pool.filter { Store.isDue(it.w, now) }.shuffled()
        val seenSoon = pool.filter { Store.isSeen(it.w) }.sortedBy { Store.peek(it.w)?.due ?: 0L }
        var nw: List<Word> = emptyList()
        var rv: List<Word> = emptyList()
        when (source) {
            Source.SMART -> {
                nw = fresh.take(newCount)
                val want = max(2, len / 3) + (newCount - nw.size) * 2
                val list = ArrayList(due.take(want))
                if (list.size < want / 2) {
                    val have = list.map { it.w }.toHashSet()
                    list.addAll(seenSoon.filter { it.w !in have }.take(want / 2 - list.size))
                }
                rv = list
            }
            Source.NEW -> nw = fresh.take(newCount + 1)
            Source.REVIEW -> rv = seenSoon.take(max(4, len * 2 / 3)).shuffled()
            Source.MISTAKES -> rv = pool.filter { Store.isTrouble(it.w) }
                .sortedByDescending { Store.bad(it.w) }.take(len / 2 + 1)
            Source.ANY -> {
                val some = pool.shuffled().take(len / 2 + 2)
                nw = some.filter { Store.isNew(it.w) }.take(newCount)
                rv = some.filter { !Store.isNew(it.w) }
            }
        }
        val queue = ArrayList(assemble(nw, rv, allowed))

        val extras = ArrayList<Q>()
        if (allowed != null && Mode.PARONYM in allowed) Data.paronyms.shuffled().take(3).forEach { extras.add(qParonym(it)) }
        if (allowed != null && Mode.STRESS in allowed) Data.stress.shuffled().take(3).forEach { extras.add(qStress(it)) }
        for (q in extras) queue.add(rnd.nextInt(queue.size + 1), q)
        return queue
    }

    /** обычный урок с главного экрана */
    fun lesson(blocks: Set<String>, source: Source = Source.SMART): List<Q> {
        val q = ArrayList(build(null, blocks, if (Store.tutorial) 6 else Store.lessonLen, source))
        if (q.isNotEmpty() && rnd.nextInt(3) == 0) {
            val extra: Q? = if (rnd.nextBoolean()) Data.paronyms.randomOrNull()?.let { qParonym(it) }
            else Data.stress.randomOrNull()?.let { qStress(it) }
            if (extra != null) q.add(rnd.nextInt(q.size + 1), extra)
        }
        return q
    }

    /** занятие по одному слову: знакомство и все задания */
    fun forWord(w: Word): List<Q> = listOf<Q>(QCard(w)) + ladder(w, null)

    fun blitz(blocks: Set<String>): List<Q> {
        val pool = Data.words.filter { it.block in blocks }
        val seen = pool.filter { Store.isSeen(it.w) }
        val src = (if (seen.size >= 12) seen else pool).shuffled()
        val out = ArrayList<Q>()
        val modes = listOf(Mode.MEANING, Mode.REVERSE, Mode.TF)
        for (w in src) {
            val q = testFor(w, modes)
            if (q != null) out.add(q)
            if (out.size >= 80) break
        }
        return out
    }
}
