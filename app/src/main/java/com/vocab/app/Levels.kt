package com.vocab.app

object Levels {
    val TITLES = listOf(
        "Новичок", "Читатель", "Книгочей", "Эрудит", "Знаток",
        "Златоуст", "Словесник", "Мудрец", "Магистр", "Лингвист",
        "Мастер слова", "Академик", "Хранитель языка", "Оратор", "Легенда"
    )

    const val MAX = 40

    /** сколько XP нужно, чтобы начался уровень n */
    fun start(n: Int): Int = 60 * n * (n - 1)

    fun levelFor(xp: Int): Int {
        var n = 1
        while (n < MAX && xp >= start(n + 1)) n++
        return n
    }

    fun progress(xp: Int): Float {
        val n = levelFor(xp)
        if (n >= MAX) return 1f
        val a = start(n)
        val b = start(n + 1)
        return (xp - a).toFloat() / (b - a).toFloat()
    }

    fun toNext(xp: Int): Int {
        val n = levelFor(xp)
        return if (n >= MAX) 0 else start(n + 1) - xp
    }

    fun title(n: Int): String = TITLES[minOf(n - 1, TITLES.size - 1)]

    /** что открывается на уровне: [уровень, название] */
    fun rewards(): List<Pair<Int, String>> {
        val out = ArrayList<Pair<Int, String>>()
        ACCENTS.forEachIndexed { i, a -> if (ACCENT_UNLOCK[i] > 1) out.add(ACCENT_UNLOCK[i] to "цвет «${a.name}»") }
        THEMES.forEachIndexed { i, t -> if (i > 0 && t.unlock > 1) out.add(t.unlock to "тема «${t.name}»") }
        IMG_AVATAR_NAMES.forEachIndexed { i, a -> if (IMG_AVATAR_UNLOCK[i] > 1) out.add(IMG_AVATAR_UNLOCK[i] to "аватар «$a»") }
        LEAGUE_START.forEachIndexed { i, s -> if (s > 1) out.add(s to "лига «${LEAGUE_NAMES[i]}»") }
        return out.sortedBy { it.first }
    }

    fun rewardsAt(level: Int): List<String> = rewards().filter { it.first == level }.map { it.second }

    /** ближайшая награда: уровень и описание */
    fun nextReward(level: Int): Pair<Int, String>? {
        val next = rewards().filter { it.first > level }.minByOrNull { it.first } ?: return null
        val all = rewardsAt(next.first)
        return next.first to all.joinToString(", ")
    }
}

val IMG_AVATAR_NAMES = listOf(
    "Лис подмигивает", "Лис смеётся", "Хитрый лис", "Сонный лис",
    "Енот с печеньем", "Енот-читатель", "Енот в шоке", "Енот в очках",
    "Сердитый кот", "Кот зевает", "Кот выглядывает", "Кот дразнится",
    "Медведь с мёдом", "Медведь-силач", "Грустный медведь", "Медведь-праздник"
)
val IMG_AVATAR_UNLOCK = listOf(1, 1, 1, 1, 1, 1, 1, 1, 3, 5, 7, 9, 11, 13, 15, 18)

val LEAGUE_NAMES = listOf("Бронза", "Серебро", "Золото", "Янтарь", "Рубин", "Жар", "Обсидиан", "Алмаз")
val LEAGUE_START = listOf(1, 5, 10, 15, 20, 25, 30, 40)
fun leagueOf(level: Int): Int = LEAGUE_START.indexOfLast { level >= it }.coerceAtLeast(0)

val AVATARS = listOf("🦊", "🐼", "🦉", "🐱", "🐸", "🦁", "🐯", "🐙", "🐧", "🦄", "🐲", "🚀", "🌟", "🧠", "👑", "🔥")
val AVATAR_UNLOCK = listOf(1, 1, 1, 1, 2, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12, 14)
val ACCENT_UNLOCK = listOf(1, 1, 2, 3, 4, 6, 5)
