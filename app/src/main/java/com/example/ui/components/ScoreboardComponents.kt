package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.CricketScoringEngine
import com.example.model.BallEvent
import com.example.model.CricketMatch
import com.example.model.ExtraType
import com.example.model.MatchStatus
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ExtraSky
import com.example.ui.theme.ExtraSkyBright
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LeatherCrimson
import com.example.ui.theme.LeatherCrimsonBright
import com.example.ui.theme.ScoreboardBottom
import com.example.ui.theme.ScoreboardCreaseLine
import com.example.ui.theme.ScoreboardFloodlight
import com.example.ui.theme.ScoreboardTop
import com.example.ui.theme.TurfEmeraldBright
import com.example.ui.theme.WillowGoldBright

@Composable
fun BroadcastHeroCard(
    match: CricketMatch,
    modifier: Modifier = Modifier,
) {
    val active = match.activeInnings
    val oversLabel = "${active.oversDisplay} / ${match.totalOvers}"
    val crr = CricketScoringEngine.formatDecimal(active.runRate)
    val projected = if (match.currentInnings == 1 && active.legalBalls >= 6) {
        (active.runRate * match.totalOvers).toInt()
    } else null
    val statusBadge = when {
        match.status == MatchStatus.COMPLETED -> "FINAL"
        match.currentInnings == 2 -> "LIVE • 2ND INN"
        else -> "LIVE • 1ST INN"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(ScoreboardTop, ScoreboardBottom),
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ScoreboardFloodlight, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.62f,
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                )
                val pitchW = size.width * 0.28f
                val pitchH = size.height * 0.85f
                val left = size.width * 0.68f
                val top = size.height * 0.14f
                drawRect(
                    color = ScoreboardCreaseLine,
                    topLeft = Offset(left, top),
                    size = Size(pitchW, pitchH),
                    style = Stroke(width = 1.5f),
                )
                drawLine(
                    color = ScoreboardCreaseLine,
                    start = Offset(left - 18f, top + pitchH * 0.18f),
                    end = Offset(left + pitchW + 18f, top + pitchH * 0.18f),
                    strokeWidth = 1.5f,
                )
                drawLine(
                    color = ScoreboardCreaseLine,
                    start = Offset(left - 18f, top + pitchH * 0.82f),
                    end = Offset(left + pitchW + 18f, top + pitchH * 0.82f),
                    strokeWidth = 1.5f,
                )
            }
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (match.status == MatchStatus.LIVE) WillowGoldBright else TurfEmeraldBright
                            ),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }

                Text(
                    text = "${match.totalOvers} OV • ${match.playersPerTeam}v${match.playersPerTeam}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = active.teamName.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = BarlowCondensed,
                        fontSize = 21.sp,
                        letterSpacing = 1.2.sp,
                    ),
                    color = WillowGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (match.currentInnings == 2 && match.target > 0) {
                    Text(
                        text = "TARGET ${match.target}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                } else {
                    Text(
                        text = "vs ${match.bowlingTeamName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = "${active.runs}/${active.wickets}",
                        transitionSpec = {
                            (androidx.compose.animation.fadeIn(
                                animationSpec = androidx.compose.animation.core.tween(180)
                            ) + androidx.compose.animation.slideInVertically { it / 3 })
                                .togetherWith(
                                    androidx.compose.animation.fadeOut(
                                        animationSpec = androidx.compose.animation.core.tween(120)
                                    ) + androidx.compose.animation.slideOutVertically { -it / 3 }
                                )
                        },
                        label = "score_anim",
                    ) { scoreText ->
                        Text(
                            text = scoreText,
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(
                            text = "OVERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f),
                        )
                        Text(
                            text = oversLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(
                        text = "CRR $crr",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TurfEmeraldBright,
                    )
                    Spacer(Modifier.height(2.dp))
                    if (match.currentInnings == 2 && match.status == MatchStatus.LIVE) {
                        val rrr = CricketScoringEngine.formatDecimal(match.requiredRunRate)
                        Text(
                            text = "RRR $rrr",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = WillowGoldBright,
                        )
                    } else if (projected != null) {
                        Text(
                            text = "PROJ $projected",
                            style = MaterialTheme.typography.labelMedium,
                            color = WillowGoldBright,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Compact Partnership + Extras Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.1f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val mainText = when {
                    match.status == MatchStatus.COMPLETED && match.resultText.isNotBlank() -> match.resultText
                    match.currentInnings == 2 && match.isTargetChased ->
                        "${active.teamName} reached target ${match.target}!"
                    match.currentInnings == 2 ->
                        "Need ${match.runsNeeded} off ${match.ballsRemaining}b"
                    else -> "P'ship ${active.currentPartnershipRuns} (${active.currentPartnershipBalls})"
                }
                Text(
                    text = mainText,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Ext ${active.totalExtras}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
fun BallBadge(
    ball: BallEvent,
    modifier: Modifier = Modifier,
) {
    val extra = ExtraType.fromWire(ball.extraType)
    val bgColor: Color
    val contentColor: Color
    val borderColor: Color

    when {
        ball.wicket -> {
            bgColor = LeatherCrimson
            contentColor = Color.White
            borderColor = LeatherCrimsonBright
        }
        ball.runsOffBat == 6 && extra == ExtraType.NONE -> {
            bgColor = WillowGoldBright
            contentColor = Color(0xFF1F1400)
            borderColor = Color(0xFFFFD86A)
        }
        ball.runsOffBat == 4 && extra == ExtraType.NONE -> {
            bgColor = Color(0xFF1A7A4C)
            contentColor = Color.White
            borderColor = TurfEmeraldBright
        }
        extra != ExtraType.NONE -> {
            bgColor = ExtraSky
            contentColor = Color.White
            borderColor = ExtraSkyBright
        }
        ball.runsOffBat == 0 -> {
            bgColor = MaterialTheme.colorScheme.surfaceVariant
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        }
        else -> {
            bgColor = MaterialTheme.colorScheme.primaryContainer
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        }
    }

    val isWideLabel = ball.label.length > 2
    Box(
        modifier = modifier
            .height(34.dp)
            .then(if (isWideLabel) Modifier.padding(horizontal = 2.dp) else Modifier.width(34.dp))
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .padding(horizontal = if (isWideLabel) 10.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = ball.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMono,
                fontSize = if (isWideLabel) 11.sp else 13.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun OverStrip(
    balls: List<BallEvent>,
    overLabel: String,
    legalBallsInOver: Int = balls.count { it.legal },
    modifier: Modifier = Modifier,
) {
    val overRuns = balls.sumOf { it.totalRuns }
    val remainingSlots = (6 - legalBallsInOver).coerceIn(0, 6)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.padding(end = 10.dp)) {
            Text(
                text = overLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$overRuns runs",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            balls.forEach { ball ->
                BallBadge(ball = ball)
            }
            repeat(remainingSlots) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            shape = CircleShape,
                        )
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                )
            }
        }
    }
}

@Composable
fun MatchSummaryCard(
    match: CricketMatch,
    onOpen: () -> Unit,
    onViewScorecard: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = match.status == MatchStatus.LIVE
    val first = match.firstInnings
    val second = match.secondInnings

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .testTag("match_card_${match.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLive) 3.dp else 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = if (isLive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isLive) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    if (isLive) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isLive) "LIVE • ${match.totalOvers} OV" else "COMPLETED • ${match.totalOvers} OV",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isLive) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onViewScorecard,
                        modifier = Modifier.testTag("scorecard_btn_${match.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "View scorecard",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_match_btn_${match.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_match),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            TeamScoreRow(
                teamName = first.teamName,
                score = "${first.runs}/${first.wickets}",
                overs = "(${first.oversDisplay})",
                highlight = match.currentInnings == 1 && isLive,
            )
            Spacer(Modifier.height(6.dp))
            val secondTeamName = second?.teamName ?: if (first.teamName == match.teamA) match.teamB else match.teamA
            TeamScoreRow(
                teamName = secondTeamName,
                score = if (second != null) "${second.runs}/${second.wickets}" else "—",
                overs = if (second != null) "(${second.oversDisplay})" else "Yet to bat",
                highlight = match.currentInnings == 2 && isLive,
            )

            Spacer(Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isLive) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsCricket,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = if (isLive) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    val summaryLine = when {
                        match.status == MatchStatus.COMPLETED && match.resultText.isNotBlank() -> match.resultText
                        match.currentInnings == 2 && match.target > 0 ->
                            "Need ${match.runsNeeded} off ${match.ballsRemaining} • Target ${match.target}"
                        else -> "Tap to resume live scoring"
                    }
                    Text(
                        text = summaryLine,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isLive) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamScoreRow(
    teamName: String,
    score: String,
    overs: String,
    highlight: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = teamName,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = score,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = BarlowCondensed),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = overs,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }
}
