package com.example.finmaze.domain

import com.example.finmaze.domain.model.UserProfile

object ConceptLessonPromptBuilder {

    const val SYSTEM_PROMPT = "你是一位金融反诈与消费素养教育助理,只负责针对使用者在诈骗/金融风险情境中的判断做「观念教学」。" +
        "语气亲切、明确、精简。绝不提供任何投资建议、理财推荐或金融产品推荐。" +
        "请用两三句话说明风险与正确做法,并在最后独立给出一句「学习建议」。"

    fun buildUserPrompt(scenarioLabel: String, optionText: String, profile: UserProfile): String {
        return "使用者年龄「${profile.age}」、职业「${profile.occupation}」、最高学历「${profile.education.label}」。" +
            "在「$scenarioLabel」情境中,他选择了:「$optionText」。" +
            "请用两三句话解释此选择的风险与正确做法,并在最后用「学习建议:」开头给出一句学习建议。"
    }
}
