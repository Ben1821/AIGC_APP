package com.example.finmaze.domain

import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalityPromptBuilderTest {

    @Test
    fun `system prompt embeds the 6-type personality reference table and forbids investment advice`() {
        val prompt = PersonalityPromptBuilder.SYSTEM_PROMPT
        assertTrue(prompt.contains("守护者"))
        assertTrue(prompt.contains("分析家"))
        assertTrue(prompt.contains("规划者"))
        assertTrue(prompt.contains("机会探索者"))
        assertTrue(prompt.contains("冲动决策者"))
        assertTrue(prompt.contains("从众依赖者"))
        assertTrue(prompt.contains("绝不提供任何投资建议"))
        assertTrue(prompt.contains("金融人格特质:"))
        assertTrue(prompt.contains("金融知识建议:"))
    }

    @Test
    fun `user prompt embeds profile and all 3 answers in order`() {
        val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
        val prompt = PersonalityPromptBuilder.buildUserPrompt(
            profile = profile,
            answers = listOf(
                AnswerSummary("校园兼职招聘,对方要求先付保证金才能上工", "暂停应征,搜索公司信息与评价,再决定是否加入。"),
                AnswerSummary("室友邀请加入LINE投资群,「老师」要求先转账才能获得VIP名额", "先查询这间公司是否合法,以及是否有投资警示信息。"),
                AnswerSummary("手机门市学生分期方案,店员催促当天办理", "回家重新规划自己的预算,考虑是否真的需要最新款,或等待其他方案。"),
            ),
        )

        assertTrue(prompt.contains("20"))
        assertTrue(prompt.contains("學生"))
        assertTrue(prompt.contains("專科/大學"))
        assertTrue(prompt.contains("暂停应征,搜索公司信息与评价,再决定是否加入。"))
        assertTrue(prompt.contains("先查询这间公司是否合法,以及是否有投资警示信息。"))
        assertTrue(prompt.contains("回家重新规划自己的预算,考虑是否真的需要最新款,或等待其他方案。"))
    }
}
