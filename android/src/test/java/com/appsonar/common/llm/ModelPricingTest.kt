package com.appsonar.common.llm

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelPricingTest {

    @Test
    fun `claude-sonnet-5 rechnet mit 2 und 10 Dollar pro Million Token`() {
        // 1 Mio Input (2 $) + 1 Mio Output (10 $) = 12 $ = 12.000.000 Mikro-Dollar.
        assertEquals(
            12_000_000L,
            ModelPricing.estimateCostMicros("anthropic", "claude-sonnet-5", 1_000_000, 1_000_000),
        )
    }

    @Test
    fun `claude-haiku rundet exakt auf Mikro-Dollar`() {
        // 1000 × 1$/MTok + 500 × 5$/MTok = 0,0035 $ = 3500 Mikro-Dollar.
        assertEquals(
            3500L,
            ModelPricing.estimateCostMicros("anthropic", "claude-haiku-4-5", 1000, 500),
        )
    }

    @Test
    fun `unbekanntes Anthropic-Modell nutzt Default-Preise`() {
        val unknown = ModelPricing.estimateCostMicros("anthropic", "claude-zukunft-9", 1000, 500)
        val default = ModelPricing.estimateCostMicros("anthropic", "claude-sonnet-5", 1000, 500)
        assertEquals(default, unknown)
    }

    @Test
    fun `unbekanntes OpenAI-Modell nutzt Default-Preise`() {
        // 1000 × 0,15$/MTok + 500 × 0,60$/MTok = 0,00045 $ = 450 Mikro-Dollar.
        assertEquals(450L, ModelPricing.estimateCostMicros("openai", "gpt-zukunft", 1000, 500))
    }

    @Test
    fun `jedes vorgeschlagene aktuelle Modell hat einen eigenen Preis`() {
        // Gegenprobe über den Fallback: unbekannte Modelle kosten wie der Default.
        assertEquals(24_000_000L, ModelPricing.estimateCostMicros("anthropic", "claude-opus-5-6", 1_000_000, 1_000_000))
        assertEquals(12_000_000L, ModelPricing.estimateCostMicros("anthropic", "claude-sonnet-5-6", 1_000_000, 1_000_000))
        assertEquals(600_000L, ModelPricing.estimateCostMicros("anthropic", "claude-haiku-5-5", 1_000_000, 1_000_000))
        assertEquals(600_000L, ModelPricing.estimateCostMicros("openai", "gpt-6-luna", 1_000_000, 1_000_000))
        assertEquals(12_000_000L, ModelPricing.estimateCostMicros("openai", "gpt-6.2-sol", 1_000_000, 1_000_000))
    }

    @Test
    fun `null Token kosten nichts`() {
        assertEquals(0L, ModelPricing.estimateCostMicros("anthropic", "claude-sonnet-5", 0, 0))
    }
}
