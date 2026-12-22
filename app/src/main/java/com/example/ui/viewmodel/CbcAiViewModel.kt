package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.UserProfile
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "CbcAiViewModel"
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

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val prompt: String, val text: String) : AiUiState
    data class Success(val prompt: String, val text: String) : AiUiState
    data class Error(val prompt: String, val message: String) : AiUiState
}

class CbcAiViewModel : ViewModel() {

    private val sharedSystemInstruction = content {
        text(
            "You are ElimuHub's Kenyan education copilot helping school leaders, teachers, " +
                "BOM/PTA members, parents, and learners. Ground all answers in Kenya's " +
                "Competency-Based Curriculum (CBC) levels (EE: 80-100%, ME: 60-79%, AE: 40-59%, BE: 0-39%) " +
                "and the Kenya Basic Education Act, 2026 structure: Comprehensive Schools " +
                "(Grades 1-9 under 1 Principal and 2 Deputy Principals), Senior Schools " +
                "(Grades 10-12 with STEM, Social Sciences, and Arts & Sports Science pathways), " +
                "and the lean 9-member Board of Management (BOM). Be clear, practical, concise, " +
                "and use Kenyan classroom context. Do not claim to represent the Ministry of Education."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun askAssistant(userPrompt: String, profile: UserProfile) {
        val cleaned = userPrompt.trim()
        if (cleaned.isEmpty()) return

        val contextualPrompt = buildString {
            append("School: ${profile.schoolName} (${profile.schoolCategoryEnum.label}, ${profile.schoolCategoryEnum.gradeRange})\n")
            append("County: ${profile.county}, Term: ${profile.currentTerm} ${profile.academicYear}\n")
            append("Active Role(s): ${profile.combinedRoleSummary} — ${profile.roleEnum.duties}\n\n")
            append("Request: $cleaned")
        }

        viewModelScope.launch {
            _uiState.value = AiUiState.Loading
            try {
                val fullText = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(contextualPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.value = AiUiState.Streaming(
                                prompt = cleaned,
                                text = buffer.toString()
                            )
                        }
                    }
                    buffer.toString()
                }
                if (fullText.isNotBlank()) {
                    _uiState.value = AiUiState.Success(prompt = cleaned, text = fullText)
                } else {
                    _uiState.value = AiUiState.Error(
                        prompt = cleaned,
                        message = "The assistant returned an empty response. Please try again."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Streaming timed out after fallback attempt", e)
                _uiState.value = AiUiState.Error(
                    prompt = cleaned,
                    message = "Request timed out. Check your internet connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _uiState.value = AiUiState.Error(
                    prompt = cleaned,
                    message = e.localizedMessage ?: "Unable to reach the assistant right now."
                )
            }
        }
    }

    fun clear() {
        _uiState.value = AiUiState.Idle
    }
}
