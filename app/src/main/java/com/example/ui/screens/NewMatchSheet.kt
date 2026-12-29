package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.TossDecision

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewMatchSheet(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreateMatch: (
        teamA: String,
        teamB: String,
        totalOvers: Int,
        playersPerTeam: Int,
        tossWinner: String,
        tossDecision: TossDecision,
        openingStriker: String,
        openingNonStriker: String,
        openingBowler: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var teamA by remember { mutableStateOf("Royal Strikers") }
    var teamB by remember { mutableStateOf("City Titans") }
    var totalOvers by remember { mutableIntStateOf(20) }
    var playersPerTeam by remember { mutableIntStateOf(11) }
    var tossWinnerIsB by remember { mutableStateOf(false) }
    var tossDecision by remember { mutableStateOf(TossDecision.BAT) }
    var striker by remember { mutableStateOf("Opener 1") }
    var nonStriker by remember { mutableStateOf("Opener 2") }
    var bowler by remember { mutableStateOf("Bowler 1") }

    val cleanTeamA = teamA.trim().ifBlank { "Team A" }
    val cleanTeamB = teamB.trim().ifBlank { "Team B" }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Setup New Match",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Configure teams, overs, toss, and opening players.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = teamA,
                onValueChange = { if (it.length <= 40) teamA = it },
                label = { Text("Team A") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("team_a_input"),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = teamB,
                onValueChange = { if (it.length <= 40) teamB = it },
                label = { Text("Team B") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("team_b_input"),
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Overs per innings",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(5, 10, 20, 50).forEach { preset ->
                    FilterChip(
                        selected = totalOvers == preset,
                        onClick = { totalOvers = preset },
                        label = { Text("$preset ov") },
                        modifier = Modifier.testTag("overs_preset_$preset"),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Custom overs", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (totalOvers > 1) totalOvers-- }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease overs")
                    }
                    Text(
                        text = "$totalOvers",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    IconButton(onClick = { if (totalOvers < 50) totalOvers++ }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase overs")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Players per side", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (playersPerTeam > 2) playersPerTeam-- }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease players")
                    }
                    Text(
                        text = "$playersPerTeam",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    IconButton(onClick = { if (playersPerTeam < 11) playersPerTeam++ }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase players")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Toss winner",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !tossWinnerIsB,
                    onClick = { tossWinnerIsB = false },
                    label = { Text(cleanTeamA, maxLines = 1) },
                )
                FilterChip(
                    selected = tossWinnerIsB,
                    onClick = { tossWinnerIsB = true },
                    label = { Text(cleanTeamB, maxLines = 1) },
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Elected to",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TossDecision.entries.forEach { dec ->
                    FilterChip(
                        selected = tossDecision == dec,
                        onClick = { tossDecision = dec },
                        label = { Text(dec.label) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Opening players",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = striker,
                    onValueChange = { if (it.length <= 40) striker = it },
                    label = { Text("Striker *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("opening_striker_input"),
                )
                OutlinedTextField(
                    value = nonStriker,
                    onValueChange = { if (it.length <= 40) nonStriker = it },
                    label = { Text("Non-Striker") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("opening_non_striker_input"),
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = bowler,
                onValueChange = { if (it.length <= 40) bowler = it },
                label = { Text("Opening Bowler") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("opening_bowler_input"),
            )

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    val winner = if (tossWinnerIsB) cleanTeamB else cleanTeamA
                    onCreateMatch(
                        cleanTeamA,
                        cleanTeamB,
                        totalOvers,
                        playersPerTeam,
                        winner,
                        tossDecision,
                        striker.trim().ifBlank { "Batter 1" },
                        nonStriker.trim().ifBlank { "Batter 2" },
                        bowler.trim().ifBlank { "Bowler 1" },
                    )
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_match_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.Rounded.SportsCricket, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Start Match", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
