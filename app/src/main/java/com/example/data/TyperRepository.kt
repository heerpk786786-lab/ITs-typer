package com.example.data

import android.content.Context
import com.example.data.local.AppConfigEntity
import com.example.data.local.CustomPhraseEntity
import com.example.data.local.TyperDao
import com.example.data.local.TyperDatabase
import com.example.data.local.UserSubscriptionEntity
import com.example.model.AppConfig
import com.example.model.CustomPhrase
import com.example.model.PhraseCategory
import com.example.model.PlanType
import com.example.model.TyperSettings
import com.example.model.TypingSpeed
import com.example.model.UserSubscription
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class TyperRepository(
    private val dao: TyperDao,
    context: Context
) {
    constructor(context: Context) : this(
        dao = TyperDatabase.getInstance(context.applicationContext).typerDao(),
        context = context.applicationContext
    )

    private val appContext = context.applicationContext

    fun observeAppConfig(): Flow<AppConfig> =
        dao.observeAppConfig().map { entity ->
            val cfg = entity?.toModel() ?: ServiceSettingsBridge.loadConfigMirror(appContext)
            ServiceSettingsBridge.saveConfigMirror(appContext, cfg)
            cfg
        }

    fun observeUserSubscription(userId: String): Flow<UserSubscription?> =
        dao.observeUser(userId).map { it?.toModel() }

    fun observeAllUsersForAdmin(): Flow<List<UserSubscription>> =
        dao.observeAllUsers().map { entities -> entities.map { it.toModel() } }

    fun observeCustomPhrases(userId: String): Flow<List<CustomPhrase>> =
        dao.observeCustomPhrases(userId).map { entities -> entities.map { it.toModel() } }

    suspend fun ensureAppConfigInitialized(): Result<Unit> = runSafe {
        if (dao.getAppConfigOnce() == null) {
            val cached = ServiceSettingsBridge.loadConfigMirror(appContext)
            dao.upsertAppConfig(
                AppConfigEntity(
                    id = "main",
                    weeklyPrice = cached.weeklyPrice,
                    monthlyPrice = cached.monthlyPrice,
                    yearlyPrice = cached.yearlyPrice,
                    secretCode = cached.secretCode,
                    appNotice = cached.appNotice,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun ensureUserInitialized(userId: String, settings: TyperSettings): Result<Unit> = runSafe {
        if (dao.getUserOnce(userId) == null) {
            val now = System.currentTimeMillis()
            dao.upsertUser(
                UserSubscriptionEntity(
                    userId = userId,
                    displayName = settings.displayName.take(60).ifBlank { "Yalla Player" },
                    phoneOrId = userId.take(40),
                    planType = settings.planType,
                    planActive = settings.planActive,
                    blocked = settings.blocked,
                    planExpiresAtMillis = settings.planExpiresAtMillis,
                    paymentMethod = settings.paymentMethod.take(40),
                    onlyForYallaLudo = settings.onlyForYallaLudo,
                    typingSpeed = settings.typingSpeed,
                    autoWordsCount = settings.autoWordsCount.coerceIn(1L, 50L),
                    autoAlphaCount = settings.autoAlphaCount.coerceIn(1L, 50L),
                    autoNumbersCount = settings.autoNumbersCount.coerceIn(1L, 50L),
                    autoNamesCount = settings.autoNamesCount.coerceIn(1L, 50L),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun activatePlan(
        userId: String,
        planType: PlanType,
        paymentMethod: String,
        expiresAtMillis: Long
    ): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        val existing = dao.getUserOnce(userId)
        if (existing == null) {
            val current = ServiceSettingsBridge.loadMirror(appContext)
            dao.upsertUser(
                UserSubscriptionEntity(
                    userId = userId,
                    displayName = current.displayName.take(60).ifBlank { "Yalla Player" },
                    phoneOrId = userId.take(40),
                    planType = planType.name,
                    planActive = true,
                    blocked = false,
                    planExpiresAtMillis = expiresAtMillis,
                    paymentMethod = paymentMethod.take(40),
                    onlyForYallaLudo = current.onlyForYallaLudo,
                    typingSpeed = current.typingSpeed,
                    autoWordsCount = current.autoWordsCount.coerceIn(1L, 50L),
                    autoAlphaCount = current.autoAlphaCount.coerceIn(1L, 50L),
                    autoNumbersCount = current.autoNumbersCount.coerceIn(1L, 50L),
                    autoNamesCount = current.autoNamesCount.coerceIn(1L, 50L),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        } else {
            dao.upsertUser(
                existing.copy(
                    planType = planType.name,
                    planActive = true,
                    blocked = false,
                    planExpiresAtMillis = expiresAtMillis,
                    paymentMethod = paymentMethod.take(40),
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun syncUserSettings(userId: String, settings: TyperSettings): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        val existing = dao.getUserOnce(userId)
        if (existing == null) {
            ensureUserInitialized(userId, settings).getOrThrow()
        } else {
            dao.upsertUser(
                existing.copy(
                    displayName = settings.displayName.take(60).ifBlank { "Yalla Player" },
                    onlyForYallaLudo = settings.onlyForYallaLudo,
                    typingSpeed = settings.typingSpeed,
                    autoWordsCount = settings.autoWordsCount.coerceIn(1L, 50L),
                    autoAlphaCount = settings.autoAlphaCount.coerceIn(1L, 50L),
                    autoNumbersCount = settings.autoNumbersCount.coerceIn(1L, 50L),
                    autoNamesCount = settings.autoNamesCount.coerceIn(1L, 50L),
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun adminGrantFreePlan(
        targetIdOrPhone: String,
        planType: PlanType
    ): Result<Unit> = runSafe {
        val cleanId = sanitizeId(targetIdOrPhone)
        require(cleanId.isNotBlank()) { "Enter valid User ID or Number" }
        val now = System.currentTimeMillis()
        val expires = now + planType.durationDays * 86_400_000L
        val existing = dao.getUserOnce(cleanId)
        if (existing == null) {
            dao.upsertUser(
                UserSubscriptionEntity(
                    userId = cleanId,
                    displayName = "User ${cleanId.take(50)}",
                    phoneOrId = targetIdOrPhone.trim().take(40).ifBlank { cleanId.take(40) },
                    planType = planType.name,
                    planActive = true,
                    blocked = false,
                    planExpiresAtMillis = expires,
                    paymentMethod = "Admin Free",
                    onlyForYallaLudo = true,
                    typingSpeed = TypingSpeed.FAST.name,
                    autoWordsCount = 1L,
                    autoAlphaCount = 3L,
                    autoNumbersCount = 1L,
                    autoNamesCount = 1L,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        } else {
            dao.upsertUser(
                existing.copy(
                    planType = planType.name,
                    planActive = true,
                    blocked = false,
                    planExpiresAtMillis = expires,
                    paymentMethod = "Admin Free",
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun adminUpdateUserStatus(
        targetUserId: String,
        planActive: Boolean,
        blocked: Boolean
    ): Result<Unit> = runSafe {
        val cleanId = sanitizeId(targetUserId)
        require(cleanId.isNotBlank()) { "Invalid User ID" }
        val existing = dao.getUserOnce(cleanId)
        if (existing != null) {
            dao.upsertUser(
                existing.copy(
                    planActive = planActive,
                    blocked = blocked,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun adminUpdateAppConfig(config: AppConfig): Result<Unit> = runSafe {
        val entity = AppConfigEntity(
            id = "main",
            weeklyPrice = config.weeklyPrice.coerceIn(0L, 1_000_000L),
            monthlyPrice = config.monthlyPrice.coerceIn(0L, 1_000_000L),
            yearlyPrice = config.yearlyPrice.coerceIn(0L, 1_000_000L),
            secretCode = config.secretCode.trim().take(20).ifBlank { "1122" },
            appNotice = config.appNotice.trim().take(300),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertAppConfig(entity)
        ServiceSettingsBridge.saveConfigMirror(appContext, entity.toModel())
    }

    suspend fun addCustomPhrase(
        userId: String,
        text: String,
        category: PhraseCategory
    ): Result<Unit> = runSafe {
        val trimmed = text.trim().take(160)
        require(trimmed.isNotEmpty()) { "Phrase cannot be empty" }
        val now = System.currentTimeMillis()
        dao.upsertPhrase(
            CustomPhraseEntity(
                id = "phrase_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                userId = userId,
                text = trimmed,
                category = category.name,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun deleteCustomPhrase(userId: String, phraseId: String): Result<Unit> = runSafe {
        dao.deletePhraseById(userId, phraseId)
    }

    suspend fun clearAllCustomPhrases(userId: String): Result<Unit> = runSafe {
        dao.deleteAllPhrasesForUser(userId)
    }

    private suspend inline fun runSafe(crossinline block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private fun sanitizeId(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
}
