package com.vocab.app

import android.content.Context
import org.json.JSONArray
import java.util.TimeZone

data class Word(
    val w: String,
    val s: String,
    val p: String,
    val m: String,
    val ex: String,
    val f: String,
    val o: String,
    val l: String,
    val lv: Int,
    val sy: List<String>,
    val an: List<String>,
    val u: String,
    val d: Boolean,
    val block: String
)

class ParonymEx(val t: String, val options: List<String>, val c: Int, val e: String)
class StressEx(val options: List<String>, val c: Int, val e: String)

object Blocks {
    val order = listOf(
        "literature", "science", "it", "talk", "business",
        "mind", "art", "law", "health", "rare", "old", "world", "life", "my"
    )
    private val names = mapOf(
        "literature" to "Литература и язык",
        "science" to "Наука и техника",
        "it" to "Компьютеры и IT",
        "talk" to "Разговорная речь",
        "business" to "Деловая речь и право",
        "mind" to "Психология и философия",
        "art" to "Искусство и кино",
        "law" to "Право и государство",
        "health" to "Медицина и здоровье",
        "rare" to "Редкие и книжные слова",
        "old" to "Старые слова и выражения",
        "world" to "Общество и история",
        "life" to "Жизнь и быт",
        "my" to "Мои слова"
    )

    fun name(id: String): String = names[id] ?: id
}

val LANG_NAMES = mapOf(
    "рус" to "русский",
    "англ" to "английский",
    "фр" to "французский",
    "нем" to "немецкий",
    "лат" to "латинский",
    "греч" to "греческий",
    "ит" to "итальянский",
    "др" to "другой язык"
)

private fun JSONArray?.strs(): List<String> {
    if (this == null) return emptyList()
    val res = ArrayList<String>()
    for (i in 0 until length()) res.add(getString(i))
    return res
}

object Data {
    var words: List<Word> = emptyList()
        private set
    var byId: Map<String, Word> = emptyMap()
        private set
    var paronyms: List<ParonymEx> = emptyList()
        private set
    var stress: List<StressEx> = emptyList()
        private set
    var extras: Map<String, List<String>> = emptyMap()
        private set

    private var base: List<Word> = emptyList()
    private var loaded = false

    fun load(ctx: Context) {
        if (!loaded) {
            val am = ctx.assets
            val files = am.list("words")?.filter { it.endsWith(".json") } ?: emptyList()
            val sorted = files.sortedBy {
                val i = Blocks.order.indexOf(it.removeSuffix(".json"))
                if (i < 0) 99 else i
            }
            // файлы разбираются параллельно, затем сливаются в прежнем порядке
            val pool = java.util.concurrent.Executors.newFixedThreadPool(4)
            val jobs = sorted.map { f ->
                pool.submit<List<Word>> {
                    val id = f.removeSuffix(".json")
                    val part = ArrayList<Word>()
                    try {
                        val txt = am.open("words/$f").bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val arr = JSONArray(txt)
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            val w = o.getString("w")
                            part.add(
                                Word(
                                    w = w,
                                    s = o.optString("s", w),
                                    p = o.optString("p", "сл."),
                                    m = o.getString("m"),
                                    ex = o.optString("ex", ""),
                                    f = o.optString("f", w),
                                    o = o.optString("o", ""),
                                    l = o.optString("l", "рус"),
                                    lv = o.optInt("lv", 2),
                                    sy = o.optJSONArray("sy").strs(),
                                    an = o.optJSONArray("an").strs(),
                                    u = o.optString("u", ""),
                                    d = o.optBoolean("d", false),
                                    block = id
                                )
                            )
                        }
                    } catch (e: Exception) {
                        // пропускаем повреждённый файл
                    }
                    part
                }
            }
            val list = ArrayList<Word>()
            val seen = HashSet<String>()
            for (j in jobs) {
                val part = try { j.get() } catch (e: Exception) { emptyList<Word>() }
                for (w in part) if (seen.add(w.w)) list.add(w)
            }
            pool.shutdown()
            base = list
            try {
                val txt = am.open("exercises/paronyms.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                val arr = JSONArray(txt)
                val res = ArrayList<ParonymEx>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    res.add(ParonymEx(o.getString("t"), o.getJSONArray("o").strs(), o.getInt("c"), o.optString("e", "")))
                }
                paronyms = res
            } catch (e: Exception) {
            }
            try {
                val txt = am.open("exercises/stress.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                val arr = JSONArray(txt)
                val res = ArrayList<StressEx>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    res.add(StressEx(o.getJSONArray("o").strs(), o.getInt("c"), o.optString("e", "")))
                }
                stress = res
            } catch (e: Exception) {
            }
            try {
                val txt = am.open("examples.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                val o = org.json.JSONObject(txt)
                val m = HashMap<String, List<String>>()
                for (k in o.keys()) m[k] = o.getJSONArray(k).strs()
                extras = m
            } catch (e: Exception) {
            }
            loaded = true
        }
        rebuild()
    }

    fun rebuild() {
        val all = ArrayList<Word>(base)
        val seen = base.map { it.w }.toHashSet()
        for (c in Store.customWords()) if (seen.add(c.w)) all.add(c)
        words = all
        byId = all.associateBy { it.w }
    }

    fun wordOfDay(): Word? {
        val pool = if (base.isNotEmpty()) base else words
        if (pool.isEmpty()) return null
        val t = System.currentTimeMillis()
        val day = Math.floorDiv(t + TimeZone.getDefault().getOffset(t), 86400000L)
        val idx = Math.floorMod(day * 7919L, pool.size.toLong()).toInt()
        return pool[idx]
    }
}
