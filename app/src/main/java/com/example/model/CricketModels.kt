package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties

enum class TossDecision(val wire: String, val label: String) {
    BAT("BAT", "Bat"),
    BOWL("BOWL", "Bowl");

    companion object {
        fun fromWire(raw: String?): TossDecision =
            entries.firstOrNull { it.wire == raw } ?: BAT
    }
}

enum class MatchStatus(val wire: String) {
    LIVE("LIVE"),
    COMPLETED("COMPLETED");

    companion object {
        fun fromWire(raw: String?): MatchStatus =
            entries.firstOrNull { it.wire == raw } ?: LIVE
    }
}

enum class ExtraType(val wire: String, val shortLabel: String) {
    NONE("NONE", ""),
    WIDE("WIDE", "Wd"),
    NO_BALL("NO_BALL", "Nb"),
    BYE("BYE", "B"),
    LEG_BYE("LEG_BYE", "Lb");

    companion object {
        fun fromWire(raw: String?): ExtraType =
            entries.firstOrNull { it.wire == raw } ?: NONE
    }
}

enum class WicketType(val wire: String, val label: String, val bowlerCredit: Boolean) {
    BOWLED("BOWLED", "Bowled", true),
    CAUGHT("CAUGHT", "Caught", true),
    LBW("LBW", "LBW", true),
    RUN_OUT("RUN_OUT", "Run Out", false),
    STUMPED("STUMPED", "Stumped", true),
    HIT_WICKET("HIT_WICKET", "Hit Wicket", true);

    companion object {
        fun fromWire(raw: String?): WicketType =
            entries.firstOrNull { it.wire == raw } ?: BOWLED
    }
}

@Keep
@IgnoreExtraProperties
data class BatterStat(
    val name: String = "",
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val outText: String = "not out",
    val dismissed: Boolean = false,
) {
    val strikeRate: Double
        get() = if (balls == 0) 0.0 else (runs * 100.0) / balls

    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.take(40),
        "runs" to runs,
        "balls" to balls,
        "fours" to fours,
        "sixes" to sixes,
        "outText" to outText.take(60),
        "dismissed" to dismissed,
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): BatterStat = BatterStat(
            name = (map["name"] as? String).orEmpty(),
            runs = (map["runs"] as? Number)?.toInt() ?: 0,
            balls = (map["balls"] as? Number)?.toInt() ?: 0,
            fours = (map["fours"] as? Number)?.toInt() ?: 0,
            sixes = (map["sixes"] as? Number)?.toInt() ?: 0,
            outText = (map["outText"] as? String) ?: "not out",
            dismissed = (map["dismissed"] as? Boolean) ?: false,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class BowlerStat(
    val name: String = "",
    val legalBalls: Int = 0,
    val maidens: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0,
) {
    val oversDisplay: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val economy: Double
        get() = if (legalBalls == 0) 0.0 else (runsConceded * 6.0) / legalBalls

    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.take(40),
        "legalBalls" to legalBalls,
        "maidens" to maidens,
        "runsConceded" to runsConceded,
        "wickets" to wickets,
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): BowlerStat = BowlerStat(
            name = (map["name"] as? String).orEmpty(),
            legalBalls = (map["legalBalls"] as? Number)?.toInt() ?: 0,
            maidens = (map["maidens"] as? Number)?.toInt() ?: 0,
            runsConceded = (map["runsConceded"] as? Number)?.toInt() ?: 0,
            wickets = (map["wickets"] as? Number)?.toInt() ?: 0,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FallOfWicket(
    val wicketNum: Int = 0,
    val score: Int = 0,
    val batter: String = "",
    val overDisplay: String = "0.0",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "wicketNum" to wicketNum,
        "score" to score,
        "batter" to batter.take(40),
        "overDisplay" to overDisplay.take(10),
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): FallOfWicket = FallOfWicket(
            wicketNum = (map["wicketNum"] as? Number)?.toInt() ?: 0,
            score = (map["score"] as? Number)?.toInt() ?: 0,
            batter = (map["batter"] as? String).orEmpty(),
            overDisplay = (map["overDisplay"] as? String) ?: "0.0",
        )
    }
}

@Keep
@IgnoreExtraProperties
data class BallEvent(
    val overNum: Int = 0,
    val ballInOver: Int = 0,
    val label: String = "0",
    val runsOffBat: Int = 0,
    val extraRuns: Int = 0,
    val extraType: String = ExtraType.NONE.wire,
    val wicket: Boolean = false,
    val wicketType: String = "",
    val batter: String = "",
    val bowler: String = "",
    val legal: Boolean = true,
) {
    val totalRuns: Int get() = runsOffBat + extraRuns

    fun toMap(): Map<String, Any> = mapOf(
        "overNum" to overNum,
        "ballInOver" to ballInOver,
        "label" to label.take(8),
        "runsOffBat" to runsOffBat,
        "extraRuns" to extraRuns,
        "extraType" to extraType,
        "wicket" to wicket,
        "wicketType" to wicketType,
        "batter" to batter.take(40),
        "bowler" to bowler.take(40),
        "legal" to legal,
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): BallEvent = BallEvent(
            overNum = (map["overNum"] as? Number)?.toInt() ?: 0,
            ballInOver = (map["ballInOver"] as? Number)?.toInt() ?: 0,
            label = (map["label"] as? String) ?: "0",
            runsOffBat = (map["runsOffBat"] as? Number)?.toInt() ?: 0,
            extraRuns = (map["extraRuns"] as? Number)?.toInt() ?: 0,
            extraType = (map["extraType"] as? String) ?: ExtraType.NONE.wire,
            wicket = (map["wicket"] as? Boolean) ?: false,
            wicketType = (map["wicketType"] as? String).orEmpty(),
            batter = (map["batter"] as? String).orEmpty(),
            bowler = (map["bowler"] as? String).orEmpty(),
            legal = (map["legal"] as? Boolean) ?: true,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class InningsState(
    val teamName: String = "",
    val runs: Int = 0,
    val wickets: Int = 0,
    val legalBalls: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val byes: Int = 0,
    val legByes: Int = 0,
    val striker: String = "",
    val nonStriker: String = "",
    val bowler: String = "",
    val batsmen: List<BatterStat> = emptyList(),
    val bowlers: List<BowlerStat> = emptyList(),
    val fallOfWickets: List<FallOfWicket> = emptyList(),
    val balls: List<BallEvent> = emptyList(),
) {
    val totalExtras: Int get() = wides + noBalls + byes + legByes

    val oversDisplay: String get() = "${legalBalls / 6}.${legalBalls % 6}"

    val runRate: Double
        get() = if (legalBalls == 0) 0.0 else (runs * 6.0) / legalBalls

    val currentOverIndex: Int get() = legalBalls / 6

    val legalBallsInCurrentOver: Int
        get() {
            if (legalBalls > 0 && legalBalls % 6 == 0) {
                val lastBall = balls.lastOrNull()
                return if (lastBall != null && !lastBall.legal && lastBall.overNum == currentOverIndex) {
                    0
                } else {
                    6
                }
            }
            return legalBalls % 6
        }

    val currentPartnershipRuns: Int
        get() {
            val lastWicketIdx = balls.indexOfLast { it.wicket }
            val segment = if (lastWicketIdx >= 0) balls.subList(lastWicketIdx + 1, balls.size) else balls
            return segment.sumOf { it.totalRuns }
        }

    val currentPartnershipBalls: Int
        get() {
            val lastWicketIdx = balls.indexOfLast { it.wicket }
            val segment = if (lastWicketIdx >= 0) balls.subList(lastWicketIdx + 1, balls.size) else balls
            return segment.count { it.extraType != ExtraType.WIDE.wire }
        }

    val currentOverBalls: List<BallEvent>
        get() {
            if (balls.isEmpty()) return emptyList()
            val targetOver = if (legalBalls > 0 && legalBalls % 6 == 0) {
                val lastBall = balls.last()
                if (!lastBall.legal && lastBall.overNum == currentOverIndex) {
                    currentOverIndex
                } else {
                    (currentOverIndex - 1).coerceAtLeast(0)
                }
            } else {
                currentOverIndex
            }
            return balls.filter { it.overNum == targetOver }
        }

    fun toMap(): Map<String, Any> = mapOf(
        "teamName" to teamName.ifBlank { "Team" }.take(40),
        "runs" to runs.coerceIn(0, 2000),
        "wickets" to wickets.coerceIn(0, 10),
        "legalBalls" to legalBalls.coerceIn(0, 300),
        "wides" to wides.coerceIn(0, 500),
        "noBalls" to noBalls.coerceIn(0, 500),
        "byes" to byes.coerceIn(0, 500),
        "legByes" to legByes.coerceIn(0, 500),
        "striker" to striker.take(40),
        "nonStriker" to nonStriker.take(40),
        "bowler" to bowler.take(40),
        "batsmen" to batsmen.take(15).map { it.toMap() },
        "bowlers" to bowlers.take(15).map { it.toMap() },
        "fallOfWickets" to fallOfWickets.take(12).map { it.toMap() },
        "balls" to balls.take(450).map { it.toMap() },
    )

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any?>?): InningsState {
            if (map == null) return InningsState()
            val batsmenRaw = map["batsmen"] as? List<*> ?: emptyList<Any>()
            val bowlersRaw = map["bowlers"] as? List<*> ?: emptyList<Any>()
            val fowRaw = map["fallOfWickets"] as? List<*> ?: emptyList<Any>()
            val ballsRaw = map["balls"] as? List<*> ?: emptyList<Any>()
            return InningsState(
                teamName = (map["teamName"] as? String).orEmpty(),
                runs = (map["runs"] as? Number)?.toInt() ?: 0,
                wickets = (map["wickets"] as? Number)?.toInt() ?: 0,
                legalBalls = (map["legalBalls"] as? Number)?.toInt() ?: 0,
                wides = (map["wides"] as? Number)?.toInt() ?: 0,
                noBalls = (map["noBalls"] as? Number)?.toInt() ?: 0,
                byes = (map["byes"] as? Number)?.toInt() ?: 0,
                legByes = (map["legByes"] as? Number)?.toInt() ?: 0,
                striker = (map["striker"] as? String).orEmpty(),
                nonStriker = (map["nonStriker"] as? String).orEmpty(),
                bowler = (map["bowler"] as? String).orEmpty(),
                batsmen = batsmenRaw.mapNotNull { (it as? Map<String, Any?>)?.let(BatterStat::fromMap) },
                bowlers = bowlersRaw.mapNotNull { (it as? Map<String, Any?>)?.let(BowlerStat::fromMap) },
                fallOfWickets = fowRaw.mapNotNull { (it as? Map<String, Any?>)?.let(FallOfWicket::fromMap) },
                balls = ballsRaw.mapNotNull { (it as? Map<String, Any?>)?.let(BallEvent::fromMap) },
            )
        }
    }
}

data class CricketMatch(
    val id: String = "",
    val userId: String = "",
    val teamA: String = "",
    val teamB: String = "",
    val totalOvers: Int = 20,
    val playersPerTeam: Int = 11,
    val tossWinner: String = "",
    val tossDecision: TossDecision = TossDecision.BAT,
    val status: MatchStatus = MatchStatus.LIVE,
    val currentInnings: Int = 1,
    val target: Int = 0,
    val resultText: String = "",
    val firstInnings: InningsState = InningsState(),
    val secondInnings: InningsState? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val activeInnings: InningsState
        get() = if (currentInnings == 2 && secondInnings != null) secondInnings else firstInnings

    val maxWickets: Int get() = (playersPerTeam - 1).coerceIn(1, 10)
    val maxLegalBalls: Int get() = totalOvers * 6

    val bowlingTeamName: String
        get() = if (activeInnings.teamName == teamA) teamB else teamA

    val runsNeeded: Int
        get() = if (currentInnings == 2 && target > 0) (target - activeInnings.runs).coerceAtLeast(0) else 0

    val ballsRemaining: Int
        get() = (maxLegalBalls - activeInnings.legalBalls).coerceAtLeast(0)

    val requiredRunRate: Double
        get() = if (currentInnings == 2 && ballsRemaining > 0) (runsNeeded * 6.0) / ballsRemaining else 0.0

    val isFirstInningsOver: Boolean
        get() = currentInnings == 1 && (firstInnings.wickets >= maxWickets || firstInnings.legalBalls >= maxLegalBalls)

    val isTargetChased: Boolean
        get() = currentInnings == 2 && target > 0 && activeInnings.runs >= target

    val isSecondInningsOver: Boolean
        get() = currentInnings == 2 && (activeInnings.wickets >= maxWickets || activeInnings.legalBalls >= maxLegalBalls || isTargetChased)

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromDocument(snapshot: DocumentSnapshot): CricketMatch? {
            val data = snapshot.data ?: return null
            val firstMap = data["firstInnings"] as? Map<String, Any?>
            val secondMap = data["secondInnings"] as? Map<String, Any?>
            return CricketMatch(
                id = snapshot.id,
                userId = (data["userId"] as? String).orEmpty(),
                teamA = (data["teamA"] as? String).orEmpty(),
                teamB = (data["teamB"] as? String).orEmpty(),
                totalOvers = (data["totalOvers"] as? Number)?.toInt() ?: 20,
                playersPerTeam = (data["playersPerTeam"] as? Number)?.toInt() ?: 11,
                tossWinner = (data["tossWinner"] as? String).orEmpty(),
                tossDecision = TossDecision.fromWire(data["tossDecision"] as? String),
                status = MatchStatus.fromWire(data["status"] as? String),
                currentInnings = (data["currentInnings"] as? Number)?.toInt() ?: 1,
                target = (data["target"] as? Number)?.toInt() ?: 0,
                resultText = (data["resultText"] as? String).orEmpty(),
                firstInnings = InningsState.fromMap(firstMap),
                secondInnings = secondMap?.let(InningsState::fromMap),
                createdAt = snapshot.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = snapshot.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            )
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
