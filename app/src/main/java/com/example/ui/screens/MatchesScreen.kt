package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CricketMatch
import com.example.model.MatchStatus
import com.example.model.UiState
import com.example.ui.MatchFilter
import com.example.ui.components.MatchSummaryCard
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ScoreboardBottom
import com.example.ui.theme.ScoreboardTop
import com.example.ui.theme.WillowGoldBright

@Composable
fun MatchesScreen(
    matchesState: UiState<List<CricketMatch>>,
    selectedFilter: MatchFilter,
    onFilterChange: (MatchFilter) -> Unit,
    onNewMatchClick: () -> Unit,
    onResumeMatch: (String) -> Unit,
    onViewScorecard: (String) -> Unit,
    onDeleteMatch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<CricketMatch?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))

            // Compact Broadcast Header Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(ScoreboardTop, ScoreboardBottom)))
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CRICKET BOARD",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = BarlowCondensed,
                            letterSpacing = 1.sp,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = "Live pitch-side scorer & archive",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
                Button(
                    onClick = onNewMatchClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WillowGoldBright,
                        contentColor = Color(0xFF1F1400),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("new_match_header_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Filter Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MatchFilter.entries.forEach { f ->
                    val selected = f == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(f) },
                        label = {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("filter_chip_${f.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            when (matchesState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = matchesState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                is UiState.Success -> {
                    val filtered = remember(matchesState.data, selectedFilter) {
                        when (selectedFilter) {
                            MatchFilter.ALL -> matchesState.data
                            MatchFilter.LIVE -> matchesState.data.filter { it.status == MatchStatus.LIVE }
                            MatchFilter.COMPLETED -> matchesState.data.filter { it.status == MatchStatus.COMPLETED }
                        }
                    }
                    if (filtered.isEmpty()) {
                        EmptyMatchesView(
                            isFiltered = selectedFilter != MatchFilter.ALL && matchesState.data.isNotEmpty(),
                            onNewMatchClick = onNewMatchClick,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(filtered, key = { it.id }) { match ->
                                MatchSummaryCard(
                                    match = match,
                                    onOpen = {
                                        if (match.status == MatchStatus.LIVE) {
                                            onResumeMatch(match.id)
                                        } else {
                                            onViewScorecard(match.id)
                                        }
                                    },
                                    onViewScorecard = { onViewScorecard(match.id) },
                                    onDelete = { pendingDelete = match },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete match?") },
            text = {
                Text("${target.teamA} vs ${target.teamB} and its scorecard will be permanently removed.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMatch(target.id)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_match_button"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun EmptyMatchesView(
    isFiltered: Boolean,
    onNewMatchClick: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_matches)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_empty_matches,
            contentDescription = stringResource(R.string.cd_empty_matches),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(180.dp)
                .clip(RoundedCornerShape(22.dp)),
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (isFiltered) "No matches in this filter" else stringResource(R.string.empty_matches_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isFiltered) "Try switching back to All or start a new match."
            else stringResource(R.string.empty_matches_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onNewMatchClick,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(50.dp).testTag("empty_new_match_button"),
        ) {
            Icon(Icons.Rounded.SportsCricket, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.new_match))
        }
    }
}
