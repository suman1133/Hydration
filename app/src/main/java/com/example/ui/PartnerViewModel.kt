package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.WaterIntakeEntry
import com.example.data.remote.PartnerPairing
import com.example.data.remote.RemoteUiState
import com.example.data.remote.SharedIntakeLog
import com.example.data.remote.UserHydrationProfile
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.PartnerRepository
import com.example.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PartnerUiState(
    val ownProfile: UserHydrationProfile? = null,
    val activePairing: PartnerPairing? = null,
    val partnerProfile: UserHydrationProfile? = null,
    val partnerTodayLogs: List<SharedIntakeLog> = emptyList(),
    val isLoading: Boolean = true,
    val isActionPending: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null
) {
    val isPaired: Boolean
        get() = activePairing != null

    fun partnerUidFor(currentUserId: String): String? {
        return activePairing?.memberUids?.firstOrNull { it != currentUserId }
    }
}

private data class LocalSyncSignature(
    val displayName: String,
    val dailyGoalMl: Int,
    val todayEpochDay: Long,
    val todayTotalMl: Int,
    val currentStreak: Int,
    val latestEntryId: Long?
)

@OptIn(ExperimentalCoroutinesApi::class)
class PartnerViewModel(
    private val repository: PartnerRepository,
    private val currentUserId: String,
    private val currentDisplayName: String
) : ViewModel() {

    private val actionState = MutableStateFlow(ActionState())
    private var lastSyncSignature: LocalSyncSignature? = null

    private val ownProfileState: StateFlow<RemoteUiState<UserHydrationProfile?>> =
        repository.observeOwnProfile(currentUserId)
            .map<UserHydrationProfile?, RemoteUiState<UserHydrationProfile?>> { RemoteUiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing own profile", root)
                emit(RemoteUiState.Error(root.localizedMessage ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = RemoteUiState.Loading
            )

    private val activePairingState: StateFlow<RemoteUiState<PartnerPairing?>> =
        repository.observeActivePairing(currentUserId)
            .map<PartnerPairing?, RemoteUiState<PartnerPairing?>> { RemoteUiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing active pairing", root)
                emit(RemoteUiState.Error(root.localizedMessage ?: "Failed to load pairing"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = RemoteUiState.Loading
            )

    private val partnerProfileState: StateFlow<RemoteUiState<UserHydrationProfile?>> =
        activePairingState
            .flatMapLatest { pairingResult ->
                val pairing = (pairingResult as? RemoteUiState.Success)?.data
                val partnerUid = pairing?.memberUids?.firstOrNull { it != currentUserId }
                if (partnerUid.isNullOrBlank()) {
                    flowOf(RemoteUiState.Success(null))
                } else {
                    repository.observePartnerProfile(partnerUid)
                        .map<UserHydrationProfile?, RemoteUiState<UserHydrationProfile?>> {
                            RemoteUiState.Success(it)
                        }
                        .catch { error ->
                            val root = unwrapFirestoreError(error)
                            Log.w(TAG, "Error observing partner profile", root)
                            emit(RemoteUiState.Error(root.localizedMessage ?: "Failed to load partner"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = RemoteUiState.Loading
            )

    private val partnerLogsState: StateFlow<RemoteUiState<List<SharedIntakeLog>>> =
        activePairingState
            .flatMapLatest { pairingResult ->
                val pairing = (pairingResult as? RemoteUiState.Success)?.data
                val partnerUid = pairing?.memberUids?.firstOrNull { it != currentUserId }
                if (pairing == null || pairing.id.isBlank() || partnerUid.isNullOrBlank()) {
                    flowOf(RemoteUiState.Success(emptyList()))
                } else {
                    val todayDay = DateUtils.currentLocalEpochDay()
                    repository.observeSharedTodayLogs(
                        pairId = pairing.id,
                        currentUserId = currentUserId,
                        todayEpochDay = todayDay
                    )
                        .map<List<SharedIntakeLog>, RemoteUiState<List<SharedIntakeLog>>> { logs ->
                            RemoteUiState.Success(logs.filter { it.userId == partnerUid })
                        }
                        .catch { error ->
                            val root = unwrapFirestoreError(error)
                            Log.w(TAG, "Error observing partner logs", root)
                            emit(RemoteUiState.Error(root.localizedMessage ?: "Failed to load partner drinks"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = RemoteUiState.Loading
            )

    val uiState: StateFlow<PartnerUiState> = combine(
        ownProfileState,
        activePairingState,
        partnerProfileState,
        partnerLogsState,
        actionState
    ) { ownRes, pairingRes, partnerRes, logsRes, action ->
        val ownProfile = (ownRes as? RemoteUiState.Success)?.data
        val activePairing = (pairingRes as? RemoteUiState.Success)?.data
        val partnerProfile = (partnerRes as? RemoteUiState.Success)?.data
        val partnerLogs = (logsRes as? RemoteUiState.Success)?.data ?: emptyList()

        val firstError = action.errorMessage
            ?: (ownRes as? RemoteUiState.Error)?.message
            ?: (pairingRes as? RemoteUiState.Error)?.message
            ?: (partnerRes as? RemoteUiState.Error)?.message
            ?: (logsRes as? RemoteUiState.Error)?.message

        val isLoading = ownRes is RemoteUiState.Loading || pairingRes is RemoteUiState.Loading

        PartnerUiState(
            ownProfile = ownProfile,
            activePairing = activePairing,
            partnerProfile = partnerProfile,
            partnerTodayLogs = partnerLogs,
            isLoading = isLoading,
            isActionPending = action.isPending,
            errorMessage = firstError,
            statusMessage = action.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PartnerUiState()
    )

    fun syncFromLocalHydration(
        dailyGoalMl: Int,
        todayEpochDay: Long,
        todayTotalMl: Int,
        currentStreak: Int,
        latestEntry: WaterIntakeEntry?
    ) {
        val signature = LocalSyncSignature(
            displayName = currentDisplayName,
            dailyGoalMl = dailyGoalMl,
            todayEpochDay = todayEpochDay,
            todayTotalMl = todayTotalMl,
            currentStreak = currentStreak,
            latestEntryId = latestEntry?.id
        )
        if (signature == lastSyncSignature) return
        lastSyncSignature = signature

        viewModelScope.launch {
            repository.syncUserHydrationSummary(
                displayName = currentDisplayName,
                dailyGoalMl = dailyGoalMl,
                todayEpochDay = todayEpochDay,
                todayTotalMl = todayTotalMl,
                currentStreak = currentStreak,
                latestEntry = latestEntry
            )
        }
    }

    fun onLocalEntryAdded(entry: WaterIntakeEntry) {
        val pairing = uiState.value.activePairing ?: return
        if (pairing.id.isBlank() || pairing.memberUids.size != 2) return
        viewModelScope.launch {
            repository.syncSharedIntakeEntry(
                pairId = pairing.id,
                memberUids = pairing.memberUids,
                entry = entry
            )
        }
    }

    fun onLocalEntryDeleted(localEntryId: Long) {
        val pairing = uiState.value.activePairing ?: return
        if (pairing.id.isBlank()) return
        viewModelScope.launch {
            repository.deleteSharedIntakeEntry(
                pairId = pairing.id,
                localEntryId = localEntryId
            )
        }
    }

    fun pairWithCode(code: String, todayEntries: List<WaterIntakeEntry>) {
        actionState.update { it.copy(isPending = true, errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = repository.pairWithCode(code, todayEntries)
            result.fold(
                onSuccess = { partnerName ->
                    actionState.update {
                        it.copy(
                            isPending = false,
                            errorMessage = null,
                            statusMessage = "Paired with $partnerName"
                        )
                    }
                },
                onFailure = { error ->
                    actionState.update {
                        it.copy(
                            isPending = false,
                            errorMessage = error.localizedMessage ?: "Unable to pair with code"
                        )
                    }
                }
            )
        }
    }

    fun unpair() {
        val pairing = uiState.value.activePairing ?: return
        if (pairing.id.isBlank()) return
        actionState.update { it.copy(isPending = true, errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = repository.unpair(pairing.id)
            result.fold(
                onSuccess = {
                    actionState.update {
                        it.copy(isPending = false, statusMessage = "Partner unpaired")
                    }
                },
                onFailure = { error ->
                    actionState.update {
                        it.copy(
                            isPending = false,
                            errorMessage = error.localizedMessage ?: "Failed to unpair"
                        )
                    }
                }
            )
        }
    }

    fun clearFeedback() {
        actionState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    private data class ActionState(
        val isPending: Boolean = false,
        val errorMessage: String? = null,
        val statusMessage: String? = null
    )

    private companion object {
        const val TAG = "PartnerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
