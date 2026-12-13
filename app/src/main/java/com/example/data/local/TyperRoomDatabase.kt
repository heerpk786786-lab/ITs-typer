package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.AppConfig
import com.example.model.CustomPhrase
import com.example.model.PlanType
import com.example.model.TypingSpeed
import com.example.model.UserSubscription
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: String = "main",
    val weeklyPrice: Long = 150L,
    val monthlyPrice: Long = 450L,
    val yearlyPrice: Long = 3500L,
    val secretCode: String = "1122",
    val appNotice: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): AppConfig = AppConfig(
        id = id,
        weeklyPrice = weeklyPrice,
        monthlyPrice = monthlyPrice,
        yearlyPrice = yearlyPrice,
        secretCode = secretCode,
        appNotice = appNotice,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "users")
data class UserSubscriptionEntity(
    @PrimaryKey val userId: String,
    val displayName: String = "Yalla Player",
    val phoneOrId: String = "",
    val planType: String = PlanType.NONE.name,
    val planActive: Boolean = false,
    val blocked: Boolean = false,
    val planExpiresAtMillis: Long = 0L,
    val paymentMethod: String = "Free",
    val onlyForYallaLudo: Boolean = true,
    val typingSpeed: String = TypingSpeed.FAST.name,
    val autoWordsCount: Long = 1L,
    val autoAlphaCount: Long = 3L,
    val autoNumbersCount: Long = 1L,
    val autoNamesCount: Long = 1L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): UserSubscription = UserSubscription(
        id = userId,
        userId = userId,
        displayName = displayName,
        phoneOrId = phoneOrId,
        planType = planType,
        planActive = planActive,
        blocked = blocked,
        planExpiresAtMillis = planExpiresAtMillis,
        paymentMethod = paymentMethod,
        onlyForYallaLudo = onlyForYallaLudo,
        typingSpeed = typingSpeed,
        autoWordsCount = autoWordsCount,
        autoAlphaCount = autoAlphaCount,
        autoNumbersCount = autoNumbersCount,
        autoNamesCount = autoNamesCount,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "custom_phrases")
data class CustomPhraseEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val text: String,
    val category: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): CustomPhrase = CustomPhrase(
        id = id,
        userId = userId,
        text = text,
        category = category,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Dao
interface TyperDao {
    @Query("SELECT * FROM app_config WHERE id = 'main' LIMIT 1")
    fun observeAppConfig(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE id = 'main' LIMIT 1")
    suspend fun getAppConfigOnce(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppConfig(config: AppConfigEntity)

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    fun observeUser(userId: String): Flow<UserSubscriptionEntity?>

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    suspend fun getUserOnce(userId: String): UserSubscriptionEntity?

    @Query("SELECT * FROM users ORDER BY updatedAtMillis DESC")
    fun observeAllUsers(): Flow<List<UserSubscriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserSubscriptionEntity)

    @Query("SELECT * FROM custom_phrases WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeCustomPhrases(userId: String): Flow<List<CustomPhraseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhrase(phrase: CustomPhraseEntity)

    @Query("DELETE FROM custom_phrases WHERE userId = :userId AND id = :phraseId")
    suspend fun deletePhraseById(userId: String, phraseId: String)

    @Query("DELETE FROM custom_phrases WHERE userId = :userId")
    suspend fun deleteAllPhrasesForUser(userId: String)
}

@Database(
    entities = [
        AppConfigEntity::class,
        UserSubscriptionEntity::class,
        CustomPhraseEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TyperDatabase : RoomDatabase() {
    abstract fun typerDao(): TyperDao

    companion object {
        @Volatile
        private var INSTANCE: TyperDatabase? = null

        fun getInstance(context: Context): TyperDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TyperDatabase::class.java,
                    "its_typer_room.db"
                ).build().also { INSTANCE = it }
            }
    }
}
