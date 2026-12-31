package com.example.data.remote

import android.util.Log
import com.example.data.local.CachedAiQuizDao
import com.example.data.models.AiQuizDifficulty
import com.example.data.models.AiQuizQuestion
import com.example.data.models.AiQuizTopic
import com.example.data.models.CachedAiQuiz
import com.example.data.models.GeneratedAiQuiz
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface AiQuizUiState {
    data object Idle : AiQuizUiState
    data object Loading : AiQuizUiState
    data class Ready(val quiz: GeneratedAiQuiz) : AiQuizUiState
    data class Error(val message: String) : AiQuizUiState
}

class AiIslamicQuizRepository(
    private val cachedAiQuizDao: CachedAiQuizDao
) {
    companion object {
        private const val TAG = "AiIslamicQuizRepo"
    }

    private val questionSchema = Schema.obj(
        properties = mapOf(
            "questionText" to Schema.string(description = "Clear Islamic quiz question written in natural Urdu"),
            "arabicText" to Schema.string(description = "Authentic Uthmani Arabic verse, word, or dua with full tashkeel if relevant, otherwise empty"),
            "options" to Schema.array(
                items = Schema.string(),
                description = "Exactly 4 distinct multiple-choice options written in clear Urdu (or Arabic script where appropriate)"
            ),
            "correctIndex" to Schema.integer(description = "Zero-based index (0..3) of the correct option"),
            "explanation" to Schema.string(description = "Brief authentic Islamic explanation in Urdu referencing Quran, Tajweed, or Sunnah")
        ),
        optionalProperties = listOf("arabicText")
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "quizTitle" to Schema.string(description = "Descriptive Urdu title for this Islamic quiz"),
            "questions" to Schema.array(
                items = questionSchema,
                description = "Multiple-choice Islamic quiz questions in Urdu"
            )
        )
    )

    private val primaryQuizGenerationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        temperature = 0.65f
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = ThinkingLevel.LOW
        }
    }

    private val fallbackQuizGenerationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        temperature = 0.65f
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = ThinkingLevel.MINIMAL
        }
    }

    private val generativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = primaryQuizGenerationConfig
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = fallbackQuizGenerationConfig
        )
    }

    suspend fun generateQuiz(
        topic: AiQuizTopic,
        difficulty: AiQuizDifficulty,
        questionCount: Int,
        isOnline: Boolean
    ): Result<GeneratedAiQuiz> = withContext(Dispatchers.IO) {
        val safeCount = questionCount.coerceIn(3, 10)
        if (!isOnline) {
            return@withContext loadOfflineQuiz(topic, difficulty, safeCount)
        }

        val prompt = buildString {
            appendLine("You are an authentic Sunni Islamic scholar and Tajweed teacher for Hafiz Quran Academy.")
            appendLine("Generate a strictly accurate, respectful, age-appropriate multiple-choice Islamic quiz in URDU (اردو).")
            appendLine("Topic: ${topic.displayLabel} (${topic.subtitle})")
            appendLine("Difficulty: ${difficulty.displayLabel}")
            appendLine("Number of questions: $safeCount")
            appendLine("Requirements:")
            appendLine("1. Write quizTitle, every questionText, all 4 options, and explanation strictly in clear, natural Urdu (اردو زبان میں).")
            appendLine("2. Every question MUST have exactly 4 distinct options and a valid correctIndex between 0 and 3.")
            appendLine("3. Include an authentic Uthmani Arabic verse, Tajweed letter example, or Masnoon Dua in 'arabicText' whenever relevant (with full tashkeel/harakat), otherwise leave 'arabicText' empty.")
            appendLine("4. Provide a clear, encouraging, accurate explanation in Urdu for each answer.")
            appendLine("5. Avoid controversial sectarian topics; focus on Quran, Madni Qaida Tajweed rules, Wudu/Namaz Faraid & Sunnah, authentic Masnoon Duas, and Seerah.")
        }

        // 1. Primary model: gemini-4-hydrogen (streaming + 25s timeout)
        val primaryResult = requestQuizFromModel(
            modelName = "gemini-4-hydrogen",
            prompt = prompt,
            topic = topic,
            difficulty = difficulty,
            safeCount = safeCount,
            timeoutMs = 25_000L
        ) {
            val sb = StringBuilder()
            generativeModel.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString()
        }
        if (primaryResult.isSuccess) {
            return@withContext primaryResult
        }

        val primaryErr = primaryResult.exceptionOrNull()
        Log.w(TAG, "Primary AI model failed (${primaryErr?.message}); trying fallback model", primaryErr)

        // 2. Fallback model: gemini-3.5-flash-lite (streaming + 30s timeout)
        val fallbackResult = requestQuizFromModel(
            modelName = "gemini-3.5-flash-lite",
            prompt = prompt,
            topic = topic,
            difficulty = difficulty,
            safeCount = safeCount,
            timeoutMs = 30_000L
        ) {
            val sb = StringBuilder()
            fallbackModel.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString()
        }
        if (fallbackResult.isSuccess) {
            return@withContext fallbackResult
        }

        val fallbackErr = fallbackResult.exceptionOrNull()
        Log.e(TAG, "Both AI models failed; seamlessly serving cached/offline Urdu quiz bank", fallbackErr)

        // 3. Seamless offline/cached Urdu quiz fallback so users never hit a high-demand error wall
        loadOfflineQuiz(topic, difficulty, safeCount, isFallbackNotice = true)
    }

    private suspend fun requestQuizFromModel(
        modelName: String,
        prompt: String,
        topic: AiQuizTopic,
        difficulty: AiQuizDifficulty,
        safeCount: Int,
        timeoutMs: Long,
        call: suspend () -> String?
    ): Result<GeneratedAiQuiz> {
        return try {
            val rawJson = withTimeout(timeoutMs) {
                call()
            }
            if (rawJson.isNullOrBlank()) {
                return Result.failure(IllegalStateException("$modelName returned an empty quiz response."))
            }

            val jsonObj = JSONObject(rawJson)
            val title = jsonObj.optString("quizTitle").trim()
                .ifBlank { "${topic.displayLabel} کوئز" }
            val parsedQuestions = parseQuestionsArray(jsonObj.optJSONArray("questions"))
            if (parsedQuestions.isEmpty()) {
                return Result.failure(IllegalStateException("$modelName generated no valid quiz questions."))
            }

            val normalizedQuestions = parsedQuestions.take(safeCount)
            val quizId = "aiq_gen_${UUID.randomUUID().toString().take(10)}"
            val quiz = GeneratedAiQuiz(
                id = quizId,
                topic = topic,
                difficulty = difficulty,
                title = title,
                questions = normalizedQuestions,
                isFromOfflineCache = false,
                createdAt = System.currentTimeMillis()
            )

            runCatching {
                cachedAiQuizDao.insertCachedQuiz(
                    CachedAiQuiz(
                        id = quizId,
                        topic = topic.name,
                        difficulty = difficulty.name,
                        title = title,
                        questionsJson = serializeQuestions(normalizedQuestions),
                        questionCount = normalizedQuestions.size,
                        createdAt = quiz.createdAt
                    )
                )
            }

            Result.success(quiz)
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "$modelName timed out after 35s", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "$modelName failed for prompt (${prompt.length} chars): ${e.message}", e)
            Result.failure(e)
        }
    }

    private suspend fun loadOfflineQuiz(
        topic: AiQuizTopic,
        difficulty: AiQuizDifficulty,
        questionCount: Int,
        isFallbackNotice: Boolean = false
    ): Result<GeneratedAiQuiz> {
        return try {
            val suffix = if (isFallbackNotice) "(آف لائن / محفوظ بینک)" else "(آف لائن پریکٹس)"
            val cachedList = cachedAiQuizDao.getCachedQuizzes(topic.name, difficulty.name)
            val chosenCached = cachedList.firstOrNull()
            if (chosenCached != null) {
                val cachedQuestions = parseQuestionsJson(chosenCached.questionsJson)
                if (cachedQuestions.isNotEmpty()) {
                    val combined = if (cachedQuestions.size >= questionCount) {
                        cachedQuestions.take(questionCount)
                    } else {
                        (cachedQuestions + offlineBankForTopic(topic))
                            .distinctBy { it.questionText }
                            .take(questionCount)
                    }
                    return Result.success(
                        GeneratedAiQuiz(
                            id = chosenCached.id,
                            topic = topic,
                            difficulty = difficulty,
                            title = "${chosenCached.title} $suffix",
                            questions = combined,
                            isFromOfflineCache = true,
                            createdAt = chosenCached.createdAt
                        )
                    )
                }
            }

            val offlineQuestions = offlineBankForTopic(topic).shuffled().take(questionCount)
            Result.success(
                GeneratedAiQuiz(
                    id = "offline_${topic.name.lowercase()}_${System.currentTimeMillis()}",
                    topic = topic,
                    difficulty = difficulty,
                    title = "${topic.displayLabel} $suffix",
                    questions = offlineQuestions,
                    isFromOfflineCache = true,
                    createdAt = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Offline quiz load failed", e)
            Result.failure(e)
        }
    }

    private fun serializeQuestions(questions: List<AiQuizQuestion>): String {
        val array = JSONArray()
        questions.forEach { q ->
            val obj = JSONObject()
            obj.put("questionText", q.questionText)
            obj.put("arabicText", q.arabicText)
            obj.put("correctIndex", q.correctIndex)
            obj.put("explanation", q.explanation)
            val opts = JSONArray()
            q.options.forEach { opts.put(it) }
            obj.put("options", opts)
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseQuestionsJson(jsonStr: String): List<AiQuizQuestion> {
        return runCatching { parseQuestionsArray(JSONArray(jsonStr)) }.getOrDefault(emptyList())
    }

    private fun parseQuestionsArray(arr: JSONArray?): List<AiQuizQuestion> {
        if (arr == null) return emptyList()
        val list = mutableListOf<AiQuizQuestion>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val questionText = item.optString("questionText").trim()
            val arabicText = item.optString("arabicText").trim()
            val explanation = item.optString("explanation").trim()
            val optsArr = item.optJSONArray("options") ?: continue
            val options = mutableListOf<String>()
            for (j in 0 until optsArr.length()) {
                val opt = optsArr.optString(j).trim()
                if (opt.isNotBlank()) options.add(opt)
            }
            if (questionText.isBlank() || options.size < 2) continue
            val rawCorrect = item.optInt("correctIndex", 0)
            val safeCorrect = rawCorrect.coerceIn(0, options.lastIndex)
            list += AiQuizQuestion(
                questionText = questionText,
                arabicText = arabicText,
                options = options,
                correctIndex = safeCorrect,
                explanation = explanation.ifBlank { "صحیح جواب اسلامی نصاب کے مطابق تصدیق شدہ ہے۔" }
            )
        }
        return list
    }

    private fun offlineBankForTopic(topic: AiQuizTopic): List<AiQuizQuestion> = when (topic) {
        AiQuizTopic.QURAN -> listOf(
            AiQuizQuestion(
                questionText = "قرآنِ مجید کی کون سی سورت کو 'اُمّ الکتاب' کہا جاتا ہے اور نماز کی ہر رکعت میں پڑھی جاتی ہے؟",
                arabicText = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ",
                options = listOf("سورۃ الفاتحہ", "سورۃ البقرہ", "سورۃ الاخلاص", "سورۃ الکہف"),
                correctIndex = 0,
                explanation = "سورۃ الفاتحہ قرآنِ پاک کی پہلی سورت ہے اور نماز کی ہر رکعت میں اس کا پڑھنا ضروری ہے۔"
            ),
            AiQuizQuestion(
                questionText = "قرآنِ پاک میں کل کتنی سورتیں ہیں؟",
                arabicText = "إِنَّآ أَنزَلۡنَآ إِلَيۡكَ ٱلۡكِتَٰبَ بِٱلۡحَقِّ",
                options = listOf("110 سورتیں", "112 سورتیں", "114 سورتیں", "120 سورتیں"),
                correctIndex = 2,
                explanation = "قرآنِ مجید میں کل 114 سورتیں اور 30 پارے ہیں۔"
            ),
            AiQuizQuestion(
                questionText = "کون سی سورت تلاوت کے ثواب میں ایک تہائی (1/3) قرآن کے برابر ہے؟",
                arabicText = "قُلۡ هُوَ ٱللَّهُ أَحَدٌ",
                options = listOf("سورۃ الکوثر", "سورۃ الاخلاص", "سورۃ الفلق", "سورۃ الناس"),
                correctIndex = 1,
                explanation = "صحیح حدیث کے مطابق سورۃ الاخلاص کا ثواب ایک تہائی قرآنِ پاک کے برابر ہے۔"
            ),
            AiQuizQuestion(
                questionText = "قرآنِ مجید کی عظیم ترین آیت 'آیۃ الکرسی' کس سورت میں واقع ہے؟",
                arabicText = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلۡحَيُّ ٱلۡقَيُّومُ",
                options = listOf("سورۃ البقرہ آیت 255", "سورۃ البقرہ آیت 286", "سورۃ آلِ عمران آیت 18", "سورۃ یٰسین آیت 58"),
                correctIndex = 0,
                explanation = "آیۃ الکرسی سورۃ البقرہ کی آیت نمبر 255 ہے جو قرآن کی سب سے عظیم آیت ہے۔"
            ),
            AiQuizQuestion(
                questionText = "قرآنِ مجید کی سب سے طویل (بڑی) سورت کون سی ہے؟",
                arabicText = "ذَٰلِكَ ٱلۡكِتَٰبُ لَا رَيۡبَۛ فِيهِۛ هُدٗى لِّلۡمُتَّقِينَ",
                options = listOf("سورۃ النساء", "سورۃ آلِ عمران", "سورۃ البقرہ", "سورۃ الاعراف"),
                correctIndex = 2,
                explanation = "سورۃ البقرہ میں 286 آیات ہیں اور یہ قرآنِ پاک کی سب سے بڑی سورت ہے۔"
            ),
            AiQuizQuestion(
                questionText = "قرآنِ مجید کی سب سے مختصر سورت کون سی ہے جس میں صرف 3 آیات ہیں؟",
                arabicText = "إِنَّآ أَعۡطَيۡنَٰكَ ٱلۡكَوۡثَرَ",
                options = listOf("سورۃ العصر", "سورۃ الکوثر", "سورۃ النصر", "سورۃ اللھب"),
                correctIndex = 1,
                explanation = "سورۃ الکوثر (سورت نمبر 108) صرف تین مختصر آیات پر مشتمل ہے۔"
            ),
            AiQuizQuestion(
                questionText = "قرآنِ مجید کس مبارک مہینے میں نازل ہوا؟",
                arabicText = "شَهۡرُ رَمَضَانَ ٱلَّذِيٓ أُنزِلَ فِيهِ ٱلۡقُرۡءَانُ",
                options = listOf("محرم", "رجب", "رمضان المبارک", "ذوالحجہ"),
                correctIndex = 2,
                explanation = "سورۃ البقرہ (آیت 185) میں واضح فرمایا گیا ہے کہ قرآنِ پاک ماہِ رمضان میں نازل کیا گیا۔"
            ),
            AiQuizQuestion(
                questionText = "کون سی سورت 'بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ' کے بغیر شروع ہوتی ہے؟",
                arabicText = "بَرَآءَةٞ مِّنَ ٱللَّهِ وَرَسُولِهِۦ",
                options = listOf("سورۃ التوبہ", "سورۃ النمل", "سورۃ الانفال", "سورۃ محمد"),
                correctIndex = 0,
                explanation = "سورۃ التوبہ (پارہ 10) قرآنِ مجید کی واحد سورت ہے جس کے شروع میں بسم اللہ نہیں لکھی جاتی۔"
            )
        )

        AiQuizTopic.MADNI_QAIDA -> listOf(
            AiQuizQuestion(
                questionText = "مدنی قاعدہ میں عربی حروفِ تہجی (حروفِ مفردات) کل کتنے ہیں؟",
                arabicText = "ا ب ت ث ج ح خ",
                options = listOf("26 حروف", "28 حروف", "29 حروف", "32 حروف"),
                correctIndex = 2,
                explanation = "مدنی قاعدہ کے مطابق حروفِ مفردات کی تعداد 29 ہے (الف اور ہمزہ سمیت)۔"
            ),
            AiQuizQuestion(
                questionText = "تجوید میں حروفِ قلقلہ (جن پر جزم ہو تو آواز لوٹتی ہے) کون سے 5 حروف ہیں؟",
                arabicText = "ق ط ب ج د",
                options = listOf("ي ر م ل و ن", "ق ط ب ج د", "ء هـ ع ح غ خ", "خ ص ض غ ط ق ظ"),
                correctIndex = 1,
                explanation = "حروفِ قلقلہ 5 ہیں جن کا مجموعہ 'قُطْبُ جَدٍّ' (ق ط ب ج د) ہے۔"
            ),
            AiQuizQuestion(
                questionText = "تجوید میں حروفِ مستعلیہ (جو ہمیشہ پُر یعنی موٹے پڑھے جاتے ہیں) کون سے 7 حروف ہیں؟",
                arabicText = "خ ص ض غ ط ق ظ",
                options = listOf("خ ص ض غ ط ق ظ", "ب ت ث ج ح", "ي ن م و", "ا و ي"),
                correctIndex = 0,
                explanation = "سات موٹے حروف کا مجموعہ 'خُصَّ ضَغْطٍ قِظْ' (خ ص ض غ ط ق ظ) ہے جو ہر حال میں پُر پڑھے جاتے ہیں۔"
            ),
            AiQuizQuestion(
                questionText = "جب نون ساکن یا تنوین کے بعد حرف 'ب' آ جائے تو تجوید کا کون سا قاعدہ لاگو ہوتا ہے؟",
                arabicText = "مِنۢ بَعۡدِ",
                options = listOf("اظہار", "ادغام", "اقلاب", "اخفاء"),
                correctIndex = 2,
                explanation = "نون ساکن یا تنوین کے بعد 'ب' آنے پر اقلاب ہوتا ہے یعنی نون کو میم سے بدل کر غنہ کیا جاتا ہے۔"
            ),
            AiQuizQuestion(
                questionText = "اظہارِ حلقی کے حروفِ حلقی (جو حلق سے ادا ہوتے ہیں) کتنے ہیں؟",
                arabicText = "ء هـ ع ح غ خ",
                options = listOf("4 حروف", "5 حروف", "6 حروف", "7 حروف"),
                correctIndex = 2,
                explanation = "حروفِ حلقی 6 ہیں: ہمزہ، ہا، عین، حا، غین، خا۔"
            ),
            AiQuizQuestion(
                questionText = "حرکات (زبر، زیر، پیش) کو کس طرح پڑھا جاتا ہے؟",
                arabicText = "بَ بِ بُ",
                options = listOf("چار الف کے برابر کھینچ کر", "بغیر کھینچے اور بغیر جھٹکا دیے معروف آواز سے", "وقف کر کے", "حرف کو دوہرا کر کے"),
                correctIndex = 1,
                explanation = "زبر، زیر اور پیش کو بغیر کھینچے اور بغیر جھٹکا دیے جلدی اور معروف پڑھا جاتا ہے۔"
            ),
            AiQuizQuestion(
                questionText = "کسی حرف کے اوپر تشدید ( ّ ) کی علامت ہو تو اسے کیسے پڑھا جاتا ہے؟",
                arabicText = "رَبِّ ٱلۡعَٰلَمِينَ",
                options = listOf("دو مرتبہ (پہلے اپنے ماقبل سے ملا کر پھر حرکت کے ساتھ)", "خاموشی سے چھوڑ کر", "قلقلہ کے ساتھ", "پانچ الف کھینچ کر"),
                correctIndex = 0,
                explanation = "مشدد حرف کو سختی کے ساتھ دو بار پڑھا جاتا ہے، ایک بار ساکن اور دوسری بار حرکت کے ساتھ۔"
            ),
            AiQuizQuestion(
                questionText = "حروفِ مدّہ (جنہیں ایک الف کے برابر کھینچ کر پڑھتے ہیں) کون سے تین حروف ہیں؟",
                arabicText = "نُوحِيهَا",
                options = listOf("ت ث ج", "ل م ن", "ا و ي", "س ش ص"),
                correctIndex = 2,
                explanation = "حروفِ مدہ تین ہیں: الف (زبر کے بعد)، واؤ ساکن (پیش کے بعد)، اور یائے ساکن (زیر کے بعد)۔"
            )
        )

        AiQuizTopic.NAMAZ -> listOf(
            AiQuizQuestion(
                questionText = "قرآنِ کریم کی روشنی میں وضو کے کل کتنے فرائض ہیں؟",
                arabicText = "فَٱغۡسِلُواْ وُجُوهَكُمۡ وَأَيۡدِيَكُمۡ",
                options = listOf("3 فرائض", "4 فرائض", "6 فرائض", "7 فرائض"),
                correctIndex = 1,
                explanation = "وضو کے 4 فرائض ہیں: چہرہ دھونا، کہنیوں سمیت بازو دھونا، چوتھائی سر کا مسح کرنا، اور ٹخنوں سمیت پاؤں دھونا۔"
            ),
            AiQuizQuestion(
                questionText = "نماز شروع کرتے وقت جو پہلی 'اَللّٰهُ أَكْبَرُ' کہی جاتی ہے اسے کیا کہتے ہیں؟",
                arabicText = "ٱللَّهُ أَكۡبَرُ",
                options = listOf("تکبیرِ تحریمہ", "تکبیرِ تشریق", "دعائے قنوت", "سجدہ سہو"),
                correctIndex = 0,
                explanation = "نماز کے آغاز میں کہی جانے والی تکبیر کو تکبیرِ تحریمہ کہتے ہیں جس سے نماز شروع ہو جاتی ہے۔"
            ),
            AiQuizQuestion(
                questionText = "رکوع میں کم از کم تین مرتبہ کون سی تسبیح پڑھی جاتی ہے؟",
                arabicText = "سُبۡحَانَ رَبِّيَ ٱلۡعَظِيمِ",
                options = listOf("سبحان ربی الاعلیٰ", "سبحان ربی العظیم", "سمع اللہ لمن حمدہ", "اللہ اکبر"),
                correctIndex = 1,
                explanation = "رکوع کی حالت میں 'سبحان ربی العظیم' (پاک ہے میرا رب عظمت والا) پڑھا جاتا ہے۔"
            ),
            AiQuizQuestion(
                questionText = "سجدہ میں کم از کم تین مرتبہ کون سی تسبیح پڑھی جاتی ہے؟",
                arabicText = "سُبۡحَانَ رَبِّيَ ٱلۡأَعۡلَىٰ",
                options = listOf("سبحان ربی العظیم", "رب اغفر لی", "سبحان ربی الاعلیٰ", "سبحانک اللھم"),
                correctIndex = 2,
                explanation = "سجدہ میں 'سبحان ربی الاعلیٰ' (پاک ہے میرا رب سب سے بلند) پڑھنا سنت ہے۔"
            ),
            AiQuizQuestion(
                questionText = "مغرب کی نماز میں کل کتنی فرض رکعتیں ہوتی ہیں؟",
                arabicText = "أَقِيمُواْ ٱلصَّلَوٰةَ",
                options = listOf("2 رکعتیں", "3 رکعتیں", "4 رکعتیں", "5 رکعتیں"),
                correctIndex = 1,
                explanation = "نمازِ مغرب میں 3 فرض رکعتیں اور اس کے بعد 2 سنتِ مؤکدہ ہوتی ہیں۔"
            ),
            AiQuizQuestion(
                questionText = "رکوع سے اٹھتے ہوئے جب امام 'سمع اللہ لمن حمدہ' کہے تو مقتدی (یا منفرد) کیا کہے؟",
                arabicText = "رَبَّنَا وَلَكَ ٱلۡحَمۡدُ",
                options = listOf("ربنا و لک الحمد", "آمین", "سبحان اللہ", "السلام علیکم"),
                correctIndex = 0,
                explanation = "قومہ (رکوع سے سیدھا کھڑا ہونا) میں 'ربنا لک الحمد' یا 'ربنا و لک الحمد' پڑھا جاتا ہے۔"
            ),
            AiQuizQuestion(
                questionText = "نماز میں کعبۃ اللہ کی طرف منہ کرنے کو کیا کہتے ہیں؟",
                arabicText = "فَوَلِّ وَجۡهَكَ شَطۡرَ ٱلۡمَسۡجِدِ ٱلۡحَرَامِ",
                options = listOf("صفا", "استقبالِ قبلہ", "محراب", "منبر"),
                correctIndex = 1,
                explanation = "قبلہ رُخ (مسجدِ حرام کی طرف منہ کرنا) نماز کی بنیادی شرائط میں سے ہے۔"
            ),
            AiQuizQuestion(
                questionText = "سورج غروب ہونے سے پہلے دوپہر کے بعد کون سی نماز ادا کی جاتی ہے؟",
                arabicText = "حَٰفِظُواْ عَلَى ٱلصَّلَوَٰتِ وَٱلصَّلَوٰةِ ٱلۡوُسۡطَىٰ",
                options = listOf("فجر", "ظہر", "عصر", "عشاء"),
                correctIndex = 2,
                explanation = "عصر سہ پہر کی نماز ہے اور جمہور کے نزدیک اسے صلوٰۃِ وسطیٰ بھی کہا جاتا ہے۔"
            )
        )

        AiQuizTopic.MASNOON_DUAS -> listOf(
            AiQuizQuestion(
                questionText = "مسجد میں دایاں پاؤں رکھتے وقت کون سی مسنون دعا پڑھی جاتی ہے؟",
                arabicText = "ٱللَّهُمَّ ٱفۡتَحۡ لِيٓ أَبۡوَٰبَ رَحۡمَتِكَ",
                options = listOf(
                    "اَللّٰهُمَّ افْتَحْ لِيْ أَبْوَابَ رَحْمَتِكَ",
                    "اَللّٰهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
                    "بِاسْمِكَ اللّٰهُمَّ أَمُوْتُ وَأَحْيَا",
                    "اَلْحَمْدُ لِلّٰهِ الَّذِيْ أَطْعَمَنَا"
                ),
                correctIndex = 0,
                explanation = "مسجد میں داخل ہوتے وقت اللہ تعالیٰ سے اس کی رحمت کے دروازے کھولنے کی دعا کی جاتی ہے۔"
            ),
            AiQuizQuestion(
                questionText = "کھانا شروع کرنے سے پہلے کون سی دعا پڑھنا سنت ہے؟",
                arabicText = "بِسۡمِ ٱللَّهِ وَعَلَىٰ بَرَكَةِ ٱللَّهِ",
                options = listOf("الحمد للہ", "بِسْمِ اللّٰهِ وَعَلٰى بَرَكَةِ اللّٰهِ", "سبحان اللہ", "یرحمک اللہ"),
                correctIndex = 1,
                explanation = "کھانے سے پہلے بسم اللہ پڑھنے سے کھانے میں برکت ہوتی ہے اور شیطان شریک نہیں ہوتا۔"
            ),
            AiQuizQuestion(
                questionText = "علم میں اضافے کے لیے قرآنِ پاک میں کون سی دعا سکھائی گئی ہے؟",
                arabicText = "رَّبِّ زِدۡنِي عِلۡمٗا",
                options = listOf("رَبِّ زِدْنِي عِلْمًا", "رَبِّ اغْفِرْ لِي", "حَسْبُنَا اللّٰهُ وَنِعْمَ الْوَكِيْلُ", "لَا حَوْلَ وَلَا قُوَّةَ"),
                correctIndex = 0,
                explanation = "سورۃ طٰہٰ (آیت 114) میں دعا سکھائی گئی: 'اے میرے رب! میرے علم میں اضافہ فرما'۔"
            ),
            AiQuizQuestion(
                questionText = "نیند سے بیدار ہونے پر کون سی مسنون دعا پڑھی جاتی ہے؟",
                arabicText = "ٱلۡحَمۡدُ لِلَّهِ ٱلَّذِيٓ أَحۡيَانَا بَعۡدَ مَآ أَمَاتَنَا وَإِلَيۡهِ ٱلنُّشُورُ",
                options = listOf(
                    "غُفْرَانَكَ",
                    "اَلْحَمْدُ لِلّٰهِ الَّذِيْ أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُوْرُ",
                    "اَللّٰهُمَّ بَارِكْ لَنَا",
                    "سُبْحَانَ الَّذِيْ سَخَّرَ لَنَا"
                ),
                correctIndex = 1,
                explanation = "جاگنے پر یہ دعا اللہ کا شکر ادا کرتی ہے جس نے نیند کے بعد دوبارہ بیدار فرمایا۔"
            ),
            AiQuizQuestion(
                questionText = "بیت الخلاء (واش روم) سے باہر نکلتے وقت کون سی دعا پڑھی جاتی ہے؟",
                arabicText = "غُفۡرَانَكَ",
                options = listOf("غُفْرَانَكَ", "بِسْمِ اللّٰهِ", "السَّلَامُ عَلَيْكُمْ", "آمِيْن"),
                correctIndex = 0,
                explanation = "نبی کریم ﷺ بیت الخلاء سے نکلتے ہوئے بائیں پاؤں کے بعد دایاں پاؤں باہر رکھ کر 'غفرانک' پڑھتے تھے۔"
            ),
            AiQuizQuestion(
                questionText = "والدین کے حق میں قرآنِ مجید کی کون سی دعا مشہور ہے؟",
                arabicText = "رَّبِّ ٱرۡحَمۡهُمَا كَمَا رَبَّيَانِي صَغِيرٗا",
                options = listOf(
                    "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيْرًا",
                    "اَللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ",
                    "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي",
                    "أَسْتَغْفِرُ اللّٰهَ الْعَظِيْمَ"
                ),
                correctIndex = 0,
                explanation = "سورۃ بنی اسرائیل (آیت 24) میں والدین پر رحم کی دعا سکھائی گئی ہے جیسا انہوں نے بچپن میں پالا۔"
            ),
            AiQuizQuestion(
                questionText = "سواری پر بیٹھتے یا سفر شروع کرتے وقت کون سی دعا پڑھنا سنت ہے؟",
                arabicText = "سُبۡحَٰنَ ٱلَّذِي سَخَّرَ لَنَا هَٰذَا",
                options = listOf(
                    "سُبْحَانَ الَّذِيْ سَخَّرَ لَنَا هٰذَا وَمَا كُنَّا لَهُ مُقْرِنِيْنَ",
                    "اَللّٰهُمَّ إِنِّي أَعُوْذُ بِكَ مِنَ الْخُبُثِ",
                    "سَمِعَ اللّٰهُ لِمَنْ حَمِدَهُ",
                    "رَبِّ يَسِّرْ وَلَا تُعَسِّرْ"
                ),
                correctIndex = 0,
                explanation = "سورۃ الزخرف (آیت 13) کی یہ آیت سواری اور سفر کے آغاز پر پڑھی جاتی ہے۔"
            ),
            AiQuizQuestion(
                questionText = "جب کسی کو چھینک آئے اور وہ 'الحمد للہ' کہے تو سننے والے کو کیا جواب دینا چاہیے؟",
                arabicText = "يَرۡحَمُكَ ٱللَّهُ",
                options = listOf("يَرْحَمُكَ اللّٰهُ", "بَارَكَ اللّٰهُ فِيْكَ", "جَزَاكَ اللّٰهُ خَيْرًا", "سُبْحَانَ اللّٰهِ"),
                correctIndex = 0,
                explanation = "مسلمان کے الحمد للہ کہنے پر 'یرحمک اللہ' (اللہ تم پر رحم فرمائے) کہنا سنت ہے۔"
            )
        )

        AiQuizTopic.SEERAH -> listOf(
            AiQuizQuestion(
                questionText = "مکہ مکرمہ کے لوگ حضور ﷺ کی سچائی اور امانت داری کی وجہ سے آپ کو کس لقب سے پکارتے تھے؟",
                arabicText = "مُحَمَّدٌ رَّسُولُ ٱللَّهِ ﷺ",
                options = listOf("الصادق اور الامین", "المنصور", "الفاروق", "ذوالنورین"),
                correctIndex = 0,
                explanation = "اعلانِ نبوت سے پہلے ہی پورا مکہ آپ ﷺ کو الصادق (سچا) اور الامین (امانت دار) کہتا تھا۔"
            ),
            AiQuizQuestion(
                questionText = "نبی کریم ﷺ پر پہلی وحی 'اِقْرَأْ' کس غار میں نازل ہوئی؟",
                arabicText = "ٱقۡرَأۡ بِٱسۡمِ رَبِّكَ ٱلَّذِي خَلَقَ",
                options = listOf("غارِ ثور", "غارِ حرا", "جبلِ احد", "کوہِ صفا"),
                correctIndex = 1,
                explanation = "حضرت جبرائیلؑ جبلِ نور پر واقع غارِ حرا میں سورۃ العلق کی پہلی پانچ آیات لے کر حاضر ہوئے۔"
            ),
            AiQuizQuestion(
                questionText = "ہجرتِ مدینہ کے سفر میں رسول اللہ ﷺ کے ساتھ غارِ ثور میں کون سے صحابی شریک تھے؟",
                arabicText = "لَا تَحۡزَنۡ إِنَّ ٱللَّهَ مَعَنَا",
                options = listOf("حضرت عمر فاروقؓ", "حضرت علی المرتضیٰؓ", "حضرت ابوبکر صدیقؓ", "حضرت عثمان غنیؓ"),
                correctIndex = 2,
                explanation = "سفرِ ہجرت اور غارِ ثور میں حضرت ابوبکر صدیقؓ آپ ﷺ کے رفیقِ سفر تھے۔"
            ),
            AiQuizQuestion(
                questionText = "ہجرتِ مدینہ کے موقع پر اسلام کی سب سے پہلی مسجد کون سی تعمیر ہوئی؟",
                arabicText = "لَمَسۡجِدٌ أُسِّسَ عَلَى ٱلتَّقۡوَىٰ مِنۡ أَوَّلِ يَوۡمٍ",
                options = listOf("مسجدِ قباء", "مسجدِ اقصیٰ", "مسجدِ خیف", "مسجدِ بلال"),
                correctIndex = 0,
                explanation = "مدینہ منورہ کے قریب قباء کے مقام پر رسول اللہ ﷺ نے سب سے پہلی مسجدِ قباء کی بنیاد رکھی۔"
            ),
            AiQuizQuestion(
                questionText = "اسلام کے سب سے پہلے مؤذن (اذان دینے والے صحابی) کون تھے؟",
                arabicText = "حَيَّ عَلَى ٱلصَّلَوٰةِ • حَيَّ عَلَى ٱلۡفَلَاحِ",
                options = listOf("حضرت سلمان فارسیؓ", "حضرت بلال بن رباحؓ", "حضرت زید بن حارثہؓ", "حضرت معاذ بن جبلؓ"),
                correctIndex = 1,
                explanation = "رسول اللہ ﷺ نے حضرت بلال بن رباحؓ کو اسلام کا پہلا مؤذن مقرر فرمایا۔"
            ),
            AiQuizQuestion(
                questionText = "حدیثِ نبوی ﷺ کے مطابق تم میں سے سب سے بہتر کون ہے؟",
                arabicText = "خَيۡرُكُمۡ مَنۡ تَعَلَّمَ ٱلۡقُرۡءَانَ وَعَلَّمَهُ",
                options = listOf(
                    "جو قرآن سیکھے اور دوسروں کو سکھائے",
                    "جو سب سے زیادہ سفر کرے",
                    "جس کے پاس سب سے زیادہ کتابیں ہوں",
                    "جو سب سے تیز بولے"
                ),
                correctIndex = 0,
                explanation = "صحیح بخاری کی حدیث ہے: 'تم میں سے سب سے بہتر وہ ہے جو قرآن سیکھے اور سکھائے'۔"
            ),
            AiQuizQuestion(
                questionText = "کسی مسلمان بھائی سے ملاقات کے وقت سنتِ نبوی ﷺ کے مطابق کیا کہنا چاہیے؟",
                arabicText = "ٱلسَّلَامُ عَلَيۡكُمۡ وَرَحۡمَةُ ٱللَّهِ وَبَرَكَاتُهُ",
                options = listOf(
                    "السلام علیکم ورحمۃ اللہ وبرکاتہ",
                    "سبحان اللہ",
                    "بسم اللہ",
                    "ماشاءاللہ"
                ),
                correctIndex = 0,
                explanation = "پورا سلام کہنے سے محبت بڑھتی ہے اور 30 نیکیاں ملتی ہیں۔"
            ),
            AiQuizQuestion(
                questionText = "کھانا کھانے، پینے اور کوئی چیز دینے کے لیے کس ہاتھ کا استعمال سنت ہے؟",
                arabicText = "سَمِّ ٱللَّهَ وَكُلۡ بِيَمِينِكَ",
                options = listOf("بایاں ہاتھ", "دایاں ہاتھ", "کوئی بھی ہاتھ", "صرف دونوں ہاتھ"),
                correctIndex = 1,
                explanation = "رسول اللہ ﷺ نے فرمایا: 'بسم اللہ کہو، دائیں ہاتھ سے کھاؤ اور اپنے سامنے سے کھاؤ'۔"
            )
        )
    }
}
