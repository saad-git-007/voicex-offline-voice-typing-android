package com.voicex.app

import com.voicex.app.output.Transliteration
import org.junit.Assert.assertEquals
import org.junit.Test

class TransliterationTest {
  private fun t(s: String) = Transliteration.apply(s)

  @Test fun commonSpellingsBecomeOfficial() {
    assertEquals("Ḥaḍrat Khalīfatul Masīḥ gave the Khuṭbā.", t("Hazrat Khalifatul Masih gave the Khutba."))
    assertEquals("Ḥaḍrat Khalīfatul Masīḥ", t("Hadhrat Khalifa tul Maseeh"))
    assertEquals("Ḥuḍūr said", t("Huzoor said"))
    assertEquals("the Jamā‘at", t("the Jamaat"))
    assertEquals("the Jamā‘at", t("the Jama'at"))
    assertEquals("Jalsa Sālāna in Qādiān", t("Jalsa Salana in Qadian"))
    assertEquals("Ijtimā‘ of Khuddāmul Ahmadiyya", t("Ijtema of Khuddam-ul-Ahmadiyya"))
    assertEquals("Lajna Imāillāh and Anṣārullāh", t("Lajna Imaillah and Ansarullah"))
    assertEquals("Aṭfālul Aḥmadiyya", t("Atfal ul Ahmadiyya"))
    assertEquals("Qur’ān", t("Quran"))
    assertEquals("‘Īd", t("Eid"))
    assertEquals("Bai‘at", t("Baiat"))
    assertEquals("Ḥadīth", t("Hadees"))
  }

  @Test fun izafatAndConnectors() {
    assertEquals("Waqf Nau", t("Waqf-e-Nau"))
    assertEquals("Waqf Nau", t("Waqfe Nau"))
    assertEquals("Majlis Shūrā", t("Majlis-e-Shura"))
    assertEquals("Taḥrīk-i-Jadīd", t("Tehrik-e-Jadid"))
    assertEquals("Taḥrīk-i-Jadīd", t("Tahrik Jadid"))
    assertEquals("Iṣlāḥ-o-Irshād", t("Islah o Irshad"))
    assertEquals("Masīḥ Mau‘ūd", t("Masih-e-Maud"))
  }

  @Test fun longestPhraseWins() {
    assertEquals("Khalīfatul Masīḥil Awwal", t("Khalifatul Masih ul Awwal"))
    assertEquals("Khalīfatul Masīḥir Rābi‘", t("Khalifatul Masihir Rabi"))
    assertEquals("Wakīlut Tabshīr", t("Wakil ul Tabshir"))
    assertEquals("Wakīlut Tabshīr", t("Wakilut Tabshir"))
    assertEquals("Wakīlul Māl III", t("Wakilul Mal III"))
    assertEquals("Majlis Mushāwarat", t("majlis mushawarat"))
  }

  @Test fun punctuationAndPossessivesKept() {
    assertEquals("Ḥuḍūr’s message, Jamā‘at's work.", t("Huzoor’s message, Jamaat's work."))
    // A phrase never spans punctuation: "Waqf. Nau" stays two words.
    assertEquals("Waqf. Nau", t("Waqf. Nau"))
  }

  @Test fun englishWordsUntouched() {
    val s = "I am at the mall with my ID, amen. Allah knows. The mouse ate sales data, Rabbi."
    assertEquals(s, t(s))
    assertEquals("Hello world, how are you today?", t("Hello world, how are you today?"))
    assertEquals("", t(""))
  }

  @Test fun otherScriptsUntouched() {
    val ur = "حضرت خلیفۃ المسیح نے خطبہ دیا"
    assertEquals(ur, t(ur))
  }

  @Test fun realTranscript() {
    assertEquals(
      "Majlis Khuddāmul Ahmadiyya will have to tell Ṣadr ṣāḥib about which Majdis are they going to and how they're going to work with Ṣan‘at-o-Tijārat.",
      t("Majlis Khudna Mul Ahmadiyya will have to tell Sadhar Sahib about which Majdis are they going to and how they're going to work with San'at-o-Tijarat."),
    )
  }

  @Test fun greeting() {
    for (said in listOf("Assalamu alaikum", "Assalam o Alaikum", "As-salamu alaykum", "Asalam alaikum", "Salaam alaikum", "Assalamualaikum"))
      assertEquals(said, "Assalām ‘Alaikum, everyone.", t("$said, everyone."))
  }

  @Test fun reply() {
    for (said in listOf("Walaikum salam", "Wa alaikum salam", "Wa alaikum assalam", "Walaikum assalam", "Wa alaykum as-salam",
      "Walaikumus salam", "Wa'alaikum salaam", "Waalaikumsalam"))
      assertEquals(said, "Wa'laikum Salām, brother.", t("$said, brother."))
  }

  @Test fun thanks() {
    for (said in listOf("Jazakallah", "JazakAllah", "Jazak Allah", "Jazak'Allah", "jazakalla", "Jazaak Allah"))
      assertEquals(said, "Jazāk'Allāh for the help.", t("$said for the help."))
    assertEquals("Jazāk'Allāh Khair", t("Jazakallah Khair"))
  }

  @Test fun reportedMishearings() {
    assertEquals("Jazāk'Allāh, see you at Jalsa Sālāna.", t("Jazakullah, see you at Jaza Solana."))
    assertEquals("Jalsa Sālāna", t("Jalsa Solana"))
    assertEquals("Jalsa Sālāna", t("Jalsa Salana"))
    assertEquals("Our Ḥalqa meets on Friday.", t("Our Halka meets on Friday."))
    assertEquals("Ḥalqa", t("Halqa"))
  }

  @Test fun jadidAndAfsar() {
    assertEquals(
      "Taḥrīk-i-Jadīd and Waqf Jadīd will be there too along with their Afsar Jalsa Gāh.",
      t("Tarik Jade and Wakse Jade will be there too along with their Afsir Jalsa Gāh."),
    )
    assertEquals("Afsar Jalsa Gāh", t("Afsur Jalsa Gah"))
    assertEquals("Afsar", t("Afsar"))
    assertEquals("A jade ring", t("A jade ring"))
  }

  @Test fun qaidSahib() {
    assertEquals("Please ask Qā’id ṣāḥib.", t("Please ask Kait Saib."))
    assertEquals("Qā’id ṣāḥib", t("Qaid Sahib"))
    assertEquals("Qā’id ṣāḥib", t("Kaid Sahab"))
    assertEquals("Ḥiṣṣa Jā’idād", t("Hissa Jaidad"))
  }

  @Test fun qaidSabAndTeharike() {
    assertEquals("Qā’id ṣāḥib", t("Khait Sab"))
    assertEquals("Ṣadr ṣāḥib", t("Sadar Sab"))
    for (said in listOf("Teharike Jade", "Teharik Jade", "Tehrike Jade", "Tehreek Jade", "Teharike Jadid", "Tehreek Jadid"))
      assertEquals(said, "Taḥrīk-i-Jadīd", t(said))
  }

  @Test fun kaiSahib() {
    for (said in listOf("Kai Sahib", "Kai Sahab", "Kai Saib", "Kai Sab", "Qaid Sahib", "Khait Sab"))
      assertEquals(said, "Please ask Qā’id ṣāḥib.", t("Please ask $said."))
    assertEquals("Kai is here.", t("Kai is here."))
  }

  @Test fun amila() {
    for (said in listOf("Amla", "amla", "Aamla", "Amlah", "Amila", "Aamila"))
      assertEquals(said, "The ‘Āmila meeting is today.", t("The $said meeting is today."))
  }

  @Test fun terekiAndMukfejade() {
    assertEquals("Taḥrīk-i-Jadīd and Waqf Jadīd", t("Tereki Jade and Mukfejade"))
    for (said in listOf("Tereki Jade", "Tereke Jade", "Terek Jade", "Tereek Jade", "Tereki Jadid"))
      assertEquals(said, "Taḥrīk-i-Jadīd", t(said))
    for (said in listOf("Mukfejade", "Mukfe Jade", "Wakfejade", "Waqfe Jade", "Waqfe Jadid"))
      assertEquals(said, "Waqf Jadīd", t(said))
  }

  @Test fun sadrSahib() {
    for (said in listOf("Sadasayab", "Sadasab", "sada sab", "Sada Sayab", "Sada Sahib", "Sadar Sahib", "Sadr Sahab"))
      assertEquals(said, "Please tell Ṣadr ṣāḥib.", t("Please tell $said."))
  }

  @Test fun kaitzabAndInshallah() {
    assertEquals("Qā’id ṣāḥib will come inshā’Allāh.", t("Kaitzab will come inshallah."))
    for (said in listOf("Kaitzab", "Kaitsab", "Kait Sab", "Kaid Sab"))
      assertEquals(said, "Qā’id ṣāḥib", t(said))
    for (said in listOf("Inshallah", "InshaAllah", "Insha Allah", "Insha'Allah", "In sha Allah", "Inshaallah", "Inshalla"))
      assertEquals(said, "See you then, inshā’Allāh.", t("See you then, $said."))
    assertEquals("Allah", t("Allah"))
  }

  @Test fun kaitzaAndAlikum() {
    assertEquals("Assalām ‘Alaikum, Qā’id ṣāḥib.", t("Aslam alikum, Kaitza."))
    for (said in listOf("Aslam Alikum", "Aslam Alaikum", "Asalam alikum", "Assalam alikum", "Salam alikum"))
      assertEquals(said, "Assalām ‘Alaikum", t(said))
    for (said in listOf("Walikum salam", "Wa alikum salam", "Walikum assalam"))
      assertEquals(said, "Wa'laikum Salām", t(said))
    assertEquals("Aslam is here.", t("Aslam is here."))
  }

  @Test fun ofSirIsAfsar() {
    assertEquals(
      "Afsar Jalsa Sālāna, Afsar Jalsa Gāh, Afsar Khidmat Khalq.",
      t("Of Sir Jalsa Sālāna, of Sir Jalsa Gāh, of Sir Hidmate Khalk."),
    )
    assertEquals("Afsar Jalsa Sālāna", t("of sir Jalsa Salana"))
    assertEquals("Khidmat Khalq", t("Hidmate Khalk"))
    assertEquals("Khidmat Khalq", t("Hidmat-e-Khalq"))
    assertEquals("The knighthood of Sir John.", t("The knighthood of Sir John."))
  }

  @Test fun muhtamim() {
    for (said in listOf("Motonim", "Motamim", "Mutamim", "Mohtamim", "Muhtamim"))
      assertEquals(said, "Muhtamim ṣāḥib will speak.", t("$said Sahib will speak."))
  }

  @Test fun rabita() {
    for (said in listOf("Rapta", "Rabta", "Rabtah", "Rabita", "Raabta"))
      assertEquals(said, "Please stay in Rābiṭa with him.", t("Please stay in $said with him."))
    assertEquals("Rābi‘", t("Rabi"))
  }

  @Test fun khHeardAsH() {
    assertEquals("Khuddām", t("Huddham"))
    assertEquals("Khuddām", t("huddam"))
    assertEquals("Majlis Khuddāmul Ahmadiyya meets today.", t("Majlis Huddham ul Ahmadiyya meets today."))
    assertEquals("Majlis Khuddāmul Ahmadiyya", t("Majlis Huddhamul Ahmadiyya"))
    assertEquals("Khilāfat", t("Hilafat"))
  }

  @Test fun nearMissPhrasesOnly() {
    assertEquals("Khuddāmul Ahmadiyya", t("Khudna Mul Ahmadiyya"))
    assertEquals("Khalīfatul Masīḥ", t("Khalifatul Masiha"))
    // Single words are never matched loosely, and short phrases need an exact key.
    assertEquals("A Muslim shared the parallel results.", t("A Muslim shared the parallel results."))
    assertEquals("abuse occurs in the area of products", t("abuse occurs in the area of products"))
  }

  @Test fun sadhirMajilisAndDilSaga() {
    assertEquals(
      "Assalām ‘Alaikum how are you doing? Can you please talk to Ṣadr Majlis Khuddāmul Ahmadiyya on arranging a meeting with Nāẓim Tarbiyat and Waqf Nau? " +
        "Also please talk to Afsar Jalsa Sālāna and Afsar Jalsa Gāh so we can hold our Tarbiyat meeting properly and on time with Ṣadr ṣāḥib and Qā’id ṣāḥib.",
      t("Assalamu alaikum how are you doing? Can you please talk to Sadhir Majilis Khuddamul Ahmadiyya on arranging a meeting with Nazim Tarbiyat and Wakfe Noah? " +
        "Also please talk to Afsar Dalsa Salana and Afsar Dil Saga so we can hold our Tarpiyat meeting properly and on time with Sadhir Sahib and Qaid Sahib."),
    )
    for (said in listOf("Wakfe Noah", "Waqf-e-Noah", "Waqf Noah", "Waqfe Now")) assertEquals(said, "Waqf Nau", t(said))
    val english = "Noah is here now. The saga of Dalton, a sadder story."
    assertEquals(english, t(english))
  }

  @Test fun wakfiNawaAfsardilAndSadh() {
    for (said in listOf("Wakfi Nawa", "Wakfe Nawa", "Waqfi Nau", "Wakfi Noah")) assertEquals(said, "Waqf Nau", t(said))
    for (said in listOf("Afsardil Sa Gha", "Afsardil Saga", "Afsar Dil Sa Gha", "Afsar Jalsa Gha", "Afsar Jalsa Gah")) assertEquals(said, "Afsar Jalsa Gāh", t(said))
    for (said in listOf("Sadh ṣāḥib", "Sadh Sahib", "Sadh Sab", "Sad Sahib")) assertEquals(said, "Please tell Ṣadr ṣāḥib.", t("Please tell $said."))
    val english = "A sad day for the saga. Dill is a herb."
    assertEquals(english, t(english))
  }

  @Test fun guidesabAndKitesap() {
    for (said in listOf("Guidesab", "Guide Sab", "Guide Sahib", "Kitesap", "Kite Sap", "Kitesab", "Kite Sahib", "Kaitsap"))
      assertEquals(said, "Please ask Qā’id ṣāḥib.", t("Please ask $said."))
    val english = "The guide said the kites are up. A guide's app, a kite."
    assertEquals(english, t(english))
  }

  @Test fun qaidSahibRunTogether() {
    for (said in listOf("Kaitsa", "Kaitab", "Kait sa", "Kaidsa", "Kaidab", "Kaidsab", "Khaitsab", "Kaitzap", "Qaidsa", "Qaidab", "Qaidsahib"))
      assertEquals(said, "Please ask Qā’id ṣāḥib.", t("Please ask $said."))
    assertEquals("Qā’id said yes.", t("Qaid said yes."))
    assertEquals("Qā’id sat down.", t("Qaid sat down."))
    assertEquals("Qā’id about it", t("Qaid about it"))
  }

  @Test fun urduPhrases() {
    val cases =
      listOf(
        "السلام علیکم ورحمۃ اللہ وبرکاتہ" to "اَلسَّلاَمُ عَلَيْكُم وَرَحْمَةُ اللهِ وَبَرَكَاتُه",
        "السلام علیکم و رحمت اللہ و برکاتہ" to "اَلسَّلاَمُ عَلَيْكُم وَرَحْمَةُ اللهِ وَبَرَكَاتُه",
        "السلام علیکم، آپ کیسے ہیں؟" to "اَلسَّلاَمُ عَلَيْكُم، آپ کیسے ہیں؟",
        "وعلیکم السلام ورحمۃ اللہ وبرکاتہ۔" to "وعَلَيْكُم اَلسَّلاَم وَرَحْمَةُ اللهِ وَبَرَكَاتُه۔",
        "و علیکم السلام و رحمۃ اللہ و برکاتہ" to "وعَلَيْكُم اَلسَّلاَم وَرَحْمَةُ اللهِ وَبَرَكَاتُه",
        "آمین، ثم آمین، یا رب العالمین۔" to "آمين ثم آمین يا رب العالمين۔",
        "الحمدللہ علی ذالک" to "الْحَمْدُ لِلَّهِ عَلَىٰ ذَٰلِكَ",
        "الحمد لله على ذلك" to "الْحَمْدُ لِلَّهِ عَلَىٰ ذَٰلِكَ",
        "یہ اللہ تعالیٰ کا فضل ہے۔" to "یہ اللہ تعالٰی کا فضل ہے۔",
        "انا للہ و انا الیہ راجعون" to "إِنَّا لِلّهِ وَإِنَّا إِلَيْهِ رَاجِعونَ",
        "إنا لله وإنا إليه راجعون" to "إِنَّا لِلّهِ وَإِنَّا إِلَيْهِ رَاجِعونَ",
        "جزاکم اللہ احسن الجزاء" to "جَزَاكُمُ اللهُ اَحْسَنَ الْجَزَاء",
        // The same phrase typed with stretched letters and presentation forms.
        "ﻭﻋَﻠَﻴــْــﻜُﻢ ﺍَﻟﺴَّـــــــﻼَﻡ ﻭَﺭَﺣْﻤَﺔُ ﺍﻟﻠﻪِ ﻭَﺑَﺮَﻛـَـﺎﺗُﻪ" to "وعَلَيْكُم اَلسَّلاَم وَرَحْمَةُ اللهِ وَبَرَكَاتُه",
      )
    for ((said, written) in cases) assertEquals(said, written, t(said))
  }

  @Test fun urduRahmatSpellings() {
    val rest = "وَرَحْمَةُ اللهِ وَبَرَكَاتُه"
    for (r in listOf("ورحمتہ اللہ وبرکاتہ", "و رحمتہ اللہ و برکاتہ", "ورحمتہ اللہ و برکاتہ", "ورحمۃ اللہ وبرکاتہ", "ورحمت اللہ وبرکاتہ", "ورحمة الله وبركاته")) {
      assertEquals(r, "وعَلَيْكُم اَلسَّلاَم $rest", t("وعلیکم السلام $r"))
      // As reported: the first half already has its vowel marks.
      assertEquals(r, "وعَلَيْكُم اَلسَّلاَم $rest", t("وعَلَيْكُم اَلسَّلاَم $r"))
      assertEquals(r, "اَلسَّلاَمُ عَلَيْكُم $rest", t("السلام علیکم $r"))
    }
    assertEquals("اللہ کی رحمت ہو", t("اللہ کی رحمت ہو"))
  }

  @Test fun urduOtherTextUntouched() {
    for (s in listOf("اللہ کا شکر ہے۔", "آمین", "اسلام ایک مذہب ہے۔", "الحمدللہ، سب ٹھیک ہے۔", "جزاکم اللہ", "وہ کل آئے گا۔ السلام۔ علیکم"))
      assertEquals(s, t(s))
    for ((phrase, _) in com.voicex.app.output.UrduPhrases.PHRASES) assertEquals(phrase, t(phrase))
  }

  @Test fun everyTermMapsToItself() {
    for (term in Transliteration.TERMS + Transliteration.DERIVED_TERMS) assertEquals(term, t(term))
  }
}
