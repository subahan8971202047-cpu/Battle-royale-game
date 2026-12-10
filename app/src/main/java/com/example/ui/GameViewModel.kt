package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CharacterCatalog
import com.example.data.GameRepository
import com.example.data.MatchRecord
import com.example.data.MatchSummary
import com.example.data.PlayerProfile
import com.example.data.UiState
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

class GameViewModel(
    private val repository: GameRepository,
    private val currentUserId: String,
    private val defaultCallsign: String
) : ViewModel() {

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    val profileState: StateFlow<UiState<PlayerProfile>> = repository.observeProfile(currentUserId)
        .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
            if (profile != null) {
                UiState.Success(profile)
            } else {
                UiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing player profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load player profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val matchesState: StateFlow<UiState<List<MatchRecord>>> = repository.observeMatches(currentUserId)
        .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing match history", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load match history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        ensureProfileInitialized()
    }

    fun ensureProfileInitialized() {
        viewModelScope.launch {
            val result = repository.ensureProfileExists(currentUserId, defaultCallsign)
            result.onFailure { error ->
                _snackbarMessages.tryEmit(error.localizedMessage ?: "Could not initialize profile.")
            }
        }
    }

    fun updateCallsign(newCallsign: String) {
        val trimmed = newCallsign.trim()
        if (trimmed.isEmpty() || trimmed.length > 30) {
            _snackbarMessages.tryEmit("Callsign must be between 1 and 30 characters.")
            return
        }
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.updateCallsign(currentUserId, trimmed)
            _busyAction.value = false
            result.onSuccess {
                _snackbarMessages.tryEmit("Callsign updated to $trimmed")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to update callsign.")
            }
        }
    }

    fun selectCharacter(characterId: Int) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (characterId !in profile.unlockedSet) {
            _snackbarMessages.tryEmit("Unlock this operator first with Free Coins.")
            return
        }
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.selectCharacter(currentUserId, characterId)
            _busyAction.value = false
            val charName = CharacterCatalog.getById(characterId).name
            result.onSuccess {
                _snackbarMessages.tryEmit("$charName equipped for deployment!")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to equip operator.")
            }
        }
    }

    fun unlockCharacter(characterId: Int) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val character = CharacterCatalog.getById(characterId)
        if (characterId in profile.unlockedSet) {
            selectCharacter(characterId)
            return
        }
        if (profile.coinsInt < character.price) {
            _snackbarMessages.tryEmit("Need ${character.price - profile.coinsInt} more Free Coins to unlock ${character.name}.")
            return
        }
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.unlockCharacter(currentUserId, characterId, character.price, profile)
            _busyAction.value = false
            result.onSuccess {
                _snackbarMessages.tryEmit("Unlocked & equipped ${character.name}!")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to unlock character.")
            }
        }
    }

    fun claimSupplyDropCoins() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.claimFreeCoins(currentUserId, profile, amount = 10)
            _busyAction.value = false
            result.onSuccess {
                _snackbarMessages.tryEmit("+10 Free Coins added to your wallet!")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to claim Free Coins.")
            }
        }
    }

    fun recordMatchResult(summary: MatchSummary) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.recordMatchResult(currentUserId, profile, summary)
            result.onSuccess {
                _snackbarMessages.tryEmit(
                    "Match saved! +${summary.coinsEarned} Free Coins banked."
                )
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to sync match to cloud.")
            }
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
