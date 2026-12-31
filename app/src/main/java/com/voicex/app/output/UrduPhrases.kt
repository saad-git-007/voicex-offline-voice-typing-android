package com.voicex.app.output

import java.text.Normalizer

/**
 * The Urdu-script half of [Transliteration]: set phrases in an Urdu transcript are written out properly, with their
 * vowel marks. Only whole phrases are replaced, never single words, and Latin text is not touched.
 *
 * Matching ignores vowel marks, spaces, stretched letters and the Arabic/Urdu variants of the same letter
 * (ي/ی, ك/ک, ه/ہ/ة/ۃ), because speech models mix them freely. Unit-tested in TransliterationTest.
 */
internal object UrduPhrases {
  /** Phrase as it should appear -> plain spellings it is recognised by. */
  val PHRASES: List<Pair<String, List<String>>> =
    listOf(
      "اَلسَّلاَمُ عَلَيْكُم" to
        listOf("السلام علیکم", "اسلام علیکم", "اسلام و علیکم"),
      "اَلسَّلاَمُ عَلَيْكُم وَرَحْمَةُ اللهِ" to
        listOf("السلام علیکم ورحمۃ اللہ", "السلام علیکم ورحمت اللہ"),
      "اَلسَّلاَمُ عَلَيْكُم وَرَحْمَةُ اللهِ وَبَرَكَاتُه" to
        listOf("السلام علیکم ورحمۃ اللہ وبرکاتہ", "السلام علیکم ورحمت اللہ وبرکاتہ", "اسلام علیکم ورحمۃ اللہ وبرکاتہ", "اسلام علیکم ورحمت اللہ وبرکاتہ"),
      "وعَلَيْكُم اَلسَّلاَم" to
        listOf("وعلیکم السلام", "وعلیکم اسلام"),
      "وعَلَيْكُم اَلسَّلاَم وَرَحْمَةُ اللهِ" to
        listOf("وعلیکم السلام ورحمۃ اللہ", "وعلیکم السلام ورحمت اللہ"),
      "وعَلَيْكُم اَلسَّلاَم وَرَحْمَةُ اللهِ وَبَرَكَاتُه" to
        listOf("وعلیکم السلام ورحمۃ اللہ وبرکاتہ", "وعلیکم السلام ورحمت اللہ وبرکاتہ", "وعلیکم اسلام ورحمۃ اللہ وبرکاتہ", "وعلیکم اسلام ورحمت اللہ وبرکاتہ"),
      "آمين ثم آمین يا رب العالمين" to
        listOf("آمین ثم آمین یا رب العالمین", "آمین ثمہ آمین یا رب العالمین", "آمین ثم آمین یا رب العلمین"),
      "الْحَمْدُ لِلَّهِ عَلَىٰ ذَٰلِكَ" to
        listOf("الحمد للہ علی ذلک", "الحمد للہ علی ذالک", "الحمد اللہ علی ذلک", "الحمد اللہ علی ذالک"),
      "اللہ تعالٰی" to
        listOf("اللہ تعالی", "اللہ تعالا"),
      "إِنَّا لِلّهِ وَإِنَّا إِلَيْهِ رَاجِعونَ" to
        listOf("انا للہ وانا الیہ راجعون", "انا اللہ وانا الیہ راجعون"),
      "جَزَاكُمُ اللهُ اَحْسَنَ الْجَزَاء" to
        listOf("جزاکم اللہ احسن الجزاء"),
    )

  private const val MAX_WORDS = 10
  private val WORD = Regex("""[\p{L}\p{M}]+""")

  /** What may stand between two words of one phrase: spaces, a comma, invisible joiners and direction marks. */
  private val GAP = Regex("""[\s\u00A0،,\u200B-\u200F]+""")

  private val index: Map<String, String> by lazy {
    buildMap { for ((phrase, spellings) in PHRASES) for (s in spellings + phrase) put(key(s), phrase) }
  }

  fun apply(text: String): String {
    if (text.none { it in '\u0600'..'\u06FF' || it in '\uFB50'..'\uFDFF' || it in '\uFE70'..'\uFEFC' }) return text
    val words = WORD.findAll(text).toList()
    val out = StringBuilder(text.length + 32)
    var copied = 0
    var i = 0
    while (i < words.size) {
      var end = i
      while (end + 1 < words.size && end + 1 - i < MAX_WORDS && GAP.matches(text.substring(words[end].range.last + 1, words[end + 1].range.first))) end++
      // Longest phrase first, so the full greeting wins over its first two words.
      val last = (end downTo i).firstOrNull { j -> key(text.substring(words[i].range.first, words[j].range.last + 1)) in index }
      if (last == null) {
        i++
        continue
      }
      val stop = words[last].range.last + 1
      out.append(text, copied, words[i].range.first).append(index.getValue(key(text.substring(words[i].range.first, stop))))
      copied = stop
      i = last + 1
    }
    return out.append(text, copied, text.length).toString()
  }

  /** Bare letters only, with the variants of one letter folded together. */
  private fun key(s: String): String {
    val b = StringBuilder(s.length)
    for (c in Normalizer.normalize(s, Normalizer.Form.NFKD)) {
      when (c) {
        'ـ', 'ء' -> Unit
        'ي', 'ى', 'ے' -> b.append('ی')
        'ك' -> b.append('ک')
        'ه', 'ة', 'ۃ', 'ھ', 'ە' -> b.append('ہ')
        'ٱ' -> b.append('ا')
        else -> if (c.isLetter()) b.append(c)
      }
    }
    // "Rahmatullah" is written رحمۃ, رحمت or رحمتہ.
    return b.toString().replace("رحمتہ", "رحمہ").replace("رحمت", "رحمہ")
  }
}
