package com.example.finmaze.domain

/**
 * 依 SPEC §7.5:以「金融人格特质:」「金融知识建议:」兩個標記拆解;
 * 缺任一標記則整段置於 personality,advice 用呼叫端傳入的通用兜底綜合句。
 */
object PersonalityResponseParser {
    private val ADVICE_MARKERS = listOf("金融知识建议:", "金融知识建议：", "金融知識建議:", "金融知識建議：")
    private val PERSONALITY_MARKERS = listOf("金融人格特质:", "金融人格特质：", "金融人格特質:", "金融人格特質：")

    fun parse(rawContent: String, defaultPersonality: String, defaultAdvice: String): Pair<String, String> {
        for (adviceMarker in ADVICE_MARKERS) {
            val index = rawContent.indexOf(adviceMarker)
            if (index >= 0) {
                var personality = rawContent.substring(0, index).trim()
                val advice = rawContent.substring(index + adviceMarker.length).trim()
                for (personalityMarker in PERSONALITY_MARKERS) {
                    if (personality.startsWith(personalityMarker)) {
                        personality = personality.removePrefix(personalityMarker).trim()
                        break
                    }
                }
                if (personality.isNotEmpty() && advice.isNotEmpty()) {
                    return personality to advice
                }
            }
        }
        return rawContent.trim() to defaultAdvice
    }
}
