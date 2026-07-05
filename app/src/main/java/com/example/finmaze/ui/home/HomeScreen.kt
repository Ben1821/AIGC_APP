package com.example.finmaze.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.UserProfile

private val OCCUPATION_OPTIONS = listOf("學生", "上班族", "自由業", "退休", "其他")

@Composable
fun HomeScreen(onStart: (UserProfile) -> Unit, modifier: Modifier = Modifier) {
    var age by remember { mutableStateOf(20f) }
    var occupation by remember { mutableStateOf<String?>(null) }
    var education by remember { mutableStateOf<EducationLevel?>(null) }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Text("財智迷宮 FinMaze", style = MaterialTheme.typography.displayLarge)
            Text("在踏入校園前,先讓我們認識你", style = MaterialTheme.typography.bodyLarge)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("你的年齡:${age.toInt()}", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = age,
                    onValueChange = { age = it },
                    valueRange = 12f..80f,
                    steps = 67,
                )
            }

            OptionGroup(
                title = "你的職業",
                options = OCCUPATION_OPTIONS,
                selected = occupation,
                labelOf = { it },
                onSelect = { occupation = it },
            )

            OptionGroup(
                title = "你的最高學歷",
                options = EducationLevel.entries,
                selected = education,
                labelOf = { it.label },
                onSelect = { education = it },
            )

            Button(
                onClick = {
                    val selectedOccupation = occupation
                    val selectedEducation = education
                    if (selectedOccupation != null && selectedEducation != null) {
                        onStart(
                            UserProfile(
                                age = age.toInt(),
                                occupation = selectedOccupation,
                                education = selectedEducation,
                            )
                        )
                    }
                },
                enabled = occupation != null && education != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("開始")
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                            role = Role.RadioButton,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = option == selected, onClick = { onSelect(option) })
                    Text(labelOf(option), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
