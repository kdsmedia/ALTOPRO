package com.kdsmedia.cineprompt.domain

object TextSanitizer {
    private data class Rule(val regex: Regex, val replacement: String)

    private val rules = listOf(
        Rule(Regex("\\b(bunuh diri|mengakhiri hidup)\\b", RegexOption.IGNORE_CASE), "merasa putus asa namun mencari harapan"),
        Rule(Regex("\\b(membunuh|dibunuh|pembunuhan|bunuh)\\b", RegexOption.IGNORE_CASE), "menghentikan konflik"),
        Rule(Regex("\\b(berdarah|darah|luka parah|berlumuran darah)\\b", RegexOption.IGNORE_CASE), "kelelahan dan tergores ringan"),
        Rule(Regex("\\b(pisau|pedang|senjata|pistol|senapan|bom|ledakan|menembak|ditembak)\\b", RegexOption.IGNORE_CASE), "benda pusaka atau alat petualangan"),
        Rule(Regex("\\b(memukul|menghajar|berkelahi|pertarungan brutal|menyiksa|penyiksaan)\\b", RegexOption.IGNORE_CASE), "bersitegang dan beradu argumen"),
        Rule(Regex("\\b(menculik|penculikan|disandera)\\b", RegexOption.IGNORE_CASE), "terpisah dan tersesat"),
        Rule(Regex("\\b(narkoba|obat terlarang|mabuk|alkohol)\\b", RegexOption.IGNORE_CASE), "minuman herbal biasa"),
        Rule(Regex("\\b(telanjang|bugil|seksi|vulgar|erotis)\\b", RegexOption.IGNORE_CASE), "berpakaian rapi dan sopan"),
        Rule(Regex("\\b(goblok|tolol|anjing|babi|bangsat|brengsek)\\b", RegexOption.IGNORE_CASE), "kesal")
    )

    fun sanitize(text: String): String {
        var result = text
        rules.forEach { rule -> result = rule.regex.replace(result, rule.replacement) }
        return result
    }
}
