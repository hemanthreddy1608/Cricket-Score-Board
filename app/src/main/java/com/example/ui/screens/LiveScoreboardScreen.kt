package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.CricketScoringEngine
import com.example.model.BallEvent
import com.example.model.BatterStat
import com.example.model.BowlerStat
import com.example.model.CricketMatch
import com.example.model.ExtraType
import com.example.model.MatchStatus
import com.example.model.WicketType
import com.example.ui.LivePrompt
import com.example.ui.components.BroadcastHeroCard
import com.example.ui.components.OverStrip
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ExtraSky
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LeatherCrimson
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.WillowGoldBright

@Composable
fun LiveScoreboardScreen(
    match: CricketMatch?,
    livePrompt: LivePrompt,
    onRecordBall: (Int, ExtraType, Int, WicketType?, String?, String?) -> Unit,
    onUndo: () -> Unit,
    onSwapStrike: () -> Unit,
    onChangeBowler: (String) -> Unit,
    onStartSecondInnings: (String, String, String) -> Unit,
    onFinishMatch: () -> Unit,
    onDismissPrompt: () -> Unit,
    onOpenScorecard: (String) -> Unit,
    onNewMatchClick: () -> Unit,
    onQuickStart: (overs: Int) -> Unit = { onNewMatchClick() },
    modifier: Modifier = Modifier,
) {
    if (match == null) {
        EmptyLiveState(
            onNewMatchClick = onNewMatchClick,
            onQuickStart = onQuickStart,
            modifier = modifier,
        )
        return
    }

    val haptic = LocalHapticFeedback.current
    val active = match.activeInnings
    val isLive = match.status == MatchStatus.LIVE

    var showWicketDialog by remember { mutableStateOf(false) }
    var extraDialogType by remember { mutableStateOf<ExtraType?>(null) }
    var showBowlerDialog by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showInningsBreakManual by remember { mutableStateOf(false) }

    val strikerStat = active.batsmen.find { it.name == active.striker && !it.dismissed }
        ?: active.batsmen.findLast { it.name == active.striker }
    val nonStrikerStat = active.batsmen.find { it.name == active.nonStriker && !it.dismissed }
        ?: active.batsmen.findLast { it.name == active.nonStriker }
    val bowlerStat = active.bowlers.find { it.name == active.bowler }

    val displayedOverIndex = if (active.legalBalls > 0 && active.legalBalls % 6 == 0) {
        val last = active.balls.lastOrNull()
        if (last != null && !last.legal && last.overNum == active.currentOverIndex) {
            active.currentOverIndex + 1
        } else {
            active.currentOverIndex
        }
    } else {
        active.currentOverIndex + 1
    }

    val infoContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            BroadcastHeroCard(match = match)

            Spacer(Modifier.height(10.dp))

            // Animated Last-Ball Highlight Banner (boundaries & wickets)
            val lastBall = active.balls.lastOrNull()
            AnimatedVisibility(
                visible = lastBall != null && (lastBall.wicket || (lastBall.runsOffBat >= 4 && lastBall.extraType == ExtraType.NONE.wire)),
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut() + scaleOut(targetScale = 0.94f),
            ) {
                lastBall?.let { ball ->
                    LastBallCallout(ball = ball, modifier = Modifier.padding(bottom = 8.dp))
                }
            }

            OverStrip(
                balls = active.currentOverBalls,
                overLabel = "OV $displayedOverIndex",
                legalBallsInOver = active.legalBallsInCurrentOver,
            )

            Spacer(Modifier.height(10.dp))

            CreaseAndBowlerCard(
                strikerName = active.striker.ifBlank { "—" },
                nonStrikerName = active.nonStriker.ifBlank { "—" },
                strikerStat = strikerStat,
                nonStrikerStat = nonStrikerStat,
                bowlerName = active.bowler.ifBlank { "—" },
                bowlerStat = bowlerStat,
                interactive = isLive,
                onSwapStrike = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwapStrike()
                },
                onChangeBowler = { showBowlerDialog = true },
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { onOpenScorecard(match.id) },
                    modifier = Modifier.testTag("open_full_scorecard_button"),
                ) {
                    Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Full Scorecard")
                }

                if (isLive) {
                    TextButton(
                        onClick = {
                            if (match.isFirstInningsOver) {
                                showInningsBreakManual = true
                            } else {
                                showFinishDialog = true
                            }
                        },
                        modifier = Modifier.testTag("end_match_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (match.currentInnings == 1) "End Innings" else "Finish Match",
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
    }

    val keypadContent: @Composable () -> Unit = {
        ScoringKeypad(
            canUndo = active.balls.isNotEmpty(),
            onRun = { runs ->
                haptic.performHapticFeedback(
                    if (runs >= 4) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                )
                onRecordBall(runs, ExtraType.NONE, 0, null, null, null)
            },
            onWicket = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showWicketDialog = true
            },
            onUndo = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUndo()
            },
            onExtra = { type -> extraDialogType = type },
            onSwapStrike = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSwapStrike()
            },
            onChangeBowler = { showBowlerDialog = true },
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                ) {
                    infoContent()
                    Spacer(Modifier.height(16.dp))
                }
                if (isLive) {
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .widthIn(max = 420.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        keypadContent()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 10.dp, bottom = 6.dp),
                ) {
                    infoContent()
                }
                if (isLive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(top = 4.dp, bottom = 10.dp),
                    ) {
                        keypadContent()
                    }
                }
            }
        }
    }

    // Dialogs
    if (showWicketDialog) {
        val isFinal = active.wickets + 1 >= match.maxWickets
        WicketDialog(
            strikerName = active.striker,
            nonStrikerName = active.nonStriker,
            isFinalWicket = isFinal,
            defaultNextBatter = "Batter ${active.batsmen.size + 1}",
            onDismiss = { showWicketDialog = false },
            onConfirm = { type, outBatter, nextBatter ->
                showWicketDialog = false
                onRecordBall(0, ExtraType.NONE, 0, type, outBatter, nextBatter)
            },
        )
    }

    extraDialogType?.let { type ->
        ExtraRunsDialog(
            extraType = type,
            onDismiss = { extraDialogType = null },
            onConfirm = { extraRuns, batRuns ->
                extraDialogType = null
                onRecordBall(batRuns, type, extraRuns, null, null, null)
            },
        )
    }

    if (showBowlerDialog || livePrompt == LivePrompt.OverComplete) {
        ChangeBowlerDialog(
            currentBowler = active.bowler,
            previousBowlers = active.bowlers.map { it.name },
            title = if (livePrompt == LivePrompt.OverComplete) "Over Complete — Next Bowler" else "Select Bowler",
            onDismiss = {
                showBowlerDialog = false
                onDismissPrompt()
            },
            onConfirm = { name ->
                showBowlerDialog = false
                onChangeBowler(name)
            },
        )
    }

    if (showInningsBreakManual || livePrompt == LivePrompt.InningsComplete || (match.isFirstInningsOver && isLive)) {
        StartSecondInningsDialog(
            match = match,
            onUndo = {
                showInningsBreakManual = false
                onUndo()
            },
            onConfirm = { s, ns, b ->
                showInningsBreakManual = false
                onStartSecondInnings(s, ns, b)
            },
        )
    }

    if (livePrompt == LivePrompt.MatchComplete || (match.isSecondInningsOver && isLive)) {
        val summary = CricketScoringEngine.computeResultText(match)
        FinishMatchDialog(
            title = "Match Finished!",
            summary = "$summary\n\nSave the final result to lock this scorecard, or undo the last ball if needed.",
            showUndo = active.balls.isNotEmpty(),
            onDismiss = onDismissPrompt,
            onUndo = onUndo,
            onFinish = onFinishMatch,
        )
    }

    if (showFinishDialog) {
        val isFirst = match.currentInnings == 1
        FinishMatchDialog(
            title = if (isFirst) "End 1st Innings Early?" else "Finish & Save Match?",
            summary = if (isFirst) {
                "Declare the innings and immediately begin the 2nd innings chase."
            } else {
                CricketScoringEngine.computeResultText(match)
            },
            showUndo = false,
            onDismiss = { showFinishDialog = false },
            onUndo = {},
            onFinish = {
                showFinishDialog = false
                if (isFirst && match.secondInnings == null) {
                    showInningsBreakManual = true
                } else {
                    onFinishMatch()
                }
            },
        )
    }
}

@Composable
private fun EmptyLiveState(
    onNewMatchClick: () -> Unit,
    onQuickStart: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.SportsCricket,
                contentDescription = null,
                modifier = Modifier.size(42.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.no_live_match_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.no_live_match_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onNewMatchClick,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 280.dp)
                .height(50.dp)
                .testTag("live_empty_new_match_button"),
        ) {
            Text(stringResource(R.string.new_match), style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(
                onClick = { onQuickStart(10) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("quick_start_t10_button"),
            ) {
                Text("Quick T10")
            }
            FilledTonalButton(
                onClick = { onQuickStart(20) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("quick_start_t20_button"),
            ) {
                Text("Quick T20")
            }
        }
    }
}

@Composable
private fun LastBallCallout(
    ball: BallEvent,
    modifier: Modifier = Modifier,
) {
    val (label, bg, fg) = when {
        ball.wicket -> Triple("WICKET! • ${ball.batter} OUT", LeatherCrimson, Color.White)
        ball.runsOffBat == 6 -> Triple("SIX! • ${ball.batter} clears the ropes", WillowGoldBright, Color(0xFF1F1400))
        else -> Triple("FOUR! • Boundary by ${ball.batter}", TurfEmerald, Color.White)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CreaseAndBowlerCard(
    strikerName: String,
    nonStrikerName: String,
    strikerStat: BatterStat?,
    nonStrikerStat: BatterStat?,
    bowlerName: String,
    bowlerStat: BowlerStat?,
    interactive: Boolean,
    onSwapStrike: () -> Unit,
    onChangeBowler: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Batters Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "BATTER",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(2.0f),
                )
                StatColHeader("R", Modifier.weight(0.55f))
                StatColHeader("B", Modifier.weight(0.5f))
                StatColHeader("4s", Modifier.weight(0.45f))
                StatColHeader("6s", Modifier.weight(0.45f))
                StatColHeader("SR", Modifier.weight(0.7f))
            }
            Spacer(Modifier.height(6.dp))

            BatterTableRow(
                name = strikerName,
                stat = strikerStat,
                onStrike = true,
                onClick = if (interactive) onSwapStrike else null,
            )
            Spacer(Modifier.height(4.dp))
            BatterTableRow(
                name = nonStrikerName,
                stat = nonStrikerStat,
                onStrike = false,
                onClick = if (interactive) onSwapStrike else null,
            )

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))

            // Bowler Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "BOWLER",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(2.0f),
                )
                StatColHeader("O", Modifier.weight(0.55f))
                StatColHeader("M", Modifier.weight(0.45f))
                StatColHeader("R", Modifier.weight(0.5f))
                StatColHeader("W", Modifier.weight(0.45f))
                StatColHeader("ECON", Modifier.weight(0.7f))
            }
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (interactive) Modifier.clickable(onClick = onChangeBowler) else Modifier
                    )
                    .padding(vertical = 6.dp, horizontal = 4.dp)
                    .testTag("live_bowler_row"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(2.0f).padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = bowlerName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (interactive) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_change_bowler),
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                StatColValue(bowlerStat?.oversDisplay ?: "0.0", Modifier.weight(0.55f), false)
                StatColValue("${bowlerStat?.maidens ?: 0}", Modifier.weight(0.45f), false)
                StatColValue("${bowlerStat?.runsConceded ?: 0}", Modifier.weight(0.5f), false)
                StatColValue("${bowlerStat?.wickets ?: 0}", Modifier.weight(0.45f), true, MaterialTheme.colorScheme.primary)
                StatColValue(CricketScoringEngine.formatDecimal(bowlerStat?.economy ?: 0.0), Modifier.weight(0.7f), false)
            }
        }
    }
}

@Composable
private fun BatterTableRow(
    name: String,
    stat: BatterStat?,
    onStrike: Boolean,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (onStrike) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else Color.Transparent
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 7.dp, horizontal = 6.dp)
            .testTag(if (onStrike) "live_striker_row" else "live_non_striker_row"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(2.0f).padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onStrike) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Spacer(Modifier.width(6.dp))
            } else {
                Spacer(Modifier.width(13.dp))
            }
            Text(
                text = if (onStrike) "$name *" else name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (onStrike) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (onStrike) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        StatColValue("${stat?.runs ?: 0}", Modifier.weight(0.55f), true)
        StatColValue("${stat?.balls ?: 0}", Modifier.weight(0.5f), false)
        StatColValue("${stat?.fours ?: 0}", Modifier.weight(0.45f), false)
        StatColValue("${stat?.sixes ?: 0}", Modifier.weight(0.45f), false)
        StatColValue("${(stat?.strikeRate ?: 0.0).toInt()}", Modifier.weight(0.7f), false)
    }
}

@Composable
private fun StatColHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        modifier = modifier,
    )
}

@Composable
private fun StatColValue(
    text: String,
    modifier: Modifier = Modifier,
    bold: Boolean,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontFamily = JetBrainsMono,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        ),
        color = color,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
private fun ScoringKeypad(
    canUndo: Boolean,
    onRun: (Int) -> Unit,
    onWicket: () -> Unit,
    onUndo: () -> Unit,
    onExtra: (ExtraType) -> Unit,
    onSwapStrike: () -> Unit,
    onChangeBowler: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .padding(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Row 1: 0, 1, 2, 3
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 1, 2, 3).forEach { r ->
                    ScoreRunKey(
                        label = "$r",
                        subLabel = if (r == 0) "DOT" else "RUN",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).testTag("score_btn_$r"),
                        onClick = { onRun(r) },
                    )
                }
            }

            // Row 2: 4, 6, WICKET, UNDO
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScoreRunKey(
                    label = "4",
                    subLabel = "FOUR",
                    containerColor = TurfEmerald,
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f).testTag("score_btn_4"),
                    onClick = { onRun(4) },
                )
                ScoreRunKey(
                    label = "6",
                    subLabel = "SIX",
                    containerColor = WillowGoldBright,
                    contentColor = Color(0xFF1F1400),
                    modifier = Modifier.weight(1f).testTag("score_btn_6"),
                    onClick = { onRun(6) },
                )
                ScoreRunKey(
                    label = "W",
                    subLabel = "OUT",
                    containerColor = LeatherCrimson,
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f).testTag("score_btn_wicket"),
                    onClick = onWicket,
                )
                FilledTonalButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("undo_ball_button"),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.cd_undo_ball),
                            modifier = Modifier.size(19.dp),
                        )
                        Text("UNDO", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Row 3: Extras (WD, NB, BYE, LB)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ExtraType.WIDE to "WD",
                    ExtraType.NO_BALL to "NB",
                    ExtraType.BYE to "BYE",
                    ExtraType.LEG_BYE to "LB",
                ).forEach { (type, label) ->
                    OutlinedButton(
                        onClick = { onExtra(type) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("extra_btn_${type.wire.lowercase()}"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ExtraSky,
                        )
                    }
                }
            }

            // Row 4: Swap Strike & Change Bowler
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onSwapStrike,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("swap_strike_button"),
                ) {
                    Icon(
                        Icons.Rounded.SwapHoriz,
                        contentDescription = stringResource(R.string.cd_swap_strike),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Swap Strike", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onChangeBowler,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("change_bowler_button"),
                ) {
                    Icon(
                        Icons.Rounded.SyncAlt,
                        contentDescription = stringResource(R.string.cd_change_bowler),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Bowler", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ScoreRunKey(
    label: String,
    subLabel: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.height(58.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = BarlowCondensed,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = contentColor.copy(alpha = 0.8f),
            )
        }
    }
}
