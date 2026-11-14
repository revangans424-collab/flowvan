package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "VanFlowAiRepo"
private const val AI_TIMEOUT_MS = 60_000L

data class TranslationSegment(
    val source: String,
    val translation: String
)

data class TranslationResult(
    val detectedLanguage: String,
    val originalText: String,
    val translatedText: String,
    val segments: List<TranslationSegment>
)

data class AiChatMessage(
    val id: Long = System.currentTimeMillis(),
    val isUser: Boolean,
    val text: String,
    val hasImage: Boolean = false
)

class VanFlowAiRepository {

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    "You are VanFlow AI, a fast, helpful, concise productivity assistant built into " +
                        "a floating Android multitasking toolkit. Answer in the user's language " +
                        "(Indonesian or English as appropriate). Format answers cleanly for mobile reading."
                )
            }
        )
    }

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "detectedLanguage" to Schema.string(description = "Detected source language name"),
            "originalText" to Schema.string(description = "Extracted or input original text"),
            "translatedText" to Schema.string(description = "Full natural translation in target language"),
            "segments" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "source" to Schema.string(description = "Original line or bubble"),
                        "translation" to Schema.string(description = "Translated line or bubble")
                    )
                ),
                description = "Line-by-line or subtitle segments"
            )
        )
    )

    private val translatorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
            }
        )
    }

    fun streamAskAi(
        history: List<AiChatMessage>,
        prompt: String,
        attachedBitmap: Bitmap? = null
    ): Flow<String> = flow {
        val chatHistory: List<Content> = history.takeLast(10).map { msg ->
            content(if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }

        val chat = chatModel.startChat(history = chatHistory)
        val userContent = content("user") {
            if (attachedBitmap != null) {
                image(scaleBitmapForPayload(attachedBitmap))
            }
            text(prompt)
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(AI_TIMEOUT_MS) {
                chat.sendMessageStream(userContent).collect { chunk ->
                    val chunkText = chunk.text.orEmpty()
                    if (chunkText.isNotEmpty()) {
                        accumulated.append(chunkText)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("Gemini returned an empty response.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI request timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI streaming error", e)
            throw e
        }
    }

    suspend fun translateText(
        sourceText: String,
        targetLanguage: String
    ): TranslationResult {
        try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                translatorModel.generateContent(
                    "Detect the language of the text below and translate it accurately and naturally into $targetLanguage.\n\nText:\n$sourceText"
                )
            }
            return parseTranslationJson(response.text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Text translation failed", e)
            throw e
        }
    }

    suspend fun translateScreenImage(
        bitmap: Bitmap,
        targetLanguage: String,
        subtitleMode: Boolean = false
    ): TranslationResult {
        val scaled = scaleBitmapForPayload(bitmap)
        val instruction = if (subtitleMode) {
            "Extract all video subtitles, dialogue, or captions visible in this screenshot and translate them cleanly into $targetLanguage. Preserve line segments."
        } else {
            "Extract all readable text (UI, articles, comic/manga speech bubbles, or captions) from this cropped screenshot and translate it accurately into $targetLanguage."
        }
        try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                translatorModel.generateContent(
                    content {
                        image(scaled)
                        text(instruction)
                    }
                )
            }
            return parseTranslationJson(response.text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Screen translation failed", e)
            throw e
        }
    }

    suspend fun summarizeDocumentImage(bitmap: Bitmap): String {
        val scaled = scaleBitmapForPayload(bitmap)
        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                chatModel.generateContent(
                    content {
                        image(scaled)
                        text(
                            "Extract the key text and provide a clear, structured summary of this scanned document " +
                                "(headings, key points, dates/numbers if present)."
                        )
                    }
                )
            }
            response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Empty document summary returned.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Document summary failed", e)
            throw e
        }
    }

    private fun parseTranslationJson(rawJson: String?): TranslationResult {
        val jsonText = rawJson?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Translation returned empty JSON.")
        val json = JSONObject(jsonText)
        val detected = json.optString("detectedLanguage", "Auto")
        val original = json.optString("originalText", "")
        val translated = json.optString("translatedText", "")
        val arr = json.optJSONArray("segments")
        val segments = mutableListOf<TranslationSegment>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                segments += TranslationSegment(
                    source = obj.optString("source", ""),
                    translation = obj.optString("translation", "")
                )
            }
        }
        return TranslationResult(
            detectedLanguage = detected,
            originalText = original,
            translatedText = translated,
            segments = segments
        )
    }

    private fun scaleBitmapForPayload(bitmap: Bitmap, maxDimension: Int = 1280): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDimension && h <= maxDimension) return bitmap
        val ratio = minOf(maxDimension.toFloat() / w, maxDimension.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
