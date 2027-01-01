package com.appsonar.common.llm

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelSetTest {

    private val aktuell = ModelSet.AKTUELL

    @Test
    fun `leeres Modell ergibt den Default des Satzes`() {
        assertEquals("claude-sonnet-5-6", aktuell.resolve("anthropic", "  "))
        assertEquals("gpt-6-luna", aktuell.resolve("openai", ""))
        assertEquals(ProviderSettings.DEFAULT_MODEL_ANTHROPIC, ModelSet.BISHER.resolve("anthropic", ""))
        assertEquals(ProviderSettings.DEFAULT_MODEL_OPENAI, ModelSet.BISHER.resolve("openai", ""))
    }

    @Test
    fun `GPT-4o und GPT-4_1 wechseln samt datierter Namen auf den Nachfolger`() {
        listOf("gpt-4o", "gpt-4o-mini", "gpt-4o-2024-11-20", "gpt-4o-mini-2024-07-18", "gpt-4.1", "gpt-4.1-mini")
            .forEach { assertEquals(it, "gpt-6-luna", aktuell.resolve("openai", it)) }
    }

    @Test
    fun `andere und frei eingetippte Modelle bleiben unveraendert`() {
        listOf("claude-sonnet-5", "claude-zukunft-9").forEach { assertEquals(it, aktuell.resolve("anthropic", it)) }
        listOf("gpt-4o-audio-preview", "gpt-6.3-astra").forEach { assertEquals(it, aktuell.resolve("openai", it)) }
    }
}
