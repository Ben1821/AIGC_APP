package com.example.finmaze.ui.levels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.finmaze.domain.LevelRepository
import com.example.finmaze.domain.model.LevelMeta
import com.example.finmaze.ui.theme.FinMazeExtendedTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelListScreen(onLevelSelected: (levelId: String) -> Unit) {
    val levels = LevelRepository.defaultLevels()

    Scaffold(
        topBar = { TopAppBar(title = { Text("選擇關卡") }) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(levels, key = { it.levelId }) { level ->
                LevelCard(level = level, onClick = { if (level.unlocked) onLevelSelected(level.levelId) })
            }
        }
    }
}

@Composable
private fun LevelCard(level: LevelMeta, onClick: () -> Unit) {
    val colors = FinMazeExtendedTheme.colors
    val containerColor = if (level.unlocked) colors.partTargetBg else colors.partLockedBg
    val contentColor = if (level.unlocked) colors.partTargetFg else colors.partLockedFg

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(level.title, style = MaterialTheme.typography.titleLarge)
            Text("★".repeat(level.difficulty), style = MaterialTheme.typography.bodyLarge)
            Text("${level.questionCount} 題", style = MaterialTheme.typography.bodyMedium)
            if (!level.unlocked) {
                Text("🔒 敬請期待", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
