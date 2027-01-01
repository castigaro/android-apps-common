package com.appsonar.common.llm

/**
 * Die Modelle, die eine App anbietet: Vorschlagslisten (erster Eintrag =
 * Default) und der Ersatz für abgeschaltete Modelle.
 *
 * Neuere Modelle brauchen andere Aufruf-Parameter (siehe [LlmRequestParams]).
 * Deshalb wählt jede App ihren Satz selbst: [CURRENT] nur, wenn ihre Aufrufe
 * über [LlmRequestParams] laufen. Ohne Angabe gilt [LEGACY] – so ändert ein
 * Neubau gegen diese Bibliothek das Verhalten einer App nicht.
 */
class ModelSet private constructor(
    val anthropic: List<String>,
    val openAi: List<String>,
    private val replacements: List<Pair<Regex, String>> = emptyList(),
) {

    fun suggestions(provider: String): List<String> =
        if (provider == ProviderSettings.PROVIDER_OPENAI) openAi else anthropic

    fun defaultModel(provider: String): String = suggestions(provider).first()

    /**
     * Das tatsächlich zu nutzende Modell: leer → Default, abgeschaltet →
     * Nachfolger, sonst unverändert (das Modellfeld ist frei beschreibbar).
     */
    fun resolve(provider: String, stored: String): String {
        val model = stored.trim()
        if (model.isEmpty()) return defaultModel(provider)
        return replacements.firstOrNull { (pattern, _) -> pattern.matches(model) }?.second ?: model
    }

    companion object {
        /** Für Apps, deren Aufrufe noch nicht über [LlmRequestParams] laufen. */
        val LEGACY = ModelSet(
            anthropic = ModelPricing.SUGGESTED_ANTHROPIC,
            openAi = ModelPricing.SUGGESTED_OPENAI,
        )

        /** Aktuelle Generation, Stand 01.01.2027. */
        val CURRENT = ModelSet(
            anthropic = listOf("claude-sonnet-5-6", "claude-opus-5-6", "claude-haiku-5-5"),
            openAi = listOf("gpt-6-luna", "gpt-6.2-sol"),
            replacements = listOf(
                // OpenAI schaltet GPT-4o und GPT-4.1 samt mini am 14.01.2027 ab;
                // gpt-6-luna ist der offizielle Nachfolger.
                // https://developers.openai.com/api/docs/deprecations
                Regex("""gpt-4(o|\.1)(-mini)?(-\d{4}-\d{2}-\d{2})?""") to "gpt-6-luna",
            ),
        )
    }
}
