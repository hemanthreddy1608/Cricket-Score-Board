package com.example

import com.example.engine.CricketScoringEngine
import com.example.model.ExtraType
import com.example.model.MatchStatus
import com.example.model.TossDecision
import com.example.model.WicketType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CricketScoringEngineTest {

    private fun baseMatch(overs: Int = 2, players: Int = 4) = CricketScoringEngine.createNewMatch(
        userId = "u1",
        teamA = "Strikers",
        teamB = "Titans",
        totalOvers = overs,
        playersPerTeam = players,
        tossWinner = "Strikers",
        tossDecision = TossDecision.BAT,
        openingStriker = "A",
        openingNonStriker = "B",
        openingBowler = "X",
    )

    @Test
    fun runs_extras_and_strike_rotation() {
        var m = baseMatch()
        // Odd run rotates strike: A -> B
        m = CricketScoringEngine.recordBall(m, runsOffBat = 1).match
        assertEquals(1, m.activeInnings.runs)
        assertEquals(1, m.activeInnings.legalBalls)
        assertEquals("B", m.activeInnings.striker)

        // Wide adds 1 run, does NOT increment legalBalls, keeps B on strike
        m = CricketScoringEngine.recordBall(m, extraType = ExtraType.WIDE, extraRuns = 0).match
        assertEquals(2, m.activeInnings.runs)
        assertEquals(1, m.activeInnings.legalBalls)
        assertEquals(1, m.activeInnings.wides)
        assertEquals("B", m.activeInnings.striker)

        // Boundary 6 credits batter B
        m = CricketScoringEngine.recordBall(m, runsOffBat = 6).match
        assertEquals(8, m.activeInnings.runs)
        val bStat = m.activeInnings.batsmen.first { it.name == "B" }
        assertEquals(6, bStat.runs)
        assertEquals(1, bStat.sixes)
    }

    @Test
    fun undo_restores_previous_state() {
        var m = baseMatch()
        m = CricketScoringEngine.recordBall(m, runsOffBat = 4).match
        m = CricketScoringEngine.recordBall(m, wicketType = WicketType.BOWLED, nextBatterName = "C").match
        assertEquals(4, m.activeInnings.runs)
        assertEquals(1, m.activeInnings.wickets)
        assertEquals("C", m.activeInnings.striker)

        val undone = CricketScoringEngine.undoLastBall(m)
        assertEquals(4, undone.activeInnings.runs)
        assertEquals(0, undone.activeInnings.wickets)
        assertEquals("A", undone.activeInnings.striker)
        assertFalse(undone.activeInnings.batsmen.first { it.name == "A" }.dismissed)
    }

    @Test
    fun second_innings_chase_and_result() {
        var m = baseMatch(overs = 1, players = 3)
        // Score 6 off 1st over
        repeat(5) { m = CricketScoringEngine.recordBall(m, runsOffBat = 0).match }
        val end1 = CricketScoringEngine.recordBall(m, runsOffBat = 6)
        assertTrue(end1.inningsJustCompleted)

        m = CricketScoringEngine.startSecondInnings(end1.match, "P", "Q", "Z")
        assertEquals(7, m.target)

        // Chase in 2 balls (4 + 4)
        m = CricketScoringEngine.recordBall(m, runsOffBat = 4).match
        val finish = CricketScoringEngine.recordBall(m, runsOffBat = 4)
        assertTrue(finish.matchReadyToFinish)

        val completed = CricketScoringEngine.finishMatch(finish.match)
        assertEquals(MatchStatus.COMPLETED, completed.status)
        assertEquals("Titans won by 2 wickets", completed.resultText)
    }
}
