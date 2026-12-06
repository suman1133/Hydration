package com.example.data.repository

import com.example.data.local.WaterIntakeEntry
import com.example.data.model.DrinkType
import com.example.data.remote.OperationType
import com.example.data.remote.PartnerPairing
import com.example.data.remote.SharedIntakeLog
import com.example.data.remote.UserHydrationProfile
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class PartnerRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeOwnProfile(userId: String): Flow<UserHydrationProfile?> {
        require(userId.isNotBlank())
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserHydrationProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                logListenerFailureIfSignedIn(error, userId, OperationType.GET, path)
                throw error
            }
    }

    fun observeActivePairing(userId: String): Flow<PartnerPairing?> {
        require(userId.isNotBlank())
        val path = "pairings"
        return db.collection(path)
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.firstOrNull()?.toObject(
                    PartnerPairing::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logListenerFailureIfSignedIn(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    fun observePartnerProfile(partnerUid: String): Flow<UserHydrationProfile?> {
        require(partnerUid.isNotBlank())
        val currentUid = requireUserId()
        val path = "users/$partnerUid"
        return db.collection("users").document(partnerUid)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserHydrationProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                logListenerFailureIfSignedIn(error, currentUid, OperationType.GET, path)
                throw error
            }
    }

    fun observeSharedTodayLogs(
        pairId: String,
        currentUserId: String,
        todayEpochDay: Long
    ): Flow<List<SharedIntakeLog>> {
        require(pairId.isNotBlank() && currentUserId.isNotBlank())
        val path = "pairings/$pairId/intake_logs"
        return db.collection("pairings")
            .document(pairId)
            .collection("intake_logs")
            .whereArrayContains("memberUids", currentUserId)
            .whereEqualTo("dateEpochDay", todayEpochDay)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SharedIntakeLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.loggedAtMillis }
            }
            .catch { error ->
                logListenerFailureIfSignedIn(error, currentUserId, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun syncUserHydrationSummary(
        displayName: String,
        dailyGoalMl: Int,
        todayEpochDay: Long,
        todayTotalMl: Int,
        currentStreak: Int,
        latestEntry: WaterIntakeEntry?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "Dewdrop User" }.take(60)
            val clampedGoal = dailyGoalMl.coerceIn(1000, 10000).toLong()
            val clampedTotal = todayTotalMl.coerceIn(0, 50000).toLong()
            val clampedStreak = currentStreak.coerceIn(0, 3650).toLong()

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val existingSnap = userRef.get().await()

            val lastAmount = latestEntry?.amountMl?.coerceIn(1, 5000)?.toLong()
            val lastType = latestEntry?.let { DrinkType.fromStorage(it.drinkType).name }
            val lastAtMillis = latestEntry?.timestampMillis?.coerceAtLeast(0L)

            if (!existingSnap.exists()) {
                val pairCode = allocatePairCode(uid, safeName)
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "pairCode" to pairCode,
                    "dailyGoalMl" to clampedGoal,
                    "todayEpochDay" to todayEpochDay,
                    "todayTotalMl" to clampedTotal,
                    "currentStreak" to clampedStreak,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (lastAmount != null && lastType != null && lastAtMillis != null) {
                    createPayload["lastDrinkAmountMl"] = lastAmount
                    createPayload["lastDrinkType"] = lastType
                    createPayload["lastDrinkAtMillis"] = lastAtMillis
                }
                userRef.set(createPayload).await()
            } else {
                val existingCode = existingSnap.getString("pairCode")
                val pairCode = if (!existingCode.isNullOrBlank() && PAIR_CODE_REGEX.matches(existingCode)) {
                    existingCode
                } else {
                    allocatePairCode(uid, safeName)
                }

                val updatePayload = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "pairCode" to pairCode,
                    "dailyGoalMl" to clampedGoal,
                    "todayEpochDay" to todayEpochDay,
                    "todayTotalMl" to clampedTotal,
                    "currentStreak" to clampedStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (lastAmount != null && lastType != null && lastAtMillis != null) {
                    updatePayload["lastDrinkAmountMl"] = lastAmount
                    updatePayload["lastDrinkType"] = lastType
                    updatePayload["lastDrinkAtMillis"] = lastAtMillis
                }
                userRef.update(updatePayload).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun allocatePairCode(uid: String, displayName: String): String {
        val candidate = deterministicPairCode(uid)
        val codeRef = db.collection("pairCodes").document(candidate)
        val snap = try {
            codeRef.get().await()
        } catch (_: Exception) {
            null
        }
        val finalCode = if (snap == null || !snap.exists() || snap.getString("userId") == uid) {
            candidate
        } else {
            generateRandomPairCode()
        }

        val targetRef = db.collection("pairCodes").document(finalCode)
        val existing = try {
            targetRef.get().await()
        } catch (_: Exception) {
            null
        }
        if (existing == null || !existing.exists()) {
            targetRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else if (existing.getString("userId") == uid) {
            targetRef.update(
                mapOf(
                    "displayName" to displayName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        return finalCode
    }

    suspend fun pairWithCode(
        rawCode: String,
        todayEntriesToSync: List<WaterIntakeEntry>
    ): Result<String> {
        var path = "pairCodes"
        return try {
            val uid = requireUserId()
            val cleanCode = rawCode.trim().uppercase()
            if (!PAIR_CODE_REGEX.matches(cleanCode)) {
                return Result.failure(IllegalArgumentException("Enter a valid 6-character partner code."))
            }

            val codeRef = db.collection("pairCodes").document(cleanCode)
            path = codeRef.path
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("No partner found for code $cleanCode."))
            }

            val targetUid = codeSnap.getString("userId")
                ?: return Result.failure(IllegalStateException("Invalid partner code record."))
            val targetName = codeSnap.getString("displayName") ?: "Partner"

            if (targetUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot pair with your own invite code."))
            }

            // Ensure current user isn't already paired
            val existingPairings = db.collection("pairings")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            if (!existingPairings.isEmpty) {
                return Result.failure(IllegalStateException("Unpair your current partner before linking a new one."))
            }

            val pairId = pairDocId(uid, targetUid)
            val members = if (uid < targetUid) listOf(uid, targetUid) else listOf(targetUid, uid)
            val pairRef = db.collection("pairings").document(pairId)
            path = pairRef.path

            pairRef.set(
                mapOf(
                    "memberUids" to members,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Backfill today's entries so partner sees today's drinks immediately
            todayEntriesToSync.forEach { entry ->
                syncSharedIntakeEntry(pairId = pairId, memberUids = members, entry = entry)
            }

            Result.success(targetName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unpair(pairId: String): Result<Unit> {
        val path = "pairings/$pairId"
        return try {
            requireUserId()
            require(pairId.isNotBlank())
            db.collection("pairings").document(pairId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncSharedIntakeEntry(
        pairId: String,
        memberUids: List<String>,
        entry: WaterIntakeEntry
    ): Result<Unit> {
        var path = "pairings/$pairId/intake_logs"
        return try {
            val uid = requireUserId()
            val docId = "${uid}_${entry.id}"
            val docRef = db.collection("pairings")
                .document(pairId)
                .collection("intake_logs")
                .document(docId)
            path = docRef.path

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "memberUids" to memberUids,
                    "amountMl" to entry.amountMl.coerceIn(10, 5000).toLong(),
                    "drinkType" to DrinkType.fromStorage(entry.drinkType).name,
                    "dateEpochDay" to entry.dateEpochDay.coerceAtLeast(0L),
                    "loggedAtMillis" to entry.timestampMillis.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedIntakeEntry(pairId: String, localEntryId: Long): Result<Unit> {
        var path = "pairings/$pairId/intake_logs"
        return try {
            val uid = requireUserId()
            val docId = "${uid}_$localEntryId"
            val docRef = db.collection("pairings")
                .document(pairId)
                .collection("intake_logs")
                .document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logListenerFailureIfSignedIn(
        error: Throwable,
        expectedUid: String,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val PAIR_CODE_REGEX = Regex("^[A-Z0-9]{6}$")

        fun pairDocId(uidA: String, uidB: String): String {
            return if (uidA < uidB) "${uidA}_$uidB" else "${uidB}_$uidA"
        }

        private fun deterministicPairCode(uid: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray())
            return buildString(6) {
                for (i in 0 until 6) {
                    val idx = (digest[i].toInt() and 0xFF) % CODE_ALPHABET.length
                    append(CODE_ALPHABET[idx])
                }
            }
        }

        private fun generateRandomPairCode(): String {
            return buildString(6) {
                repeat(6) {
                    append(CODE_ALPHABET.random())
                }
            }
        }
    }
}
