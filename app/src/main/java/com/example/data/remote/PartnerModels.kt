package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserHydrationProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val pairCode: String = "",
    val dailyGoalMl: Long = 2250L,
    val todayEpochDay: Long = 0L,
    val todayTotalMl: Long = 0L,
    val currentStreak: Long = 0L,
    val lastDrinkAmountMl: Long? = null,
    val lastDrinkType: String? = null,
    val lastDrinkAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PartnerPairing(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedIntakeLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberUids: List<String> = emptyList(),
    val amountMl: Long = 0L,
    val drinkType: String = "WATER",
    val dateEpochDay: Long = 0L,
    val loggedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface RemoteUiState<out T> {
    data object Loading : RemoteUiState<Nothing>
    data class Success<T>(val data: T) : RemoteUiState<T>
    data class Error(val message: String) : RemoteUiState<Nothing>
}
