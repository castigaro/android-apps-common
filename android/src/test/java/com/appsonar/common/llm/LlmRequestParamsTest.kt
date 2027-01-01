package com.appsonar.common.llm

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LlmRequestParamsTest {

    private val reserve = LlmRequestParams.THINKING_RESERVE

    private fun anthropic(model: String, body: JSONObject = JSONObject()): JSONObject =
        body.also { LlmRequestParams.applyAnthropic(it, model, 1000) }

    private fun openAi(model: String): JSONObject =
        JSONObject().also { LlmRequestParams.applyOpenAi(it, model, 1000) }

    @Test
    fun `abschaltbares Denken wird abgeschaltet`() {
        listOf("claude-sonnet-5", "claude-sonnet-5-20260630", "claude-opus-5", "claude-haiku-5-5").forEach {
            val body = anthropic(it)
            assertEquals(it, "disabled", body.getJSONObject("thinking").getString("type"))
            assertEquals(it, 1000, body.getInt("max_tokens"))
            assertFalse(it, body.has("output_config"))
        }
        assertEquals("between_tools", anthropic("claude-sonnet-5-5").getJSONObject("thinking").getString("type"))
    }

    @Test
    fun `festes Denken bekommt geringen Aufwand und Reserve`() {
        listOf("claude-sonnet-5-6", "claude-opus-5-6", "claude-opus-5-5", "claude-fable-5-2", "claude-sonnet-6").forEach {
            val body = anthropic(it)
            assertFalse(it, body.has("thinking"))
            assertEquals(it, "low", body.getJSONObject("output_config").getString("effort"))
            assertEquals(it, 1000 + reserve, body.getInt("max_tokens"))
        }
    }

    @Test
    fun `aeltere und unbekannte Modelle bekommen nur das Limit`() {
        listOf("claude-opus-4-8", "claude-haiku-4-5", "claude-opus-4-5-20251101", "claude-sonnet-4-20250514", "eigenes-modell").forEach {
            val body = anthropic(it)
            assertEquals(it, 1, body.length())
            assertEquals(it, 1000, body.getInt("max_tokens"))
        }
    }

    @Test
    fun `vorhandenes output_config bleibt erhalten`() {
        val body = JSONObject().put("output_config", JSONObject().put("format", JSONObject().put("type", "json_schema")))
        val config = anthropic("claude-sonnet-5-6", body).getJSONObject("output_config")
        assertEquals("json_schema", config.getJSONObject("format").getString("type"))
        assertEquals("low", config.getString("effort"))
    }

    @Test
    fun `OpenAI bekommt max_completion_tokens und passenden Aufwand`() {
        openAi("gpt-6-luna").let {
            assertEquals("none", it.getString("reasoning_effort"))
            assertEquals(1000, it.getInt("max_completion_tokens"))
            assertFalse(it.has("max_tokens"))
        }
        listOf("gpt-6.2-sol", "gpt-6.3-astra", "gpt-5.4-mini", "o3").forEach { model ->
            val body = openAi(model)
            assertEquals(model, "low", body.getString("reasoning_effort"))
            assertEquals(model, 1000 + reserve, body.getInt("max_completion_tokens"))
        }
        openAi("gpt-4o-mini").let {
            assertFalse(it.has("reasoning_effort"))
            assertEquals(1000, it.getInt("max_completion_tokens"))
        }
    }

    @Test
    fun `hoeherer Aufwand laesst jedes neuere Modell denken`() {
        val high = LlmRequestParams.Effort.HIGH
        listOf("claude-sonnet-5-6", "claude-sonnet-5", "claude-sonnet-5-5", "claude-haiku-5-5").forEach {
            val body = JSONObject().also { b -> LlmRequestParams.applyAnthropic(b, it, 1000, high) }
            assertFalse(it, body.has("thinking"))
            assertEquals(it, "high", body.getJSONObject("output_config").getString("effort"))
            assertEquals(it, 1000 + high.reserve, body.getInt("max_tokens"))
        }
        val old = JSONObject().also { LlmRequestParams.applyAnthropic(it, "claude-opus-4-8", 1000, high) }
        assertEquals(1, old.length())
        assertEquals(1000, old.getInt("max_tokens"))
    }

    @Test
    fun `hoeherer Aufwand gilt auch fuer OpenAI`() {
        val medium = LlmRequestParams.Effort.MEDIUM
        listOf("gpt-6-luna", "gpt-6.2-sol", "o3").forEach { model ->
            val body = JSONObject().also { LlmRequestParams.applyOpenAi(it, model, 1000, medium) }
            assertEquals(model, "medium", body.getString("reasoning_effort"))
            assertEquals(model, 1000 + medium.reserve, body.getInt("max_completion_tokens"))
        }
        val old = JSONObject().also { LlmRequestParams.applyOpenAi(it, "gpt-4o-mini", 1000, medium) }
        assertFalse(old.has("reasoning_effort"))
    }
}
