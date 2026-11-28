package com.example.live

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

class QuranRepository(context: Context) {
    private val cacheDir = File(context.cacheDir, "quran_cache").apply { mkdirs() }
    private val surahMemCache = ConcurrentHashMap<Int, List<QuranAyahItem>>()
    private val paraMemCache = ConcurrentHashMap<Int, List<QuranAyahItem>>()

    suspend fun loadSurah(surahNumber: Int): Result<List<QuranAyahItem>> = withContext(Dispatchers.IO) {
        surahMemCache[surahNumber]?.let { return@withContext Result.success(it) }

        val cacheFile = File(cacheDir, "surah_${surahNumber}_v2.json")
        if (cacheFile.exists()) {
            runCatching { parseCachedAyahList(cacheFile.readText()) }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let {
                    surahMemCache[surahNumber] = it
                    return@withContext Result.success(it)
                }
        }

        val networkResult = runCatching {
            coroutineScope {
                val alquranDeferred = async {
                    fetchJson("https://api.alquran.cloud/v1/surah/$surahNumber/editions/quran-uthmani,ur.jalandhry,en.sahih")
                }
                val quranComDeferred = async {
                    runCatching { fetchQuranComChapterWords(surahNumber) }.getOrNull() ?: emptyMap()
                }

                val root = JSONObject(alquranDeferred.await())
                val data = root.getJSONArray("data")
                val arSurah = data.getJSONObject(0)
                val urSurah = data.getJSONObject(1)
                val enSurah = data.getJSONObject(2)
                val wordMap = quranComDeferred.await()

                val surahEnName = arSurah.optString("englishName", "Surah $surahNumber")
                val arAyahs = arSurah.getJSONArray("ayahs")
                val urAyahs = urSurah.getJSONArray("ayahs")
                val enAyahs = enSurah.getJSONArray("ayahs")

                val result = ArrayList<QuranAyahItem>(arAyahs.length())
                for (i in 0 until arAyahs.length()) {
                    val arObj = arAyahs.getJSONObject(i)
                    val urObj = urAyahs.optJSONObject(i)
                    val enObj = enAyahs.optJSONObject(i)
                    val numInSurah = arObj.optInt("numberInSurah", i + 1)
                    val verseKey = "$surahNumber:$numInSurah"
                    val qcom = wordMap[verseKey]
                    val fallbackAr = stripLeadingBismillahIfNeeded(
                        rawText = arObj.optString("text", ""),
                        surahNumber = surahNumber,
                        numberInSurah = numInSurah
                    )
                    result.add(
                        QuranAyahItem(
                            numberInSurah = numInSurah,
                            surahNumber = surahNumber,
                            surahName = surahEnName,
                            arabicText = qcom?.arabicText?.takeIf { it.isNotBlank() } ?: fallbackAr,
                            urduTranslation = urObj?.optString("text", "") ?: "",
                            englishTranslation = enObj?.optString("text", "") ?: "",
                            wordAudioUrls = qcom?.wordAudioUrls ?: emptyList()
                        )
                    )
                }
                result
            }
        }

        networkResult.onSuccess { ayahs ->
            if (ayahs.isNotEmpty()) {
                surahMemCache[surahNumber] = ayahs
                runCatching { cacheFile.writeText(serializeAyahList(ayahs)) }
            }
        }

        if (networkResult.isSuccess && networkResult.getOrNull()?.isNotEmpty() == true) {
            return@withContext networkResult
        }

        val offline = OFFLINE_QURAN_AYAHS_BY_SURAH[surahNumber]
        if (!offline.isNullOrEmpty()) {
            return@withContext Result.success(offline)
        }

        Result.failure(
            networkResult.exceptionOrNull()
                ?: IllegalStateException("Internet connection needed to download Surah $surahNumber for the first time.")
        )
    }

    suspend fun loadPara(paraNumber: Int): Result<List<QuranAyahItem>> = withContext(Dispatchers.IO) {
        paraMemCache[paraNumber]?.let { return@withContext Result.success(it) }

        val cacheFile = File(cacheDir, "para_${paraNumber}_v2.json")
        if (cacheFile.exists()) {
            runCatching { parseCachedAyahList(cacheFile.readText()) }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let {
                    paraMemCache[paraNumber] = it
                    return@withContext Result.success(it)
                }
        }

        val networkResult = runCatching {
            coroutineScope {
                val arDeferred = async { fetchJson("https://api.alquran.cloud/v1/juz/$paraNumber/quran-uthmani") }
                val urDeferred = async { fetchJson("https://api.alquran.cloud/v1/juz/$paraNumber/ur.jalandhry") }
                val enDeferred = async { fetchJson("https://api.alquran.cloud/v1/juz/$paraNumber/en.sahih") }
                val quranComDeferred = async {
                    runCatching { fetchQuranComJuzWords(paraNumber) }.getOrNull() ?: emptyMap()
                }

                val arAyahs = JSONObject(arDeferred.await()).getJSONObject("data").getJSONArray("ayahs")
                val urAyahs = JSONObject(urDeferred.await()).getJSONObject("data").getJSONArray("ayahs")
                val enAyahs = JSONObject(enDeferred.await()).getJSONObject("data").getJSONArray("ayahs")
                val wordMap = quranComDeferred.await()

                val result = ArrayList<QuranAyahItem>(arAyahs.length())
                for (i in 0 until arAyahs.length()) {
                    val arObj = arAyahs.getJSONObject(i)
                    val urObj = urAyahs.optJSONObject(i)
                    val enObj = enAyahs.optJSONObject(i)
                    val surahObj = arObj.optJSONObject("surah")
                    val surahNum = surahObj?.optInt("number", 1) ?: 1
                    val numInSurah = arObj.optInt("numberInSurah", i + 1)
                    val verseKey = "$surahNum:$numInSurah"
                    val qcom = wordMap[verseKey]
                    val fallbackAr = stripLeadingBismillahIfNeeded(
                        rawText = arObj.optString("text", ""),
                        surahNumber = surahNum,
                        numberInSurah = numInSurah
                    )
                    result.add(
                        QuranAyahItem(
                            numberInSurah = numInSurah,
                            surahNumber = surahNum,
                            surahName = surahObj?.optString("englishName", "") ?: "",
                            arabicText = qcom?.arabicText?.takeIf { it.isNotBlank() } ?: fallbackAr,
                            urduTranslation = urObj?.optString("text", "") ?: "",
                            englishTranslation = enObj?.optString("text", "") ?: "",
                            wordAudioUrls = qcom?.wordAudioUrls ?: emptyList()
                        )
                    )
                }
                result
            }
        }

        networkResult.onSuccess { ayahs ->
            if (ayahs.isNotEmpty()) {
                paraMemCache[paraNumber] = ayahs
                runCatching { cacheFile.writeText(serializeAyahList(ayahs)) }
            }
        }

        if (networkResult.isSuccess && networkResult.getOrNull()?.isNotEmpty() == true) {
            return@withContext networkResult
        }

        if (paraNumber == 30) {
            val bundledPara30 = (97..114).flatMap { OFFLINE_QURAN_AYAHS_BY_SURAH[it].orEmpty() }
            if (bundledPara30.isNotEmpty()) {
                return@withContext Result.success(bundledPara30)
            }
        }

        Result.failure(
            networkResult.exceptionOrNull()
                ?: IllegalStateException("Internet connection needed to download Para $paraNumber for the first time.")
        )
    }

    private data class QuranComVerseWords(
        val arabicText: String,
        val wordAudioUrls: List<String>
    )

    private fun fetchQuranComChapterWords(surahNumber: Int): Map<String, QuranComVerseWords> {
        val out = LinkedHashMap<String, QuranComVerseWords>()
        var page = 1
        while (true) {
            val raw = fetchJson(
                "https://api.quran.com/api/v4/verses/by_chapter/$surahNumber?words=true&word_fields=text_uthmani&per_page=300&page=$page"
            )
            val root = JSONObject(raw)
            parseQuranComVersesInto(root.optJSONArray("verses"), out)
            val nextPage = root.optJSONObject("pagination")?.optInt("next_page", -1) ?: -1
            if (nextPage <= page) break
            page = nextPage
        }
        return out
    }

    private fun fetchQuranComJuzWords(paraNumber: Int): Map<String, QuranComVerseWords> {
        val out = LinkedHashMap<String, QuranComVerseWords>()
        var page = 1
        while (true) {
            val raw = fetchJson(
                "https://api.quran.com/api/v4/verses/by_juz/$paraNumber?words=true&word_fields=text_uthmani&per_page=300&page=$page"
            )
            val root = JSONObject(raw)
            parseQuranComVersesInto(root.optJSONArray("verses"), out)
            val nextPage = root.optJSONObject("pagination")?.optInt("next_page", -1) ?: -1
            if (nextPage <= page) break
            page = nextPage
        }
        return out
    }

    private fun parseQuranComVersesInto(
        versesArr: JSONArray?,
        out: MutableMap<String, QuranComVerseWords>
    ) {
        if (versesArr == null) return
        for (i in 0 until versesArr.length()) {
            val vObj = versesArr.optJSONObject(i) ?: continue
            val verseKey = vObj.optString("verse_key", "")
            val wordsArr = vObj.optJSONArray("words") ?: continue
            val textParts = ArrayList<String>(wordsArr.length())
            val audioUrls = ArrayList<String>(wordsArr.length())
            for (wIdx in 0 until wordsArr.length()) {
                val wObj = wordsArr.optJSONObject(wIdx) ?: continue
                if (wObj.optString("char_type_name") != "word") continue
                val text = wObj.optString("text_uthmani", "").trim()
                if (text.isEmpty()) continue
                textParts.add(text)
                val relAudio = wObj.optString("audio_url", "").trim()
                audioUrls.add(
                    if (relAudio.isNotEmpty() && relAudio != "null") {
                        if (relAudio.startsWith("http")) relAudio else "https://audio.qurancdn.com/$relAudio"
                    } else {
                        ""
                    }
                )
            }
            if (verseKey.isNotBlank() && textParts.isNotEmpty()) {
                out[verseKey] = QuranComVerseWords(
                    arabicText = textParts.joinToString(" "),
                    wordAudioUrls = audioUrls
                )
            }
        }
    }

    private fun stripLeadingBismillahIfNeeded(
        rawText: String,
        surahNumber: Int,
        numberInSurah: Int
    ): String {
        if (surahNumber == 1 || surahNumber == 9 || numberInSurah != 1) return rawText.trim()
        val prefixes = listOf(
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ",
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ",
            "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ "
        )
        var trimmed = rawText.trim()
        for (prefix in prefixes) {
            if (trimmed.startsWith(prefix)) {
                trimmed = trimmed.removePrefix(prefix).trim()
                break
            }
        }
        return trimmed
    }

    private fun fetchJson(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/125.0 Safari/537.36"
            )
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                throw IllegalStateException("Quran server returned HTTP $code")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun serializeAyahList(items: List<QuranAyahItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("n", item.numberInSurah)
                    put("s", item.surahNumber)
                    put("sn", item.surahName)
                    put("ar", item.arabicText)
                    put("ur", item.urduTranslation)
                    put("en", item.englishTranslation)
                    if (item.wordAudioUrls.isNotEmpty()) {
                        put("wa", JSONArray(item.wordAudioUrls))
                    }
                }
            )
        }
        return arr.toString()
    }

    private fun parseCachedAyahList(raw: String): List<QuranAyahItem> {
        val arr = JSONArray(raw)
        val out = ArrayList<QuranAyahItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val waArr = obj.optJSONArray("wa")
            val waList = if (waArr != null) {
                List(waArr.length()) { idx -> waArr.optString(idx, "") }
            } else {
                emptyList()
            }
            out.add(
                QuranAyahItem(
                    numberInSurah = obj.getInt("n"),
                    surahNumber = obj.getInt("s"),
                    surahName = obj.optString("sn", ""),
                    arabicText = obj.getString("ar"),
                    urduTranslation = obj.optString("ur", ""),
                    englishTranslation = obj.optString("en", ""),
                    wordAudioUrls = waList
                )
            )
        }
        return out
    }
}
