package com.example.data

import com.example.model.CricketMatch
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MatchRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your matches.")

    private fun matchesCollection(uid: String) =
        db.collection("users").document(uid).collection("matches")

    fun observeMatches(userId: String): Flow<List<CricketMatch>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/matches"
        emitAll(
            matchesCollection(userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot -> snapshot.documents.mapNotNull(CricketMatch::fromDocument) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createMatch(match: CricketMatch): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches"
        return try {
            val uid = requireUserId()
            val docRef = matchesCollection(uid).document()
            docPath = docRef.path

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("teamA", match.teamA.ifBlank { "Team A" }.take(40))
                put("teamB", match.teamB.ifBlank { "Team B" }.take(40))
                put("totalOvers", match.totalOvers.coerceIn(1, 50))
                put("playersPerTeam", match.playersPerTeam.coerceIn(2, 11))
                put("tossWinner", match.tossWinner.ifBlank { match.teamA }.take(40))
                put("tossDecision", match.tossDecision.wire)
                put("status", match.status.wire)
                put("currentInnings", match.currentInnings.coerceIn(1, 2))
                put("target", match.target.coerceIn(0, 2001))
                put("resultText", match.resultText.take(140))
                put("firstInnings", match.firstInnings.toMap())
                match.secondInnings?.let { put("secondInnings", it.toMap()) }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMatchState(match: CricketMatch): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches/${match.id}"
        return try {
            val uid = requireUserId()
            require(match.id.isNotBlank()) { "Match ID must not be blank" }
            val docRef = matchesCollection(uid).document(match.id)
            docPath = docRef.path

            val updates = buildMap<String, Any> {
                put("status", match.status.wire)
                put("currentInnings", match.currentInnings.coerceIn(1, 2))
                put("target", match.target.coerceIn(0, 2001))
                put("resultText", match.resultText.take(140))
                put("firstInnings", match.firstInnings.toMap())
                match.secondInnings?.let { put("secondInnings", it.toMap()) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches/$matchId"
        return try {
            val uid = requireUserId()
            require(matchId.isNotBlank()) { "Match ID must not be blank" }
            val docRef = matchesCollection(uid).document(matchId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
