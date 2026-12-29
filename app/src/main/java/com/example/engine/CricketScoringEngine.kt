package com.example.engine

import com.example.model.BallEvent
import com.example.model.BatterStat
import com.example.model.BowlerStat
import com.example.model.CricketMatch
import com.example.model.ExtraType
import com.example.model.FallOfWicket
import com.example.model.InningsState
import com.example.model.MatchStatus
import com.example.model.TossDecision
import com.example.model.WicketType
import java.util.Locale

data class BallOutcome(
    val match: CricketMatch,
    val overJustCompleted: Boolean = false,
    val inningsJustCompleted: Boolean = false,
    val matchReadyToFinish: Boolean = false,
)

object CricketScoringEngine {

    fun createNewMatch(
        userId: String,
        teamA: String,
        teamB: String,
        totalOvers: Int,
        playersPerTeam: Int,
        tossWinner: String,
        tossDecision: TossDecision,
        openingStriker: String,
        openingNonStriker: String,
        openingBowler: String,
    ): CricketMatch {
        val cleanA = teamA.trim().ifBlank { "Team A" }.take(40)
        val cleanB = teamB.trim().ifBlank { "Team B" }.take(40)
        val cleanToss = if (tossWinner == cleanB) cleanB else cleanA
        val battingFirst = when (tossDecision) {
            TossDecision.BAT -> cleanToss
            TossDecision.BOWL -> if (cleanToss == cleanA) cleanB else cleanA
        }
        val striker = openingStriker.trim().ifBlank { "Batter 1" }.take(40)
        val nonStriker = openingNonStriker.trim().ifBlank { "Batter 2" }.take(40)
        val bowler = openingBowler.trim().ifBlank { "Bowler 1" }.take(40)

        val firstInnings = InningsState(
            teamName = battingFirst,
            striker = striker,
            nonStriker = nonStriker,
            bowler = bowler,
            batsmen = listOf(BatterStat(name = striker), BatterStat(name = nonStriker)),
            bowlers = listOf(BowlerStat(name = bowler)),
        )

        return CricketMatch(
            userId = userId,
            teamA = cleanA,
            teamB = cleanB,
            totalOvers = totalOvers.coerceIn(1, 50),
            playersPerTeam = playersPerTeam.coerceIn(2, 11),
            tossWinner = cleanToss,
            tossDecision = tossDecision,
            status = MatchStatus.LIVE,
            currentInnings = 1,
            target = 0,
            resultText = "",
            firstInnings = firstInnings,
            secondInnings = null,
        )
    }

    fun recordBall(
        match: CricketMatch,
        runsOffBat: Int = 0,
        extraType: ExtraType = ExtraType.NONE,
        extraRuns: Int = 0,
        wicketType: WicketType? = null,
        dismissedBatter: String? = null,
        nextBatterName: String? = null,
    ): BallOutcome {
        val current = match.activeInnings
        val isLegal = extraType != ExtraType.WIDE && extraType != ExtraType.NO_BALL
        val isWicket = wicketType != null
        val appliedBatRuns = if (extraType == ExtraType.NONE || extraType == ExtraType.NO_BALL) runsOffBat else 0
        val appliedExtraRuns = when (extraType) {
            ExtraType.NONE -> 0
            ExtraType.WIDE, ExtraType.NO_BALL -> (1 + extraRuns).coerceAtLeast(1)
            ExtraType.BYE, ExtraType.LEG_BYE -> extraRuns.coerceAtLeast(1)
        }
        val totalDeliveryRuns = appliedBatRuns + appliedExtraRuns

        val overNum = current.legalBalls / 6
        val ballInOver = if (isLegal) (current.legalBalls % 6) + 1 else (current.legalBalls % 6)

        val label = buildBallLabel(appliedBatRuns, extraType, appliedExtraRuns, isWicket)
        val strikerName = current.striker.ifBlank { "Batter 1" }
        val nonStrikerName = current.nonStriker.ifBlank { "Batter 2" }
        val bowlerName = current.bowler.ifBlank { "Bowler 1" }

        val event = BallEvent(
            overNum = overNum,
            ballInOver = ballInOver,
            label = label,
            runsOffBat = appliedBatRuns,
            extraRuns = appliedExtraRuns,
            extraType = extraType.wire,
            wicket = isWicket,
            wicketType = wicketType?.wire.orEmpty(),
            batter = strikerName,
            bowler = bowlerName,
            legal = isLegal,
        )

        val newRuns = current.runs + totalDeliveryRuns
        val newWides = current.wides + if (extraType == ExtraType.WIDE) appliedExtraRuns else 0
        val newNoBalls = current.noBalls + if (extraType == ExtraType.NO_BALL) appliedExtraRuns else 0
        val newByes = current.byes + if (extraType == ExtraType.BYE) appliedExtraRuns else 0
        val newLegByes = current.legByes + if (extraType == ExtraType.LEG_BYE) appliedExtraRuns else 0
        val newLegalBalls = current.legalBalls + if (isLegal) 1 else 0
        val newWickets = (current.wickets + if (isWicket) 1 else 0).coerceAtMost(match.maxWickets)

        // Update batsmen list
        val updatedBatsmen = current.batsmen.toMutableList()
        ensureBatterExists(updatedBatsmen, strikerName)
        ensureBatterExists(updatedBatsmen, nonStrikerName)

        val strikerIdx = updatedBatsmen.indexOfFirst { it.name == strikerName && !it.dismissed }
            .takeIf { it >= 0 } ?: updatedBatsmen.indexOfLast { it.name == strikerName }
        if (strikerIdx >= 0) {
            val b = updatedBatsmen[strikerIdx]
            val ballFaced = extraType != ExtraType.WIDE
            updatedBatsmen[strikerIdx] = b.copy(
                runs = b.runs + appliedBatRuns,
                balls = b.balls + if (ballFaced) 1 else 0,
                fours = b.fours + if (appliedBatRuns == 4) 1 else 0,
                sixes = b.sixes + if (appliedBatRuns == 6) 1 else 0,
            )
        }

        // Handle wicket & fall of wicket
        var nextStriker = strikerName
        var nextNonStriker = nonStrikerName
        val updatedFow = current.fallOfWickets.toMutableList()
        if (isWicket && wicketType != null) {
            val outName = dismissedBatter?.takeIf { it.isNotBlank() } ?: strikerName
            val outIdx = updatedBatsmen.indexOfFirst { it.name == outName && !it.dismissed }
                .takeIf { it >= 0 } ?: updatedBatsmen.indexOfLast { it.name == outName }
            val outText = when (wicketType) {
                WicketType.BOWLED -> "b $bowlerName"
                WicketType.CAUGHT -> "c sub b $bowlerName"
                WicketType.LBW -> "lbw b $bowlerName"
                WicketType.RUN_OUT -> "run out"
                WicketType.STUMPED -> "st wk b $bowlerName"
                WicketType.HIT_WICKET -> "hit wkt b $bowlerName"
            }
            if (outIdx >= 0) {
                updatedBatsmen[outIdx] = updatedBatsmen[outIdx].copy(
                    dismissed = true,
                    outText = outText,
                )
            }
            val overStr = "${newLegalBalls / 6}.${newLegalBalls % 6}"
            updatedFow.add(
                FallOfWicket(
                    wicketNum = newWickets,
                    score = newRuns,
                    batter = outName,
                    overDisplay = overStr,
                )
            )
            if (newWickets < match.maxWickets) {
                val replacement = uniqueBatterName(
                    updatedBatsmen,
                    nextBatterName?.trim().orEmpty().ifBlank { "Batter ${updatedBatsmen.size + 1}" },
                )
                updatedBatsmen.add(BatterStat(name = replacement))
                if (outName == nextNonStriker) {
                    nextNonStriker = replacement
                } else {
                    nextStriker = replacement
                }
            } else {
                if (outName == nextNonStriker) {
                    nextNonStriker = ""
                } else {
                    nextStriker = ""
                }
            }
        }

        // Rotate strike on odd runs (for running between wickets)
        val runningRuns = when (extraType) {
            ExtraType.NONE -> appliedBatRuns
            ExtraType.NO_BALL -> appliedBatRuns + extraRuns
            ExtraType.WIDE -> extraRuns
            ExtraType.BYE, ExtraType.LEG_BYE -> appliedExtraRuns
        }
        if (runningRuns % 2 == 1 && nextStriker.isNotBlank() && nextNonStriker.isNotBlank()) {
            val tmp = nextStriker
            nextStriker = nextNonStriker
            nextNonStriker = tmp
        }

        // End of over check + maiden calculation
        val overCompleted = isLegal && newLegalBalls % 6 == 0
        val updatedBowlers = current.bowlers.toMutableList()
        val bowlerIdx = updatedBowlers.indexOfFirst { it.name == bowlerName }
        val bowlerRunsThisBall = when (extraType) {
            ExtraType.BYE, ExtraType.LEG_BYE -> 0
            else -> totalDeliveryRuns
        }
        val bowlerWicketCredit = isWicket && (wicketType?.bowlerCredit == true)

        val ballsWithNew = current.balls + event
        val overRunsForBowler = if (overCompleted) {
            ballsWithNew.filter { it.overNum == overNum }.sumOf { b ->
                val bExtra = ExtraType.fromWire(b.extraType)
                if (bExtra == ExtraType.BYE || bExtra == ExtraType.LEG_BYE) 0 else b.totalRuns
            }
        } else {
            -1
        }
        val isMaiden = overCompleted && overRunsForBowler == 0

        if (bowlerIdx >= 0) {
            val bw = updatedBowlers[bowlerIdx]
            updatedBowlers[bowlerIdx] = bw.copy(
                legalBalls = bw.legalBalls + if (isLegal) 1 else 0,
                maidens = bw.maidens + if (isMaiden) 1 else 0,
                runsConceded = bw.runsConceded + bowlerRunsThisBall,
                wickets = bw.wickets + if (bowlerWicketCredit) 1 else 0,
            )
        } else {
            updatedBowlers.add(
                BowlerStat(
                    name = bowlerName,
                    legalBalls = if (isLegal) 1 else 0,
                    maidens = if (isMaiden) 1 else 0,
                    runsConceded = bowlerRunsThisBall,
                    wickets = if (bowlerWicketCredit) 1 else 0,
                )
            )
        }

        // Swap strike at end of over
        if (overCompleted && nextStriker.isNotBlank() && nextNonStriker.isNotBlank()) {
            val tmp = nextStriker
            nextStriker = nextNonStriker
            nextNonStriker = tmp
        }

        val updatedInnings = current.copy(
            runs = newRuns,
            wickets = newWickets,
            legalBalls = newLegalBalls,
            wides = newWides,
            noBalls = newNoBalls,
            byes = newByes,
            legByes = newLegByes,
            striker = nextStriker,
            nonStriker = nextNonStriker,
            bowler = bowlerName,
            batsmen = updatedBatsmen,
            bowlers = updatedBowlers,
            fallOfWickets = updatedFow,
            balls = ballsWithNew,
        )

        val updatedMatch = if (match.currentInnings == 2) {
            match.copy(secondInnings = updatedInnings)
        } else {
            match.copy(firstInnings = updatedInnings)
        }

        val inningsComplete = (updatedInnings.wickets >= match.maxWickets || updatedInnings.legalBalls >= match.maxLegalBalls)
        val targetChased = match.currentInnings == 2 && match.target > 0 && updatedInnings.runs >= match.target

        val withResultPreview = if (match.currentInnings == 2 && (inningsComplete || targetChased)) {
            updatedMatch.copy(resultText = computeResultText(updatedMatch))
        } else {
            updatedMatch
        }

        return BallOutcome(
            match = withResultPreview,
            overJustCompleted = overCompleted && !inningsComplete && !targetChased,
            inningsJustCompleted = match.currentInnings == 1 && inningsComplete,
            matchReadyToFinish = match.currentInnings == 2 && (inningsComplete || targetChased),
        )
    }

    fun undoLastBall(match: CricketMatch): CricketMatch {
        val current = match.activeInnings
        if (current.balls.isEmpty()) return match
        val remainingBalls = current.balls.dropLast(1)

        // Rebuild cleanly from opening players so over boundaries, maidens, strike rotation,
        // and wickets are 100% deterministic and never drift!
        val openingStriker = current.batsmen.getOrNull(0)?.name?.ifBlank { "Batter 1" } ?: "Batter 1"
        val openingNonStriker = current.batsmen.getOrNull(1)?.name?.ifBlank { "Batter 2" } ?: "Batter 2"
        val openingBowler = remainingBalls.firstOrNull()?.bowler
            ?: current.bowlers.firstOrNull()?.name
            ?: "Bowler 1"

        val baseInnings = InningsState(
            teamName = current.teamName,
            striker = openingStriker,
            nonStriker = openingNonStriker,
            bowler = openingBowler,
            batsmen = listOf(BatterStat(name = openingStriker), BatterStat(name = openingNonStriker)),
            bowlers = listOf(BowlerStat(name = openingBowler)),
        )

        var rebuiltMatch = if (match.currentInnings == 2) {
            match.copy(secondInnings = baseInnings, resultText = "")
        } else {
            match.copy(firstInnings = baseInnings, resultText = "")
        }

        var nextBatterCursor = 2
        val originalBatters = current.batsmen
        for (ball in remainingBalls) {
            // Respect bowler switches recorded in ball events
            val inn = rebuiltMatch.activeInnings
            if (ball.bowler.isNotBlank() && inn.bowler != ball.bowler) {
                rebuiltMatch = changeBowler(rebuiltMatch, ball.bowler)
            }
            val extra = ExtraType.fromWire(ball.extraType)
            val extraRunsForInput = when (extra) {
                ExtraType.NONE -> 0
                ExtraType.WIDE, ExtraType.NO_BALL -> (ball.extraRuns - 1).coerceAtLeast(0)
                ExtraType.BYE, ExtraType.LEG_BYE -> ball.extraRuns
            }
            val wkt = if (ball.wicket) WicketType.fromWire(ball.wicketType) else null
            val nextBatter = if (ball.wicket) {
                val candidate = originalBatters.getOrNull(nextBatterCursor)?.name
                nextBatterCursor++
                candidate
            } else null

            rebuiltMatch = recordBall(
                match = rebuiltMatch,
                runsOffBat = ball.runsOffBat,
                extraType = extra,
                extraRuns = extraRunsForInput,
                wicketType = wkt,
                dismissedBatter = if (ball.wicket) ball.batter else null,
                nextBatterName = nextBatter,
            ).match
        }

        return rebuiltMatch
    }

    fun swapStrike(match: CricketMatch): CricketMatch {
        val current = match.activeInnings
        if (current.striker.isBlank() || current.nonStriker.isBlank()) return match
        val swapped = current.copy(striker = current.nonStriker, nonStriker = current.striker)
        return if (match.currentInnings == 2) {
            match.copy(secondInnings = swapped)
        } else {
            match.copy(firstInnings = swapped)
        }
    }

    fun changeBowler(match: CricketMatch, newBowlerName: String): CricketMatch {
        val clean = newBowlerName.trim().ifBlank { return match }.take(40)
        val current = match.activeInnings
        val updatedBowlers = current.bowlers.toMutableList()
        if (updatedBowlers.none { it.name == clean }) {
            updatedBowlers.add(BowlerStat(name = clean))
        }
        val updated = current.copy(bowler = clean, bowlers = updatedBowlers)
        return if (match.currentInnings == 2) {
            match.copy(secondInnings = updated)
        } else {
            match.copy(firstInnings = updated)
        }
    }

    fun startSecondInnings(
        match: CricketMatch,
        strikerName: String,
        nonStrikerName: String,
        bowlerName: String,
    ): CricketMatch {
        val chasingTeam = if (match.firstInnings.teamName == match.teamA) match.teamB else match.teamA
        val striker = strikerName.trim().ifBlank { "Batter 1" }.take(40)
        val nonStriker = nonStrikerName.trim().ifBlank { "Batter 2" }.take(40)
        val bowler = bowlerName.trim().ifBlank { "Bowler 1" }.take(40)
        val target = match.firstInnings.runs + 1

        val secondInnings = InningsState(
            teamName = chasingTeam,
            striker = striker,
            nonStriker = nonStriker,
            bowler = bowler,
            batsmen = listOf(BatterStat(name = striker), BatterStat(name = nonStriker)),
            bowlers = listOf(BowlerStat(name = bowler)),
        )

        return match.copy(
            currentInnings = 2,
            target = target,
            secondInnings = secondInnings,
            resultText = "",
        )
    }

    fun finishMatch(match: CricketMatch): CricketMatch = match.copy(
        status = MatchStatus.COMPLETED,
        resultText = computeResultText(match),
    )

    fun computeResultText(match: CricketMatch): String {
        val first = match.firstInnings
        val second = match.secondInnings ?: return "Match abandoned • ${first.teamName} ${first.runs}/${first.wickets}"
        return when {
            second.runs > first.runs -> {
                val wicketsLeft = (match.maxWickets - second.wickets).coerceAtLeast(1)
                val suffix = if (wicketsLeft == 1) "wicket" else "wickets"
                "${second.teamName} won by $wicketsLeft $suffix"
            }
            first.runs > second.runs -> {
                val runMargin = first.runs - second.runs
                val suffix = if (runMargin == 1) "run" else "runs"
                "${first.teamName} won by $runMargin $suffix"
            }
            else -> "Match Tied"
        }
    }

    fun formatDecimal(value: Double): String = String.format(Locale.US, "%.2f", value)

    fun formatShareableScorecard(match: CricketMatch): String = buildString {
        appendLine("${match.teamA} vs ${match.teamB} (${match.totalOvers} ov)")
        appendLine("Toss: ${match.tossWinner} elected to ${match.tossDecision.label.lowercase()}")
        appendLine()
        appendInningsText(match.firstInnings)
        match.secondInnings?.let {
            appendLine()
            appendInningsText(it)
        }
        if (match.resultText.isNotBlank()) {
            appendLine()
            appendLine("Result: ${match.resultText}")
        }
    }

    private fun StringBuilder.appendInningsText(inn: InningsState) {
        appendLine("${inn.teamName}: ${inn.runs}/${inn.wickets} (${inn.oversDisplay} ov, RR ${formatDecimal(inn.runRate)})")
        inn.batsmen.forEach { b ->
            val mark = if (b.dismissed) b.outText else "not out"
            appendLine("  ${b.name}: ${b.runs} (${b.balls}) [${b.fours}x4, ${b.sixes}x6] - $mark")
        }
        appendLine("  Extras: ${inn.totalExtras} (wd ${inn.wides}, nb ${inn.noBalls}, b ${inn.byes}, lb ${inn.legByes})")
        if (inn.bowlers.isNotEmpty()) {
            appendLine("  Bowling:")
            inn.bowlers.forEach { bw ->
                appendLine("    ${bw.name}: ${bw.oversDisplay}-${bw.maidens}-${bw.runsConceded}-${bw.wickets} (Econ ${formatDecimal(bw.economy)})")
            }
        }
    }

    private fun buildBallLabel(
        runsOffBat: Int,
        extraType: ExtraType,
        extraRuns: Int,
        isWicket: Boolean,
    ): String {
        if (isWicket && extraType == ExtraType.NONE) return "W"
        return when (extraType) {
            ExtraType.NONE -> runsOffBat.toString()
            ExtraType.WIDE -> {
                val extraSuffix = if (extraRuns > 1) "${extraRuns - 1}" else ""
                if (isWicket) "Wd+W" else "Wd$extraSuffix"
            }
            ExtraType.NO_BALL -> {
                val totalAdded = runsOffBat + (extraRuns - 1)
                if (isWicket) "Nb+W" else if (totalAdded > 0) "Nb+$totalAdded" else "Nb"
            }
            ExtraType.BYE -> if (isWicket) "B+W" else "B$extraRuns"
            ExtraType.LEG_BYE -> if (isWicket) "Lb+W" else "Lb$extraRuns"
        }
    }

    private fun ensureBatterExists(list: MutableList<BatterStat>, name: String) {
        if (list.none { it.name == name }) {
            list.add(BatterStat(name = name))
        }
    }

    private fun uniqueBatterName(existing: List<BatterStat>, desired: String): String {
        val clean = desired.take(36)
        if (existing.none { it.name == clean }) return clean
        var idx = 2
        while (existing.any { it.name == "$clean $idx" }) idx++
        return "$clean $idx".take(40)
    }
}
