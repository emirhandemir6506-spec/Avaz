package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.api.GeminiContent
import com.example.data.api.GeminiPart
import com.example.data.api.GeminiRequest
import com.example.data.api.RetrofitClient
import com.example.data.database.ChatMessageEntity
import com.example.data.database.KimiDatabase
import com.example.data.database.KimiRepository
import com.example.data.database.SavedSnippetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class MessagePart {
    data class Text(val text: String) : MessagePart()
    data class Code(val code: String, val language: String) : MessagePart()
}

class KimiViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: KimiRepository
    private val sharedPrefs = application.getSharedPreferences("kimi_prefs", Context.MODE_PRIVATE)

    val dbMessages: StateFlow<List<ChatMessageEntity>>
    val dbSnippets: StateFlow<List<SavedSnippetEntity>>

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Key overrides fallback
    private val _customApiKey = MutableStateFlow(sharedPrefs.getString("custom_api_key", "") ?: "")
    val customApiKey: StateFlow<String> = _customApiKey.asStateFlow()

    init {
        val database = KimiDatabase.getDatabase(application)
        repository = KimiRepository(database.kimiDao())
        
        dbMessages = repository.allMessages.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        dbSnippets = repository.allSnippets.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun setCustomApiKey(key: String) {
        _customApiKey.value = key
        sharedPrefs.edit().putString("custom_api_key", key).apply()
    }

    private fun getActiveApiKey(): String {
        val custom = _customApiKey.value.trim()
        if (custom.isNotEmpty()) return custom
        
        // Retrieve build config injected from secrets
        return try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChatHistory()
            _errorMessage.value = null
        }
    }

    fun deleteSnippet(snippet: SavedSnippetEntity) {
        viewModelScope.launch {
            repository.deleteSnippet(snippet)
        }
    }

    fun saveSnippet(title: String, code: String, language: String, explanation: String) {
        viewModelScope.launch {
            val snip = SavedSnippetEntity(
                title = title.ifBlank { "Untitled ${System.currentTimeMillis() % 1000}" },
                code = code,
                language = language.ifBlank { "Kotlin" },
                explanation = explanation
            )
            repository.insertSnippet(snip)
        }
    }

    fun sendMessage(userText: String) {
        if (userText.trim().isEmpty()) return

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            // 1. Save user msg to local DB
            val userMsg = ChatMessageEntity(role = "user", content = userText)
            repository.insertMessage(userMsg)

            // 2. Resolve final API key
            val key = getActiveApiKey()
            if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
                _isLoading.value = false
                _errorMessage.value = "Gemini API key is not configured. Please enter your API key in the Setup panel below."
                // Save AI response error message
                val errResponseMsg = ChatMessageEntity(
                    role = "model",
                    content = "Error: API API Key is missing. Click the settings gear icon at the top to configure your Google AI API key."
                )
                repository.insertMessage(errResponseMsg)
                return@launch
            }

            // 3. Build multi-turn context
            // We fetch existing messages & transform them into Gemini REST prompt contents
            val currentHistory = dbMessages.value
            val apiContents = mutableListOf<GeminiContent>()
            
            // Limit context to prevent exceeding token sizes
            val recentHistory = currentHistory.takeLast(12)
            recentHistory.forEach { msg ->
                apiContents.add(
                    GeminiContent(
                        role = if (msg.role == "user") "user" else "model",
                        parts = listOf(GeminiPart(text = msg.content))
                    )
                )
            }

            // Also append current user text just sent
            apiContents.add(
                GeminiContent(
                    role = "user",
                    parts = listOf(GeminiPart(text = userText))
                )
            )

            // Define specialized system persona context for Kimi Code AI
            val systemInstruction = GeminiContent(
                parts = listOf(
                    GeminiPart(
                        text = "You are Kimi Code, a highly sophisticated mobile software engineering copilot and AI developer companion. " +
                                "Provide extremely precise, optimized, and well-designed solutions. " +
                                "Format code strictly using standard triple backticks (```language) followed by the actual code, " +
                                "and make sure to add clear explanation comments. Write code prioritizing modern patterns (e.g., Jetpack Compose, Kotlin Flow, Coroutines for Android)."
                    )
                )
            )

            val request = GeminiRequest(
                contents = apiContents,
                systemInstruction = systemInstruction
            )

            try {
                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(key, request)
                }

                val aiText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (aiText != null) {
                    val aiMsg = ChatMessageEntity(role = "model", content = aiText)
                    repository.insertMessage(aiMsg)
                } else {
                    _errorMessage.value = "Empty response received from server."
                    repository.insertMessage(
                        ChatMessageEntity(role = "model", content = "Error: Empty response. Pleae try asking again.")
                    )
                }
            } catch (e: Exception) {
                _errorMessage.value = "Request failed: ${e.localizedMessage}"
                repository.insertMessage(
                    ChatMessageEntity(role = "model", content = "API Request Error: ${e.localizedMessage}\n\nMake sure your API key is correct and you have an active internet connection.")
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Quick predefined action templates for developer efficiency
    fun triggerCodeAction(actionCodeName: String, extraCode: String) {
        val prompt = when (actionCodeName) {
            "OPTIMIZE" -> "Please review and optimize the performance, readability, and structural flow of the following code. Document your optimizations using clear comments:\n\n```kotlin\n$extraCode\n```"
            "EXPLAIN" -> "Explain the runtime logic, design choices, and flow of this code piece step-by-step. Break it down for a developer:\n\n```kotlin\n$extraCode\n```"
            "DEBUG" -> "Inspect this code block carefully to identify any logical bugs, memory leaks, potential null pointer exceptions, or syntax errors, and supply the corrected code:\n\n```kotlin\n$extraCode\n```"
            "UNIT_TEST" -> "Write a robust set of Unit tests (matching modern Kotlin standards, JUnit, or Robolectric) to achieve high code coverage for the class/logic defined below:\n\n```kotlin\n$extraCode\n```"
            "COMPose" -> "Build a beautiful Material 3 Jetpack Compose UI component card or layout example based on the following input description:\n\n$extraCode"
            else -> "Review and improve this code: $extraCode"
        }
        sendMessage(prompt)
    }

    // Helper to decompose text into text and code sections
    fun parseMessage(text: String): List<MessagePart> {
        val parts = mutableListOf<MessagePart>()
        var remaining = text
        
        while (remaining.isNotEmpty()) {
            val startIndex = remaining.indexOf("```")
            if (startIndex == -1) {
                parts.add(MessagePart.Text(remaining))
                break
            }
            
            // Text before the block
            if (startIndex > 0) {
                val textBefore = remaining.substring(0, startIndex)
                if (textBefore.isNotEmpty()) {
                    parts.add(MessagePart.Text(textBefore))
                }
            }
            
            val endTagSearchIndex = startIndex + 3
            val endIndex = remaining.indexOf("```", endTagSearchIndex)
            if (endIndex == -1) {
                val codeRest = remaining.substring(endTagSearchIndex)
                parts.add(MessagePart.Code(codeRest, "kotlin"))
                break
            }
            
            val codeBlockContent = remaining.substring(endTagSearchIndex, endIndex)
            val firstLineBreakIndex = codeBlockContent.indexOf('\n')
            
            val (language, code) = if (firstLineBreakIndex != -1 && firstLineBreakIndex < 15) {
                val lang = codeBlockContent.substring(0, firstLineBreakIndex).trim()
                val actualCode = codeBlockContent.substring(firstLineBreakIndex + 1)
                lang to actualCode
            } else {
                "kotlin" to codeBlockContent
            }
            
            parts.add(MessagePart.Code(code.trim(), if (language.isEmpty()) "kotlin" else language))
            remaining = remaining.substring(endIndex + 3)
        }
        
        if (parts.isEmpty() && text.isNotEmpty()) {
            parts.add(MessagePart.Text(text))
        }
        
        return parts
    }
}
