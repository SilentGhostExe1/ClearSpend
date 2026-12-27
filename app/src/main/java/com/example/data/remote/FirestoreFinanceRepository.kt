package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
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
import java.util.Locale

class FirestoreFinanceRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(): Flow<FsUserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeTransactions(): Flow<List<FsTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/transactions"
        emitAll(
            userDoc(uid).collection("transactions")
                .orderBy("dateIso", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeBudgets(): Flow<List<FsBudgetCategory>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/budgets"
        emitAll(
            userDoc(uid).collection("budgets")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsBudgetCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeGoals(): Flow<List<FsSavingsGoal>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/goals"
        emitAll(
            userDoc(uid).collection("goals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsSavingsGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeInsights(): Flow<List<FsInsight>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/insights"
        emitAll(
            userDoc(uid).collection("insights")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsInsight::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChatMessages(): Flow<List<FsChatMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chatMessages"
        emitAll(
            userDoc(uid).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        uid: String,
        error: Throwable,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    suspend fun ensureSeededForNewUser(
        displayName: String,
        defaultLanguage: String,
        defaultCurrency: String,
        defaultIncome: Double,
        defaultThemeMode: String,
        defaultOnboardingDone: Boolean
    ): Result<Boolean> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val profileRef = userDoc(uid)
            docPath = profileRef.path

            val profileSnap = profileRef.get().await()
            val createdProfile = !profileSnap.exists()
            if (createdProfile) {
                val profile = FsUserProfile(
                    userId = uid,
                    displayName = displayName,
                    preferredLanguage = defaultLanguage,
                    currency = defaultCurrency,
                    monthlyIncome = defaultIncome,
                    themeMode = defaultThemeMode,
                    onboardingDone = defaultOnboardingDone
                )
                profileRef.set(profile.toCreateMap(uid)).await()
            }

            val budgetsCol = profileRef.collection("budgets")
            val hasBudgets = !budgetsCol.limit(1).get().await().isEmpty
            if (!hasBudgets) {
                val batch = db.batch()
                FirestoreSeedData.defaultBudgets().forEach { b ->
                    batch.set(budgetsCol.document(b.id), b.toCreateMap(uid))
                }
                batch.commit().await()
            }

            if (createdProfile) {
                val txCol = profileRef.collection("transactions")
                val goalsCol = profileRef.collection("goals")
                val hasTx = !txCol.limit(1).get().await().isEmpty
                val hasGoals = !goalsCol.limit(1).get().await().isEmpty
                if (!hasTx && !hasGoals) {
                    val batch = db.batch()
                    FirestoreSeedData.starterTransactions().forEach { tx ->
                        batch.set(txCol.document(), tx.toCreateMap(uid))
                    }
                    FirestoreSeedData.starterGoals().forEach { goal ->
                        batch.set(goalsCol.document(), goal.toCreateMap(uid))
                    }
                    batch.commit().await()
                }
            }
            Result.success(createdProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(
        preferredLanguage: String? = null,
        currency: String? = null,
        monthlyIncome: Double? = null,
        themeMode: String? = null,
        onboardingDone: Boolean? = null,
        displayName: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredLanguage?.takeIf { it in setOf("fr", "en", "es") }?.let { updates["preferredLanguage"] = it }
            currency?.uppercase(Locale.ROOT)?.takeIf { Regex("^[A-Z]{3}$").matches(it) }?.let { updates["currency"] = it }
            monthlyIncome?.let { updates["monthlyIncome"] = it.coerceIn(0.0, 100_000_000.0) }
            themeMode?.takeIf { it in setOf("system", "light", "dark") }?.let { updates["themeMode"] = it }
            onboardingDone?.let { updates["onboardingDone"] = it }
            displayName?.take(100)?.let { updates["displayName"] = it }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTransaction(tx: FsTransaction): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("transactions")
            if (tx.id.isBlank()) {
                val ref = col.document()
                docPath = ref.path
                ref.set(tx.toCreateMap(uid)).await()
            } else {
                val ref = col.document(tx.id)
                docPath = ref.path
                ref.update(tx.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(id: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank()) { "Transaction ID must not be blank" }
            val ref = userDoc(uid).collection("transactions").document(id)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertBudget(budget: FsBudgetCategory): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/budgets/${budget.id}"
        return try {
            val uid = requireUserId()
            val safeId = budget.id.ifBlank { "cat_${System.currentTimeMillis()}" }
            val ref = userDoc(uid).collection("budgets").document(safeId)
            docPath = ref.path
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(budget.toUpdateMap()).await()
            } else {
                ref.set(budget.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveGoal(goal: FsSavingsGoal): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/goals"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("goals")
            if (goal.id.isBlank()) {
                val ref = col.document()
                docPath = ref.path
                ref.set(goal.toCreateMap(uid)).await()
            } else {
                val ref = col.document(goal.id)
                docPath = ref.path
                ref.update(goal.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(id: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/goals/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank()) { "Goal ID must not be blank" }
            val ref = userDoc(uid).collection("goals").document(id)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun replaceInsights(items: List<FsInsight>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/insights"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("insights")
            docPath = col.path
            val existing = col.get().await()
            val batch = db.batch()
            existing.documents.forEach { batch.delete(it.reference) }
            items.forEach { insight ->
                batch.set(col.document(), insight.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(role: String, content: String, sample: Boolean = false): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatMessages"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("chatMessages").document()
            docPath = ref.path
            val msg = FsChatMessage(role = role, content = content, sample = sample)
            ref.set(msg.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearChat(): Result<Unit> = deleteSubcollection("chatMessages")

    suspend fun clearAllTransactions(): Result<Unit> {
        val r1 = deleteSubcollection("transactions")
        if (r1.isFailure) return r1
        return deleteSubcollection("insights")
    }

    suspend fun resetSampleData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = userDoc(uid).path
            deleteSubcollection("transactions").getOrThrow()
            deleteSubcollection("budgets").getOrThrow()
            deleteSubcollection("goals").getOrThrow()
            deleteSubcollection("insights").getOrThrow()
            deleteSubcollection("chatMessages").getOrThrow()

            val batch = db.batch()
            val root = userDoc(uid)
            FirestoreSeedData.defaultBudgets().forEach { b ->
                batch.set(root.collection("budgets").document(b.id), b.toCreateMap(uid))
            }
            FirestoreSeedData.starterTransactions().forEach { tx ->
                batch.set(root.collection("transactions").document(), tx.toCreateMap(uid))
            }
            FirestoreSeedData.starterGoals().forEach { goal ->
                batch.set(root.collection("goals").document(), goal.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun deleteSubcollection(name: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$name"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection(name)
            docPath = col.path
            val snap = col.get().await()
            if (!snap.isEmpty) {
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
