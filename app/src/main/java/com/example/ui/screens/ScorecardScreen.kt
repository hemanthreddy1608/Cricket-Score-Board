package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.CricketScoringEngine
import com.example.model.CricketMatch
import com.example.model.InningsState
import com.example.model.MatchStatus
import com.example.ui.components.BallBadge
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScorecardScreen(
    match: CricketMatch?,
    onBack: () -> Unit,
    onResumeScoring: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedInnings by remember(match?.id) {
        mutableIntStateOf(if (match?.currentInnings == 2 && match.secondInnings != null) 2 else 1)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (match != null) "${match.teamA} vs ${match.teamB}" else "Scorecard",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("scorecard_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                actions = {
                    if (match != null) {
                        IconButton(
                            onClick = {
                                val text = CricketScoringEngine.formatShareableScorecard(match)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${match.teamA} vs ${match.teamB} Scorecard")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Scorecard"))
                            },
                            modifier = Modifier.testTag("share_scorecard_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.cd_share),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (match == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text("Match not found", style = MaterialTheme.typography.titleMedium)
            }
            return@Scaffold
        }

        val inn = if (selectedInnings == 2 && match.secondInnings != null) match.secondInnings else match.firstInnings

        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                // Result / Status Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (match.status == MatchStatus.COMPLETED) {
                                match.resultText.ifBlank { "Match Completed" }
                            } else {
                                "Match Live • ${match.totalOvers} Overs"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Toss: ${match.tossWinner} elected to ${match.tossDecision.label.lowercase()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                        if (match.status == MatchStatus.LIVE) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { onResumeScoring(match.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("resume_from_scorecard_button"),
                            ) {
                                Icon(Icons.Rounded.SportsCricket, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Resume Scoring")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Innings Switcher
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedInnings == 1,
                        onClick = { selectedInnings = 1 },
                        label = { Text("1st: ${match.firstInnings.teamName}") },
                        modifier = Modifier.testTag("innings_tab_1"),
                    )
                    match.secondInnings?.let { sec ->
                        FilterChip(
                            selected = selectedInnings == 2,
                            onClick = { selectedInnings = 2 },
                            label = { Text("2nd: ${sec.teamName}") },
                            modifier = Modifier.testTag("innings_tab_2"),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Totals Card
                InningsHeaderCard(inn = inn)

                Spacer(Modifier.height(12.dp))

                // Batting Table
                SectionCard(title = "BATTING") {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Text("BATTER", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.9f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("R", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.5f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("B", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.5f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("4s", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.45f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("6s", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.45f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("SR", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.75f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    inn.batsmen.forEachIndexed { idx, b ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1.9f).padding(end = 6.dp)) {
                                Text(
                                    text = if (!b.dismissed) "${b.name} *" else b.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = b.outText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text("${b.runs}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.5f))
                            Text("${b.balls}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.5f))
                            Text("${b.fours}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.45f))
                            Text("${b.sixes}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.45f))
                            Text("${b.strikeRate.toInt()}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.75f))
                        }
                        if (idx < inn.batsmen.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Extras", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(
                            text = "${inn.totalExtras} (wd ${inn.wides}, nb ${inn.noBalls}, b ${inn.byes}, lb ${inn.legByes})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Bowling Table
                SectionCard(title = "BOWLING") {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Text("BOWLER", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.9f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("O", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.55f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("M", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.45f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("R", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.5f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("W", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.45f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("ECON", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.7f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    inn.bowlers.forEachIndexed { idx, bw ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = bw.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.9f).padding(end = 6.dp),
                            )
                            Text(bw.oversDisplay, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.55f))
                            Text("${bw.maidens}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.45f))
                            Text("${bw.runsConceded}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.5f))
                            Text("${bw.wickets}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.45f))
                            Text(CricketScoringEngine.formatDecimal(bw.economy), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.7f))
                        }
                        if (idx < inn.bowlers.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }

                // Fall of Wickets
                if (inn.fallOfWickets.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    SectionCard(title = "FALL OF WICKETS") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            inn.fallOfWickets.forEach { fow ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = "${fow.wicketNum}-${fow.score} (${fow.batter}, ${fow.overDisplay})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                // Over-by-Over Log
                if (inn.balls.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    SectionCard(title = "OVER BY OVER") {
                        val grouped = remember(inn.balls) {
                            inn.balls.groupBy { it.overNum }.toSortedMap(compareByDescending { it })
                        }
                        grouped.forEach { (overIdx, overBalls) ->
                            val overRuns = overBalls.sumOf { it.totalRuns }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.width(56.dp)) {
                                    Text(
                                        text = "OV ${overIdx + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                    Text(
                                        text = "$overRuns runs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    overBalls.forEach { b -> BallBadge(ball = b) }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun InningsHeaderCard(inn: InningsState) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = inn.teamName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "RR ${CricketScoringEngine.formatDecimal(inn.runRate)} • Extras ${inn.totalExtras}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${inn.runs}/${inn.wickets}",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "${inn.oversDisplay} overs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
