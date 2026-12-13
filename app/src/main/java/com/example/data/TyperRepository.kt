package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppConfig
import com.example.model.CustomPhrase
import com.example.model.PhraseCategory
import com.example.model.PlanType
import com.example.model.TyperSettings
import com.example.model.TypingSpeed
import com.example.model.UserSubscription
import com.google.firebase.FirebaseApp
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

class TyperRepository(
    private val db: FirebaseFirestore,
    context: Context
) {
    constructor(context: Context) : this(
        db = obtainFirestore(context.applicationContext),
        context = context.applicationContext
    )

    private val appContext = context.applicationContext

    companion object {
        private fun obtainFirestore(appCtx: Context): FirebaseFirestore {
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            return FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
        }
    }

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("main")
            .snapshots()
            .map { snapshot ->
                val cfg = snapshot.toObject(
                    AppConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: AppConfig()
                ServiceSettingsBridge.saveConfigMirror(appContext, cfg)
                cfg
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.GET, "app_config/main")
                emit(ServiceSettingsBridge.loadConfigMirror(appContext))
            }

    fun observeUserSubscription(userId: String): Flow<UserSubscription?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserSubscription::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.GET, "users/$userId")
                emit(null)
            }

    fun observeAllUsersForAdmin(): Flow<List<UserSubscription>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserSubscription::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users")
                emit(emptyList())
            }

    fun observeCustomPhrases(userId: String): Flow<List<CustomPhrase>> =
        db.collection("users").document(userId).collection("phrases")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CustomPhrase::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users/$userId/phrases")
                emit(ServiceSettingsBridge.loadLocalPhrases(appContext))
            }

    suspend fun ensureAppConfigInitialized(): Result<Unit> {
        val path = "app_config/main"
        return try {
            val docRef = db.collection("app_config").document("main")
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "weeklyPrice" to 150L,
                    "monthlyPrice" to 450L,
                    "yearlyPrice" to 3500L,
                    "secretCode" to "1122",
                    "appNotice" to "",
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

    suspend fun ensureUserInitialized(userId: String, settings: TyperSettings): Result<Unit> {
        val path = "users/$userId"
        return try {
            val docRef = db.collection("users").document(userId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to userId,
                    "displayName" to settings.displayName.take(60).ifBlank { "Yalla Player" },
                    "phoneOrId" to userId.take(40),
                    "planType" to settings.planType,
                    "planActive" to settings.planActive,
                    "blocked" to settings.blocked,
                    "planExpiresAtMillis" to settings.planExpiresAtMillis,
                    "paymentMethod" to settings.paymentMethod.take(40),
                    "onlyForYallaLudo" to settings.onlyForYallaLudo,
                    "typingSpeed" to settings.typingSpeed,
                    "autoWordsCount" to settings.autoWordsCount.coerceIn(1L, 50L),
                    "autoAlphaCount" to settings.autoAlphaCount.coerceIn(1L, 50L),
                    "autoNumbersCount" to settings.autoNumbersCount.coerceIn(1L, 50L),
                    "autoNamesCount" to settings.autoNamesCount.coerceIn(1L, 50L),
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

    suspend fun activatePlan(
        userId: String,
        planType: PlanType,
        paymentMethod: String,
        expiresAtMillis: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val docRef = db.collection("users").document(userId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val current = ServiceSettingsBridge.loadMirror(appContext)
                ensureUserInitialized(
                    userId,
                    current.copy(
                        planType = planType.name,
                        planActive = true,
                        blocked = false,
                        planExpiresAtMillis = expiresAtMillis,
                        paymentMethod = paymentMethod
                    )
                )
            } else {
                docRef.update(
                    mapOf(
                        "planType" to planType.name,
                        "planActive" to true,
                        "blocked" to false,
                        "planExpiresAtMillis" to expiresAtMillis,
                        "paymentMethod" to paymentMethod.take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncUserSettings(userId: String, settings: TyperSettings): Result<Unit> {
        val path = "users/$userId"
        return try {
            val docRef = db.collection("users").document(userId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                ensureUserInitialized(userId, settings)
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to settings.displayName.take(60).ifBlank { "Yalla Player" },
                        "onlyForYallaLudo" to settings.onlyForYallaLudo,
                        "typingSpeed" to settings.typingSpeed,
                        "autoWordsCount" to settings.autoWordsCount.coerceIn(1L, 50L),
                        "autoAlphaCount" to settings.autoAlphaCount.coerceIn(1L, 50L),
                        "autoNumbersCount" to settings.autoNumbersCount.coerceIn(1L, 50L),
                        "autoNamesCount" to settings.autoNamesCount.coerceIn(1L, 50L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminGrantFreePlan(
        targetIdOrPhone: String,
        planType: PlanType
    ): Result<Unit> {
        val cleanId = sanitizeId(targetIdOrPhone)
        val path = "users/$cleanId"
        return try {
            require(cleanId.isNotBlank()) { "Enter valid User ID or Number" }
            val docRef = db.collection("users").document(cleanId)
            val snap = docRef.get().await()
            val expires = System.currentTimeMillis() + planType.durationDays * 86_400_000L
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to cleanId,
                    "displayName" to "User ${cleanId.take(50)}",
                    "phoneOrId" to targetIdOrPhone.trim().take(40).ifBlank { cleanId.take(40) },
                    "planType" to planType.name,
                    "planActive" to true,
                    "blocked" to false,
                    "planExpiresAtMillis" to expires,
                    "paymentMethod" to "Admin Free",
                    "onlyForYallaLudo" to true,
                    "typingSpeed" to TypingSpeed.FAST.name,
                    "autoWordsCount" to 1L,
                    "autoAlphaCount" to 3L,
                    "autoNumbersCount" to 1L,
                    "autoNamesCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "planType" to planType.name,
                        "planActive" to true,
                        "blocked" to false,
                        "planExpiresAtMillis" to expires,
                        "paymentMethod" to "Admin Free",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserStatus(
        targetUserId: String,
        planActive: Boolean,
        blocked: Boolean
    ): Result<Unit> {
        val cleanId = sanitizeId(targetUserId)
        val path = "users/$cleanId"
        return try {
            require(cleanId.isNotBlank()) { "Invalid User ID" }
            val docRef = db.collection("users").document(cleanId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "planActive" to planActive,
                        "blocked" to blocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/main"
        return try {
            val docRef = db.collection("app_config").document("main")
            val payload = mapOf(
                "weeklyPrice" to config.weeklyPrice.coerceIn(0L, 1_000_000L),
                "monthlyPrice" to config.monthlyPrice.coerceIn(0L, 1_000_000L),
                "yearlyPrice" to config.yearlyPrice.coerceIn(0L, 1_000_000L),
                "secretCode" to config.secretCode.trim().take(20).ifBlank { "1122" },
                "appNotice" to config.appNotice.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomPhrase(
        userId: String,
        text: String,
        category: PhraseCategory
    ): Result<Unit> {
        val colPath = "users/$userId/phrases"
        return try {
            val trimmed = text.trim().take(160)
            require(trimmed.isNotEmpty()) { "Phrase cannot be empty" }
            val docRef = db.collection("users").document(userId).collection("phrases").document()
            val payload = mapOf(
                "userId" to userId,
                "text" to trimmed,
                "category" to category.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomPhrase(userId: String, phraseId: String): Result<Unit> {
        val docPath = "users/$userId/phrases/$phraseId"
        return try {
            db.collection("users").document(userId).collection("phrases").document(phraseId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllCustomPhrases(userId: String): Result<Unit> {
        val colPath = "users/$userId/phrases"
        return try {
            val colRef = db.collection("users").document(userId).collection("phrases")
            val docs = colRef.get().await().documents
            if (docs.isNotEmpty()) {
                val batch = db.batch()
                docs.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }

    private fun sanitizeId(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
}
