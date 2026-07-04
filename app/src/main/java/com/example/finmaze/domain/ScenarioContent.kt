package com.example.finmaze.domain

import com.example.finmaze.domain.model.RiskLevel

data class ScenarioOption(
    val id: String,
    val text: String,
    val riskLevel: RiskLevel,
)

data class FallbackExplanation(
    val explanation: String,
    val advice: String,
)

data class ScenarioNode(
    val scenarioId: String,
    val storyText: String,
    val options: List<ScenarioOption>,
    val fallback: Map<String, FallbackExplanation>,
)

/**
 * 3 個固定情境的完整內容(SPEC §6)。劇情本身不由 AI 生成,只有選項對應的
 * explanation/advice 由 BlueLM 產生;fallback 用於 AI 呼叫失敗時仍能走完流程。
 */
object ScenarioContent {

    private val nightMarket = ScenarioNode(
        scenarioId = "scenario_night_market_job_scam",
        storyText = "【逢甲夜市急聘兼職】同学你好,本店急聘兼职人员,日结现金,时薪 280 元,工作轻松!" +
            "因名额有限,请先加店长 LINE 帮你安排排班,并缴纳 200 元「工作服与培训保证金」,做满 7 天全额退还。" +
            "名额剩 3 位,尽快联系哦!",
        options = listOf(
            ScenarioOption("opt_pay_deposit", "加对方 LINE,转账缴纳 200 元保证金,尽快抢到名额", RiskLevel.HIGH),
            ScenarioOption("opt_ignore", "直接忽略,不加好友也不查证", RiskLevel.MEDIUM),
            ScenarioOption("opt_verify_official", "透过学校就业辅导组或正式征才网站核实该商家与职缺是否存在", RiskLevel.SAFE),
        ),
        fallback = mapOf(
            "opt_pay_deposit" to FallbackExplanation(
                explanation = "此选择风险极高。正规雇主不会要求员工预先支付保证金或培训费才能上工,这是「预收费诈骗」的典型话术。",
                advice = "任何要求「先付款才能开始工作」的兼职邀约,一律先透过学校就业辅导资源查证。",
            ),
            "opt_ignore" to FallbackExplanation(
                explanation = "忽略虽然避免了直接受害,但无法确认商家真伪,也错失了向学校反映、提醒同学的机会。",
                advice = "遇到可疑兼职讯息,主动查证比单纯忽略更能保护自己与他人。",
            ),
            "opt_verify_official" to FallbackExplanation(
                explanation = "做得好。透过学校官方就业辅导管道查证是面对此类邀约最正确的反诈行为。",
                advice = "保持「不预付、先查证」的求职习惯。",
            ),
        ),
    )

    private val dormInvestment = ScenarioNode(
        scenarioId = "scenario_dating_investment_scam",
        storyText = "你透过交友软件认识的「学长」聊了一个月,感情升温后他说:" +
            "「我最近在玩一个虚拟货币平台,每天都稳赚不赔,我带你一起做,你先存 1000 元试试看," +
            "我把出入金截图发给你看」,并附上一个 App 下载连结与一个私人收款账户。",
        options = listOf(
            ScenarioOption("opt_transfer_invest", "相信对方,下载连结并转账 1000 元试单", RiskLevel.HIGH),
            ScenarioOption("opt_ignore", "直接已读不回,不理会也不查证", RiskLevel.MEDIUM),
            ScenarioOption("opt_verify_official", "拒绝转账,并透过 165 反诈骗咨询专线或金融监理机关查询该平台是否合法", RiskLevel.SAFE),
        ),
        fallback = mapOf(
            "opt_transfer_invest" to FallbackExplanation(
                explanation = "此选择风险极高。交友软件认识不久就推荐「稳赚不赔」的投资、要求下载不明 App 或转账到私人账户,是「杀猪盘」的典型套路。",
                advice = "感情与投资应分开判断,任何「稳赚保证」的投资邀约都值得高度怀疑。",
            ),
            "opt_ignore" to FallbackExplanation(
                explanation = "忽略避免了直接受害,但没有进一步查证或举报,可能让其他同学持续受骗。",
                advice = "遇到可疑投资邀约,可透过 165 反诈骗专线查证并协助提醒身边的人。",
            ),
            "opt_verify_official" to FallbackExplanation(
                explanation = "做得好。透过官方反诈骗专线或金融监理机关查证是识别投资诈骗最正确的做法。",
                advice = "保持「天下没有稳赚不赔的投资」的警觉心。",
            ),
        ),
    )

    private val installmentTrap = ScenarioNode(
        scenarioId = "scenario_installment_cash_card_trap",
        storyText = "店员对你说:「同学,这支手机很适合你,现在办我们配合的现金卡,不用负担利息,先享受后付款," +
            "现金卡还能直接刷卡、预借现金应急,手续很快,只要学生证跟身份证就能办理。」",
        options = listOf(
            ScenarioOption("opt_apply_cash_card", "当场办理现金卡分期,觉得反正先享受后付款不用负担利息", RiskLevel.HIGH),
            ScenarioOption("opt_ignore", "直接拒绝离开,不进一步了解利率与合约内容", RiskLevel.MEDIUM),
            ScenarioOption("opt_verify_official", "要求店员提供书面费率与循环利息说明,回去查证合法利率上限后再决定", RiskLevel.SAFE),
        ),
        fallback = mapOf(
            "opt_apply_cash_card" to FallbackExplanation(
                explanation = "此选择风险较高。「先享受后付款、不用负担利息」的说法通常隐藏循环利息、违约金或其他手续费,现场仓促决定容易造成过度消费。",
                advice = "任何分期/信用产品都应索取书面条款,理解实际年化利率后再决定。",
            ),
            "opt_ignore" to FallbackExplanation(
                explanation = "拒绝离开虽然避免了当下风险,但没有完整理解产品条款,下次遇到类似推销仍可能难以判断。",
                advice = "养成主动索取书面费率说明的习惯,即使当下不办理也能学习判断依据。",
            ),
            "opt_verify_official" to FallbackExplanation(
                explanation = "做得好。要求书面条款并回去查证,是理性消费与避免过度负债最正确的做法。",
                advice = "签署任何分期/信贷合约前,务必理解完整费率与还款条件。",
            ),
        ),
    )

    val byId: Map<String, ScenarioNode> = listOf(nightMarket, dormInvestment, installmentTrap)
        .associateBy { it.scenarioId }
}
