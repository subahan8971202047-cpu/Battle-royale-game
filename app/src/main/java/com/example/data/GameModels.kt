package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "Commander",
    val coins: Long = 100L,
    val selectedCharacter: Long = 0L,
    val unlockedCharacters: List<Long> = listOf(0L),
    val totalKills: Long = 0L,
    val totalMatches: Long = 0L,
    val wins: Long = 0L,
    val bestPlacement: Long = 50L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val coinsInt: Int get() = coins.toInt().coerceAtLeast(0)
    val selectedCharacterInt: Int get() = selectedCharacter.toInt().coerceIn(0, 49)
    val unlockedSet: Set<Int> get() = unlockedCharacters.map { it.toInt() }.toSet().ifEmpty { setOf(0) }
}

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val characterId: Long = 0L,
    val characterName: String = "Vikram Rathore",
    val placement: Long = 50L,
    val kills: Long = 0L,
    val damageDealt: Long = 0L,
    val coinsEarned: Long = 0L,
    val survivalSeconds: Long = 0L,
    val victory: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class MatchSummary(
    val characterId: Int,
    val characterName: String,
    val placement: Int,
    val kills: Int,
    val damageDealt: Int,
    val coinsEarned: Int,
    val survivalSeconds: Int,
    val victory: Boolean
)
