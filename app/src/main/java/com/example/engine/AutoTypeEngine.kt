package com.example.engine

import com.example.model.TyperSettings
import com.example.model.WordMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class TypedMessageLog(
    val id: Long,
    val text: String,
    val source: String,
    val timestampMillis: Long
)

data class EngineBufferState(
    val currentInput: String = "",
    val pendingWords: List<String> = emptyList(),
    val pendingNames: List<String> = emptyList(),
    val pendingAlpha: String = "",
    val pendingNumbers: String = "",
    val lastAutoSent: String? = null,
    val recentSentMessages: List<TypedMessageLog> = emptyList()
) {
    val liveComposedText: String
        get() = buildList {
            if (pendingNames.isNotEmpty()) add(pendingNames.joinToString(" "))
            if (pendingWords.isNotEmpty()) add(pendingWords.joinToString(" "))
            if (pendingAlpha.isNotEmpty()) add(pendingAlpha)
            if (pendingNumbers.isNotEmpty()) add(pendingNumbers)
            if (currentInput.isNotEmpty()) add(currentInput)
        }.joinToString(" ")
}

class AutoTypeEngine {

    private val _bufferState = MutableStateFlow(EngineBufferState())
    val bufferState: StateFlow<EngineBufferState> = _bufferState.asStateFlow()

    private val _autoSendEvents = MutableSharedFlow<TypedMessageLog>(extraBufferCapacity = 32)
    val autoSendEvents: SharedFlow<TypedMessageLog> = _autoSendEvents.asSharedFlow()

    private var nextMessageId = 1L

    fun onAlphabetTap(letter: Char, settings: TyperSettings) {
        val upper = letter.uppercaseChar()
        val prev = _bufferState.value
        val newInput = prev.currentInput + upper
        val newAlpha = prev.pendingAlpha + upper

        if (settings.autoAlphaEnabled && settings.autoSendEnabled) {
            val threshold = settings.autoAlphaCount.coerceIn(1L, 50L).toInt()
            if (newAlpha.length >= threshold) {
                emitAutoSend(newAlpha, source = "Alpha ($threshold)", clearInput = true)
                return
            }
        }
        _bufferState.value = prev.copy(currentInput = newInput, pendingAlpha = newAlpha)
    }

    fun onNumberTap(digit: Char, settings: TyperSettings) {
        if (!digit.isDigit()) return
        val prev = _bufferState.value
        val newNumbers = prev.pendingNumbers + digit

        if (settings.autoNumbersEnabled && settings.autoSendEnabled) {
            val threshold = settings.autoNumbersCount.coerceIn(1L, 50L).toInt()
            if (newNumbers.length >= threshold) {
                emitAutoSend(newNumbers, source = "Numbers ($threshold)", clearNumbers = true)
                return
            }
        }
        _bufferState.value = prev.copy(pendingNumbers = newNumbers)
    }

    fun onWordSelected(word: String, settings: TyperSettings) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        val prev = _bufferState.value
        val updatedWords = prev.pendingWords + clean

        if (settings.autoWordsEnabled && settings.autoSendEnabled) {
            val threshold = settings.autoWordsCount.coerceIn(1L, 50L).toInt()
            if (updatedWords.size >= threshold) {
                val formatted = formatWords(updatedWords, settings.wordModeEnum)
                emitAutoSend(formatted, source = "Words ($threshold)", clearWords = true)
                return
            }
        }
        _bufferState.value = prev.copy(
            currentInput = "",
            pendingAlpha = "",
            pendingWords = updatedWords
        )
    }

    fun onNameSelected(name: String, settings: TyperSettings) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val prev = _bufferState.value
        val updatedNames = prev.pendingNames + clean

        if (settings.autoNamesEnabled && settings.autoSendEnabled) {
            val threshold = settings.autoNamesCount.coerceIn(1L, 50L).toInt()
            if (updatedNames.size >= threshold) {
                val combined = updatedNames.joinToString(" ")
                emitAutoSend(combined, source = "Names ($threshold)", clearNames = true)
                return
            }
        }
        _bufferState.value = prev.copy(
            currentInput = "",
            pendingAlpha = "",
            pendingNames = updatedNames
        )
    }

    fun onInputTextChanged(text: String, settings: TyperSettings) {
        val prev = _bufferState.value
        if (text.endsWith(" ") && text.trim().isNotEmpty() && settings.autoWordsEnabled) {
            onWordSelected(text.trim(), settings)
            return
        }
        val alphaOnly = text.filter { it.isLetter() }
        if (settings.autoAlphaEnabled && settings.autoSendEnabled && alphaOnly.isNotEmpty()) {
            val threshold = settings.autoAlphaCount.coerceIn(1L, 50L).toInt()
            if (alphaOnly.length >= threshold) {
                emitAutoSend(alphaOnly, source = "Alpha ($threshold)", clearInput = true)
                return
            }
        }
        _bufferState.value = prev.copy(currentInput = text, pendingAlpha = alphaOnly)
    }

    fun onVoiceRecognized(spokenText: String, settings: TyperSettings) {
        val clean = spokenText.trim()
        if (clean.isEmpty()) return
        if (settings.autoSendEnabled) {
            val formatted = when (settings.wordModeEnum) {
                WordMode.WITHOUT_SPACE -> clean.replace(" ", "")
                WordMode.WITH_SPACE, WordMode.SENTENCE -> clean
            }
            emitAutoSend(formatted, source = settings.voiceModeEnum.label, clearAll = true)
        } else {
            _bufferState.value = _bufferState.value.copy(currentInput = clean)
        }
    }

    fun onBackspace() {
        val prev = _bufferState.value
        when {
            prev.currentInput.isNotEmpty() -> {
                val nextInput = prev.currentInput.dropLast(1)
                _bufferState.value = prev.copy(
                    currentInput = nextInput,
                    pendingAlpha = nextInput.filter { it.isLetter() }
                )
            }
            prev.pendingNumbers.isNotEmpty() -> {
                _bufferState.value = prev.copy(pendingNumbers = prev.pendingNumbers.dropLast(1))
            }
            prev.pendingWords.isNotEmpty() -> {
                _bufferState.value = prev.copy(pendingWords = prev.pendingWords.dropLast(1))
            }
            prev.pendingNames.isNotEmpty() -> {
                _bufferState.value = prev.copy(pendingNames = prev.pendingNames.dropLast(1))
            }
        }
    }

    fun onManualSend(settings: TyperSettings) {
        val prev = _bufferState.value
        val formattedWords = if (prev.pendingWords.isNotEmpty()) {
            formatWords(prev.pendingWords, settings.wordModeEnum)
        } else ""
        val parts = buildList {
            if (prev.pendingNames.isNotEmpty()) add(prev.pendingNames.joinToString(" "))
            if (formattedWords.isNotEmpty()) add(formattedWords)
            if (prev.pendingNumbers.isNotEmpty()) add(prev.pendingNumbers)
            if (prev.currentInput.isNotBlank()) add(prev.currentInput.trim())
        }
        val payload = if (settings.wordModeEnum == WordMode.WITHOUT_SPACE) {
            parts.joinToString("")
        } else {
            parts.joinToString(" ")
        }.trim()

        if (payload.isNotEmpty()) {
            emitAutoSend(payload, source = "Send", clearAll = true)
        }
    }

    fun clearSession() {
        _bufferState.value = EngineBufferState()
    }

    private fun formatWords(words: List<String>, mode: WordMode): String {
        return when (mode) {
            WordMode.WITH_SPACE -> words.joinToString(" ")
            WordMode.WITHOUT_SPACE -> words.joinToString("")
            WordMode.SENTENCE -> {
                val joined = words.joinToString(" ")
                if (joined.isNotEmpty()) joined.replaceFirstChar { it.uppercaseChar() } else joined
            }
        }
    }

    private fun emitAutoSend(
        text: String,
        source: String,
        clearInput: Boolean = false,
        clearNumbers: Boolean = false,
        clearWords: Boolean = false,
        clearNames: Boolean = false,
        clearAll: Boolean = false
    ) {
        val prev = _bufferState.value
        val entry = TypedMessageLog(
            id = nextMessageId++,
            text = text,
            source = source,
            timestampMillis = System.currentTimeMillis()
        )
        val updatedHistory = (listOf(entry) + prev.recentSentMessages).take(30)
        _bufferState.value = when {
            clearAll -> EngineBufferState(lastAutoSent = text, recentSentMessages = updatedHistory)
            clearNumbers -> prev.copy(pendingNumbers = "", lastAutoSent = text, recentSentMessages = updatedHistory)
            clearWords -> prev.copy(currentInput = "", pendingAlpha = "", pendingWords = emptyList(), lastAutoSent = text, recentSentMessages = updatedHistory)
            clearNames -> prev.copy(currentInput = "", pendingAlpha = "", pendingNames = emptyList(), lastAutoSent = text, recentSentMessages = updatedHistory)
            clearInput -> prev.copy(currentInput = "", pendingAlpha = "", lastAutoSent = text, recentSentMessages = updatedHistory)
            else -> prev.copy(lastAutoSent = text, recentSentMessages = updatedHistory)
        }
        _autoSendEvents.tryEmit(entry)
    }
}
