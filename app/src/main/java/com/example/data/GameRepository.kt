package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatches(userId: String): Flow<List<MatchRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/matches"
        emitAll(
            db.collection("users").document(uid)
                .collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(userId: String, defaultCallsign: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile initialization." }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeCallsign = defaultCallsign
                    .trim()
                    .ifBlank { "Warrior_${uid.take(4)}" }
                    .take(30)
                val payload = mapOf(
                    "userId" to uid,
                    "callsign" to safeCallsign,
                    "coins" to 100L,
                    "selectedCharacter" to 0L,
                    "unlockedCharacters" to listOf(0L),
                    "totalKills" to 0L,
                    "totalMatches" to 0L,
                    "wins" to 0L,
                    "bestPlacement" to 50L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCallsign(userId: String, callsign: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user write." }
            val sanitized = callsign.trim()
            require(sanitized.length in 1..30) { "Callsign must be 1 to 30 characters." }
            db.collection("users").document(uid).update(
                mapOf(
                    "callsign" to sanitized,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun selectCharacter(userId: String, characterId: Int): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user write." }
            require(characterId in 0 until CharacterCatalog.TOTAL_CHARACTERS) { "Invalid character ID." }
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedCharacter" to characterId.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlockCharacter(
        userId: String,
        characterId: Int,
        price: Int,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user write." }
            require(characterId in 0 until CharacterCatalog.TOTAL_CHARACTERS) { "Invalid character ID." }
            val unlocked = currentProfile.unlockedSet
            if (characterId in unlocked) {
                return selectCharacter(uid, characterId)
            }
            require(currentProfile.coins >= price.toLong()) { "Not enough Free Coins to unlock this character." }
            val newCoins = (currentProfile.coins - price.toLong()).coerceAtLeast(0L)
            val updatedUnlocked = (unlocked + characterId).sorted().map { it.toLong() }
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "unlockedCharacters" to updatedUnlocked,
                    "selectedCharacter" to characterId.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimFreeCoins(
        userId: String,
        currentProfile: PlayerProfile,
        amount: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user write." }
            require(amount in 1..1000) { "Invalid coin drop amount." }
            val newCoins = (currentProfile.coins + amount.toLong()).coerceAtMost(10_000_000L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        userId: String,
        currentProfile: PlayerProfile,
        summary: MatchSummary
    ): Result<Unit> {
        val userPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user write." }

            val safeCharId = summary.characterId.coerceIn(0, 49)
            val safeCharName = summary.characterName.trim().ifBlank { "Operator" }.take(40)
            val safePlacement = summary.placement.coerceIn(1, 50)
            val safeKills = summary.kills.coerceIn(0, 49)
            val safeDamage = summary.damageDealt.coerceIn(0, 50000)
            val safeCoinsEarned = summary.coinsEarned.coerceIn(0, 10000)
            val safeDuration = summary.survivalSeconds.coerceIn(0, 3600)

            val matchDocRef = db.collection("users").document(uid)
                .collection("matches").document()

            val matchPayload = mapOf(
                "characterId" to safeCharId.toLong(),
                "characterName" to safeCharName,
                "placement" to safePlacement.toLong(),
                "kills" to safeKills.toLong(),
                "damageDealt" to safeDamage.toLong(),
                "coinsEarned" to safeCoinsEarned.toLong(),
                "survivalSeconds" to safeDuration.toLong(),
                "victory" to summary.victory,
                "createdAt" to FieldValue.serverTimestamp()
            )
            matchDocRef.set(matchPayload).await()

            val newCoins = (currentProfile.coins + safeCoinsEarned.toLong()).coerceAtMost(10_000_000L)
            val newKills = (currentProfile.totalKills + safeKills.toLong()).coerceAtMost(1_000_000L)
            val newMatches = (currentProfile.totalMatches + 1L).coerceAtMost(1_000_000L)
            val newWins = (currentProfile.wins + if (summary.victory) 1L else 0L).coerceAtMost(1_000_000L)
            val newBestPlacement = minOf(currentProfile.bestPlacement, safePlacement.toLong()).coerceIn(1L, 50L)

            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "totalKills" to newKills,
                    "totalMatches" to newMatches,
                    "wins" to newWins,
                    "bestPlacement" to newBestPlacement,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }
}
