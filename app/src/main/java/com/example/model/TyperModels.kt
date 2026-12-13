package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TypingSpeed(val label: String, val delayMs: Long) {
    SLOW("Slow", 240L),
    NORMAL("Normal", 100L),
    FAST("Fast", 30L),
    ULTRA_FAST("Ultra Fast", 0L);

    companion object {
        fun fromRaw(raw: String?): TypingSpeed =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class WordMode(val label: String, val subtitle: String) {
    WITH_SPACE("Words With Space", "\"I Love You\" with spaces"),
    WITHOUT_SPACE("Words Without Space", "Continuous without spaces"),
    SENTENCE("Sentence Mode", "Full sentence auto-send");

    companion object {
        fun fromRaw(raw: String?): WordMode =
            entries.firstOrNull { it.name == raw } ?: WITH_SPACE
    }
}

enum class VoiceMode(val label: String) {
    SELF_VOICE("Apni Voice"),
    HOST_VOICE("Host Voice");

    companion object {
        fun fromRaw(raw: String?): VoiceMode =
            entries.firstOrNull { it.name == raw } ?: SELF_VOICE
    }
}

enum class PhraseCategory {
    NAME,
    WORD,
    SENTENCE;

    companion object {
        fun fromRaw(raw: String?): PhraseCategory =
            entries.firstOrNull { it.name == raw } ?: WORD
    }
}

enum class PlanType(val label: String, val durationDays: Int) {
    NONE("No Plan", 0),
    FREE_TRIAL("Free Trial", 1),
    WEEKLY("Weekly Plan", 7),
    MONTHLY("Monthly Plan", 30),
    YEARLY("Yearly Plan", 365);

    companion object {
        fun fromRaw(raw: String?): PlanType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class CountTarget(val title: String, val hint: String) {
    AUTO_WORDS("Auto Words Count", "Kitne words ke baad Auto Send hoga"),
    AUTO_ALPHA("Auto Alpha Count", "Kitne alphabets ke baad Auto Send hoga"),
    AUTO_NUMBERS("Auto Numbers Count", "Kitne numbers ke baad Auto Send hoga (0ms delay)"),
    AUTO_NAMES("Auto Names Count", "Kitne names ek saath send honge")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "main",
    val weeklyPrice: Long = 150L,
    val monthlyPrice: Long = 450L,
    val yearlyPrice: Long = 3500L,
    val secretCode: String = "1122",
    val appNotice: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val planEnum: PlanType get() = PlanType.fromRaw(planType)
}

@Keep
@IgnoreExtraProperties
data class TyperSettings(
    val userId: String = "",
    val displayName: String = "Yalla Player",
    val photoUrl: String? = null,
    val floatingEnabled: Boolean = true,
    val onlyForYallaLudo: Boolean = true,
    val autoNamesEnabled: Boolean = true,
    val autoWordsEnabled: Boolean = true,
    val autoSendEnabled: Boolean = true,
    val autoAlphaEnabled: Boolean = false,
    val autoNumbersEnabled: Boolean = true,
    val voiceTypingEnabled: Boolean = false,
    val voiceMode: String = VoiceMode.SELF_VOICE.name,
    val typingSpeed: String = TypingSpeed.FAST.name,
    val wordMode: String = WordMode.WITH_SPACE.name,
    val autoWordsCount: Long = 1L,
    val autoAlphaCount: Long = 3L,
    val autoNumbersCount: Long = 1L,
    val autoNamesCount: Long = 1L,
    val iphoneDropMode: Boolean = false,
    val oldVersionMode: Boolean = false,
    val totalSentCount: Long = 0L,
    val planType: String = PlanType.NONE.name,
    val planActive: Boolean = false,
    val blocked: Boolean = false,
    val planExpiresAtMillis: Long = 0L,
    val paymentMethod: String = "Free"
) {
    val speedEnum: TypingSpeed get() = TypingSpeed.fromRaw(typingSpeed)
    val wordModeEnum: WordMode get() = WordMode.fromRaw(wordMode)
    val voiceModeEnum: VoiceMode get() = VoiceMode.fromRaw(voiceMode)
    val planEnum: PlanType get() = PlanType.fromRaw(planType)

    val hasValidAccess: Boolean
        get() = !blocked && planActive && (planExpiresAtMillis == 0L || planExpiresAtMillis > System.currentTimeMillis())
}

@Keep
@IgnoreExtraProperties
data class CustomPhrase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val text: String = "",
    val category: String = PhraseCategory.WORD.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: PhraseCategory get() = PhraseCategory.fromRaw(category)
}
