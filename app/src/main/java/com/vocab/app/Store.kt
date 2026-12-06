package com.vocab.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min

class Prog(
    var box: Int = 0,
    var due: Long = 0L,
    var seen: Int = 0,
    var ok: Int = 0,
    var bad: Int = 0,
    var fav: Boolean = false,
    var lw: Boolean = false
)

object Store {
    private lateinit var sp: SharedPreferences
    private var inited = false

    var rev by mutableIntStateOf(0)
        private set

    private val prog = HashMap<String, Prog>()
    private val days = HashMap<String, Int>()
    private val customs = ArrayList<Word>()

    private val _name = mutableStateOf<String>("")
    val name: String get() = _name.value
    private val _accent = mutableStateOf<Int>(0)
    val accent: Int get() = _accent.value
    private val _themeMode = mutableStateOf<Int>(0)
    val themeMode: Int get() = _themeMode.value
    private val _avatar = mutableStateOf<String>("")
    val avatar: String get() = _avatar.value
    private val _photoRev = mutableStateOf<Int>(0)
    val photoRev: Int get() = _photoRev.value
    private val _sound = mutableStateOf<Boolean>(true)
    val sound: Boolean get() = _sound.value
    private val _cHue = mutableStateOf<Int>(200)
    val cHue: Int get() = _cHue.value
    private val _aHue = mutableStateOf<Int>(30)
    val aHue: Int get() = _aHue.value
    private val _cDark = mutableStateOf<Int>(0)
    val cDark: Int get() = _cDark.value
    private val _fontStep = mutableStateOf<Int>(1)
    val fontStep: Int get() = _fontStep.value
    private val _showStress = mutableStateOf<Boolean>(true)
    val showStress: Boolean get() = _showStress.value
    private val _autoSpeak = mutableStateOf<Boolean>(true)
    val autoSpeak: Boolean get() = _autoSpeak.value
    private val _ttsRate = mutableStateOf<Int>(90)
    val ttsRate: Int get() = _ttsRate.value
    private val _ttsVoice = mutableStateOf<String>("")
    val ttsVoice: String get() = _ttsVoice.value
    private val _ttsPitch = mutableStateOf<Int>(100)
    val ttsPitch: Int get() = _ttsPitch.value
    private val _ttsSlot = mutableStateOf<Int>(0)
    val ttsSlot: Int get() = _ttsSlot.value
    private val _goal = mutableStateOf<Int>(50)
    val goal: Int get() = _goal.value
    private val _lessonLen = mutableStateOf<Int>(10)
    val lessonLen: Int get() = _lessonLen.value
    private val _xp = mutableStateOf<Int>(0)
    val xp: Int get() = _xp.value
    private val _lessons = mutableStateOf<Int>(0)
    val lessons: Int get() = _lessons.value
    private val _perfects = mutableStateOf<Int>(0)
    val perfects: Int get() = _perfects.value
    private val xpDays = HashMap<String, Int>()
    private val _remind = mutableStateOf<Boolean>(false)
    val remind: Boolean get() = _remind.value
    private val _rHour = mutableStateOf<Int>(19)
    val rHour: Int get() = _rHour.value
    private val _rMin = mutableStateOf<Int>(0)
    val rMin: Int get() = _rMin.value
    private val _tts = mutableStateOf<Boolean>(true)
    val tts: Boolean get() = _tts.value
    private val _exOk = mutableStateOf<Int>(0)
    val exOk: Int get() = _exOk.value
    private val _exBad = mutableStateOf<Int>(0)
    val exBad: Int get() = _exBad.value
    private val _blitzBest = mutableStateOf<Int>(0)
    val blitzBest: Int get() = _blitzBest.value

    private const val DAY = 86400000L

    // интервалы повторения в днях для каждого уровня (box)
    val INTERVALS = intArrayOf(0, 1, 2, 4, 7, 14, 30, 60)
    const val MAXBOX = 7
    const val LEARNED_BOX = 4

    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun init(ctx: Context) {
        if (inited) return
        sp = ctx.applicationContext.getSharedPreferences("vocab", Context.MODE_PRIVATE)
        loadAll()
        inited = true
    }

    private fun loadAll() {
        _reports.value = sp.getString("reports", "") ?: ""
        _tutorial.value = sp.getBoolean("tut", false) && sp.getInt("lessons", 0) == 0
        _gender.value = sp.getInt("gender", 0)
        prog.clear(); days.clear(); customs.clear(); xpDays.clear()
        try {
            val pj = JSONObject(sp.getString("prog", "{}") ?: "{}")
            for (k in pj.keys()) {
                val a = pj.getJSONArray(k)
                prog[k] = Prog(a.getInt(0), a.getLong(1), a.getInt(2), a.getInt(3), a.getInt(4), a.getInt(5) == 1, a.optInt(6, 0) == 1)
            }
        } catch (e: Exception) {
        }
        try {
            val dj = JSONObject(sp.getString("days", "{}") ?: "{}")
            for (k in dj.keys()) days[k] = dj.getInt(k)
        } catch (e: Exception) {
        }
        try {
            val cj = JSONArray(sp.getString("customs", "[]") ?: "[]")
            for (i in 0 until cj.length()) {
                val o = cj.getJSONObject(i)
                customs.add(makeCustom(o.getString("w"), o.getString("m"), o.optString("ex", ""), o.optString("u", "")))
            }
        } catch (e: Exception) {
        }
        try {
            val xj = JSONObject(sp.getString("xpd", "{}") ?: "{}")
            for (k in xj.keys()) xpDays[k] = xj.getInt(k)
        } catch (e: Exception) {
        }
        _accent.value = sp.getInt("accent", 0)
        _name.value = sp.getString("name", "") ?: ""
        _themeMode.value = sp.getInt("theme", 0)
        _avatar.value = sp.getString("avatar", "") ?: ""
        _photoRev.value = sp.getInt("photoRev", 0)
        _sound.value = sp.getBoolean("sound", true)
        _cHue.value = sp.getInt("cHue", 200)
        _aHue.value = sp.getInt("aHue", 30)
        _cDark.value = sp.getInt("cDark", 0)
        _fontStep.value = sp.getInt("fontStep", 1)
        _showStress.value = sp.getBoolean("showStress", true)
        _autoSpeak.value = sp.getBoolean("autoSpeak", true)
        _ttsRate.value = sp.getInt("ttsRate", 90)
        _ttsVoice.value = sp.getString("ttsVoice", "") ?: ""
        _ttsPitch.value = sp.getInt("ttsPitch", 100)
        _ttsSlot.value = sp.getInt("ttsSlot", 0)
        _goal.value = sp.getInt("goal", 50)
        _lessonLen.value = sp.getInt("lessonLen", 10)
        _xp.value = sp.getInt("xp", 0)
        _lessons.value = sp.getInt("lessons", 0)
        _perfects.value = sp.getInt("perfects", 0)
        _remind.value = sp.getBoolean("remind", false)
        _rHour.value = sp.getInt("rHour", 19)
        _rMin.value = sp.getInt("rMin", 0)
        _tts.value = sp.getBoolean("tts", true)
        _exOk.value = sp.getInt("exOk", 0)
        _exBad.value = sp.getInt("exBad", 0)
        _blitzBest.value = sp.getInt("blitzBest", 0)
    }

    private fun makeCustom(w: String, m: String, ex: String, u: String) = Word(
        w = w, s = w, p = "сл.", m = m, ex = ex, f = w, o = "", l = "рус", lv = 2,
        sy = emptyList(), an = emptyList(), u = u, d = false, block = "my"
    )

    private fun saveProg() {
        val pj = JSONObject()
        for ((k, v) in prog) {
            pj.put(k, JSONArray(listOf(v.box, v.due, v.seen, v.ok, v.bad, if (v.fav) 1 else 0, if (v.lw) 1 else 0)))
        }
        val dj = JSONObject()
        for ((k, v) in days) dj.put(k, v)
        sp.edit().putString("prog", pj.toString()).putString("days", dj.toString()).apply()
    }

    private fun saveCustoms() {
        val cj = JSONArray()
        for (c in customs) {
            val o = JSONObject()
            o.put("w", c.w)
            o.put("m", c.m)
            o.put("ex", c.ex)
            o.put("u", c.u)
            cj.put(o)
        }
        sp.edit().putString("customs", cj.toString()).apply()
    }

    fun customWords(): List<Word> = customs

    fun addCustom(w: String, m: String, ex: String, u: String) {
        customs.removeAll { it.w == w }
        customs.add(makeCustom(w, m, ex, u))
        saveCustoms()
        Data.rebuild()
        rev++
    }

    fun removeCustom(w: String) {
        customs.removeAll { it.w == w }
        prog.remove(w)
        saveCustoms()
        saveProg()
        Data.rebuild()
        rev++
    }

    // ---------- прогресс ----------
    fun peek(w: String): Prog? = prog[w]
    private fun p(w: String): Prog = prog.getOrPut(w) { Prog() }

    fun isSeen(w: String): Boolean = (prog[w]?.seen ?: 0) > 0
    fun isNew(w: String): Boolean = !isSeen(w)
    fun isDue(w: String, now: Long): Boolean {
        val p = prog[w] ?: return false
        return p.seen > 0 && p.due <= now
    }

    fun bad(w: String): Int = prog[w]?.bad ?: 0
    fun isFav(w: String): Boolean = prog[w]?.fav ?: false

    /** 0 — новое, 1 — учу, 2 — выучено */
    fun status(w: String): Int {
        val p = prog[w] ?: return 0
        if (p.seen == 0) return 0
        return if (p.box >= LEARNED_BOX) 2 else 1
    }

    /** учёт ответа; сам интервал повторения считается в settle() по итогам урока */
    fun answer(w: String, correct: Boolean) {
        val p = p(w)
        p.seen++
        if (correct) p.ok++ else p.bad++
        p.lw = !correct
        saveProg()
        rev++
    }

    /** итог по слову за урок: двигаем уровень освоения и срок следующего повторения */
    fun settle(w: String, oks: Int, bads: Int, wasNew: Boolean) {
        if (oks + bads == 0) return
        val p = p(w)
        val now = System.currentTimeMillis()
        if (bads == 0) {
            p.box = min(p.box + (if (wasNew && oks >= 3) 2 else 1), MAXBOX)
        } else if (oks > bads) {
            p.box = if (wasNew) max(p.box, 1) else max(0, p.box - 1)
        } else {
            p.box = max(0, p.box - 2)
        }
        p.due = if (p.box == 0) now + 10 * 60_000L else now + INTERVALS[p.box] * DAY
        saveProg()
        rev++
    }

    /** знакомство с новым словом */
    fun introduce(w: String) {
        val p = p(w)
        if (p.seen == 0) {
            p.seen = 1
            p.box = 0
            p.due = System.currentTimeMillis() + 10 * 60_000L
        }
        saveProg()
        rev++
    }

    /** слово, на которое последний ответ был неверным */
    fun isTrouble(w: String): Boolean = prog[w]?.lw ?: false

    /** освоение слова: 0..5 */
    fun mastery(w: String): Int {
        val p = prog[w] ?: return 0
        if (p.seen == 0) return 0
        return intArrayOf(1, 2, 3, 3, 4, 4, 5, 5)[p.box.coerceIn(0, 7)]
    }

    fun dayLabel(d: Int): String = when {
        d <= 1 -> "1 дн"
        d < 7 -> "$d дн"
        d < 30 -> "${d / 7} нед"
        else -> "${d / 30} мес"
    }

    fun exercise(correct: Boolean) {
        if (correct) _exOk.value++ else _exBad.value++
        sp.edit().putInt("exOk", exOk).putInt("exBad", exBad).apply()
        saveProg()
        rev++
    }

    fun toggleFav(w: String) {
        val p = p(w)
        p.fav = !p.fav
        saveProg()
        rev++
    }

    fun markLearned(w: String) {
        val p = p(w)
        p.seen = max(1, p.seen)
        p.box = 5
        p.due = System.currentTimeMillis() + INTERVALS[5] * DAY
        saveProg()
        rev++
    }

    private val _undo = mutableStateOf(false)
    val hasUndo: Boolean get() = _undo.value || sp.getString("undo", "") != ""

    private fun saveUndo() {
        sp.edit().putString("undo", exportBackup()).apply()
        _undo.value = true
    }

    fun undoReset(): Boolean {
        val t = sp.getString("undo", "") ?: ""
        if (t.isEmpty()) return false
        val ok = importBackup(t)
        if (ok) { sp.edit().remove("undo").apply(); _undo.value = false }
        return ok
    }

    fun resetWord(w: String) {
        saveUndo()
        val fav = prog[w]?.fav ?: false
        prog.remove(w)
        if (fav) p(w).fav = true
        saveProg()
        rev++
    }

    fun resetAll() {
        saveUndo()
        prog.clear()
        days.clear()
        xpDays.clear()
        _xp.value = 0
        _lessons.value = 0
        _perfects.value = 0
        sp.edit().putInt("xp", 0).putInt("lessons", 0).putInt("perfects", 0).putString("xpd", "{}").apply()
        _exOk.value = 0
        _exBad.value = 0
        _blitzBest.value = 0
        sp.edit().putInt("exOk", 0).putInt("exBad", 0).putInt("blitzBest", 0).apply()
        saveProg()
        rev++
    }

    fun dueLabel(w: String): String {
        val p = prog[w] ?: return "ещё не изучалось"
        if (p.seen == 0) return "ещё не изучалось"
        val diff = p.due - System.currentTimeMillis()
        if (diff <= 0) return "пора повторить"
        val d = (diff / DAY).toInt()
        val h = (diff / 3_600_000L).toInt()
        val mnt = (diff / 60_000L).toInt()
        return when {
            d >= 1 -> "через ${dayLabel(d)}"
            h >= 1 -> "через $h ч"
            else -> "через $mnt мин"
        }
    }

    // ---------- статистика ----------
    private fun dayKey(offset: Int): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -offset)
        return fmt.format(c.time)
    }

    private fun bumpDay() {
        val k = dayKey(0)
        days[k] = (days[k] ?: 0) + 1
    }

    fun dayCount(offset: Int): Int = days[dayKey(offset)] ?: 0
    fun today(): Int = dayCount(0)

    fun activeOn(key: String): Boolean = (days[key] ?: 0) > 0

    fun streak(): Int {
        var s = 0
        var i = if (dayCount(0) > 0) 0 else 1
        while (dayCount(i) > 0) {
            s++
            i++
        }
        return s
    }

    fun bestStreak(): Int {
        val keys = days.filter { it.value > 0 }.keys.sorted()
        var best = 0
        var cur = 0
        var prev = Long.MIN_VALUE
        for (k in keys) {
            val t = fmt.parse(k)?.time ?: continue
            val d = Math.floorDiv(t + TimeZone.getDefault().getOffset(t), 86400000L)
            cur = if (d == prev + 1) cur + 1 else 1
            prev = d
            best = max(best, cur)
        }
        return best
    }

    fun totalOk(): Int = prog.values.sumOf { it.ok } + exOk
    fun totalBad(): Int = prog.values.sumOf { it.bad } + exBad

    // ---------- настройки ----------
    fun setRemind(v: Boolean) {
        _remind.value = v
        sp.edit().putBoolean("remind", v).apply()
        rev++
    }

    fun setRemindTime(h: Int, m: Int) {
        _rHour.value = h
        _rMin.value = m
        sp.edit().putInt("rHour", h).putInt("rMin", m).apply()
        rev++
    }

    fun setTts(v: Boolean) {
        _tts.value = v
        sp.edit().putBoolean("tts", v).apply()
        rev++
    }

    fun setBlitzBest(v: Int) {
        _blitzBest.value = v
        sp.edit().putInt("blitzBest", v).apply()
        rev++
    }

    // ---------- XP и уровень ----------
    fun addXp(n: Int) {
        if (n <= 0) return
        _xp.value += n
        val k = dayKey(0)
        xpDays[k] = (xpDays[k] ?: 0) + n
        sp.edit().putInt("xp", xp).putString("xpd", JSONObject(xpDays as Map<*, *>).toString()).apply()
        rev++
    }

    fun xpDay(offset: Int): Int = xpDays[dayKey(offset)] ?: 0
    fun xpToday(): Int = xpDay(0)

    fun lessonDone(perfect: Boolean) {
        if (_tutorial.value) { _tutorial.value = false; sp.edit().putBoolean("tut", false).putBoolean("tutDone", true).apply() }
        bumpDay()
        saveProg()
        _lessons.value++
        if (perfect) _perfects.value++
        sp.edit().putInt("lessons", lessons).putInt("perfects", perfects).apply()
        rev++
    }

    fun level(): Int = Levels.levelFor(xp)
    fun levelProgress(): Float = Levels.progress(xp)

    // ---------- профиль и оформление ----------
    val onboarded: Boolean get() = sp.getBoolean("onboarded", false) || sp.getString("prog", "{}") != "{}" || sp.getString("name", "") != ""
    val tourDone: Boolean get() = sp.getBoolean("tourDone", false)
    fun finishTour() { sp.edit().putBoolean("tourDone", true).apply() }
    val seenLeague: Int get() = sp.getInt("seenLeague", -1)
    val seenMedals: Int get() = sp.getInt("seenMedals", -1)
    fun markAwardsSeen(l: Int, m: Int) { sp.edit().putInt("seenLeague", l).putInt("seenMedals", m).apply() }
    private val _reports = mutableStateOf("")
    val reportCount: Int get() = _reports.value.split("\n").count { it.isNotBlank() }
    fun isReported(w: String) = _reports.value.split("\n").contains(w)
    fun report(w: String) {
        if (isReported(w)) return
        _reports.value = if (_reports.value.isBlank()) w else _reports.value + "\n" + w
        sp.edit().putString("reports", _reports.value).apply()
    }
    fun reportsText(): String = _reports.value
    fun clearReports() { _reports.value = ""; sp.edit().remove("reports").apply() }
    val tourPending: Boolean get() = sp.getBoolean("tourP", false)
    fun setTourPending(v: Boolean) { sp.edit().putBoolean("tourP", v).apply() }
    private val _tutorial = mutableStateOf(false)
    val tutorial: Boolean get() = _tutorial.value
    fun finishOnboarding() {
        sp.edit().putBoolean("onboarded", true).apply()
        if (lessons == 0 && !sp.getBoolean("tutDone", false)) { _tutorial.value = true; sp.edit().putBoolean("tut", true).apply() }
        if (avatar.isEmpty()) setAvatar("i:1")
    }

    // пол для обращения: 0 авто, 1 он, 2 она
    private val _gender = mutableStateOf(0)
    val genderSetting: Int get() = _gender.value
    fun setGender(v: Int) { _gender.value = v; sp.edit().putInt("gender", v).apply(); rev++ }
    val female: Boolean get() {
        if (_gender.value == 1) return false
        if (_gender.value == 2) return true
        val n = name.trim().lowercase()
        if (n.isEmpty()) return false
        val maleA = setOf("никита", "илья", "данила", "кузьма", "лука", "фома", "саша", "женя", "валя")
        if (n in maleA) return n in setOf("саша", "женя", "валя") && false
        return n.endsWith("а") || n.endsWith("я")
    }
    fun g(m: String, f: String): String = if (female) f else m

    fun setName(v: String) { _name.value = v.trim().take(20); sp.edit().putString("name", name).apply(); rev++ }
    fun setAccent(v: Int) { _accent.value = v; sp.edit().putInt("accent", v).apply(); rev++ }
    fun setTheme(v: Int) { _themeMode.value = v; sp.edit().putInt("theme", v).apply(); rev++ }
    val theme: Int get() = _themeMode.value
    fun setAvatar(v: String) { _avatar.value = v; sp.edit().putString("avatar", v).apply(); rev++ }
    fun bumpPhoto() { _photoRev.value = _photoRev.value + 1; sp.edit().putInt("photoRev", _photoRev.value).apply(); rev++ }
    val dynIcon: Boolean get() = sp.getBoolean("dynIcon", false)
    fun setDynIcon(v: Boolean) { sp.edit().putBoolean("dynIcon", v).apply(); rev++ }
    fun setSound(v: Boolean) { _sound.value = v; sp.edit().putBoolean("sound", v).apply(); rev++ }
    fun setCustom(dark: Int, bg: Int, ac: Int) {
        _cDark.value = dark; _cHue.value = bg; _aHue.value = ac
        sp.edit().putInt("cDark", dark).putInt("cHue", bg).putInt("aHue", ac).apply(); rev++
    }
    fun setFontStep(v: Int) { _fontStep.value = v; sp.edit().putInt("fontStep", v).apply(); rev++ }
    fun setShowStress(v: Boolean) { _showStress.value = v; sp.edit().putBoolean("showStress", v).apply(); rev++ }
    fun setAutoSpeak(v: Boolean) { _autoSpeak.value = v; sp.edit().putBoolean("autoSpeak", v).apply(); rev++ }
    fun setTtsRate(v: Int) { _ttsRate.value = v; sp.edit().putInt("ttsRate", v).apply(); rev++ }
    fun setTtsVoice(v: String) { _ttsVoice.value = v; sp.edit().putString("ttsVoice", v).apply(); rev++ }
    fun setGoal(v: Int) { _goal.value = v; sp.edit().putInt("goal", v).apply(); rev++ }
    fun setLessonLen(v: Int) { _lessonLen.value = v; sp.edit().putInt("lessonLen", v).apply(); rev++ }

    fun setVoiceSlot(slot: Int, voice: String, pitch: Int) {
        _ttsSlot.value = slot
        _ttsVoice.value = voice
        _ttsPitch.value = pitch
        sp.edit().putInt("ttsSlot", slot).putString("ttsVoice", voice).putInt("ttsPitch", pitch).apply()
        rev++
    }

    // ---------- резервная копия ----------
    fun exportBackup(): String {
        val o = JSONObject()
        for (k in listOf("prog", "days", "xpd", "customs", "name")) o.put(k, sp.getString(k, "") ?: "")
        for (k in listOf("accent", "theme", "cHue", "aHue", "cDark", "photoRev", "fontStep", "ttsRate", "goal", "lessonLen", "xp", "lessons", "perfects", "exOk", "exBad", "blitzBest")) {
            o.put(k, sp.getInt(k, 0))
        }
        o.put("ttsVoice", ttsVoice)
        o.put("showStress", showStress)
        o.put("autoSpeak", autoSpeak)
        o.put("v", 2)
        return "VOCAB1:" + o.toString()
    }

    fun importBackup(text: String): Boolean {
        val t = text.trim()
        if (!t.startsWith("VOCAB1:") || t.length > 2_000_000) return false
        saveUndo()
        return try {
            val o = JSONObject(t.removePrefix("VOCAB1:"))
            val e = sp.edit()
            for (k in listOf("prog", "days", "xpd", "customs", "name")) if (o.has(k)) e.putString(k, o.getString(k))
            for (k in listOf("accent", "theme", "cHue", "aHue", "cDark", "photoRev", "fontStep", "ttsRate", "goal", "lessonLen", "xp", "lessons", "perfects", "exOk", "exBad", "blitzBest")) {
                if (o.has(k)) e.putInt(k, o.getInt(k))
            }
            if (o.has("ttsVoice")) e.putString("ttsVoice", o.getString("ttsVoice"))
            if (o.has("showStress")) e.putBoolean("showStress", o.getBoolean("showStress"))
            if (o.has("autoSpeak")) e.putBoolean("autoSpeak", o.getBoolean("autoSpeak"))
            e.apply()
            loadAll()
            Data.rebuild()
            rev++
            true
        } catch (ex: Exception) {
            false
        }
    }
}
