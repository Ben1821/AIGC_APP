package com.example.finmaze.domain

import com.example.finmaze.domain.model.UserProfile

object RiskExplanationPromptBuilder {

    const val SYSTEM_PROMPT = "你是一位金融反诈教育助理,只负责针对使用者在诈骗/金融风险情境中的判断做「风险解说」。" +
        "语气亲切、明确、精简。绝不提供任何投资建议、理财推荐或金融产品推荐。" +
        "请用两三句话说明风险与正确做法,并在最后独立给出一句「学习建议」。"

    private val scenarioLabels = mapOf(
        "scenario_night_market_job_scam" to "逢甲夜市打工邀约",
        "scenario_dating_investment_scam" to "校园交友软件投资邀约",
        "scenario_installment_cash_card_trap" to "手机门市分期消费邀约",
    )

    fun buildUserPrompt(scenarioId: String, optionText: String, profile: UserProfile): String {
        val scenarioLabel = scenarioLabels.getValue(scenarioId)
        return "使用者是「${profile.ageGroup.label}」、金融知识为「${profile.financeLevel.label}」。" +
            "在「$scenarioLabel」情境中,他选择了:「$optionText」。" +
            "请用两三句话解释此选择的风险与正确做法,并在最后用「学习建议:」开头给出一句学习建议。"
    }
}
