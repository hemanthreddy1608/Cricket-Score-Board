package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CricketMatch
import com.example.model.ExtraType
import com.example.model.WicketType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WicketDialog(
    strikerName: String,
    nonStrikerName: String,
    isFinalWicket: Boolean,
    defaultNextBatter: String,
    onDismiss: () -> Unit,
    onConfirm: (wicketType: WicketType, dismissedBatter: String, nextBatter: String) -> Unit,
) {
    var selectedType by remember { mutableStateOf(WicketType.CAUGHT) }
    var outIsNonStriker by remember { mutableStateOf(false) }
    var nextBatter by remember { mutableStateOf(defaultNextBatter) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Record Wicket", style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Dismissal type", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WicketType.entries.forEach { wt ->
                        FilterChip(
                            selected = selectedType == wt,
                            onClick = {
                                selectedType = wt
                                if (wt != WicketType.RUN_OUT) outIsNonStriker = false
                            },
                            label = { Text(wt.label) },
                        )
                    }
                }

                if (selectedType == WicketType.RUN_OUT && nonStrikerName.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Who is out?", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !outIsNonStriker,
                            onClick = { outIsNonStriker = false },
                            label = { Text(strikerName, maxLines = 1) },
                        )
                        FilterChip(
                            selected = outIsNonStriker,
                            onClick = { outIsNonStriker = true },
                            label = { Text(nonStrikerName, maxLines = 1) },
                        )
                    }
                }

                if (!isFinalWicket) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = nextBatter,
                        onValueChange = { if (it.length <= 40) nextBatter = it },
                        label = { Text("Next batter") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("next_batter_input"),
                    )
                } else {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "This will be the final wicket (All Out).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val outBatter = if (outIsNonStriker) nonStrikerName else strikerName
                    onConfirm(selectedType, outBatter, nextBatter.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_wicket_button"),
            ) {
                Text("Out!")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ExtraRunsDialog(
    extraType: ExtraType,
    onDismiss: () -> Unit,
    onConfirm: (extraRuns: Int, batRuns: Int) -> Unit,
) {
    val isWideOrNoBall = extraType == ExtraType.WIDE || extraType == ExtraType.NO_BALL
    var selectedRuns by remember { mutableIntStateOf(if (isWideOrNoBall) 0 else 1) }
    var batRuns by remember { mutableIntStateOf(0) }

    val title = when (extraType) {
        ExtraType.WIDE -> "Wide Ball (+1 extra)"
        ExtraType.NO_BALL -> "No Ball (+1 extra)"
        ExtraType.BYE -> "Bye Runs"
        ExtraType.LEG_BYE -> "Leg Bye Runs"
        ExtraType.NONE -> "Extra Runs"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isWideOrNoBall) "Additional runs taken" else "Runs scored",
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val options = if (isWideOrNoBall) listOf(0, 1, 2, 3, 4) else listOf(1, 2, 3, 4)
                    options.forEach { r ->
                        FilterChip(
                            selected = selectedRuns == r,
                            onClick = { selectedRuns = r },
                            label = { Text(if (isWideOrNoBall) "+$r" else "$r") },
                        )
                    }
                }
                if (extraType == ExtraType.NO_BALL) {
                    Spacer(Modifier.height(10.dp))
                    Text("Runs off bat (optional)", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 1, 2, 4, 6).forEach { r ->
                            FilterChip(
                                selected = batRuns == r,
                                onClick = { batRuns = r },
                                label = { Text("$r") },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedRuns, batRuns) },
                modifier = Modifier.testTag("confirm_extra_button"),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChangeBowlerDialog(
    currentBowler: String,
    previousBowlers: List<String>,
    title: String = "Select Bowler",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var bowlerName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = bowlerName,
                    onValueChange = { if (it.length <= 40) bowlerName = it },
                    label = { Text("New bowler name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_bowler_input"),
                )
                val choices = previousBowlers.filter { it != currentBowler }.distinct()
                if (choices.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Previous bowlers", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        choices.forEach { name ->
                            FilterChip(
                                selected = bowlerName == name,
                                onClick = { bowlerName = name },
                                label = { Text(name) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(bowlerName.trim()) },
                enabled = bowlerName.isNotBlank(),
                modifier = Modifier.testTag("confirm_bowler_button"),
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Later") }
        },
    )
}

@Composable
fun StartSecondInningsDialog(
    match: CricketMatch,
    onUndo: () -> Unit,
    onConfirm: (striker: String, nonStriker: String, bowler: String) -> Unit,
) {
    val chasingTeam = if (match.firstInnings.teamName == match.teamA) match.teamB else match.teamA
    var striker by remember { mutableStateOf("Opener 1") }
    var nonStriker by remember { mutableStateOf("Opener 2") }
    var bowler by remember { mutableStateOf("Bowler 1") }

    AlertDialog(
        onDismissRequest = {},
        title = {
            Text("Innings Break", style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${match.firstInnings.teamName}: ${match.firstInnings.runs}/${match.firstInnings.wickets} (${match.firstInnings.oversDisplay} ov)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$chasingTeam need ${match.firstInnings.runs + 1} runs in ${match.totalOvers} overs.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = striker,
                    onValueChange = { if (it.length <= 40) striker = it },
                    label = { Text("Opening striker") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = nonStriker,
                    onValueChange = { if (it.length <= 40) nonStriker = it },
                    label = { Text("Non-striker") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bowler,
                    onValueChange = { if (it.length <= 40) bowler = it },
                    label = { Text("Opening bowler") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        striker.trim().ifBlank { "Batter 1" },
                        nonStriker.trim().ifBlank { "Batter 2" },
                        bowler.trim().ifBlank { "Bowler 1" },
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("start_second_innings_button"),
            ) {
                Text("Start 2nd Innings")
            }
        },
        dismissButton = {
            TextButton(onClick = onUndo) {
                Text("Undo Ball")
            }
        },
    )
}

@Composable
fun FinishMatchDialog(
    title: String,
    summary: String,
    showUndo: Boolean,
    onDismiss: () -> Unit,
    onUndo: () -> Unit,
    onFinish: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        text = { Text(summary, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onFinish,
                modifier = Modifier.testTag("finish_and_save_button"),
            ) {
                Text("Finish & Save")
            }
        },
        dismissButton = {
            Row {
                if (showUndo) {
                    TextButton(onClick = onUndo) { Text("Undo Ball") }
                    Spacer(Modifier.width(4.dp))
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
