package com.example.core.engines

import android.util.Log
import com.example.core.data.AiMode
import com.example.core.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "WorkTilAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

class AiAssistantEngine {
    private val sharedSystemInstruction = content {
        text(
            "You are WorkTil AI Document Assistant, an accurate, concise, professional " +
                "document specialist. Respond clearly in the requested language (Indonesian or English) " +
                "with well-structured bullets or paragraphs suitable for work documents."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamResponse(
        mode: AiMode,
        userInput: String,
        attachedDocumentText: String?,
        attachedName: String?,
        language: AppLanguage,
        targetTranslationLang: String,
        onChunk: (String) -> Unit
    ): String {
        val langLabel = if (language == AppLanguage.ID) "Bahasa Indonesia" else "English"
        val prompt = buildPrompt(
            mode = mode,
            userInput = userInput,
            attachedText = attachedDocumentText,
            attachedName = attachedName,
            langLabel = langLabel,
            targetTranslationLang = targetTranslationLang
        )

        return runWithFallback { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun buildPrompt(
        mode: AiMode,
        userInput: String,
        attachedText: String?,
        attachedName: String?,
        langLabel: String,
        targetTranslationLang: String
    ): String {
        val docBlock = if (!attachedText.isNullOrBlank()) {
            "\n\n--- ATTACHED DOCUMENT (${attachedName ?: "document"}) ---\n" +
                attachedText.take(20_000) +
                "\n--- END DOCUMENT ---\n"
        } else {
            ""
        }

        return when (mode) {
            AiMode.SUMMARY -> """
                Summarize the following document/text clearly in $langLabel.
                Provide:
                1. Executive Summary (2-3 sentences)
                2. Key Points (bullet list)
                3. Action Items or Deadlines (if any)
                $docBlock
                User note: $userInput
            """.trimIndent()

            AiMode.CHAT -> """
                Answer the user's question accurately in $langLabel using the attached document context when provided.
                If the answer is not in the document, clearly say so.
                $docBlock
                Question: $userInput
            """.trimIndent()

            AiMode.TRANSLATE -> """
                Translate the provided content accurately into $targetTranslationLang while keeping professional tone and formatting.
                $docBlock
                Text to translate: $userInput
            """.trimIndent()

            AiMode.PROOFREAD -> """
                Proofread, fix typos, improve clarity and professional tone of the email/letter/text below in $langLabel.
                First provide the polished version, then list up to 5 concise improvements made.
                $docBlock
                Draft: $userInput
            """.trimIndent()
        }
    }
}
