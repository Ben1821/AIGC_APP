package com.example.finmaze.domain

/**
 * SPEC §7.6/D3:人格分析失敗時的通用兜底綜合文案(不特別分型)。
 */
object PersonalityFallback {
    const val PERSONALITY = "本次分析暂时无法生成,但从你三次决策的整体表现来看,你已经开始培养查证与判断的习惯,这是识别金融风险最重要的第一步。"
    const val ADVICE = "建议持续养成「先查证、再行动」的习惯,面对任何高报酬或限时优惠的邀约,都先冷静思考再决定。"
}
