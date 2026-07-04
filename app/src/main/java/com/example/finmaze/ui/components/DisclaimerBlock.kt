package com.example.finmaze.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.finmaze.ui.theme.FinMazeExtendedTheme

/**
 * SPEC §8 強制免責聲明,知識卡頁與報告頁都要用同一段文字與同樣清楚的視覺層級
 * (Waypoint 反模式 D-12:不可弱化成頁尾灰階小字)。
 */
@Composable
fun DisclaimerBlock(modifier: Modifier = Modifier) {
    val colors = FinMazeExtendedTheme.colors
    Surface(modifier = modifier, color = colors.infoBg, contentColor = colors.infoFg, shape = MaterialTheme.shapes.medium) {
        Text(
            text = "本內容為 AI 生成,僅供金融素養學習與反詐教育使用,不構成投資建議或金融服務推薦。",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
