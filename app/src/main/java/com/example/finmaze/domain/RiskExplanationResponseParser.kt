package com.example.finmaze.domain

/**
 * 依 SPEC §7.4:以「學習建議:」(實際 prompt 要求 AI 用簡體「学习建议:」開頭)為界,
 * 前段是 explanation,後段是 advice;找不到標記則整段是 explanation,advice 用呼叫端傳入的
 * 該節點/該選項固定預設句(ScenarioContent.fallback[optionId].advice)。
 */
object RiskExplanationResponseParser {
    private val MARKERS = listOf("学习建议:", "学习建议：", "學習建議:", "學習建議：")

    fun parse(rawContent: String, defaultAdvice: String): Pair<String, String> {
        for (marker in MARKERS) {
            val index = rawContent.indexOf(marker)
            if (index >= 0) {
                val explanation = rawContent.substring(0, index).trim()
                val advice = rawContent.substring(index + marker.length).trim()
                if (explanation.isNotEmpty() && advice.isNotEmpty()) {
                    return explanation to advice
                }
            }
        }
        return rawContent.trim() to defaultAdvice
    }
}
