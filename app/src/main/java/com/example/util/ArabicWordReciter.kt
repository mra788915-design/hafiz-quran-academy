package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.live.QuranAyahItem
import kotlinx.coroutines.*
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

enum class QuranQari(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val styleBadge: String,
    val everyAyahFolder: String,
    val fallbackEveryAyahFolder: String? = null
) {
    ALAFASY(
        id = "alafasy",
        displayName = "Sheikh Mishary Rashid Alafasy",
        shortLabel = "Alafasy",
        styleBadge = "Murattal",
        everyAyahFolder = "Alafasy_128kbps"
    ),
    AL_SUDAIS(
        id = "al_sudais",
        displayName = "Sheikh Abdur-Rahman Al-Sudais",
        shortLabel = "Al-Sudais",
        styleBadge = "Haramain",
        everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
        fallbackEveryAyahFolder = "Abdurrahmaan_As-Sudais_64kbps"
    ),
    MAHER_AL_MUAIQLY(
        id = "maher_al_muaiqly",
        displayName = "Sheikh Maher Al-Muaiqly",
        shortLabel = "Al-Muaiqly",
        styleBadge = "Makkah",
        everyAyahFolder = "MaherAlMuaiqly128kbps",
        fallbackEveryAyahFolder = "Maher_Al_Muaiqly_64kbps"
    ),
    HUSARY_MUALLIM(
        id = "husary_muallim",
        displayName = "Sheikh Mahmoud Al-Husary",
        shortLabel = "Al-Husary",
        styleBadge = "Tajweed",
        everyAyahFolder = "Husary_Muallim_128kbps",
        fallbackEveryAyahFolder = "Husary_128kbps"
    ),
    ABDUL_BASIT(
        id = "abdul_basit",
        displayName = "Sheikh Abdul Basit Abdul Samad",
        shortLabel = "Abdul Basit",
        styleBadge = "Murattal",
        everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
        fallbackEveryAyahFolder = "Abdul_Basit_Murattal_64kbps"
    );

    companion object {
        fun fromId(id: String?): QuranQari {
            val clean = id?.trim()?.lowercase(Locale.US).orEmpty()
            return when (clean) {
                "minshawi" -> ABDUL_BASIT
                "sudais", "as_sudais" -> AL_SUDAIS
                "maher", "muaiqly" -> MAHER_AL_MUAIQLY
                else -> entries.firstOrNull { it.id == clean } ?: ALAFASY
            }
        }
    }
}

data class ArabicWordToken(
    val displayText: String,
    val isRecitableWord: Boolean
)

/**
 * Splits an Arabic Ayah / Dua string into individual clickable word tokens while keeping
 * Ayah-end medallions (`۝٧`), Quranic pause/stop marks (`ۖ`, `ۗ`, `ۚ`, `ۙ`, `ۛ`, `ۜ`, `۩`, `۞`),
 * and punctuation non-recitable so the reader looks clean and authentic.
 */
fun tokenizeArabicForRecitation(rawText: String): List<ArabicWordToken> {
    if (rawText.isBlank()) return emptyList()
    return rawText
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .map { token ->
            val hasArabicLetters = token.any { ch ->
                ch in '\u0621'..'\u064A' || ch in '\u066E'..'\u06D3' || ch == '\u0671'
            }
            val isOrnamentOnly = token.startsWith('\u06DD') ||
                token.all { ch ->
                    ch in '\u06D6'..'\u06ED' ||
                        ch in '\u0660'..'\u0669' ||
                        ch in '\u06F0'..'\u06F9' ||
                        ch in "()[]{}.,:;!؟،؛«»"
                }
            ArabicWordToken(
                displayText = token,
                isRecitableWord = hasArabicLetters && !isOrnamentOnly
            )
        }
}

/**
 * Lifecycle-aware Quranic Qirat & Tajweed Audio Controller:
 * - Plays authentic Male Qari Qirat MP3s (Alafasy, Al-Husary Muallim, Abdul Basit, Minshawi)
 *   per Ayah or continuously across a Surah/Para with local file caching.
 * - Plays real human Male Qari word-by-word (`wbw`) MP3s on word tap and sequential recitation.
 * - Provides guaranteed audible Male-pitched Arabic audio for Masnoon Duas, Namaz, Kalimas,
 *   and Madni Qaida using locally-cached Arabic speech MP3s + verified Male Android TTS fallback.
 */
class ArabicWordReciter(
    context: Context,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private val settingsManager = com.example.ui.components.AppSettingsManager.getInstance(appContext)
    private val prefs = appContext.getSharedPreferences("quran_audio_prefs", Context.MODE_PRIVATE)
    private val audioCacheDir = File(appContext.cacheDir, "qari_audio_cache").apply { mkdirs() }

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var playbackJob: Job? = null
    private var ttsStartWaiter: CompletableDeferred<Boolean>? = null
    private var ttsDoneWaiter: CompletableDeferred<Boolean>? = null
    private var mediaWaiter: CompletableDeferred<Boolean>? = null
    private var hasVerifiedMaleTtsVoice: Boolean = false

    var isReady by mutableStateOf(false)
        private set
    var ttsUnavailable by mutableStateOf(false)
        private set
    var selectedQari by mutableStateOf(QuranQari.fromId(settingsManager.selectedQuranQariId.value))
        private set
    var activeWordKey by mutableStateOf<String?>(null)
        private set
    var activeSequenceId by mutableStateOf<String?>(null)
        private set
    var currentSequenceIndex by mutableIntStateOf(-1)
        private set
    var activeAyahKey by mutableStateOf<String?>(null)
        private set
    var activePhraseId by mutableStateOf<String?>(null)
        private set
    var activeSurahPlayId by mutableStateOf<String?>(null)
        private set
    var isAudioBuffering by mutableStateOf(false)
        private set

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                if (engine != null) {
                    val saResult = engine.setLanguage(Locale("ar", "SA"))
                    val finalResult = if (saResult == TextToSpeech.LANG_MISSING_DATA ||
                        saResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        engine.setLanguage(Locale("ar"))
                    } else {
                        saResult
                    }
                    if (finalResult == TextToSpeech.LANG_MISSING_DATA ||
                        finalResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        ttsUnavailable = true
                        isReady = false
                    } else {
                        val (maleVoice, isVerifiedMale) = selectBestMaleArabicVoice(engine)
                        hasVerifiedMaleTtsVoice = isVerifiedMale
                        maleVoice?.let { runCatching { engine.voice = it } }
                        engine.setSpeechRate(0.75f)
                        engine.setPitch(0.74f)
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                ttsStartWaiter?.complete(true)
                            }

                            override fun onDone(utteranceId: String?) {
                                ttsStartWaiter?.complete(true)
                                ttsDoneWaiter?.complete(true)
                                if (activeSequenceId == null && utteranceId == activeWordKey) {
                                    scope.launch(Dispatchers.Main.immediate) {
                                        if (activeWordKey == utteranceId) {
                                            activeWordKey = null
                                        }
                                    }
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                ttsStartWaiter?.complete(false)
                                ttsDoneWaiter?.complete(false)
                                scope.launch(Dispatchers.Main.immediate) {
                                    if (activeWordKey == utteranceId) {
                                        activeWordKey = null
                                    }
                                }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                ttsStartWaiter?.complete(false)
                                ttsDoneWaiter?.complete(false)
                                scope.launch(Dispatchers.Main.immediate) {
                                    if (activeWordKey == utteranceId) {
                                        activeWordKey = null
                                    }
                                }
                            }
                        })
                        ttsUnavailable = false
                        isReady = true
                    }
                }
            } else {
                ttsUnavailable = true
                isReady = false
            }
        }
        scope.launch {
            settingsManager.selectedQuranQariId.collect { qariId ->
                val resolved = QuranQari.fromId(qariId)
                if (selectedQari != resolved) {
                    selectedQari = resolved
                }
            }
        }
    }

    fun selectQari(qari: QuranQari) {
        selectedQari = qari
        prefs.edit().putString("selected_qari", qari.id).apply()
        settingsManager.setSelectedQuranQari(qari.id)
    }

    fun previewSelectedQari() {
        playAyahQirat(
            surahNumber = 1,
            ayahNumber = 1,
            ayahKey = "settings_preview_1_1",
            fallbackArabicText = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        )
    }

    private suspend fun playAyahFromQariWithFallback(
        qari: QuranQari,
        surahNumber: Int,
        ayahNumber: Int
    ): Boolean {
        val primaryUrl = buildEveryAyahUrl(qari, surahNumber, ayahNumber)
        val primaryKey = "${qari.id}_${surahNumber.pad3()}${ayahNumber.pad3()}"
        if (playMp3Blocking(primaryUrl, primaryKey)) return true

        val fallbackFolder = qari.fallbackEveryAyahFolder
        if (!fallbackFolder.isNullOrBlank()) {
            val fallbackUrl = buildEveryAyahUrlForFolder(fallbackFolder, surahNumber, ayahNumber)
            val fallbackKey = "${qari.id}_fb_${surahNumber.pad3()}${ayahNumber.pad3()}"
            if (playMp3Blocking(fallbackUrl, fallbackKey)) return true
        }
        return false
    }

    fun playAyahQirat(
        surahNumber: Int,
        ayahNumber: Int,
        ayahKey: String,
        fallbackArabicText: String = ""
    ) {
        if (activeAyahKey == ayahKey && activeSurahPlayId == null) {
            stop()
            return
        }
        stop()
        val qari = selectedQari
        activeAyahKey = ayahKey
        playbackJob = scope.launch {
            try {
                val played = playAyahFromQariWithFallback(qari, surahNumber, ayahNumber)
                if (!played && fallbackArabicText.isNotBlank() && isActive) {
                    speakFullTextWithMaleAudio(fallbackArabicText, ayahKey)
                }
            } finally {
                if (activeAyahKey == ayahKey && activeSurahPlayId == null) {
                    activeAyahKey = null
                }
                isAudioBuffering = false
            }
        }
    }

    fun playSurahQirat(
        surahPlayId: String,
        ayahs: List<QuranAyahItem>,
        keyPrefix: String,
        startIndex: Int = 0
    ) {
        if (activeSurahPlayId == surahPlayId) {
            stop()
            return
        }
        stop()
        if (ayahs.isEmpty() || startIndex !in ayahs.indices) return

        val qari = selectedQari
        activeSurahPlayId = surahPlayId
        playbackJob = scope.launch {
            try {
                for (i in startIndex until ayahs.size) {
                    if (!isActive) break
                    val ayah = ayahs[i]
                    val ayahKey = "${keyPrefix}_${ayah.surahNumber}_${ayah.numberInSurah}"
                    activeAyahKey = ayahKey

                    // Pre-fetch next ayah MP3 asynchronously for gapless Qirat
                    ayahs.getOrNull(i + 1)?.let { next ->
                        launch(Dispatchers.IO) {
                            resolveOrDownloadAudio(
                                buildEveryAyahUrl(qari, next.surahNumber, next.numberInSurah),
                                "${qari.id}_${next.surahNumber.pad3()}${next.numberInSurah.pad3()}"
                            )
                        }
                    }

                    val played = playAyahFromQariWithFallback(qari, ayah.surahNumber, ayah.numberInSurah)
                    if (!played) {
                        if (ayah.arabicText.isNotBlank() && isActive) {
                            speakFullTextWithMaleAudio(ayah.arabicText, ayahKey)
                        } else {
                            break
                        }
                    }
                    delay(140L)
                }
            } finally {
                if (activeSurahPlayId == surahPlayId) {
                    activeSurahPlayId = null
                    activeAyahKey = null
                }
                isAudioBuffering = false
            }
        }
    }

    fun speakQuranWord(
        rawArabicToken: String,
        wordKey: String,
        surahNumber: Int,
        ayahNumber: Int,
        wordIndex1Based: Int,
        explicitAudioUrl: String? = null
    ) {
        stop()
        activeWordKey = wordKey
        playbackJob = scope.launch {
            try {
                val url = explicitAudioUrl?.takeIf { it.isNotBlank() }
                    ?: buildWbwUrl(surahNumber, ayahNumber, wordIndex1Based)
                val cacheKey = "wbw_${surahNumber.pad3()}_${ayahNumber.pad3()}_${wordIndex1Based.pad3()}"
                val played = playMp3Blocking(url, cacheKey)
                if (!played && isActive) {
                    speakSingleTokenWithMaleAudio(rawArabicToken, wordKey)
                }
            } finally {
                if (activeWordKey == wordKey && activeSequenceId == null) {
                    activeWordKey = null
                }
                isAudioBuffering = false
            }
        }
    }

    fun reciteQuranAyahWordByWord(
        sequenceId: String,
        words: List<String>,
        surahNumber: Int,
        ayahNumber: Int,
        wordAudioUrls: List<String> = emptyList(),
        keyPrefix: String = sequenceId
    ) {
        if (activeSequenceId == sequenceId) {
            stop()
            return
        }
        stop()
        if (words.isEmpty()) return

        activeSequenceId = sequenceId
        playbackJob = scope.launch {
            try {
                for ((idx, rawWord) in words.withIndex()) {
                    if (!isActive) break
                    val wordKey = "${keyPrefix}_w_$idx"
                    currentSequenceIndex = idx
                    activeWordKey = wordKey

                    val url = wordAudioUrls.getOrNull(idx)?.takeIf { it.isNotBlank() }
                        ?: buildWbwUrl(surahNumber, ayahNumber, idx + 1)
                    val cacheKey = "wbw_${surahNumber.pad3()}_${ayahNumber.pad3()}_${(idx + 1).pad3()}"
                    val played = playMp3Blocking(url, cacheKey)
                    if (!played && isActive) {
                        speakSingleTokenWithMaleAudio(rawWord, wordKey)
                    }
                    delay(120L)
                }
            } finally {
                if (activeSequenceId == sequenceId) {
                    activeSequenceId = null
                    currentSequenceIndex = -1
                    activeWordKey = null
                }
                isAudioBuffering = false
            }
        }
    }

    /**
     * Smooth full recitation for Masnoon Duas, Kalimas, Namaz steps, and Sabaq Spotlight text.
     */
    fun reciteFullArabicText(sequenceId: String, arabicText: String) {
        if (activePhraseId == sequenceId) {
            stop()
            return
        }
        stop()
        if (arabicText.isBlank()) return
        activePhraseId = sequenceId
        playbackJob = scope.launch {
            try {
                speakFullTextWithMaleAudio(arabicText, "phrase_$sequenceId")
            } finally {
                if (activePhraseId == sequenceId) {
                    activePhraseId = null
                }
                isAudioBuffering = false
            }
        }
    }

    fun speakWord(rawArabicToken: String, wordKey: String) {
        stop()
        activeWordKey = wordKey
        playbackJob = scope.launch {
            try {
                speakSingleTokenWithMaleAudio(rawArabicToken, wordKey)
            } finally {
                if (activeWordKey == wordKey && activeSequenceId == null) {
                    activeWordKey = null
                }
                isAudioBuffering = false
            }
        }
    }

    fun speakQaidaTile(rawDrill: String, tileKey: String) {
        speakWord(rawDrill, tileKey)
    }

    fun reciteWordsSequentially(
        sequenceId: String,
        words: List<String>,
        keyPrefix: String = sequenceId
    ) {
        if (activeSequenceId == sequenceId) {
            stop()
            return
        }
        stop()
        if (words.isEmpty()) return

        activeSequenceId = sequenceId
        playbackJob = scope.launch {
            try {
                // Pre-warm next word MP3 in background for crisp sequential Dua/Qaida flow
                for ((idx, rawWord) in words.withIndex()) {
                    if (!isActive) break
                    val wordKey = "${keyPrefix}_w_$idx"
                    currentSequenceIndex = idx
                    activeWordKey = wordKey
                    words.getOrNull(idx + 1)?.let { nextRaw ->
                        val nextSpoken = normalizeArabicForTalaffuz(nextRaw)
                        if (nextSpoken.isNotBlank() && (!hasVerifiedMaleTtsVoice || ttsUnavailable || !isReady)) {
                            launch(Dispatchers.IO) {
                                resolveOrDownloadAudio(buildArabicSpeechUrl(nextSpoken), speechCacheKey(nextSpoken))
                            }
                        }
                    }
                    speakSingleTokenWithMaleAudio(rawWord, wordKey)
                    delay(140L)
                }
            } finally {
                if (activeSequenceId == sequenceId) {
                    activeSequenceId = null
                    currentSequenceIndex = -1
                    activeWordKey = null
                }
                isAudioBuffering = false
            }
        }
    }

    private suspend fun speakSingleTokenWithMaleAudio(rawArabicToken: String, wordKey: String) {
        val spoken = normalizeArabicForTalaffuz(rawArabicToken)
        if (spoken.isBlank()) {
            delay(350L)
            return
        }

        // 1. If device has a verified Male offline Arabic TTS voice, try it first
        if (isReady && !ttsUnavailable && hasVerifiedMaleTtsVoice) {
            if (trySpeakViaAndroidTts(spoken, wordKey, timeoutMs = 2800L)) return
        }

        // 2. Cached Male-pitched Arabic MP3 stream (reliable on all devices & emulators, even without offline TTS pack)
        if (playArabicSpeechMp3Chunked(spoken)) return

        // 3. Last-resort Android TTS fallback (for offline devices when TTS engine is available)
        if (isReady && !ttsUnavailable) {
            if (trySpeakViaAndroidTts(spoken, wordKey, timeoutMs = 2800L)) return
        }

        delay(550L)
    }

    private suspend fun speakFullTextWithMaleAudio(rawArabicText: String, utteranceKey: String) {
        val cleaned = rawArabicText
            .replace(QURANIC_ORNAMENTS_AND_PAUSES, "")
            .replace("\u0671", "ا")
            .trim()
        if (cleaned.isBlank()) {
            delay(500L)
            return
        }

        if (isReady && !ttsUnavailable && hasVerifiedMaleTtsVoice) {
            if (trySpeakViaAndroidTts(cleaned, utteranceKey, timeoutMs = 15_000L)) return
        }

        if (playArabicSpeechMp3Chunked(cleaned)) return

        if (isReady && !ttsUnavailable) {
            if (trySpeakViaAndroidTts(cleaned, utteranceKey, timeoutMs = 15_000L)) return
        }

        delay(700L)
    }

    private suspend fun trySpeakViaAndroidTts(
        spokenText: String,
        utteranceId: String,
        timeoutMs: Long
    ): Boolean {
        val engine = tts ?: return false
        val startWaiter = CompletableDeferred<Boolean>()
        val doneWaiter = CompletableDeferred<Boolean>()
        ttsStartWaiter = startWaiter
        ttsDoneWaiter = doneWaiter

        val queueRes = withContext(Dispatchers.Main) {
            runCatching {
                engine.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            }.getOrDefault(TextToSpeech.ERROR)
        }
        if (queueRes != TextToSpeech.SUCCESS) return false

        val started = withTimeoutOrNull(900L) { startWaiter.await() } ?: false
        if (!started) {
            runCatching { engine.stop() }
            return false
        }
        return withTimeoutOrNull(timeoutMs) { doneWaiter.await() } ?: false
    }

    private suspend fun playArabicSpeechMp3Chunked(arabicText: String): Boolean {
        val chunks = splitArabicForTtsChunks(arabicText, maxChars = 165)
        if (chunks.isEmpty()) return false
        var playedAny = false
        for (chunk in chunks) {
            if (!currentCoroutineContext().isActive) break
            val url = buildArabicSpeechUrl(chunk)
            val cacheKey = speechCacheKey(chunk)
            val ok = playMp3Blocking(url, cacheKey, applyMalePitch = true)
            if (ok) {
                playedAny = true
            } else {
                return playedAny
            }
        }
        return playedAny
    }

    private suspend fun playMp3Blocking(
        url: String,
        cacheKey: String,
        applyMalePitch: Boolean = false
    ): Boolean {
        isAudioBuffering = true
        val file = withContext(Dispatchers.IO) {
            resolveOrDownloadAudio(url, cacheKey)
        }
        isAudioBuffering = false
        if (file == null || !file.exists() || file.length() <= 256L) return false

        return withContext(Dispatchers.Main) {
            if (!isActive) return@withContext false
            stopMediaPlayerOnly()
            val waiter = CompletableDeferred<Boolean>()
            mediaWaiter = waiter
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(file.absolutePath)
                    setOnPreparedListener { player ->
                        if (waiter.isActive) {
                            if (applyMalePitch && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                runCatching {
                                    val params = PlaybackParams().apply {
                                        pitch = 0.78f
                                        speed = 0.90f
                                    }
                                    player.playbackParams = params
                                }
                            }
                            runCatching { player.start() }
                                .onFailure { waiter.complete(false) }
                        }
                    }
                    setOnCompletionListener {
                        if (waiter.isActive) waiter.complete(true)
                    }
                    setOnErrorListener { _, _, _ ->
                        if (waiter.isActive) waiter.complete(false)
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = mp
                waiter.await()
            } catch (_: CancellationException) {
                stopMediaPlayerOnly()
                false
            } catch (_: Throwable) {
                stopMediaPlayerOnly()
                false
            } finally {
                if (mediaWaiter === waiter) {
                    mediaWaiter = null
                }
                stopMediaPlayerOnly()
            }
        }
    }

    private fun resolveOrDownloadAudio(urlStr: String, cacheKey: String): File? {
        val target = File(audioCacheDir, "$cacheKey.mp3")
        if (target.exists() && target.length() > 512L) {
            return target
        }
        val tmp = File(audioCacheDir, "$cacheKey.mp3.tmp")
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 12_000
                instanceFollowRedirects = true
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/125.0 Safari/537.36"
                )
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@runCatching null
                }
                conn.inputStream.use { input ->
                    tmp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (tmp.length() > 512L) {
                    if (target.exists()) target.delete()
                    tmp.renameTo(target)
                    target
                } else {
                    tmp.delete()
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun stopMediaPlayerOnly() {
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        ttsStartWaiter?.complete(false)
        ttsStartWaiter = null
        ttsDoneWaiter?.complete(false)
        ttsDoneWaiter = null
        mediaWaiter?.complete(false)
        mediaWaiter = null
        activeSequenceId = null
        currentSequenceIndex = -1
        activeWordKey = null
        activeAyahKey = null
        activePhraseId = null
        activeSurahPlayId = null
        isAudioBuffering = false
        stopMediaPlayerOnly()
        runCatching { tts?.stop() }
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }

    companion object {
        private fun Int.pad3(): String = toString().padStart(3, '0')

        fun buildEveryAyahUrl(qari: QuranQari, surahNumber: Int, ayahNumber: Int): String =
            buildEveryAyahUrlForFolder(qari.everyAyahFolder, surahNumber, ayahNumber)

        fun buildEveryAyahUrlForFolder(folder: String, surahNumber: Int, ayahNumber: Int): String =
            "https://everyayah.com/data/$folder/${surahNumber.pad3()}${ayahNumber.pad3()}.mp3"

        fun buildWbwUrl(surahNumber: Int, ayahNumber: Int, wordIndex1Based: Int): String =
            "https://audio.qurancdn.com/wbw/${surahNumber.pad3()}_${ayahNumber.pad3()}_${wordIndex1Based.pad3()}.mp3"

        fun buildArabicSpeechUrl(arabicText: String): String {
            val encoded = URLEncoder.encode(arabicText.trim(), "UTF-8")
            return "https://translate.google.com/translate_tts?ie=UTF-8&client=tw-ob&tl=ar&q=$encoded"
        }

        fun speechCacheKey(arabicText: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(arabicText.trim().toByteArray(Charsets.UTF_8))
                .take(12)
                .joinToString("") { "%02x".format(it) }
            return "ar_speech_$digest"
        }

        fun splitArabicForTtsChunks(text: String, maxChars: Int = 165): List<String> {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return emptyList()
            if (trimmed.length <= maxChars) return listOf(trimmed)

            val chunks = mutableListOf<String>()
            val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
            val current = StringBuilder()
            for (word in words) {
                if (current.isNotEmpty() && current.length + 1 + word.length > maxChars) {
                    chunks.add(current.toString().trim())
                    current.clear()
                }
                if (current.isNotEmpty()) current.append(' ')
                current.append(word)
            }
            if (current.isNotEmpty()) {
                chunks.add(current.toString().trim())
            }
            return chunks
        }

        internal fun selectBestMaleArabicVoice(engine: TextToSpeech): Pair<Voice?, Boolean> {
            val voices = runCatching { engine.voices }.getOrNull().orEmpty()
            val arabicVoices = voices.filter { v ->
                v.locale?.language?.equals("ar", ignoreCase = true) == true
            }
            if (arabicVoices.isEmpty()) return null to false

            val scored = arabicVoices.map { voice ->
                val name = voice.name.lowercase(Locale.US)
                var score = 0
                var explicitMale = false
                if (name.contains("female") || name.contains("woman") ||
                    name.contains("-f-") || name.contains("_f_") ||
                    name.contains("x-ara") || name.contains("x-arc") ||
                    name.contains("laila") || name.contains("salma") ||
                    name.contains("mariam") || name.contains("fatima") ||
                    name.contains("zeina") || name.contains("hana")
                ) {
                    score -= 1000
                }
                if ((name.contains("male") && !name.contains("female")) ||
                    name.contains("x-arb") || name.contains("x-ard") ||
                    name.contains("x-are") || name.contains("-m-") ||
                    name.contains("_m_") || name.contains("majed") ||
                    name.contains("tariq") || name.contains("maged") ||
                    name.contains("hamza")
                ) {
                    score += 300
                    explicitMale = true
                }
                if (!voice.isNetworkConnectionRequired) score += 40
                if (voice.locale?.country.equals("SA", ignoreCase = true)) score += 20
                if (voice.quality >= Voice.QUALITY_HIGH) score += 10
                Triple(voice, score, explicitMale && !voice.isNetworkConnectionRequired)
            }
            val best = scored.maxByOrNull { it.second }
            return if (best != null) best.first to best.third else null to false
        }

        private val ISOLATED_LETTER_NAMES = mapOf(
            "ا" to "أَلِفْ",
            "أ" to "أَلِفْ هَمْزَة",
            "إ" to "أَلِفْ هَمْزَة",
            "آ" to "أَلِفْ مَدّ",
            "ب" to "بَاءْ",
            "ت" to "تَاءْ",
            "ث" to "ثَاءْ",
            "ج" to "جِيمْ",
            "ح" to "حَاءْ",
            "خ" to "خَاءْ",
            "د" to "دَالْ",
            "ذ" to "ذَالْ",
            "ر" to "رَاءْ",
            "ز" to "زَايْ",
            "س" to "سِينْ",
            "ش" to "شِينْ",
            "ص" to "صَادْ",
            "ض" to "ضَادْ",
            "ط" to "طَاءْ",
            "ظ" to "ظَاءْ",
            "ع" to "عَيْنْ",
            "غ" to "غَيْنْ",
            "ف" to "فَاءْ",
            "ق" to "قَافْ",
            "ك" to "كَافْ",
            "ل" to "لَامْ",
            "م" to "مِيمْ",
            "ن" to "نُونْ",
            "و" to "وَاوْ",
            "ه" to "هَاءْ",
            "ھ" to "هَاءْ",
            "ء" to "هَمْزَةْ",
            "ي" to "يَاءْ",
            "ى" to "يَاءْ",
            "لا" to "لَامْ أَلِفْ",
            "لآ" to "لَامْ أَلِفْ",
            "الم" to "أَلِفْ لَامْ مِيمْ",
            "الٓمٓ" to "أَلِفْ لَامْ مِيمْ",
            "المص" to "أَلِفْ لَامْ مِيمْ صَادْ",
            "المر" to "أَلِفْ لَامْ مِيمْ رَاءْ",
            "الر" to "أَلِفْ لَامْ رَاءْ",
            "كهيعص" to "كَافْ هَاءْ يَاءْ عَيْنْ صَادْ",
            "طه" to "طَا هَا",
            "طسم" to "طَا سِينْ مِيمْ",
            "طس" to "طَا سِينْ",
            "يس" to "يَا سِينْ",
            "يٓسٓ" to "يَا سِينْ",
            "ص" to "صَادْ",
            "حم" to "حَا مِيمْ",
            "حٰمٓ" to "حَا مِيمْ",
            "عسق" to "عَيْنْ سِينْ قَافْ",
            "ق" to "قَافْ",
            "ن" to "نُونْ"
        )

        private val QURANIC_ORNAMENTS_AND_PAUSES = Regex("[\u06D6-\u06ED\u06DD\u0660-\u0669\u06F0-\u06F9()\\[\\]۞۩]")

        fun normalizeArabicForTalaffuz(rawToken: String): String {
            val cleaned = rawToken
                .replace(QURANIC_ORNAMENTS_AND_PAUSES, "")
                .replace("\u0671", "ا") // Waslah -> Alif for cleaner TTS pronunciation
                .replace("\u0670", "ا") // Dagger Alif -> regular Alif cue where needed
                .trim()
            if (cleaned.isEmpty()) return ""

            val bare = cleaned.replace(Regex("[\u064B-\u065F\u0670\u0640]"), "")
            ISOLATED_LETTER_NAMES[bare]?.let { mapped ->
                val hasVowels = cleaned.any { it in '\u064B'..'\u0652' }
                if (!hasVowels || bare.length == 1) {
                    return mapped
                }
            }
            return cleaned
        }
    }
}

@Composable
fun rememberArabicWordReciter(): ArabicWordReciter {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reciter = remember(context) { ArabicWordReciter(context, scope) }
    DisposableEffect(reciter) {
        onDispose { reciter.release() }
    }
    return reciter
}
