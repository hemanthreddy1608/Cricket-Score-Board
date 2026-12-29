package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MatchRepository
import com.example.engine.CricketScoringEngine
import com.example.model.CricketMatch
import com.example.model.ExtraType
import com.example.model.MatchStatus
import com.example.model.TossDecision
import com.example.model.UiState
import com.example.model.WicketType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MatchFilter(val label: String) {
    ALL("All"),
    LIVE("Live"),
    COMPLETED("Completed"),
}

sealed interface LivePrompt {
    data object None : LivePrompt
    data object OverComplete : LivePrompt
    data object InningsComplete : LivePrompt
    data object MatchComplete : LivePrompt
}

class MatchViewModel(
    private val repository: MatchRepository,
    val currentUserId: String,
) : ViewModel() {

    val matchesState: StateFlow<UiState<List<CricketMatch>>> = repository.observeMatches(currentUserId)
        .map<List<CricketMatch>, UiState<List<CricketMatch>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing matches", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load matches right now."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _selectedMatchId = MutableStateFlow<String?>(null)
    val selectedMatchId: StateFlow<String?> = _selectedMatchId.asStateFlow()

    private val _filter = MutableStateFlow(MatchFilter.ALL)
    val filter: StateFlow<MatchFilter> = _filter.asStateFlow()

    private val _livePrompt = MutableStateFlow<LivePrompt>(LivePrompt.None)
    val livePrompt: StateFlow<LivePrompt> = _livePrompt.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    fun setFilter(newFilter: MatchFilter) {
        _filter.value = newFilter
    }

    fun selectMatch(matchId: String) {
        _selectedMatchId.value = matchId
        _livePrompt.value = LivePrompt.None
    }

    fun dismissLivePrompt() {
        _livePrompt.value = LivePrompt.None
    }

    fun createMatch(
        teamA: String,
        teamB: String,
        totalOvers: Int,
        playersPerTeam: Int,
        tossWinner: String,
        tossDecision: TossDecision,
        openingStriker: String,
        openingNonStriker: String,
        openingBowler: String,
        onCreated: (String) -> Unit,
    ) {
        if (_isSaving.value) return
        _isSaving.value = true
        val newMatch = CricketScoringEngine.createNewMatch(
            userId = currentUserId,
            teamA = teamA,
            teamB = teamB,
            totalOvers = totalOvers,
            playersPerTeam = playersPerTeam,
            tossWinner = tossWinner,
            tossDecision = tossDecision,
            openingStriker = openingStriker,
            openingNonStriker = openingNonStriker,
            openingBowler = openingBowler,
        )
        viewModelScope.launch {
            val result = repository.createMatch(newMatch)
            _isSaving.value = false
            result.onSuccess { id ->
                _selectedMatchId.value = id
                _livePrompt.value = LivePrompt.None
                onCreated(id)
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Failed to create match.")
            }
        }
    }

    fun recordBall(
        match: CricketMatch,
        runsOffBat: Int = 0,
        extraType: ExtraType = ExtraType.NONE,
        extraRuns: Int = 0,
        wicketType: WicketType? = null,
        dismissedBatter: String? = null,
        nextBatterName: String? = null,
    ) {
        if (match.status == MatchStatus.COMPLETED) return
        if (match.isFirstInningsOver) {
            _livePrompt.value = LivePrompt.InningsComplete
            return
        }
        if (match.isSecondInningsOver) {
            _livePrompt.value = LivePrompt.MatchComplete
            return
        }

        val outcome = CricketScoringEngine.recordBall(
            match = match,
            runsOffBat = runsOffBat,
            extraType = extraType,
            extraRuns = extraRuns,
            wicketType = wicketType,
            dismissedBatter = dismissedBatter,
            nextBatterName = nextBatterName,
        )

        persistMatchUpdate(outcome.match) {
            when {
                outcome.matchReadyToFinish -> _livePrompt.value = LivePrompt.MatchComplete
                outcome.inningsJustCompleted -> _livePrompt.value = LivePrompt.InningsComplete
                outcome.overJustCompleted -> _livePrompt.value = LivePrompt.OverComplete
            }
        }
    }

    fun undoLastBall(match: CricketMatch) {
        if (match.status == MatchStatus.COMPLETED || match.activeInnings.balls.isEmpty()) return
        val reverted = CricketScoringEngine.undoLastBall(match)
        _livePrompt.value = LivePrompt.None
        persistMatchUpdate(reverted)
    }

    fun swapStrike(match: CricketMatch) {
        if (match.status == MatchStatus.COMPLETED) return
        val updated = CricketScoringEngine.swapStrike(match)
        persistMatchUpdate(updated)
    }

    fun changeBowler(match: CricketMatch, bowlerName: String) {
        if (match.status == MatchStatus.COMPLETED || bowlerName.isBlank()) return
        val updated = CricketScoringEngine.changeBowler(match, bowlerName)
        _livePrompt.value = LivePrompt.None
        persistMatchUpdate(updated)
    }

    fun startSecondInnings(
        match: CricketMatch,
        strikerName: String,
        nonStrikerName: String,
        bowlerName: String,
    ) {
        if (match.status == MatchStatus.COMPLETED || match.currentInnings != 1) return
        val updated = CricketScoringEngine.startSecondInnings(
            match = match,
            strikerName = strikerName,
            nonStrikerName = nonStrikerName,
            bowlerName = bowlerName,
        )
        _livePrompt.value = LivePrompt.None
        persistMatchUpdate(updated)
    }

    fun finishMatch(match: CricketMatch) {
        if (match.status == MatchStatus.COMPLETED) return
        val completed = CricketScoringEngine.finishMatch(match)
        _livePrompt.value = LivePrompt.None
        persistMatchUpdate(completed) {
            _snackbarMessage.tryEmit("Match saved: ${completed.resultText}")
        }
    }

    fun deleteMatch(matchId: String) {
        viewModelScope.launch {
            val result = repository.deleteMatch(matchId)
            result.onSuccess {
                if (_selectedMatchId.value == matchId) {
                    _selectedMatchId.value = null
                }
                _snackbarMessage.tryEmit("Match deleted")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Failed to delete match.")
            }
        }
    }

    private fun persistMatchUpdate(match: CricketMatch, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            val result = repository.updateMatchState(match)
            result.onSuccess {
                onSuccess?.invoke()
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Failed to sync score.")
            }
        }
    }

    companion object {
        private const val TAG = "MatchViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
