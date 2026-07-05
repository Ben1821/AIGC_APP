package com.example.finmaze.domain

import com.example.finmaze.domain.model.UserProfile

data class AnswerSummary(
    val scenarioLabel: String,
    val optionText: String,
)

object PersonalityPromptBuilder {

    const val SYSTEM_PROMPT = "你是一位金融素养教育助理。请参考下方的金融人格类型对照表,根据使用者在三个情境中的选择," +
        "判断他最符合哪一种类型,并归纳他的「金融人格特质」与「金融知识建议」。语气亲切、精简、正向。" +
        "绝不提供任何投资建议、理财推荐或金融产品推荐,只做素养层面的观察与学习方向建议。" +
        "请严格用以下格式输出,不要有多余文字:\n" +
        "金融人格特质:<说明属于哪一型并用两三句描述>\n" +
        "金融知识建议:<两三句>\n\n" +
        "金融人格类型对照表:\n" +
        "| 人格类型 | 行为特征 | 代表选择倾向 |\n" +
        "|---|---|---|\n" +
        "| 守护者(Guardian) | 习惯查证信息、风险意识高 | 多选C |\n" +
        "| 分析家(Analyst) | 会收集信息、询问细节后再决定 | 多选B |\n" +
        "| 规划者(Planner) | 重视预算与长期规划,消费理性 | 三次选择皆偏向审慎决策 |\n" +
        "| 机会探索者(Opportunity Seeker) | 喜欢把握新机会,但偶尔忽略风险 | A、B混合 |\n" +
        "| 冲动决策者(Impulsive) | 容易因高薪、高报酬或限时优惠快速行动 | 多选A |\n" +
        "| 从众依赖者(Social Follower) | 容易相信朋友、群组或热门信息 | 容易受他人影响而选择行动 |"

    fun buildUserPrompt(profile: UserProfile, answers: List<AnswerSummary>): String {
        val answerLines = answers.mapIndexed { index, answer ->
            "${index + 1}.「${answer.scenarioLabel}」→ 选择:「${answer.optionText}」"
        }.joinToString("\n")

        return "使用者年龄「${profile.age}」、职业「${profile.occupation}」、最高学历「${profile.education.label}」。" +
            "他在三个情境中的选择如下:\n$answerLines\n" +
            "请依据对照表判断他最符合哪一型,归纳他的金融人格特质与金融知识建议。"
    }
}
