package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AppConfig
import com.example.model.CustomPhrase
import com.example.model.PlanType
import com.example.model.TyperSettings
import com.example.model.TypingSpeed
import com.example.model.VoiceMode
import com.example.model.WordMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Fast local offline-first store & mirror of TyperSettings, Plan status, and AppConfig
 * so the app opens instantly without login and background services stay 0ms-responsive.
 */
object ServiceSettingsBridge {
    private const val PREFS_NAME = "its_typer_service_mirror"
    private const val KEY_FLOATING = "floating_enabled"
    private const val KEY_YALLA_ONLY = "only_yalla_ludo"
    private const val KEY_AUTO_NAMES = "auto_names"
    private const val KEY_AUTO_WORDS = "auto_words"
    private const val KEY_AUTO_SEND = "auto_send"
    private const val KEY_AUTO_ALPHA = "auto_alpha"
    private const val KEY_AUTO_NUMBERS = "auto_numbers"
    private const val KEY_VOICE_TYPING = "voice_typing"
    private const val KEY_VOICE_MODE = "voice_mode"
    private const val KEY_SPEED = "typing_speed"
    private const val KEY_WORD_MODE = "word_mode"
    private const val KEY_WORDS_COUNT = "words_count"
    private const val KEY_ALPHA_COUNT = "alpha_count"
    private const val KEY_NUMBERS_COUNT = "numbers_count"
    private const val KEY_NAMES_COUNT = "names_count"
    private const val KEY_IPHONE_DROP = "iphone_drop"
    private const val KEY_OLD_VERSION = "old_version"
    private const val KEY_DISPLAY_NAME = "display_name"
    private const val KEY_PHOTO_URL = "photo_url"
    private const val KEY_DEVICE_UID = "device_uid"
    private const val KEY_TOTAL_SENT = "total_sent_count"
    private const val KEY_PLAN_TYPE = "plan_type"
    private const val KEY_PLAN_ACTIVE = "plan_active"
    private const val KEY_PLAN_BLOCKED = "plan_blocked"
    private const val KEY_PLAN_EXPIRES = "plan_expires_millis"
    private const val KEY_PAYMENT_METHOD = "payment_method"
    private const val KEY_LOCAL_PHRASES = "local_custom_phrases"

    private const val KEY_CFG_WEEKLY = "cfg_weekly_price"
    private const val KEY_CFG_MONTHLY = "cfg_monthly_price"
    private const val KEY_CFG_YEARLY = "cfg_yearly_price"
    private const val KEY_CFG_SECRET = "cfg_secret_code"
    private const val KEY_CFG_NOTICE = "cfg_app_notice"

    private val _liveSettings = MutableStateFlow(TyperSettings())
    val liveSettings: StateFlow<TyperSettings> = _liveSettings.asStateFlow()

    private val _liveConfig = MutableStateFlow(AppConfig())
    val liveConfig: StateFlow<AppConfig> = _liveConfig.asStateFlow()

    private val _activeAppPackage = MutableStateFlow("")
    val activeAppPackage: StateFlow<String> = _activeAppPackage.asStateFlow()

    private val _isYallaLudoForeground = MutableStateFlow(false)
    val isYallaLudoForeground: StateFlow<Boolean> = _isYallaLudoForeground.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getOrCreateDeviceUserId(context: Context): String {
        val p = prefs(context)
        val existing = p.getString(KEY_DEVICE_UID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "user_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        p.edit().putString(KEY_DEVICE_UID, generated).apply()
        return generated
    }

    fun saveMirror(context: Context, settings: TyperSettings) {
        _liveSettings.value = settings
        prefs(context).edit()
            .putString(KEY_DISPLAY_NAME, settings.displayName)
            .putString(KEY_PHOTO_URL, settings.photoUrl)
            .putBoolean(KEY_FLOATING, settings.floatingEnabled)
            .putBoolean(KEY_YALLA_ONLY, settings.onlyForYallaLudo)
            .putBoolean(KEY_AUTO_NAMES, settings.autoNamesEnabled)
            .putBoolean(KEY_AUTO_WORDS, settings.autoWordsEnabled)
            .putBoolean(KEY_AUTO_SEND, settings.autoSendEnabled)
            .putBoolean(KEY_AUTO_ALPHA, settings.autoAlphaEnabled)
            .putBoolean(KEY_AUTO_NUMBERS, settings.autoNumbersEnabled)
            .putBoolean(KEY_VOICE_TYPING, settings.voiceTypingEnabled)
            .putString(KEY_VOICE_MODE, settings.voiceMode)
            .putString(KEY_SPEED, settings.typingSpeed)
            .putString(KEY_WORD_MODE, settings.wordMode)
            .putLong(KEY_WORDS_COUNT, settings.autoWordsCount)
            .putLong(KEY_ALPHA_COUNT, settings.autoAlphaCount)
            .putLong(KEY_NUMBERS_COUNT, settings.autoNumbersCount)
            .putLong(KEY_NAMES_COUNT, settings.autoNamesCount)
            .putBoolean(KEY_IPHONE_DROP, settings.iphoneDropMode)
            .putBoolean(KEY_OLD_VERSION, settings.oldVersionMode)
            .putLong(KEY_TOTAL_SENT, settings.totalSentCount)
            .putString(KEY_PLAN_TYPE, settings.planType)
            .putBoolean(KEY_PLAN_ACTIVE, settings.planActive)
            .putBoolean(KEY_PLAN_BLOCKED, settings.blocked)
            .putLong(KEY_PLAN_EXPIRES, settings.planExpiresAtMillis)
            .putString(KEY_PAYMENT_METHOD, settings.paymentMethod)
            .apply()
    }

    fun loadMirror(context: Context): TyperSettings {
        val uid = getOrCreateDeviceUserId(context)
        val p = prefs(context)
        val loaded = TyperSettings(
            userId = uid,
            displayName = p.getString(KEY_DISPLAY_NAME, "Yalla Player") ?: "Yalla Player",
            photoUrl = p.getString(KEY_PHOTO_URL, null),
            floatingEnabled = p.getBoolean(KEY_FLOATING, true),
            onlyForYallaLudo = p.getBoolean(KEY_YALLA_ONLY, true),
            autoNamesEnabled = p.getBoolean(KEY_AUTO_NAMES, true),
            autoWordsEnabled = p.getBoolean(KEY_AUTO_WORDS, true),
            autoSendEnabled = p.getBoolean(KEY_AUTO_SEND, true),
            autoAlphaEnabled = p.getBoolean(KEY_AUTO_ALPHA, false),
            autoNumbersEnabled = p.getBoolean(KEY_AUTO_NUMBERS, true),
            voiceTypingEnabled = p.getBoolean(KEY_VOICE_TYPING, false),
            voiceMode = p.getString(KEY_VOICE_MODE, VoiceMode.SELF_VOICE.name) ?: VoiceMode.SELF_VOICE.name,
            typingSpeed = p.getString(KEY_SPEED, TypingSpeed.FAST.name) ?: TypingSpeed.FAST.name,
            wordMode = p.getString(KEY_WORD_MODE, WordMode.WITH_SPACE.name) ?: WordMode.WITH_SPACE.name,
            autoWordsCount = p.getLong(KEY_WORDS_COUNT, 1L),
            autoAlphaCount = p.getLong(KEY_ALPHA_COUNT, 3L),
            autoNumbersCount = p.getLong(KEY_NUMBERS_COUNT, 1L),
            autoNamesCount = p.getLong(KEY_NAMES_COUNT, 1L),
            iphoneDropMode = p.getBoolean(KEY_IPHONE_DROP, false),
            oldVersionMode = p.getBoolean(KEY_OLD_VERSION, false),
            totalSentCount = p.getLong(KEY_TOTAL_SENT, 0L),
            planType = p.getString(KEY_PLAN_TYPE, PlanType.NONE.name) ?: PlanType.NONE.name,
            planActive = p.getBoolean(KEY_PLAN_ACTIVE, false),
            blocked = p.getBoolean(KEY_PLAN_BLOCKED, false),
            planExpiresAtMillis = p.getLong(KEY_PLAN_EXPIRES, 0L),
            paymentMethod = p.getString(KEY_PAYMENT_METHOD, "Free") ?: "Free"
        )
        _liveSettings.value = loaded
        return loaded
    }

    fun saveConfigMirror(context: Context, config: AppConfig) {
        _liveConfig.value = config
        prefs(context).edit()
            .putLong(KEY_CFG_WEEKLY, config.weeklyPrice)
            .putLong(KEY_CFG_MONTHLY, config.monthlyPrice)
            .putLong(KEY_CFG_YEARLY, config.yearlyPrice)
            .putString(KEY_CFG_SECRET, config.secretCode)
            .putString(KEY_CFG_NOTICE, config.appNotice)
            .apply()
    }

    fun loadConfigMirror(context: Context): AppConfig {
        val p = prefs(context)
        val cfg = AppConfig(
            weeklyPrice = p.getLong(KEY_CFG_WEEKLY, 150L),
            monthlyPrice = p.getLong(KEY_CFG_MONTHLY, 450L),
            yearlyPrice = p.getLong(KEY_CFG_YEARLY, 3500L),
            secretCode = p.getString(KEY_CFG_SECRET, "1122") ?: "1122",
            appNotice = p.getString(KEY_CFG_NOTICE, "") ?: ""
        )
        _liveConfig.value = cfg
        return cfg
    }

    fun loadLocalPhrases(context: Context): List<CustomPhrase> {
        val raw = prefs(context).getString(KEY_LOCAL_PHRASES, null) ?: return emptyList()
        return raw.split("\n")
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("\t", limit = 3)
                if (parts.size == 3) {
                    CustomPhrase(
                        id = parts[0],
                        userId = getOrCreateDeviceUserId(context),
                        category = parts[1],
                        text = parts[2]
                    )
                } else null
            }
    }

    fun saveLocalPhrases(context: Context, phrases: List<CustomPhrase>) {
        val serialized = phrases.joinToString("\n") { p ->
            "${p.id}\t${p.category}\t${p.text.replace("\t", " ").replace("\n", " ")}"
        }
        prefs(context).edit().putString(KEY_LOCAL_PHRASES, serialized).apply()
    }

    fun updateForegroundPackage(packageName: String) {
        _activeAppPackage.value = packageName
        _isYallaLudoForeground.value = isYallaLudoPackage(packageName)
    }

    fun isYallaLudoPackage(packageName: String): Boolean {
        val pkg = packageName.lowercase()
        return pkg == "com.yalla.yallagames" ||
            pkg == "com.yalla.yallaludo" ||
            pkg == "com.yallaludo.android" ||
            (pkg.contains("yalla") && pkg.contains("ludo"))
    }
}
