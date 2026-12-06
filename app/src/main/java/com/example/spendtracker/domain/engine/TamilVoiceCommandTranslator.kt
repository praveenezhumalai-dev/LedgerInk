package com.example.spendtracker.domain.engine

object TamilVoiceCommandTranslator {
    private val phraseTranslations = listOf(
        "திரும்பப் பெற்றேன்" to "received refund",
        "திரும்ப கிடைத்தது" to "received refund",
        "செலவு பண்ணினேன்" to "spent",
        "செலவு செய்தேன்" to "spent",
        "செலவு" to "spent",
        "செலவழித்தேன்" to "spent",
        "பணம் கொடுத்தேன்" to "paid",
        "கிரெடிட் ஆனது" to "credited",
        "வந்துவிட்டது" to "received",
        "செலுத்தினேன்" to "paid",
        "கொடுத்தேன்" to "paid",
        "கட்டினேன்" to "paid",
        "வாங்கினேன்" to "bought",
        "பெற்றேன்" to "received",
        "கிடைத்தது" to "received",
        "வந்தது" to "received",
        "வரவு" to "credited",
        "ரீஃபண்ட்" to "refund",
        "சம்பளம்" to "salary",
        "போனஸ்" to "bonus",
        "காபிக்கு" to "coffee",
        "காப்பிக்கு" to "coffee",
        "டீக்கு" to "tea",
        "தேநீருக்கு" to "tea",
        "சாப்பாட்டுக்கு" to "food",
        "உணவுக்கு" to "food",
        "மளிகைக்கு" to "groceries",
        "காய்கறிக்கு" to "vegetable",
        "பாலுக்கு" to "milk",
        "பேருந்துக்கு" to "bus",
        "பஸ்ஸுக்கு" to "bus",
        "ஆட்டோவுக்கு" to "transport",
        "பெட்ரோலுக்கு" to "fuel",
        "மின்சார கட்டணம்" to "electricity bill",
        "தண்ணீர் கட்டணம்" to "water bill",
        "மருந்துக்கு" to "medicine",
        "ஷாப்பிங்கிற்கு" to "shopping",
        "காபி" to "coffee",
        "காப்பி" to "coffee",
        "தேநீர்" to "tea",
        "சாப்பாடு" to "food",
        "உணவு" to "food",
        "மளிகை" to "groceries",
        "காய்கறி" to "vegetable",
        "பால்" to "milk",
        "பேருந்து" to "bus",
        "பெட்ரோல்" to "fuel",
        "மருந்து" to "medicine",
        "ஷாப்பிங்" to "shopping",
        "ரூபாய்" to "rupees",
        "நான்" to "",
        "எனக்கு" to ""
    )

    private val numberWords = mapOf(
        "ஒன்று" to "1",
        "ஒரு" to "1",
        "இரண்டு" to "2",
        "மூன்று" to "3",
        "நான்கு" to "4",
        "ஐந்து" to "5",
        "ஆறு" to "6",
        "ஏழு" to "7",
        "எட்டு" to "8",
        "ஒன்பது" to "9",
        "பத்து" to "10",
        "இருபது" to "20",
        "முப்பது" to "30",
        "நாற்பது" to "40",
        "ஐம்பது" to "50",
        "அறுபது" to "60",
        "எழுபது" to "70",
        "எண்பது" to "80",
        "தொண்ணூறு" to "90",
        "நூறு" to "100",
        "இருநூறு" to "200",
        "முன்னூறு" to "300",
        "நானூறு" to "400",
        "ஐநூறு" to "500",
        "ஆறுநூறு" to "600",
        "எழுநூறு" to "700",
        "எண்ணூறு" to "800",
        "தொள்ளாயிரம்" to "900",
        "ஆயிரம்" to "1000"
    )

    fun translateToEnglish(text: String): String {
        var translated = text.map { character ->
            if (character in TAMIL_DIGITS) {
                ('0'.code + (character.code - TAMIL_DIGITS.first().code)).toChar()
            } else {
                character
            }
        }.joinToString("")

        numberWords.forEach { (tamil, english) ->
            translated = replaceWholePhrase(translated, tamil, english)
        }
        phraseTranslations.forEach { (tamil, english) ->
            translated = replaceWholePhrase(translated, tamil, english)
        }

        return translated
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun containsTamil(text: String): Boolean =
        text.any { it in TAMIL_LETTERS }

    private fun replaceWholePhrase(text: String, phrase: String, replacement: String): String {
        val pattern = Regex(
            "(?<![\\p{L}\\p{M}\\p{N}])${Regex.escape(phrase)}(?![\\p{L}\\p{M}\\p{N}])"
        )
        return pattern.replace(text, replacement)
    }

    private const val TAMIL_DIGITS = "\u0BE6\u0BE7\u0BE8\u0BE9\u0BEA\u0BEB\u0BEC\u0BED\u0BEE\u0BEF"
    private val TAMIL_LETTERS = '\u0B80'..'\u0BFF'
}
