package com.example.finmaze.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.finmaze.domain.model.AgeGroup
import com.example.finmaze.domain.model.FinanceLevel
import com.example.finmaze.domain.model.UserProfile

@Composable
fun HomeScreen(onStart: (UserProfile) -> Unit, modifier: Modifier = Modifier) {
    var ageGroup by remember { mutableStateOf<AgeGroup?>(null) }
    var financeLevel by remember { mutableStateOf<FinanceLevel?>(null) }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Text("財智迷宮 FinMaze", style = MaterialTheme.typography.displayLarge)
            Text("在踏入校園前,先讓我們認識你", style = MaterialTheme.typography.bodyLarge)

            OptionGroup(
                title = "你的年齡段",
                options = AgeGroup.entries,
                selected = ageGroup,
                labelOf = { it.label },
                onSelect = { ageGroup = it },
            )

            OptionGroup(
                title = "你的金融知識水平",
                options = FinanceLevel.entries,
                selected = financeLevel,
                labelOf = { it.label },
                onSelect = { financeLevel = it },
            )

            Button(
                onClick = {
                    val age = ageGroup
                    val level = financeLevel
                    if (age != null && level != null) {
                        onStart(UserProfile(age, level))
                    }
                },
                enabled = ageGroup != null && financeLevel != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("開始挑戰")
            }
        }
    }
}

@Composable
private fun <T> OptionGroup(
    title: String,
    options: List<T>,
    selected: T?,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            options.forEach { option ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                            role = Role.RadioButton,
                        )
                ) {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = { onSelect(option) })
                        Text(labelOf(option), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
