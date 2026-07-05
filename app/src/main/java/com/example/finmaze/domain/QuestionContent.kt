package com.example.finmaze.domain

import com.example.finmaze.domain.model.PartOption

data class FallbackLesson(
    val explanation: String,
    val advice: String,
)

data class QuestionEntry(
    val questionId: String,
    val scenarioLabel: String,
    val options: List<PartOption>,
    val fallback: Map<String, FallbackLesson>,
)

/**
 * 3 個固定情境的完整內容(取代 SPEC §6,內容來自 level.md 的打工/投資/手機分期三階段故事)。
 * 劇情本身已內嵌於 part*_qua.png,這裡只保留選項文字與 AI 失敗時的兜底文案。
 */
object QuestionContent {

    private val part1 = QuestionEntry(
        questionId = "part1",
        scenarioLabel = "校园兼职招聘,对方要求先付保证金才能上工",
        options = listOf(
            PartOption("A", "先支付保证金,反正之后会退。"),
            PartOption("B", "向对方询问是否能从第一个月薪水直接扣除保证金。"),
            PartOption("C", "暂停应征,搜索公司信息与评价,再决定是否加入。"),
        ),
        fallback = mapOf(
            "A" to FallbackLesson(
                explanation = "正规雇主不会要求员工预先支付保证金才能上工,这是「预收费诈骗」的典型话术,钱一旦转出多半无法追回。",
                advice = "任何要求「先付款才能开始工作」的兼职邀约,都要先查证公司是否真实存在。",
            ),
            "B" to FallbackLesson(
                explanation = "主动询问能否从薪水扣除保证金,说明你有警觉,但对方若仍坚持「必须先付」,就已经是危险信号,光靠询问无法排除诈骗风险。",
                advice = "遇到不合理的预付要求,应直接查证公司背景,而不只是讨价还价。",
            ),
            "C" to FallbackLesson(
                explanation = "暂停应征、主动查证公司信息与评价,是面对可疑兼职邀约最正确的做法,能有效避开预收费诈骗。",
                advice = "求职时保持「不预付、先查证」的习惯,是保护自己最基本的方式。",
            ),
        ),
    )

    private val part2 = QuestionEntry(
        questionId = "part2",
        scenarioLabel = "室友邀请加入LINE投资群,「老师」要求先转账才能获得VIP名额",
        options = listOf(
            PartOption("A", "先投入5,000元,试试看效果。"),
            PartOption("B", "询问老师更多信息,再决定是否投入。"),
            PartOption("C", "先查询这间公司是否合法,以及是否有投资警示信息。"),
        ),
        fallback = mapOf(
            "A" to FallbackLesson(
                explanation = "「今天有VIP名额」「今晚12点截止」是典型的限时催促话术,搭配群组里营造出的高获利假象,很可能是投资诈骗或资金盘。",
                advice = "任何「稳赚不赔」又要求限时决定的投资邀约,都应高度怀疑。",
            ),
            "B" to FallbackLesson(
                explanation = "多问细节比直接转账好,但对方若持续用话术营造紧迫感、无法出示合法金融牌照,仅凭询问仍难以判断真伪。",
                advice = "遇到高获利邀约,应主动查询官方金融监理机关的警示名单,而不是只听对方说明。",
            ),
            "C" to FallbackLesson(
                explanation = "查证该平台是否合法、是否列在投资警示名单,是辨识投资诈骗最正确的做法,能避免被话术牵着走。",
                advice = "保持「天下没有稳赚不赔的投资」的警觉心。",
            ),
        ),
    )

    private val part3 = QuestionEntry(
        questionId = "part3",
        scenarioLabel = "手机门市学生分期方案,店员催促当天办理",
        options = listOf(
            PartOption("A", "趁优惠还在,今天直接申办分期。"),
            PartOption("B", "请店员详细说明总付款金额、分期期数与利息,再决定是否购买。"),
            PartOption("C", "回家重新规划自己的预算,考虑是否真的需要最新款,或等待其他方案。"),
        ),
        fallback = mapOf(
            "A" to FallbackLesson(
                explanation = "「今天是最后一天」「现在办最划算」是常见的限时促销话术,容易让人忽略分期背后的总利息与长期负担,仓促决定容易超出预算。",
                advice = "任何分期方案都应先看清总费用,再决定是否申办。",
            ),
            "B" to FallbackLesson(
                explanation = "询问总金额与利息是理性消费的第一步,但如果没有实际比较预算与其他方案,仍可能因为「问完就想买」而超支。",
                advice = "拿到完整费率说明后,先跟自己的预算比对,而不是当场决定。",
            ),
            "C" to FallbackLesson(
                explanation = "回家重新规划预算、评估是否真的需要,是避免冲动消费与过度负债最稳妥的做法。",
                advice = "消费前问自己「这是需要还是想要」,能有效避免非必要的分期负担。",
            ),
        ),
    )

    val byQuestionId: Map<String, QuestionEntry> = listOf(part1, part2, part3).associateBy { it.questionId }
}
