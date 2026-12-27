package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.remote.FsInsight
import com.example.ui.model.DashboardSummary
import com.example.ui.model.Formatters
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_RECEIPT_DIM_PX = 1024

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ParsedTransactionDraft(
    val title: String,
    val amount: Double,
    val type: String, // "expense" or "income"
    val categoryId: String,
    val recurring: Boolean,
    val note: String,
    val sampleMode: Boolean = false
)

interface AiRepository {
    val isLiveGeminiEnabled: Boolean

    suspend fun generateProactiveInsights(
        summary: DashboardSummary,
        currency: String,
        language: String
    ): List<FsInsight>

    suspend fun parseNaturalLanguageTransaction(
        rawText: String,
        language: String
    ): ParsedTransactionDraft?

    suspend fun extractReceipt(
        context: Context,
        imageUri: Uri,
        language: String
    ): ParsedTransactionDraft

    suspend fun answerCoachQuestion(
        question: String,
        summary: DashboardSummary,
        currency: String,
        language: String,
        onPartialUpdate: ((String) -> Unit)? = null
    ): String
}

/**
 * Live Gemini AI Logic implementation backed by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic split-timeout failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient errors only.
 * Never swallows errors or returns silent mock fallbacks.
 */
class FirebaseAiRepository : AiRepository {
    override val isLiveGeminiEnabled: Boolean = true

    private val insightsSchema = Schema.obj(
        properties = mapOf(
            "insights" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "titleFr" to Schema.string(description = "Short insight title in French (<= 70 chars)"),
                        "titleEn" to Schema.string(description = "Short insight title in English (<= 70 chars)"),
                        "titleEs" to Schema.string(description = "Short insight title in Spanish (<= 70 chars)"),
                        "summaryFr" to Schema.string(description = "Concrete 1-2 sentence advice in French"),
                        "summaryEn" to Schema.string(description = "Concrete 1-2 sentence advice in English"),
                        "summaryEs" to Schema.string(description = "Concrete 1-2 sentence advice in Spanish"),
                        "actionLabelFr" to Schema.string(description = "2-3 word CTA in French"),
                        "actionLabelEn" to Schema.string(description = "2-3 word CTA in English"),
                        "actionLabelEs" to Schema.string(description = "2-3 word CTA in Spanish"),
                        "severity" to Schema.enumeration(listOf("warning", "opportunity", "positive")),
                        "estimatedSavings" to Schema.double(description = "Estimated monthly savings (>= 0)"),
                        "relatedCategoryId" to Schema.string(description = "Category ID: housing, food, transport, subscriptions, leisure, health, savings, or empty")
                    )
                ),
                description = "2 to 4 proactive budget insights"
            )
        )
    )

    private val transactionDraftSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise merchant or transaction label"),
            "amount" to Schema.double(description = "Positive numeric amount"),
            "type" to Schema.enumeration(listOf("expense", "income")),
            "categoryId" to Schema.enumeration(
                listOf("housing", "food", "transport", "subscriptions", "leisure", "health", "savings", "income")
            ),
            "recurring" to Schema.boolean(description = "True if monthly subscription or recurring bill/salary"),
            "note" to Schema.string(description = "Short optional context note")
        )
    )

    private val coachSystemInstruction = content {
        text(
            "You are ClearSpend, a calm, minimalist, practical personal finance coach. " +
                "Always reply in the requested language (fr, en, or es). " +
                "Be concise (2 to 4 short sentences), cite the user's actual numbers accurately, " +
                "and never mention being an AI model or ask for passwords."
        )
    }

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun coachModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryInsightsModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, insightsSchema, maxTokens = 8192)
    }
    private val fallbackInsightsModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, insightsSchema, maxTokens = 8192)
    }

    private val primaryDraftModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, transactionDraftSchema, maxTokens = 4096)
    }
    private val fallbackDraftModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, transactionDraftSchema, maxTokens = 4096)
    }

    private val primaryCoachModel by lazy { coachModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackCoachModel by lazy { coachModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildBudgetContext(summary: DashboardSummary, currency: String, language: String): String {
        val catLines = summary.categoryProgress.joinToString("\n") { cp ->
            "- ${cp.budget.id} (${cp.budget.nameEn}): spent=${Formatters.formatMoney(cp.spent, currency, language)}, " +
                "limit=${Formatters.formatMoney(cp.budget.monthlyLimit, currency, language)}, pct=${(cp.ratio * 100).toInt()}%"
        }
        val recLines = summary.recurringItems.joinToString(", ") {
            "${it.title} (${Formatters.formatMoney(it.amount, currency, language)})"
        }
        return """
            Currency: $currency
            Income this month: ${Formatters.formatMoney(summary.totalIncome, currency, language)}
            Expenses (excluding savings): ${Formatters.formatMoney(summary.totalExpenses, currency, language)}
            Savings: ${Formatters.formatMoney(summary.totalSavings, currency, language)}
            Safe to spend remaining: ${Formatters.formatMoney(summary.safeToSpend, currency, language)}
            Safe per day: ${Formatters.formatMoney(summary.safePerDay, currency, language)} (${summary.daysRemaining} days remaining)
            Monthly recurring total: ${Formatters.formatMoney(summary.monthlyRecurringTotal, currency, language)}
            Recurring items: $recLines
            Categories:
            $catLines
        """.trimIndent()
    }

    override suspend fun generateProactiveInsights(
        summary: DashboardSummary,
        currency: String,
        language: String
    ): List<FsInsight> {
        val prompt = """
            Analyze this monthly personal budget and generate 3 concise, high-impact proactive insights
            in all three languages (French, English, Spanish). Focus on pacing risks, recurring subscriptions,
            and realistic saving opportunities. Use exact currency $currency figures.

            ${buildBudgetContext(summary, currency, language)}
        """.trimIndent()

        val jsonString = runWithFallback(primaryInsightsModel, fallbackInsightsModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty insights payload.")
        }

        val root = JSONObject(jsonString)
        val array = root.getJSONArray("insights")
        val parsed = mutableListOf<FsInsight>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            parsed += FsInsight(
                titleFr = obj.optString("titleFr").take(160),
                titleEn = obj.optString("titleEn").take(160),
                titleEs = obj.optString("titleEs").take(160),
                summaryFr = obj.optString("summaryFr").take(800),
                summaryEn = obj.optString("summaryEn").take(800),
                summaryEs = obj.optString("summaryEs").take(800),
                actionLabelFr = obj.optString("actionLabelFr").take(60),
                actionLabelEn = obj.optString("actionLabelEn").take(60),
                actionLabelEs = obj.optString("actionLabelEs").take(60),
                severity = obj.optString("severity", "opportunity").takeIf {
                    it in setOf("warning", "opportunity", "positive")
                } ?: "opportunity",
                estimatedSavings = obj.optDouble("estimatedSavings", 0.0).coerceAtLeast(0.0),
                relatedCategoryId = obj.optString("relatedCategoryId").take(64)
            )
        }
        return parsed
    }

    override suspend fun parseNaturalLanguageTransaction(
        rawText: String,
        language: String
    ): ParsedTransactionDraft? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null

        val prompt = """
            Extract a single financial transaction from this user message (user language: $language).
            Choose the closest categoryId from: housing, food, transport, subscriptions, leisure, health, savings, income.
            Keep title concise and in the user's language.

            Message: "$trimmed"
        """.trimIndent()

        val jsonString = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response while parsing text.")
        }

        return parseDraftJson(jsonString)
    }

    override suspend fun extractReceipt(
        context: Context,
        imageUri: Uri,
        language: String
    ): ParsedTransactionDraft {
        val bitmap = decodeScaledBitmap(context, imageUri, MAX_RECEIPT_DIM_PX)
            ?: throw IllegalArgumentException("Could not decode the selected receipt image.")

        val prompt = content {
            image(bitmap)
            text(
                "Extract the total amount, merchant name (as title), transaction type (usually expense), " +
                    "closest categoryId (housing, food, transport, subscriptions, leisure, health, savings, income), " +
                    "whether it looks recurring, and a brief note from this receipt. Reply with labels in language '$language'."
            )
        }

        val jsonString = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response while scanning receipt.")
        }

        return parseDraftJson(jsonString)
    }

    override suspend fun answerCoachQuestion(
        question: String,
        summary: DashboardSummary,
        currency: String,
        language: String,
        onPartialUpdate: ((String) -> Unit)?
    ): String {
        val prompt = """
            Reply strictly in language code '$language'.
            User question: $question

            Current month budget data:
            ${buildBudgetContext(summary, currency, language)}
        """.trimIndent()

        val reply = runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialUpdate?.invoke(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }

        if (reply.isBlank()) {
            throw IllegalStateException("Gemini returned an empty coach reply.")
        }
        return reply
    }

    private fun parseDraftJson(jsonString: String): ParsedTransactionDraft {
        val obj = JSONObject(jsonString)
        val amount = obj.optDouble("amount", 0.0)
        if (amount <= 0.0 || amount.isNaN()) {
            throw IllegalStateException("Could not detect a valid amount.")
        }
        val type = if (obj.optString("type") == "income") "income" else "expense"
        val allowedCategories = setOf(
            "housing", "food", "transport", "subscriptions", "leisure", "health", "savings", "income"
        )
        val cat = obj.optString("categoryId").takeIf { it in allowedCategories }
            ?: if (type == "income") "income" else "food"
        return ParsedTransactionDraft(
            title = obj.optString("title").trim().take(120),
            amount = amount,
            type = type,
            categoryId = cat,
            recurring = obj.optBoolean("recurring", false),
            note = obj.optString("note").trim().take(300),
            sampleMode = false
        )
    }

    private suspend fun decodeScaledBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val width = boundsOpts.outWidth
        val height = boundsOpts.outHeight
        if (width <= 0 || height <= 0) return@withContext null

        var sampleSize = 1
        while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val maxSide = maxOf(decoded.width, decoded.height)
        if (maxSide <= maxDimension) {
            decoded
        } else {
            val scale = maxDimension.toFloat() / maxSide.toFloat()
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
        }
    }
}
