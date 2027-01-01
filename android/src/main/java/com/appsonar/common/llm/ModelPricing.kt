package com.appsonar.common.llm

/**
 * Feste Preistabelle zur Kostenschätzung (USD pro Million Token, Stand des
 * jeweiligen App-Releases). Die Werte sind bewusst hartkodiert — der Zähler
 * in den Einstellungen ist ein unverbindlicher Schätzwert; verbindlich ist
 * allein die Abrechnung des jeweiligen Anbieters.
 */
object ModelPricing {

    /**
     * Bisherige Vorschlagslisten, erster Eintrag = Default. Die aktuellen
     * Modelle stehen in [ModelSet.AKTUELL].
     */
    val SUGGESTED_ANTHROPIC = listOf("claude-sonnet-5", "claude-opus-4-8", "claude-haiku-4-5")
    val SUGGESTED_OPENAI = listOf("gpt-4o-mini", "gpt-4o")

    /**
     * USD pro Million Token (input, output), Stand 01.01.2027:
     * https://platform.claude.com/docs/en/about-claude/pricing
     * https://developers.openai.com/api/docs/models
     */
    private data class Price(val inputUsd: Double, val outputUsd: Double)

    private val PRICES = mapOf(
        "claude-fable-5-2" to Price(8.00, 40.00),
        "claude-opus-5-6" to Price(4.00, 20.00),
        "claude-opus-5-5" to Price(4.00, 20.00),
        "claude-opus-5" to Price(5.00, 25.00),
        "claude-opus-4-8" to Price(5.00, 25.00),
        "claude-sonnet-5-6" to Price(2.00, 10.00),
        "claude-sonnet-5-5" to Price(2.00, 10.00),
        "claude-sonnet-5" to Price(2.00, 10.00),
        "claude-sonnet-4-6" to Price(3.00, 15.00),
        // Gilt bis 100.000 Input-Tokens je Aufruf — mehr schickt keine App.
        "claude-haiku-5-5" to Price(0.10, 0.50),
        "claude-haiku-4-5" to Price(1.00, 5.00),
        "gpt-6.3-astra" to Price(8.00, 40.00),
        "gpt-6.2-sol" to Price(2.00, 10.00),
        "gpt-6.1-terra" to Price(1.00, 5.00),
        "gpt-6-luna" to Price(0.10, 0.50),
        "gpt-4o" to Price(2.50, 10.00),
        "gpt-4o-mini" to Price(0.15, 0.60),
    )

    /**
     * Schätzt die Kosten eines Aufrufs in Mikro-Dollar. Unbekannte Modelle
     * werden mit den Preisen des Provider-Standardmodells geschätzt — die
     * Anzeige trägt ohnehin ein "~".
     */
    fun estimateCostMicros(provider: String, model: String, inputTokens: Long, outputTokens: Long): Long {
        val price = PRICES[model]
            ?: PRICES[ProviderSettings.defaultModel(provider)]
            ?: return 0L
        val usd = (inputTokens * price.inputUsd + outputTokens * price.outputUsd) / 1_000_000.0
        return (usd * 1_000_000.0).toLong()
    }
}
