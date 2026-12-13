package com.example

import com.example.engine.AutoTypeEngine
import com.example.model.TyperSettings
import com.example.model.WordMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoTypeEngineTest {

    @Test
    fun autoWordsCountTriggersAtExactThreshold() {
        val engine = AutoTypeEngine()
        val settings = TyperSettings(
            autoWordsEnabled = true,
            autoSendEnabled = true,
            autoWordsCount = 2L,
            wordMode = WordMode.WITH_SPACE.name
        )

        engine.onWordSelected("I", settings)
        assertNull(engine.bufferState.value.lastAutoSent)

        engine.onWordSelected("Love", settings)
        assertEquals("I Love", engine.bufferState.value.lastAutoSent)
    }

    @Test
    fun autoAlphaCountTriggersAtExactThreshold() {
        val engine = AutoTypeEngine()
        val settings = TyperSettings(
            autoAlphaEnabled = true,
            autoSendEnabled = true,
            autoAlphaCount = 3L
        )

        engine.onAlphabetTap('A', settings)
        engine.onAlphabetTap('B', settings)
        assertNull(engine.bufferState.value.lastAutoSent)

        engine.onAlphabetTap('C', settings)
        assertEquals("ABC", engine.bufferState.value.lastAutoSent)
    }

    @Test
    fun autoNumbersCountTriggersAtZeroDelay() {
        val engine = AutoTypeEngine()
        val settings = TyperSettings(
            autoNumbersEnabled = true,
            autoSendEnabled = true,
            autoNumbersCount = 5L
        )

        listOf('1', '2', '3', '4').forEach { engine.onNumberTap(it, settings) }
        assertNull(engine.bufferState.value.lastAutoSent)

        engine.onNumberTap('5', settings)
        assertEquals("12345", engine.bufferState.value.lastAutoSent)
    }

    @Test
    fun autoNamesCountCombinesMultipleNames() {
        val engine = AutoTypeEngine()
        val settings = TyperSettings(
            autoNamesEnabled = true,
            autoWordsEnabled = false,
            autoSendEnabled = true,
            autoNamesCount = 2L
        )

        // Word should not auto-send when Auto Words is OFF
        engine.onWordSelected("Hello", settings)
        assertNull(engine.bufferState.value.lastAutoSent)

        engine.onNameSelected("Imran", settings)
        assertNull(engine.bufferState.value.lastAutoSent)

        engine.onNameSelected("Khan", settings)
        assertEquals("Imran Khan", engine.bufferState.value.lastAutoSent)
    }
}
