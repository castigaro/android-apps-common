package com.appsonar.common.llm

import org.json.JSONObject

/**
 * Modellabhängige Aufruf-Parameter für Anthropic (Messages API) und OpenAI
 * (Chat Completions).
 *
 * Hintergrund: Neuere Modelle denken vor der Antwort. Diese Denk-Tokens zählen
 * auf `max_tokens`, kosten Geld und verlängern die Wartezeit – die App sieht
 * solange nichts. Für kurze, strukturierte Antworten lohnt das nicht:
 *  - abschaltbar → Denken aus,
 *  - nicht abschaltbar → geringster Aufwand plus Token-Reserve, damit das
 *    Denken die eigentliche Antwort nicht abschneidet.
 *
 * Quelle: https://platform.claude.com/docs/en/build-with-claude/thinking/reference/configuration
 */
object LlmRequestParams {

    /** Zusätzliche Tokens für Modelle, deren Denken sich nicht abschalten lässt. */
    const val THINKING_RESERVE = 8192

    /**
     * Denkaufwand je Aufruf. [LOW] schaltet abschaltbares Denken ab; höhere
     * Stufen lassen das Modell denken und geben ihm dafür mehr Token-Reserve.
     */
    enum class Effort(val wire: String, val reserve: Int) {
        LOW("low", THINKING_RESERVE),
        MEDIUM("medium", 16_384),
        HIGH("high", 32_768),
    }

    private enum class Thinking { OFF, DISABLABLE, BETWEEN_TOOLS, ALWAYS }

    /** claude-<family>-<major>[-<minor>][-<datum>] */
    private val CLAUDE = Regex("""claude-([a-z]+)-(\d+)(?:-(\d{1,2}))?(?:-\d{8})?""")

    /** OpenAI-Modelle, die `reasoning_effort: none` annehmen. */
    private val OPENAI_NO_REASONING = Regex("""gpt-6-(luna|sol)|gpt-6\.1-terra""")

    /** Übrige OpenAI-Modelle mit Reasoning (GPT-5 und neuer, o-Serie). */
    private val OPENAI_REASONING = Regex("""(gpt-([5-9]|\d{2,})|o\d)([.-].*)?""")

    private fun thinking(model: String): Thinking {
        val match = CLAUDE.matchEntire(model) ?: return Thinking.OFF
        val (family, majorText, minorText) = match.destructured
        val major = majorText.toInt()
        val minor = minorText.toIntOrNull() ?: 0
        return when {
            // Bis 4.x ist das Denken ohne ausdrücklichen Wunsch aus.
            major < 5 -> Thinking.OFF
            major == 5 && minor == 0 && family in setOf("sonnet", "opus") -> Thinking.DISABLABLE
            major == 5 && minor == 5 && family == "haiku" -> Thinking.DISABLABLE
            major == 5 && minor == 5 && family == "sonnet" -> Thinking.BETWEEN_TOOLS
            else -> Thinking.ALWAYS
        }
    }

    /**
     * Setzt `max_tokens` und die Denk-Einstellung. [maxTokens] meint die
     * sichtbare Antwort. Ein vorhandenes `output_config` bleibt erhalten.
     * Ab [Effort.MEDIUM] denkt jedes Modell ab 5.0 adaptiv mit dieser Stufe.
     */
    fun applyAnthropic(body: JSONObject, model: String, maxTokens: Int, effort: Effort = Effort.LOW) {
        val mode = thinking(model)
        if (effort != Effort.LOW && mode != Thinking.OFF) {
            val config = body.optJSONObject("output_config") ?: JSONObject()
            body.put("output_config", config.put("effort", effort.wire))
            body.put("max_tokens", maxTokens + effort.reserve)
            return
        }
        var limit = maxTokens
        when (mode) {
            Thinking.OFF -> Unit
            Thinking.DISABLABLE -> body.put("thinking", JSONObject().put("type", "disabled"))
            Thinking.BETWEEN_TOOLS -> body.put("thinking", JSONObject().put("type", "between_tools"))
            Thinking.ALWAYS -> {
                val config = body.optJSONObject("output_config") ?: JSONObject()
                body.put("output_config", config.put("effort", "low"))
                limit += THINKING_RESERVE
            }
        }
        body.put("max_tokens", limit)
    }

    /**
     * Setzt das Token-Limit und den Reasoning-Aufwand. `max_completion_tokens`
     * statt `max_tokens`: Neuere Modelle lehnen das alte Feld ab, die
     * bisherigen nehmen beide. Ab [Effort.MEDIUM] denken auch die Modelle, die
     * sonst `none` bekommen.
     */
    fun applyOpenAi(body: JSONObject, model: String, maxTokens: Int, effort: Effort = Effort.LOW) {
        var limit = maxTokens
        val reasons = OPENAI_NO_REASONING.matches(model) || OPENAI_REASONING.matches(model)
        when {
            effort != Effort.LOW && reasons -> {
                body.put("reasoning_effort", effort.wire)
                limit += effort.reserve
            }
            OPENAI_NO_REASONING.matches(model) -> body.put("reasoning_effort", "none")
            OPENAI_REASONING.matches(model) -> {
                body.put("reasoning_effort", "low")
                limit += THINKING_RESERVE
            }
        }
        body.put("max_completion_tokens", limit)
    }
}
