package com.vocab.app

/** Проверка «своих слов»: отсекаем случайные наборы букв, пробелы, цифры и дубли. */
object Validate {
    private const val RU_V = "аеёиоуыэюя"
    private const val EN_V = "aeiouy"
    private val RU = Regex("^[а-яё]+(-[а-яё]+)?$")
    private val EN = Regex("^[a-z]+(-[a-z]+)?$")

    fun word(raw: String): String? {
        val w = raw.trim().lowercase()
        if (w.isEmpty()) return null
        if (w.contains(' ')) return "Только одно слово, без пробелов"
        if (w.any { it.isDigit() }) return "В слове не должно быть цифр"
        val ru = RU.matches(w)
        val en = EN.matches(w)
        if (!ru && !en) return "Только буквы одного алфавита (русские или латинские)"
        if (w.replace("-", "").length < 3) return "Слишком короткое слово"
        if (w.length > 28) return "Слишком длинное слово"
        val v = if (ru) RU_V else EN_V
        if (w.none { it in v }) return "В слове нет гласных, похоже на случайные буквы"
        if (Regex("(.)\\1\\1").containsMatchIn(w)) return "Три одинаковые буквы подряд, проверьте написание"
        val run = if (ru) 7 else 6
        if (Regex("[^$v\\-]{$run,}").containsMatchIn(w)) return "Слишком много согласных подряд, проверьте написание"
        val ex = Data.words.firstOrNull { it.w == w || it.w.replace("́", "") == w }
        if (ex != null) return "Такое слово уже есть в словаре (${Blocks.name(ex.block)})"
        return null
    }

    fun meaning(raw: String, word: String): String? {
        val m = raw.trim()
        if (m.isEmpty()) return null
        if (m.length < 3) return "Значение слишком короткое"
        if (m.length > 220) return "Значение слишком длинное, сократите до одной фразы"
        val letters = m.filter { it.isLetter() }
        if (letters.length < 3) return "В значении должны быть слова"
        if (!m.any { it in "а-яёА-ЯЁ" || it in 'а'..'я' || it in 'А'..'Я' || it == 'ё' || it == 'Ё' }) return "Объясните значение по-русски"
        if (m.lowercase().trim('.', ' ') == word.trim().lowercase()) return "Значение не должно повторять само слово"
        for (t in m.lowercase().split(Regex("[^а-яёa-z]+")).filter { it.length >= 2 }) {
            if (t.none { it in RU_V || it in EN_V }) if (t.length >= 3) return "«$t» не похоже на слово"
            if (Regex("(.)\\1\\1").containsMatchIn(t)) return "«$t» не похоже на слово"
            if (Regex("[^$RU_V$EN_V]{7,}").containsMatchIn(t)) return "«$t» не похоже на слово"
        }
        if (m.split(Regex("\\s+")).size == 1 && letters.length < 4) return "Опишите значение подробнее"
        return null
    }

    fun example(raw: String, word: String): String? {
        val e = raw.trim()
        if (e.isEmpty()) return null
        val stem = word.trim().lowercase().let { if (it.length > 5) it.dropLast(2) else it.take(3) }
        if (!e.lowercase().contains(stem)) return "Пример не содержит это слово, поэтому не попадёт в задания «Вставьте слово»"
        return null
    }
}
