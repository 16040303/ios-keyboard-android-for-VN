package org.iosclone.keyboard.ime

/** Offline Telex; visible text stays in NFC and tones follow the vowel nucleus. */
class VietnameseTelexComposer {
    private data class Letter(val base: Char, val tone: Int = 0)
    private val letters = mutableListOf<Char>()
    private val rawKeys = StringBuilder()
    private var explicitEscape = false
    private val tones = mapOf('f' to 1, 's' to 2, 'r' to 3, 'x' to 4, 'j' to 5)
    val composing: String get() {
        val converted = vietnameseText()
        val raw = rawKeys.toString()
        if (converted == raw || explicitEscape || converted.equals("đ", ignoreCase = true)) return converted
        if (raw.lowercase() in COMMON_ENGLISH || !hasVietnameseShape(converted)) return raw
        return converted
    }
    val isEmpty: Boolean get() = letters.isEmpty()
    fun clear() {
        letters.clear()
        rawKeys.clear()
        explicitEscape = false
    }

    fun textToCommit(): String = composing

    private fun hasVietnameseShape(text: String): Boolean {
        val firstVowel = vowels().firstOrNull() ?: return false
        if (!hasVietnameseOnset(firstVowel)) return false

        val codaStart = (firstVowel until text.length).firstOrNull { !isVowel(text[it]) } ?: text.length
        val nucleus = (firstVowel until codaStart).joinToString("") { base(text[it]).toString() }
        return nucleus in NUCLEI && text.substring(codaStart).lowercase() in CODAS
    }

    private fun hasVietnameseOnset(firstVowel: Int): Boolean =
        (0 until firstVowel).joinToString("") { base(letters[it]).toString() } in ONSETS

    private fun vietnameseText(): String {
        val index = (0 until letters.lastIndex).firstOrNull { base(letters[it]) == 'ư' && base(letters[it + 1]) == 'o' }
        val text = if (index == null) letters.joinToString("") else {
            val first = letters[index]
            val second = letters[index + 1]
            val horn = if (second.isUpperCase()) 'Ơ' else 'ơ'
            buildString {
                for (i in letters.indices) append(when (i) {
                    index -> decode(first).base
                    index + 1 -> encode(horn, maxOf(decode(first).tone, decode(second).tone))
                    else -> letters[i]
                })
            }
        }
        // Huơ and thuở have a horn on o alone. Keep the underlying pair so
        // adding more letters can produce hươu or thưởng.
        return if (text.equals("hươ", ignoreCase = true) || text.equals("thưở", ignoreCase = true))
            text.replace('ư', 'u').replace('Ư', 'U') else text
    }

    private fun decode(c: Char): Letter = GLYPHS[c] ?: Letter(c)
    private fun encode(c: Char, tone: Int): Char = VOWEL_ROWS[c]?.get(tone) ?: c
    private fun base(c: Char) = decode(c).base.lowercaseChar()
    private fun isVowel(c: Char) = c in GLYPHS
    private fun change(i: Int, shape: Char) {
        val old = letters[i]
        letters[i] = encode(if (old.isUpperCase()) shape.uppercaseChar() else shape, decode(old).tone)
    }
    private fun tone(): Int = letters.firstNotNullOfOrNull { decode(it).tone.takeIf { tone -> tone != 0 } } ?: 0
    private fun vowels(): List<Int> {
        val all = letters.indices.filter { isVowel(letters[it]) }
        if (all.size < 2) return all
        val i = all.first()
        val skip = i > 0 && ((base(letters[i - 1]) == 'q' && base(letters[i]) == 'u') ||
            (base(letters[i - 1]) == 'g' && base(letters[i]) == 'i'))
        return if (skip) all.drop(1) else all
    }
    private fun target(): Int? {
        val v = vowels()
        if (v.isEmpty()) return null
        v.lastOrNull { base(letters[it]) in "êơ" }?.let { return it }
        v.firstOrNull { base(letters[it]) in "ăâôư" }?.let { return it }
        if (v.size == 1) return v[0]
        if (v.size >= 3) return v[v.size - 2]
        // Common tone spelling: hòa, khỏe, thủy; hoán, huỳnh with final consonants.
        return if (v.last() < letters.lastIndex) v.last() else v.first()
    }
    private fun setTone(t: Int) {
        for (i in letters.indices) letters[i] = decode(letters[i]).base
        target()?.let { letters[it] = encode(letters[it], t) }
    }
    fun backspace() {
        if (letters.isEmpty()) return
        val visible = composing
        if (visible == rawKeys.toString()) {
            // Editing a literal word removes the character the user actually saw.
            clear()
            letters.addAll(visible.dropLast(1).toList())
        } else {
            letters.removeAt(letters.lastIndex)
            setTone(tone())
        }
        // The visible grapheme was removed, which can represent several physical keys.
        // Use the edited text as the new baseline for any subsequent literal fallback.
        rawKeys.clear()
        rawKeys.append(vietnameseText())
        explicitEscape = false
    }
    fun input(c: Char) {
        val k = c.lowercaseChar()
        val repeatedKey = rawKeys.lastOrNull()?.lowercaseChar() == k
        rawKeys.append(c)
        val t = tone()
        val vowel = vowels().takeIf { it.isEmpty() || hasVietnameseOnset(it.first()) }.orEmpty()
        val requestedTone = tones[k]
        if (requestedTone != null && vowel.isNotEmpty()) {
            if (t == requestedTone) {
                explicitEscape = explicitEscape || repeatedKey
                setTone(0)
                letters.add(c)
            }
            else setTone(requestedTone)
            return
        }
        if (k == 'z' && letters.any { decode(it).tone != 0 || base(it) in "ăâêôơưđ" }) {
            explicitEscape = true
            for (i in letters.indices) {
                val old = letters[i]
                val plain = when (base(old)) {
                    'ă', 'â' -> 'a'; 'ê' -> 'e'; 'ô', 'ơ' -> 'o'; 'ư' -> 'u'; 'đ' -> 'd'
                    else -> base(old)
                }
                letters[i] = if (old.isUpperCase()) plain.uppercaseChar() else plain
            }
            return
        }
        val initial = letters.firstOrNull()?.let(::base)
        if (k == 'd' && (initial == 'd' || initial == 'đ') && (letters.size == 1 || vowel.isNotEmpty())) {
            if (base(letters[0]) == 'đ') {
                explicitEscape = explicitEscape || repeatedKey
                change(0, 'd')
                letters.add(c)
            }
            else change(0, 'đ')
            return
        }
        if (k in "aeo" && vowel.isNotEmpty()) {
            val shape = when (k) { 'a' -> 'â'; 'e' -> 'ê'; else -> 'ô' }
            val i = vowel.lastOrNull { base(letters[it]) == k || base(letters[it]) == shape }
            if (i != null && base(letters[i]) == k) { change(i, shape); setTone(t); return }
            if (i != null && base(letters[i]) == shape) {
                explicitEscape = explicitEscape || repeatedKey
                change(i, k); letters.add(c); setTone(t); return
            }
        }
        if (k == 'w' && letters.isEmpty()) {
            letters.add(if (c.isUpperCase()) 'Ư' else 'ư')
            return
        }
        if (k == 'w' && repeatedKey && rawKeys.length == 2 && letters.size == 1 && base(letters[0]) == 'ư') {
            explicitEscape = true
            letters[0] = c
            return
        }
        if (k == 'w' && vowel.isNotEmpty()) {
            val i = vowel.lastOrNull { base(letters[it]) in "aăoơuư" }
            val j = i?.minus(1)?.takeIf { it in vowel }
            if (i == null) {
                letters.add(c)
                return
            }
            if (j != null && j == i - 1 && base(letters[j]) in "uư" && base(letters[i]) in "oơ") {
                if (base(letters[j]) == 'ư' && base(letters[i]) == 'ơ') {
                    explicitEscape = true
                    change(j, 'u'); change(i, 'o'); letters.add(c)
                } else { change(j, 'ư'); change(i, 'ơ') }
                setTone(t); return
            }
            val shape = when (base(letters[i])) { 'a' -> 'ă'; 'o' -> 'ơ'; 'u' -> 'ư'; else -> null }
            if (shape != null) { change(i, shape); setTone(t); return }
            val plain = when (base(letters[i])) { 'ă' -> 'a'; 'ơ' -> 'o'; 'ư' -> 'u'; else -> null }
            if (plain != null) {
                explicitEscape = true
                change(i, plain)
                letters.add(c)
                setTone(t)
                return
            }
        }
        letters.add(c)
        val newTone = decode(c).tone
        setTone(if (newTone != 0) newTone else t)
    }
    private companion object {
        val VOWEL_ROWS = buildMap {
            for (row in listOf("aàáảãạ", "ăằắẳẵặ", "âầấẩẫậ", "eèéẻẽẹ",
                "êềếểễệ", "iìíỉĩị", "oòóỏõọ", "ôồốổỗộ", "ơờớởỡợ",
                "uùúủũụ", "ưừứửữự", "yỳýỷỹỵ")) {
                put(row.first(), row)
                val upper = row.uppercase()
                put(upper.first(), upper)
            }
        }
        val GLYPHS = buildMap {
            for ((base, row) in VOWEL_ROWS) row.forEachIndexed { tone, glyph -> put(glyph, Letter(base, tone)) }
        }
        val ONSETS = setOf("", "b", "c", "ch", "d", "đ", "g", "gh", "gi", "h", "k", "kh",
            "l", "m", "n", "ng", "ngh", "nh", "p", "ph", "qu", "r", "s", "t", "th", "tr", "v", "x")
        val NUCLEI = setOf("a", "ă", "â", "e", "ê", "i", "o", "ô", "ơ", "u", "ư", "y",
            "ai", "ao", "au", "ay", "âu", "ây", "eo", "êu", "ia", "iê", "iu", "oa", "oă", "oe",
            "oi", "ôi", "ơi", "oo", "ua", "uâ", "uê", "ui", "uo", "uô", "uơ", "uy", "ưa", "ưi",
            "ươ", "ưu", "yê", "iêu", "oai", "oao", "oay", "oeo", "uây", "uôi", "uya",
            "uyê", "uyu", "ươi", "ươu", "yêu")
        val CODAS = setOf("", "m", "n", "ng", "nh", "c", "ch", "p", "t")

        // A syllable check alone cannot distinguish these literals from early tone marks.
        val COMMON_ENGLISH = setOf("test", "text", "fast", "fact", "last", "past", "west", "east",
            "post", "cost", "cast", "lost", "host", "list", "just", "best", "next", "gif", "gifs")
    }
}
